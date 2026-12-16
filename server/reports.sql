-- Radar DZ public reports.
-- The tables live in a schema that the API can't see. The server reaches them only through the
-- five functions at the end, and only with its own secret ("gate"). Phones never talk to the database.
create schema if not exists radar;
revoke all on schema radar from public;

create table radar.gate (
  only_one boolean primary key default true check (only_one),
  hash text not null
);

create table radar.kinds (
  kind text primary key,
  hours integer not null,          -- how long a report lives after the last "me too"
  near_km double precision not null -- same kind this close is the same event
);
insert into radar.kinds values
  ('FIRE', 12, 2), ('FLOOD', 12, 2), ('WEATHER', 6, 10), ('ROAD', 24, 1), ('ACCIDENT', 4, 0.5),
  ('WATER', 24, 1), ('ELECTRICITY', 12, 1), ('FUEL', 24, 0.5), ('PRODUCT', 72, 2), ('PRICE', 72, 2),
  ('INFRASTRUCTURE', 168, 0.3), ('OTHER', 24, 0.3);

create table radar.reports (
  id uuid primary key default gen_random_uuid(),
  kind text not null references radar.kinds,
  body text not null default '' check (char_length(body) <= 300),
  -- Rounded to about 100 m, so a report never points at one home.
  lat numeric(5, 3) not null check (lat between 18.9 and 37.5),
  lng numeric(6, 3) not null check (lng between -8.8 and 12.1),
  device text not null,
  net text not null,
  created_at timestamptz not null default now(),
  confirmed_at timestamptz not null default now(),
  expires_at timestamptz not null,
  closed boolean not null default false,  -- "it's over"
  hidden boolean not null default false   -- "this is wrong", or hidden by the owner
);
create index reports_open on radar.reports (expires_at) where not closed and not hidden;
create index reports_kind on radar.reports (kind);
create index reports_device on radar.reports (device, created_at);
create index reports_net on radar.reports (net, created_at);

create table radar.votes (
  report_id uuid not null references radar.reports on delete cascade,
  device text not null,
  vote text not null check (vote in ('yes', 'over', 'wrong')),
  created_at timestamptz not null default now(),
  primary key (report_id, device)
);
create index votes_device on radar.votes (device, created_at);

alter table radar.gate enable row level security;
alter table radar.kinds enable row level security;
alter table radar.reports enable row level security;
alter table radar.votes enable row level security;

-- The first secret that arrives becomes the only one that opens the door.
create function radar.check_gate(p_gate text) returns void language plpgsql set search_path = '' as $$
begin
  if p_gate is null or char_length(p_gate) < 40 then raise exception 'closed'; end if;
  insert into radar.gate (hash) values (encode(sha256(convert_to(p_gate, 'UTF8')), 'hex')) on conflict do nothing;
  if not exists (select 1 from radar.gate where hash = encode(sha256(convert_to(p_gate, 'UTF8')), 'hex')) then
    raise exception 'closed';
  end if;
end $$;

create function radar.km(a_lat numeric, a_lng numeric, b_lat numeric, b_lng numeric) returns double precision
language sql immutable set search_path = '' as $$
  select 111.2 * sqrt(power((a_lat - b_lat)::float8, 2) + power((a_lng - b_lng)::float8 * cos(radians(a_lat::float8)), 2))
$$;

-- Counts the votes again and closes, hides or prolongs the report.
create function radar.settle(p_id uuid) returns void language plpgsql set search_path = '' as $$
declare yes_ int; over_ int; wrong_ int; author_ text; author_over boolean;
begin
  select device into author_ from radar.reports where id = p_id;
  select count(*) filter (where vote = 'yes'), count(*) filter (where vote = 'over'),
         count(*) filter (where vote = 'wrong'), coalesce(bool_or(vote = 'over' and device = author_), false)
    into yes_, over_, wrong_, author_over from radar.votes where report_id = p_id;
  update radar.reports r set
    closed = (author_over and yes_ = 0) or (over_ >= 2 and over_ * 3 >= yes_),
    hidden = r.hidden or (wrong_ >= 3 and wrong_ > yes_)
  where r.id = p_id;
end $$;

