-- Kayn: rules against fake reports. Run after reports.sql (it changes that file's functions, keeps the reports).
--  * You report and confirm only near where you are: 20 km, 50 km to say "this is wrong".
--    The phone's position is checked and thrown away, never stored.
--  * A phone whose reports were rejected before has its new ones held until somebody nearby confirms them.
--  * The owner can hide a report, keep it ("it's real") or block the phone that wrote it, through the server only.

create table if not exists radar.phones (
  device text primary key,
  first_seen timestamptz not null default now(),
  blocked boolean not null default false
);
alter table radar.phones enable row level security;

alter table radar.reports add column if not exists held boolean not null default false;     -- waits for a "me too"
alter table radar.reports add column if not exists kept boolean not null default false;     -- the owner said it's real
alter table radar.reports add column if not exists notified boolean not null default false; -- the owner was told
create index if not exists reports_look on radar.reports (created_at) where not notified;

-- Reports of this phone that others confirmed, and those that were rejected.
create or replace function radar.record(p_device text, out good int, out bad int) language sql stable set search_path = '' as $$
  select count(*) filter (where exists (select 1 from radar.votes v where v.report_id = r.id and v.vote = 'yes' and v.device <> r.device) and not r.hidden)::int,
         count(*) filter (where r.hidden)::int
  from radar.reports r where r.device = p_device and r.created_at > now() - interval '60 days'
$$;

-- Notes the phone, and says whether it may still take part.
create or replace function radar.phone(p_device text) returns boolean language plpgsql set search_path = '' as $$
begin
  insert into radar.phones (device) values (p_device) on conflict do nothing;
  return not (select blocked from radar.phones where device = p_device);
end $$;

create or replace function radar.settle(p_id uuid) returns void language plpgsql set search_path = '' as $$
declare yes_ int; over_ int; wrong_ int; author_ text; author_over boolean;
begin
  select device into author_ from radar.reports where id = p_id;
  select count(*) filter (where vote = 'yes'), count(*) filter (where vote = 'over'),
         count(*) filter (where vote = 'wrong'), coalesce(bool_or(vote = 'over' and device = author_), false)
    into yes_, over_, wrong_, author_over from radar.votes where report_id = p_id;
  update radar.reports r set
    closed = (author_over and yes_ = 0) or (over_ >= 2 and over_ * 3 >= yes_),
    hidden = r.hidden or (not r.kept and wrong_ >= 3 and wrong_ > yes_),
    held = r.held and yes_ = 0
  where r.id = p_id;
end $$;

create or replace function public.radar_list(p_gate text) returns json language plpgsql security definer set search_path = '' as $$
begin
  perform radar.check_gate(p_gate);
  return coalesce((
    select json_agg(json_build_object(
      'id', r.id, 'kind', r.kind, 'text', r.body, 'lat', r.lat, 'lng', r.lng,
      'at', floor(extract(epoch from r.created_at) * 1000), 'last', floor(extract(epoch from r.confirmed_at) * 1000),
      'yes', (select count(*) from radar.votes v where v.report_id = r.id and v.vote = 'yes')
    ) order by r.confirmed_at desc, r.id)
    from (select * from radar.reports where not closed and not hidden and not held and expires_at > now()
          order by confirmed_at desc limit 500) r
  ), '[]'::json);
end $$;

drop function if exists public.radar_add(text, text, text, text, text, float8, float8);
create or replace function public.radar_add(
  p_gate text, p_device text, p_net text, p_kind text, p_body text, p_lat float8, p_lng float8, p_from_lat float8, p_from_lng float8
) returns json language plpgsql security definer set search_path = '' as $$
declare k radar.kinds; found uuid; made uuid; rec record; words text := btrim(regexp_replace(coalesce(p_body, ''), '\s+', ' ', 'g'));
begin
  perform radar.check_gate(p_gate);
  select * into k from radar.kinds where kind = p_kind;
  if k is null then return json_build_object('error', 'kind'); end if;
  if char_length(words) > 300 then return json_build_object('error', 'long'); end if;
  if words ~* '(https?:|www\.|\.com|\.dz|@)' or words ~ '[0-9٠-٩]([ .\-]?[0-9٠-٩]){7,}' then
    return json_build_object('error', 'contact');
  end if;
  if p_from_lat is null or p_from_lng is null then return json_build_object('error', 'here'); end if;
  if radar.km(p_lat::numeric, p_lng::numeric, p_from_lat::numeric, p_from_lng::numeric) > 20 then
    return json_build_object('error', 'far');
  end if;
  perform pg_advisory_xact_lock(hashtextextended(p_device, 0));
  if not radar.phone(p_device) then return json_build_object('error', 'blocked'); end if;
  if (select count(*) from radar.reports where device = p_device and created_at > now() - interval '1 hour') >= 5
    or (select count(*) from radar.reports where device = p_device and created_at > now() - interval '1 day') >= 15
    or (select count(*) from radar.reports where net = p_net and created_at > now() - interval '1 hour') >= 60 then
    return json_build_object('error', 'slow');
  end if;

  select r.id into found from radar.reports r
    where r.kind = p_kind and not r.closed and not r.hidden and r.expires_at > now()
      and r.lat between p_lat - 0.12 and p_lat + 0.12
      and radar.km(r.lat, r.lng, p_lat::numeric, p_lng::numeric) <= k.near_km
    order by radar.km(r.lat, r.lng, p_lat::numeric, p_lng::numeric) limit 1;
  if found is not null then
    if not exists (select 1 from radar.reports where id = found and device = p_device) then
      insert into radar.votes (report_id, device, vote) values (found, p_device, 'yes')
        on conflict (report_id, device) do update set vote = 'yes';
      update radar.reports set confirmed_at = now(), expires_at = now() + make_interval(hours => k.hours) where id = found;
      perform radar.settle(found);
    end if;
    return json_build_object('id', found, 'merged', true);
  end if;

  rec := radar.record(p_device);
  insert into radar.reports (kind, body, lat, lng, device, net, expires_at, held)
    values (p_kind, words, p_lat, p_lng, p_device, p_net, now() + make_interval(hours => k.hours), rec.bad >= 2 and rec.bad > rec.good)
    returning id into made;
  delete from radar.reports where created_at < now() - interval '60 days' and expires_at < now();
  return json_build_object('id', made, 'merged', false, 'held', rec.bad >= 2 and rec.bad > rec.good);
exception when check_violation or numeric_value_out_of_range then
  return json_build_object('error', 'place');
end $$;

drop function if exists public.radar_vote(text, text, uuid, text);
create or replace function public.radar_vote(p_gate text, p_device text, p_id uuid, p_vote text, p_from_lat float8, p_from_lng float8)
returns json language plpgsql security definer set search_path = '' as $$
declare r radar.reports; reach double precision := case when p_vote = 'wrong' then 50 else 20 end;
begin
  perform radar.check_gate(p_gate);
  if p_vote not in ('yes', 'over', 'wrong') then return json_build_object('error', 'vote'); end if;
  perform pg_advisory_xact_lock(hashtextextended(p_device, 0));
  if not radar.phone(p_device) then return json_build_object('error', 'blocked'); end if;
  if (select count(*) from radar.votes where device = p_device and created_at > now() - interval '1 hour') >= 40 then
    return json_build_object('error', 'slow');
  end if;
  select * into r from radar.reports where id = p_id and not closed and not hidden and expires_at > now() for update;
  if r is null then return json_build_object('error', 'gone'); end if;
  if r.device = p_device and p_vote <> 'over' then return json_build_object('error', 'own'); end if;
  -- The author may close the own report from anywhere. Everybody else answers from close by.
  if r.device <> p_device then
    if p_from_lat is null or p_from_lng is null then return json_build_object('error', 'here'); end if;
    if radar.km(r.lat, r.lng, p_from_lat::numeric, p_from_lng::numeric) > reach then return json_build_object('error', 'far'); end if;
  end if;
  insert into radar.votes (report_id, device, vote) values (p_id, p_device, p_vote)
    on conflict (report_id, device) do update set vote = excluded.vote, created_at = now();
  if p_vote = 'yes' then
    update radar.reports set confirmed_at = now(),
      expires_at = now() + make_interval(hours => (select hours from radar.kinds where kind = r.kind)) where id = p_id;
  end if;
  perform radar.settle(p_id);
  return json_build_object('ok', true);
end $$;

-- What the owner should look at, once each: held reports and those somebody called wrong.
create or replace function public.radar_flagged(p_gate text) returns json language plpgsql security definer set search_path = '' as $$
declare picked json;
begin
  perform radar.check_gate(p_gate);
  with look as (
    select r.*, (select count(*) from radar.votes v where v.report_id = r.id and v.vote = 'yes') yes_,
                (select count(*) from radar.votes v where v.report_id = r.id and v.vote = 'wrong') wrong_
    from radar.reports r where not r.notified and not r.closed and r.created_at > now() - interval '3 days'
  ), chosen as (
    select * from look where held or wrong_ >= 1 order by created_at limit 10
  ), marked as (
    update radar.reports set notified = true where id in (select id from chosen) returning id
  )
  select coalesce(json_agg(json_build_object(
    'id', c.id, 'kind', c.kind, 'text', c.body, 'lat', c.lat, 'lng', c.lng, 'yes', c.yes_, 'wrong', c.wrong_,
    'held', c.held, 'hidden', c.hidden, 'at', floor(extract(epoch from c.created_at) * 1000),
    'good', (radar.record(c.device)).good, 'bad', (radar.record(c.device)).bad
  )), '[]'::json) into picked from chosen c;
  return picked;
end $$;

-- 'hide', 'keep' (it's real: shown, and no longer hidden by "wrong") or 'block' (hides every open report of that phone too).
create or replace function public.radar_mod(p_gate text, p_id uuid, p_action text) returns json language plpgsql security definer set search_path = '' as $$
declare author text;
begin
  perform radar.check_gate(p_gate);
  select device into author from radar.reports where id = p_id;
  if author is null then return json_build_object('error', 'gone'); end if;
  if p_action = 'hide' then
    update radar.reports set hidden = true where id = p_id;
  elsif p_action = 'keep' then
    update radar.reports set kept = true, hidden = false, held = false where id = p_id;
  elsif p_action = 'block' then
    insert into radar.phones (device, blocked) values (author, true) on conflict (device) do update set blocked = true;
    update radar.reports set hidden = true where device = author and not closed;
  else
    return json_build_object('error', 'action');
  end if;
  return json_build_object('ok', true);
end $$;

create or replace function public.radar_summary(p_gate text) returns json language plpgsql security definer set search_path = '' as $$
begin
  perform radar.check_gate(p_gate);
  return json_build_object(
    'new', (select count(*) from radar.reports where created_at > now() - interval '1 day'),
    'confirmed', (select count(*) from radar.reports r where created_at > now() - interval '1 day'
                  and exists (select 1 from radar.votes v where v.report_id = r.id and v.vote = 'yes')),
    'hidden', (select count(*) from radar.reports where created_at > now() - interval '1 day' and hidden),
    'open', (select count(*) from radar.reports where not closed and not hidden and not held and expires_at > now()),
    'phones', (select count(*) from radar.phones where first_seen > now() - interval '1 day'),
    'blocked', (select count(*) from radar.phones where blocked)
  );
end $$;

revoke all on all functions in schema radar from public;
revoke all on function public.radar_list(text), public.radar_add(text, text, text, text, text, float8, float8, float8, float8),
  public.radar_vote(text, text, uuid, text, float8, float8), public.radar_remove(text, text, uuid),
  public.radar_flagged(text), public.radar_mod(text, uuid, text), public.radar_summary(text) from public;
grant execute on function public.radar_list(text), public.radar_add(text, text, text, text, text, float8, float8, float8, float8),
  public.radar_vote(text, text, uuid, text, float8, float8), public.radar_remove(text, text, uuid),
  public.radar_flagged(text), public.radar_mod(text, uuid, text), public.radar_summary(text) to anon;