create function public.radar_list(p_gate text) returns json language plpgsql security definer set search_path = '' as $$
begin
  perform radar.check_gate(p_gate);
  return coalesce((
    select json_agg(json_build_object(
      'id', r.id, 'kind', r.kind, 'text', r.body, 'lat', r.lat, 'lng', r.lng,
      'at', floor(extract(epoch from r.created_at) * 1000), 'last', floor(extract(epoch from r.confirmed_at) * 1000),
      'yes', (select count(*) from radar.votes v where v.report_id = r.id and v.vote = 'yes')
    ) order by r.confirmed_at desc, r.id)
    from (select * from radar.reports where not closed and not hidden and expires_at > now()
          order by confirmed_at desc limit 500) r
  ), '[]'::json);
end $$;

create function public.radar_add(p_gate text, p_device text, p_net text, p_kind text, p_body text, p_lat float8, p_lng float8)
returns json language plpgsql security definer set search_path = '' as $$
declare k radar.kinds; found uuid; made uuid; words text := btrim(regexp_replace(coalesce(p_body, ''), '\s+', ' ', 'g'));
begin
  perform radar.check_gate(p_gate);
  select * into k from radar.kinds where kind = p_kind;
  if k is null then return json_build_object('error', 'kind'); end if;
  if char_length(words) > 300 then return json_build_object('error', 'long'); end if;
  -- No phone numbers and no links: nobody should be exposed or advertised here.
  if words ~* '(https?:|www\.|\.com|\.dz|@)' or words ~ '[0-9٠-٩]([ .\-]?[0-9٠-٩]){7,}' then
    return json_build_object('error', 'contact');
  end if;
  -- One phone at a time, so that many requests at once can't slip under the limits.
  perform pg_advisory_xact_lock(hashtextextended(p_device, 0));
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

  insert into radar.reports (kind, body, lat, lng, device, net, expires_at)
    values (p_kind, words, p_lat, p_lng, p_device, p_net, now() + make_interval(hours => k.hours)) returning id into made;
  delete from radar.reports where created_at < now() - interval '60 days' and expires_at < now();
  return json_build_object('id', made, 'merged', false);
exception when check_violation or numeric_value_out_of_range then
  return json_build_object('error', 'place');
end $$;

create function public.radar_vote(p_gate text, p_device text, p_id uuid, p_vote text)
returns json language plpgsql security definer set search_path = '' as $$
declare r radar.reports;
begin
  perform radar.check_gate(p_gate);
  if p_vote not in ('yes', 'over', 'wrong') then return json_build_object('error', 'vote'); end if;
  perform pg_advisory_xact_lock(hashtextextended(p_device, 0));
  if (select count(*) from radar.votes where device = p_device and created_at > now() - interval '1 hour') >= 40 then
    return json_build_object('error', 'slow');
  end if;
  select * into r from radar.reports where id = p_id and not closed and not hidden and expires_at > now() for update;
  if r is null then return json_build_object('error', 'gone'); end if;
  -- The author can say it's over, but can't confirm or reject the own report.
  if r.device = p_device and p_vote <> 'over' then return json_build_object('error', 'own'); end if;
  insert into radar.votes (report_id, device, vote) values (p_id, p_device, p_vote)
    on conflict (report_id, device) do update set vote = excluded.vote, created_at = now();
  if p_vote = 'yes' then
    update radar.reports set confirmed_at = now(),
      expires_at = now() + make_interval(hours => (select hours from radar.kinds where kind = r.kind)) where id = p_id;
  end if;
  perform radar.settle(p_id);
  return json_build_object('ok', true);
end $$;

-- Someone can always take back an own report.
create function public.radar_remove(p_gate text, p_device text, p_id uuid)
returns json language plpgsql security definer set search_path = '' as $$
begin
  perform radar.check_gate(p_gate);
  delete from radar.reports where id = p_id and device = p_device;
  return json_build_object('ok', found);
end $$;

revoke all on all functions in schema radar from public;
revoke all on function public.radar_list(text), public.radar_add(text, text, text, text, text, float8, float8),
  public.radar_vote(text, text, uuid, text), public.radar_remove(text, text, uuid) from public;
grant execute on function public.radar_list(text), public.radar_add(text, text, text, text, text, float8, float8),
  public.radar_vote(text, text, uuid, text), public.radar_remove(text, text, uuid) to anon;
