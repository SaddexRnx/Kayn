// Kayn data server.
// Every 15 minutes it asks NASA, the earthquake service and the weather service once,
// and keeps the answers as one small document. Phones only ever read that document,
// so the number of users doesn't change how often the sources are asked,
// and the NASA key never leaves this server.

const ALGERIA = "-8.7,18.9,12,37.2"; // west, south, east, north
const SATELLITES = { "NOAA-21": "VIIRS_NOAA21_NRT", "NOAA-20": "VIIRS_NOAA20_NRT", "Suomi NPP": "VIIRS_SNPP_NRT" };
// Main towns of the 69 wilayas, in the order of their codes.
const LAT = "27.874,36.165,33.800,35.875,35.556,36.756,34.850,31.617,36.470,36.375,22.785,35.404,34.878,35.371,36.712,36.732,34.673,36.821,36.191,34.830,36.876,35.190,36.900,36.462,36.365,36.264,35.931,35.709,35.397,31.949,35.699,33.683,26.483,36.074,36.766,36.767,27.671,35.607,33.356,35.436,36.286,36.590,36.450,36.264,33.267,35.297,32.491,35.737,29.264,21.330,34.430,30.133,27.197,19.574,33.111,24.555,33.951,30.576,34.113,35.389,35.220,34.745,34.220,35.212,35.451,34.154,35.889,35.209,32.893";
const LNG = "-0.294,1.335,2.865,7.114,6.174,5.084,5.728,-2.217,2.828,3.902,5.523,8.124,-1.315,1.317,4.046,3.087,3.263,5.763,5.414,0.152,6.909,-0.631,7.767,7.426,6.615,2.754,0.089,4.537,0.140,5.325,-0.636,1.019,8.467,4.761,3.477,8.314,-8.147,1.811,6.863,7.143,7.951,2.449,6.264,1.968,-0.317,-1.140,3.674,0.556,0.236,0.950,5.061,-2.166,2.479,5.768,6.070,9.485,5.922,2.884,2.102,5.366,5.710,8.060,-1.260,2.319,2.906,3.503,2.749,4.174,0.548";
const AGENT = { "User-Agent": "Kayn-server/1.0 (+https://github.com/SaddexRnx)" };
const HOME = "https://radar-dz.saddexbinz.workers.dev";
const OWNER = "saddex_x"; // the Telegram name that may moderate, once
// Uploads of the app are only taken from GitHub, from this repository, so no key is kept anywhere.
const REPO_ID = "1351105695";
const REPO_OWNER_ID = "90213503";

// The address and the public key of the reports database. The key is made to be public: on its own it opens nothing.
const DATABASE = "https://nxhwwrbzzylaxcmpeghs.supabase.co/rest/v1/rpc/";
const PUBLIC_KEY = "sb_publishable_cP0Kh_OmG6rjVRN3DaNhvw_SZlwqSYF";

const memory = {}; // name -> { text, tag, until }: saves storage reads while this copy of the server is awake

export default {
  async fetch(request, env) {
    const path = new URL(request.url).pathname;
    if (request.method === "POST") {
      if (path === "/v1/reports") return change(request, env, addReport);
      if (path === "/v1/votes") return change(request, env, vote);
      if (path === "/v1/remove") return change(request, env, remove);
      if (path === "/v1/telegram") return fromTelegram(request, env);
      if (path === "/v1/upload") return upload(request, env);
      return json({ error: "not found" }, 404);
    }
    if (request.method !== "GET" && request.method !== "HEAD") return json({ error: "method" }, 405);
    if (path === "/v1/live") return stored("live", 60, request, env);
    if (path === "/v1/reports") return stored("reports", 20, request, env);
    if (path === "/v1/status") return status(env);
    if (path === "/kayn.apk") return apk(env);
    if (path === "/") return page(request, env, "home");
    if (path === "/privacy") return page(request, env, "privacy");
    if (path.startsWith("/shots/")) return shot(env, path.slice(7));
    return new Response("Not found", { status: 404 });
  },

  async scheduled(event, env) {
    const now = new Date(event.scheduledTime);
    if (event.cron === "*/2 * * * *") {
      await syncReports(env, true);
      await tellOwner(env).catch(() => {});
    } else {
      await refresh(env, now.getTime(), now.getUTCMinutes() < 15);
      // 20:00 in Algeria
      if (now.getUTCHours() === 19 && now.getUTCMinutes() < 15) {
        const admin = await env.STORE.get("tg-admin");
        if (admin && env.TELEGRAM_TOKEN) await summary(env, admin).catch(() => {});
      }
    }
  },
};

async function stored(name, seconds, request, env) {
  let copy = memory[name];
  if (!copy || copy.until < Date.now()) {
    const { value, metadata } = await env.STORE.getWithMetadata(name);
    if (!value) return json({ error: "no data yet" }, 503);
    copy = memory[name] = { text: value, tag: `"${metadata?.at ?? 0}"`, until: Date.now() + seconds * 1000 };
  }
  const headers = {
    "Content-Type": "application/json; charset=utf-8",
    "Cache-Control": `public, max-age=${seconds}`,
    "Access-Control-Allow-Origin": "*",
    ETag: copy.tag,
  };
  const known = request.headers.get("If-None-Match")?.replace(/^W\//, "");
  if (known === copy.tag) return new Response(null, { status: 304, headers });
  return new Response(copy.text, { headers });
}

// ---- Reports ----

/** The secret between this server and the database. Made here once, never shown, kept in storage. */
async function gate(env, make = false) {
  let secret = await env.STORE.get("gate");
  if (!secret && make) {
    secret = hex(crypto.getRandomValues(new Uint8Array(32)));
    await env.STORE.put("gate", secret);
  }
  if (!secret) throw new Error("not ready");
  return secret;
}

async function database(name, values) {
  const response = await fetch(DATABASE + name, {
    method: "POST",
    headers: { apikey: PUBLIC_KEY, "Content-Type": "application/json" },
    body: JSON.stringify(values),
    signal: AbortSignal.timeout(10_000),
  });
  // Until trust.sql is in the database, its functions still take the old arguments.
  if (response.status === 404 && "p_from_lat" in values) {
    const { p_from_lat, p_from_lng, ...old } = values;
    return database(name, old);
  }
  if (!response.ok) throw new Error(`database answered ${response.status}`);
  return response.json();
}

/**
 * Copies the open reports to storage, where the phones read them. Only the two-minute timer does this, and only
 * when something changed: the free plan allows 1,000 writes a day, and a busy day must not freeze the map.
 */
async function syncReports(env, make = false) {
  const list = JSON.stringify(await database("radar_list", { p_gate: await gate(env, make) }));
  if (list === (await env.STORE.get("reports"))) return;
  const at = Date.now();
  await env.STORE.put("reports", list, { metadata: { at } });
  memory.reports = { text: list, tag: `"${at}"`, until: at + 20_000 };
}

const DEVICE = /^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/;

async function change(request, env, action) {
  let body;
  try {
    const text = await request.text();
    if (text.length > 4000) return json({ error: "long" }, 413);
    body = JSON.parse(text);
  } catch {
    return json({ error: "format" }, 400);
  }
  if (!DEVICE.test(body?.device ?? "")) return json({ error: "format" }, 400);
  try {
    const secret = await gate(env);
    // The database never sees a phone's number or address, only a fingerprint that can't be turned back.
    const device = await fingerprint(secret + body.device);
    const day = new Date().toISOString().slice(0, 10);
    const net = await fingerprint(secret + day + (request.headers.get("CF-Connecting-IP") ?? ""));
    const answer = await action({ p_gate: secret, p_device: device }, net, body);
    return json(answer, answer.error === "slow" ? 429 : answer.error ? 409 : 200);
  } catch {
    return json({ error: "down" }, 503);
  }
}

// Where the phone is, only to check that it is close. The database checks the distance and keeps nothing of it.
const from = (b) => (Number.isFinite(b.fromLat) && Number.isFinite(b.fromLng) ? { p_from_lat: b.fromLat, p_from_lng: b.fromLng } : { p_from_lat: null, p_from_lng: null });
const addReport = (who, net, b) =>
  typeof b.kind !== "string" || !Number.isFinite(b.lat) || !Number.isFinite(b.lng) ? { error: "format" }
    : rude(String(b.text ?? "")) ? { error: "words" }
    : database("radar_add", { ...who, p_net: net, p_kind: b.kind, p_body: String(b.text ?? ""), p_lat: b.lat, p_lng: b.lng, ...from(b) });
const vote = (who, net, b) =>
  DEVICE.test(b.id ?? "") ? database("radar_vote", { ...who, p_id: b.id, p_vote: String(b.vote), ...from(b) }) : { error: "format" };

// ---- Insults ----
// Whole words only, so that "con" doesn't stop "contrôle" and "زب" doesn't stop "زبدة" or "زبون".
const RUDE = new Set(("con conne connard connards connasse salope salopes salaud pute putes putain encule encules enculer merde batard batards " +
  "fdp ntm nique niquer niker nik nikmok nikomok nikmouk pd tapette bouffon abruti zebi zeby zbi zeb tahan ta7an qahba kahba 9ahba 9a7ba " +
  "qa7ba zamel zamal charmouta sharmouta fuck fucking shit bitch asshole motherfucker " +
  "زب زبي زبك نيك نيكمك نيكومك طحان زامل الزامل عاهره منيوك شرموطه قحبه كحبه").split(" "));
const RUDE_PARTS = ["قحب", "شرموط", "منيوك", "نيكمك", "نيكامك"];
function rude(text) {
  const t = text.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f\u064b-\u065f\u0640]/g, "")
    .replace(/[أإآ]/g, "ا").replace(/ة/g, "ه").replace(/ى/g, "ي").replace(/(.)\1{2,}/gu, "$1$1");
  return t.split(/[^\p{L}\p{N}]+/u).some((w) => RUDE.has(w) || RUDE.has(w.replace(/(.)\1+/gu, "$1"))) ||
    RUDE_PARTS.some((p) => t.includes(p));
}

// ---- Telegram, for the owner only ----
const KINDS = {
  FIRE: "🔥 Feu", FLOOD: "🌊 Inondation", WEATHER: "🌧️ Météo", ROAD: "🚧 Route", ACCIDENT: "🚗 Accident", WATER: "💧 Coupure d'eau",
  ELECTRICITY: "⚡ Coupure d'électricité", FUEL: "⛽ Carburant", PRODUCT: "🛒 Pénurie", PRICE: "💰 Prix", INFRASTRUCTURE: "🏚️ Dégâts", OTHER: "⚠️ Autre",
};
const html = (s) => String(s).replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");

async function telegram(env, method, body) {
  const response = await fetch(`https://api.telegram.org/bot${env.TELEGRAM_TOKEN}/${method}`, {
    method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body), signal: AbortSignal.timeout(10_000),
  });
  const answer = await response.json().catch(() => ({}));
  if (!answer.ok) throw new Error(`Telegram answered ${response.status}`); // never the address: it holds the key
  return answer.result;
}

/** Tells Telegram where to send messages, again whenever the key changes. Returns the owner's chat, once known. */
async function telegramReady(env) {
  if (!env.TELEGRAM_TOKEN) return null;
  const want = await fingerprint(env.TELEGRAM_TOKEN);
  if ((await env.STORE.get("tg-hook")) !== want) {
    const secret = hex(crypto.getRandomValues(new Uint8Array(24)));
    await env.STORE.put("tg-secret", secret);
    await telegram(env, "setWebhook", { url: HOME + "/v1/telegram", secret_token: secret, allowed_updates: ["message", "callback_query"] });
    await env.STORE.put("tg-hook", want);
  }
  return env.STORE.get("tg-admin");
}

async function tellOwner(env) {
  const admin = await telegramReady(env);
  if (!admin) return;
  for (const r of await database("radar_flagged", { p_gate: await gate(env) })) {
    const why = r.held ? `Held: this phone had ${r.bad} rejected reports before.` : `${r.wrong} said "wrong", ${r.yes} said "me too".`;
    await telegram(env, "sendMessage", {
      chat_id: admin, parse_mode: "HTML", disable_web_page_preview: true,
      text: `<b>${KINDS[r.kind] ?? r.kind}</b>${r.text ? "\n" + html(r.text) : ""}\n${why}\nhttps://maps.google.com/?q=${r.lat},${r.lng}`,
      reply_markup: { inline_keyboard: [[
        { text: "Hide", callback_data: "hide:" + r.id }, { text: "Block phone", callback_data: "block:" + r.id }, { text: "It's real", callback_data: "keep:" + r.id },
      ]] },
    });
  }
}

async function summary(env, chat) {
  const s = await database("radar_summary", { p_gate: await gate(env) });
  await telegram(env, "sendMessage", {
    chat_id: chat,
    text: `Kayn, last 24 hours\nNew reports: ${s.new}\nConfirmed by others: ${s.confirmed}\nHidden: ${s.hidden}\nOpen now: ${s.open}\nNew phones: ${s.phones}\nBlocked phones: ${s.blocked}`,
  });
}

async function fromTelegram(request, env) {
  const secret = await env.STORE.get("tg-secret");
  if (!secret || !env.TELEGRAM_TOKEN || request.headers.get("X-Telegram-Bot-Api-Secret-Token") !== secret) return new Response("no", { status: 403 });
  const update = await request.json().catch(() => null);
  const admin = await env.STORE.get("tg-admin");
  try {
    if (update?.message) {
      const m = update.message;
      const chat = String(m.chat.id);
      if (!admin && m.chat.type === "private" && (m.from?.username ?? "").toLowerCase() === OWNER) {
        await env.STORE.put("tg-admin", chat);
        await telegram(env, "sendMessage", { chat_id: chat, text: "Kayn: doubtful reports will come here, with buttons. Send /summary for the last 24 hours, and you get it every evening at 20:00." });
      } else if (chat === admin) {
        if (String(m.text).startsWith("/summary")) await summary(env, chat);
        else await telegram(env, "sendMessage", { chat_id: chat, text: "/summary: the last 24 hours" });
      } else {
        await telegram(env, "sendMessage", { chat_id: chat, text: "This bot is private." });
      }
    } else if (update?.callback_query) {
      const c = update.callback_query;
      const chat = String(c.message?.chat?.id);
      const [action, id] = String(c.data).split(":");
      if (chat !== admin || !DEVICE.test(id ?? "")) {
        await telegram(env, "answerCallbackQuery", { callback_query_id: c.id });
        return new Response("ok");
      }
      const done = await database("radar_mod", { p_gate: await gate(env), p_id: id, p_action: action });
      const said = !done.ok ? "Already gone" : { hide: "Hidden", block: "Phone blocked, its reports hidden", keep: "Kept as real" }[action];
      await telegram(env, "answerCallbackQuery", { callback_query_id: c.id, text: said });
      await telegram(env, "editMessageReplyMarkup", {
        chat_id: chat, message_id: c.message.message_id, reply_markup: { inline_keyboard: [[{ text: "✓ " + said, callback_data: "done" }]] },
      });
      if (done.ok) await syncReports(env);
    }
  } catch {
    // Telegram must get its "ok", or it sends the same message again and again.
  }
  return new Response("ok");
}

// ---- The app, for download ----
async function apk(env) {
  const info = await env.STORE.get("apk-info", "json");
  if (!info) return new Response("Not ready yet", { status: 404 });
  // Storage keeps at most 25 MB in one place, so a bigger app is kept in parts and joined here.
  const file = !info.parts ? await env.STORE.get("apk", "stream") : new ReadableStream({
    async start(out) {
      for (let i = 0; i < info.parts; i++) out.enqueue(new Uint8Array(await env.STORE.get("apk-" + i, "arrayBuffer")));
      out.close();
    },
  });
  if (!file) return new Response("Not ready yet", { status: 404 });
  return new Response(file, {
    headers: {
      "Content-Type": "application/vnd.android.package-archive",
      "Content-Disposition": `attachment; filename="Kayn-${info.version}.apk"`,
      "Content-Length": String(info.size),
      "Cache-Control": "public, max-age=300",
    },
  });
}

const fromBase64 = (s) => Uint8Array.from(atob(s.replace(/-/g, "+").replace(/_/g, "/") + "===".slice((s.length + 3) % 4)), (c) => c.charCodeAt(0));

/** True only for a token that GitHub signed for the publish workflow of this repository, on a version tag. */
async function fromGitHub(token) {
  try {
    const [head, body, signature] = token.split(".");
    const h = JSON.parse(new TextDecoder().decode(fromBase64(head)));
    const c = JSON.parse(new TextDecoder().decode(fromBase64(body)));
    if (c.iss !== "https://token.actions.githubusercontent.com" || c.aud !== "kayn-upload" || h.alg !== "RS256") return false;
    if (String(c.repository_id) !== REPO_ID || String(c.repository_owner_id) !== REPO_OWNER_ID) return false;
    if (!String(c.ref).startsWith("refs/tags/v") || !String(c.workflow_ref).includes("/.github/workflows/publish.yml@")) return false;
    if (!(c.exp * 1000 > Date.now())) return false;
    const keys = await (await fetch("https://token.actions.githubusercontent.com/.well-known/jwks", { signal: AbortSignal.timeout(10_000) })).json();
    const jwk = keys.keys.find((k) => k.kid === h.kid);
    if (!jwk) return false;
    const key = await crypto.subtle.importKey("jwk", { kty: jwk.kty, n: jwk.n, e: jwk.e }, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["verify"]);
    return crypto.subtle.verify("RSASSA-PKCS1-v1_5", key, fromBase64(signature), new TextEncoder().encode(head + "." + body));
  } catch {
    return false;
  }
}

async function upload(request, env) {
  if (!(await fromGitHub((request.headers.get("Authorization") ?? "").replace(/^Bearer /, "")))) return json({ error: "who" }, 401);
  const name = request.headers.get("X-Shot");
  if (name !== null) {
    // A screenshot for the download page: one of the known names, a WebP image, small.
    const file = new Uint8Array(await request.arrayBuffer());
    const webp = file.length > 12 && new TextDecoder().decode(file.subarray(0, 4)) === "RIFF" && new TextDecoder().decode(file.subarray(8, 12)) === "WEBP";
    if (!SHOTS.includes(name) || !webp || file.length > 300_000) return json({ error: "file" }, 400);
    await env.STORE.put("shot-" + name, file);
    return json({ ok: true });
  }
  const version = request.headers.get("X-Version") ?? "";
  if (!/^[0-9]{1,3}(\.[0-9]{1,3}){1,2}$/.test(version)) return json({ error: "version" }, 400);
  const file = await request.arrayBuffer();
  const start = new Uint8Array(file, 0, Math.min(2, file.byteLength));
  if (file.byteLength < 1_000_000 || file.byteLength > 60 * 1024 * 1024 || start[0] !== 0x50 || start[1] !== 0x4b) return json({ error: "file" }, 400);
  const sha = hex(new Uint8Array(await crypto.subtle.digest("SHA-256", file)));
  const PART = 20 * 1024 * 1024;
  const parts = Math.ceil(file.byteLength / PART);
  for (let i = 0; i < parts; i++) await env.STORE.put("apk-" + i, file.slice(i * PART, (i + 1) * PART));
  await env.STORE.put("apk-info", JSON.stringify({ version, size: file.byteLength, sha, at: Date.now(), parts }));
  return json({ ok: true, sha });
}
const remove = (who, net, b) =>
  DEVICE.test(b.id ?? "") ? database("radar_remove", { ...who, p_id: b.id }) : { error: "format" };

const hex = (bytes) => [...bytes].map((x) => x.toString(16).padStart(2, "0")).join("");
const fingerprint = async (text) =>
  hex(new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text))));

// ---- Fires, earthquakes, weather ----

/** Says what works and how old it is. Never shows the key or an address that holds it. */
async function status(env) {
  const doc = await env.STORE.get("live", "json");
  const age = (part) => (part?.at ? Math.round((Date.now() - part.at) / 60_000) : null);
  return json({
    nasaKey: env.FIRMS_MAP_KEY ? "set" : "missing",
    minutesOld: {
      fires: Object.fromEntries(Object.keys(SATELLITES).map((s) => [s, age(doc?.fires?.[s])])),
      quakes: age(doc?.quakes), weather: age(doc?.weather), air: age(doc?.air),
    },
    problems: doc?.problems ?? {},
  });
}

async function refresh(env, now, withWeather) {
  const doc = (await env.STORE.get("live", "json")) ?? { v: 1, fires: {} };
  doc.problems = { ...doc.problems };

  // A source that fails keeps its last answer, with the time of that answer.
  const take = async (name, get, put) => {
    try {
      put({ at: now, data: await get() });
      delete doc.problems[name];
    } catch (e) {
      doc.problems[name] = String(e.message).slice(0, 120);
    }
  };

  const jobs = Object.entries(SATELLITES).map(([satellite, source]) =>
    take(satellite, () => fires(env.FIRMS_MAP_KEY, source), (part) => (doc.fires[satellite] = part)));
  jobs.push(take("quakes", () => quakes(now), (part) => (doc.quakes = part)));
  if (withWeather || !doc.weather || doc.problems.weather || doc.problems.air) {
    const where = `latitude=${LAT}&longitude=${LNG}&timezone=Africa%2FAlgiers`;
    jobs.push(take("weather", () => read("weather", `https://api.open-meteo.com/v1/forecast?${where}&forecast_days=4` +
      "&current=temperature_2m,relative_humidity_2m,wind_speed_10m,wind_direction_10m" +
      "&daily=temperature_2m_max,temperature_2m_min,relative_humidity_2m_min,wind_gusts_10m_max,precipitation_sum,weather_code", "json"),
      (part) => (doc.weather = part)));
    jobs.push(take("air", () => read("air", `https://air-quality-api.open-meteo.com/v1/air-quality?${where}&current=dust`, "json"),
      (part) => (doc.air = part)));
  }
  await Promise.all(jobs);
  // Confirmed reports travel with the rest, so the hourly look of a phone stays a single request.
  doc.reports = ((await env.STORE.get("reports", "json")) ?? []).filter((r) => r.yes >= 2);
  doc.at = now;
  await env.STORE.put("live", JSON.stringify(doc), { metadata: { at: now } });
}

async function fires(key, source) {
  if (!key) throw new Error("NASA key missing");
  const text = await read("NASA", `https://firms.modaps.eosdis.nasa.gov/api/area/csv/${key.trim()}/${source}/${ALGERIA}/2`, "text");
  // A wrong key or a full quota gets a sentence in place of the table.
  if (!text.startsWith("latitude,")) throw new Error("NASA refused the request");
  return text;
}

async function quakes(now) {
  const start = new Date(now - 7 * 86_400_000).toISOString().slice(0, 10);
  try {
    return await read("EMSC", "https://www.seismicportal.eu/fdsnws/event/1/query?format=json&minlat=18.5&maxlat=38.5" +
      `&minlon=-9&maxlon=12.5&limit=300&start=${start}`, "json");
  } catch {
    return read("USGS", "https://earthquake.usgs.gov/fdsnws/event/1/query?format=geojson&minlatitude=18.5&maxlatitude=38.5" +
      `&minlongitude=-9&maxlongitude=12.5&starttime=${start}`, "json");
  }
}

/** Errors name the service only, because an address can hold the key. */
async function read(name, url, as) {
  let response;
  try {
    response = await fetch(url, { headers: AGENT, signal: AbortSignal.timeout(25_000) });
  } catch {
    throw new Error(`${name} didn't answer`);
  }
  if (response.status === 204) return { features: [] }; // "nothing found" in earthquake services
  if (!response.ok) throw new Error(`${name} answered ${response.status}`);
  return response[as]();
}

const json = (value, status = 200) =>
  new Response(JSON.stringify(value), { status, headers: { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "no-store" } });

// ---- The web pages: download and privacy ----
const MARK = `<svg viewBox="0 0 100 100" aria-hidden="true"><path d="M22 20V43C22 61 38 72 50 84C62 72 78 61 78 43V20" fill="none" stroke="currentColor" stroke-width="15"/><circle cx="50" cy="39" r="10.5" fill="#ff3d1f"/></svg>`;

const WORDS = {
  en: {
    dir: "ltr", title: "Kayn: what's happening near you in Algeria",
    lead: "What's happening near you, across Algeria",
    sub: "Possible fires, earthquakes, weather warnings, and water cuts, power cuts and closed roads reported by people nearby. Free, no account, no ads.",
    get: "Download for Android", soon: "The download will be here in a few minutes.",
    facts: (i) => `Version ${i.version} · ${(i.size / 1048576).toFixed(0)} MB · Android 7 or newer`,
    how: "How to install",
    steps: ["Tap the button and open the downloaded file.", "If the phone asks, allow your browser to install unknown apps.", "If Play Protect warns you, tap “More details”, then “Install anyway”. Kayn isn't on Google Play yet.", "Have version 3.1 or older? Remove it first, then install this one. Only needed once."],
    only: "Only download Kayn from this page.",
    what: "Inside",
    items: [
      ["Possible fires", "Seen by NASA satellites, with their time. Not checked on the ground."],
      ["Earthquakes", "The last 7 days, near and around Algeria."],
      ["Weather", "Four days for the 69 wilayas, with heat, wind, rain, sand and tomorrow's fire risk."],
      ["Reports by people", "Water, power, roads, accidents. Others nearby confirm or say it's wrong."],
      ["Help near you", "Nearest hospital, pharmacy, police, gendarmerie and Civil Protection, also offline."],
      ["Emergency", "1021, 1548, 1055, first aid, and a message to tell your family you're safe."],
    ],
    beta: "Beta", privacy: "Privacy", contact: "Problem or idea? Write on Telegram", lang: "Language",
    look: "A look inside", shots: ["The live map, light and dark", "Emergency numbers", "First aid", "Report what you see", "Choose your wilaya", "Alerts", "Language, theme and text size", "Fires seen from space", "One fire, with its source", "No account needed"],
    trust: "Built against fake news", rules: ["Only people within 1 km can report or confirm.", "Each phone counts once. Five reports an hour at most.", "Three people saying “wrong” hide a report.", "Reports never name or accuse anyone."],
  },
  fr: {
    dir: "ltr", title: "Kayn : ce qui se passe près de chez vous en Algérie",
    lead: "Ce qui se passe près de chez vous, partout en Algérie",
    sub: "Feux possibles, séismes, alertes météo, et les coupures d'eau, d'électricité et routes fermées signalées par les habitants. Gratuit, sans compte, sans publicité.",
    get: "Télécharger pour Android", soon: "Le téléchargement sera disponible dans quelques minutes.",
    facts: (i) => `Version ${i.version} · ${(i.size / 1048576).toFixed(0)} Mo · Android 7 ou plus récent`,
    how: "Installation",
    steps: ["Appuyez sur le bouton puis ouvrez le fichier téléchargé.", "Si le téléphone le demande, autorisez votre navigateur à installer des applications inconnues.", "Si Play Protect vous avertit, touchez « Plus de détails » puis « Installer quand même ». Kayn n'est pas encore sur Google Play.", "Vous avez la version 3.1 ou plus ancienne ? Désinstallez-la d'abord, puis installez celle-ci. Une seule fois."],
    only: "Téléchargez Kayn uniquement depuis cette page.",
    what: "Ce que contient Kayn",
    items: [
      ["Feux possibles", "Vus par les satellites de la NASA, avec l'heure. Non vérifiés sur place."],
      ["Séismes", "Les 7 derniers jours, en Algérie et autour."],
      ["Météo", "Quatre jours pour les 69 wilayas : chaleur, vent, pluie, sable et risque d'incendie du lendemain."],
      ["Signalements des habitants", "Eau, électricité, routes, accidents. Ceux qui sont à côté confirment ou démentent."],
      ["L'aide près de vous", "Hôpital, pharmacie, police, gendarmerie et protection civile les plus proches, même hors ligne."],
      ["Urgence", "1021, 1548, 1055, premiers secours, et un message pour rassurer votre famille."],
    ],
    beta: "Bêta", privacy: "Confidentialité", contact: "Un problème, une idée ? Écrivez sur Telegram", lang: "Langue",
    look: "Aperçu", shots: ["La carte en direct, claire et sombre", "Numéros d'urgence", "Premiers secours", "Signalez ce que vous voyez", "Choisissez votre wilaya", "Alertes", "Langue, thème et taille du texte", "Les feux vus de l'espace", "Un feu, avec sa source", "Sans compte"],
    trust: "Conçu contre les fausses infos", rules: ["Seuls ceux qui sont à moins d'1 km peuvent signaler ou confirmer.", "Chaque téléphone compte une fois. Cinq signalements par heure au plus.", "Trois « faux » suffisent à masquer un signalement.", "Un signalement ne nomme et n'accuse jamais personne."],
  },
  ar: {
    dir: "rtl", title: "Kayn: ما يحدث قربك في الجزائر",
    lead: "ما يحدث قربك، في كل الجزائر",
    sub: "حرائق محتملة وزلازل وتنبيهات الطقس، وانقطاع الماء والكهرباء والطرق المغلقة كما يبلّغ عنها الناس قربك. مجاني، دون حساب ودون إعلانات.",
    get: "تحميل لأندرويد", soon: "سيكون التحميل متاحًا بعد دقائق.",
    facts: (i) => `الإصدار ${i.version} · ${(i.size / 1048576).toFixed(0)} ميغابايت · أندرويد 7 أو أحدث`,
    how: "طريقة التثبيت",
    steps: ["اضغط على الزر ثم افتح الملف الذي نزل.", "إذا طلب الهاتف ذلك، اسمح للمتصفح بتثبيت التطبيقات غير المعروفة.", "إذا ظهر تحذير Play Protect، اضغط «مزيد من التفاصيل» ثم «التثبيت على أي حال». Kayn ليس على Google Play بعد.", "عندك الإصدار 3.1 أو أقدم؟ احذفه أولًا ثم ثبّت هذا. مرة واحدة فقط."],
    only: "لا تحمّل Kayn إلا من هذه الصفحة.",
    what: "ماذا يوجد في Kayn",
    items: [
      ["حرائق محتملة", "ترصدها أقمار ناسا الصناعية مع وقت الرصد، ولم يتحقق منها أحد في الميدان."],
      ["الزلازل", "آخر 7 أيام في الجزائر وما حولها."],
      ["الطقس", "أربعة أيام للولايات الـ69: الحر والرياح والمطر والرمال وخطر الحرائق غدًا."],
      ["بلاغات الناس", "الماء والكهرباء والطرق والحوادث. من هم قربك يؤكدون أو يقولون إنه خطأ."],
      ["المساعدة قربك", "أقرب مستشفى وصيدلية وشرطة ودرك وحماية مدنية، حتى دون إنترنت."],
      ["الطوارئ", "1021 و1548 و1055 والإسعافات الأولية، ورسالة تطمئن بها عائلتك."],
    ],
    beta: "تجريبي", privacy: "الخصوصية", contact: "مشكلة أو فكرة؟ اكتب لنا على تيليغرام", lang: "اللغة",
    look: "نظرة داخل التطبيق", shots: ["الخريطة المباشرة، فاتحة وداكنة", "أرقام الطوارئ", "الإسعافات الأولية", "أبلغ عمّا تراه", "اختر ولايتك", "التنبيهات", "اللغة والمظهر وحجم الخط", "الحرائق كما تراها الأقمار الصناعية", "حريق واحد بمصدره", "دون حساب"],
    trust: "مصمَّم ضد الأخبار الكاذبة", rules: ["لا يبلّغ أو يؤكد إلا من هو على بعد أقل من 1 كم.", "كل هاتف يُحسب مرة واحدة، وخمسة بلاغات في الساعة على الأكثر.", "ثلاثة أشخاص يقولون «خطأ» يكفون لإخفاء البلاغ.", "البلاغات لا تذكر أحدًا بالاسم ولا تتهم أحدًا."],
  },
};

const PRIVACY = {
  en: ["Privacy", "Kayn asks for no account, no name and no phone number. Last updated 26 December 2026.", [
    ["On your phone only", "Your family contacts, medical card, alert history and settings never leave the phone. Settings → Delete my data removes them."],
    ["Your position", "Used only while the app is open: to show what is near you and to check that you report or confirm close to the place (1 km). The server checks the distance and doesn't keep your position. Alerts work by the wilaya you choose, not by tracking you."],
    ["Reports you send", "Public: the kind, your short text, the place rounded to about 100 m, and the time. They disappear when they're over, and are deleted within 60 days at most. You can take yours back in the app."],
    ["A random number", "The app makes a random number so that a phone counts once. The server stores only a fingerprint of it that can't be turned back, and a daily fingerprint of the network address to stop abuse."],
    ["Who runs it", "The server runs on Cloudflare, the reports database on Supabase (in Ireland). Fires come from NASA, earthquakes from EMSC and USGS, weather from Open-Meteo, the map from OpenFreeMap and OpenStreetMap. None of them gets your name."],
    ["Moderation", "False or rude reports can be hidden and the phone that sent them blocked. Reports never name or accuse anyone."],
    ["Contact", "Telegram: @Saddex_x"],
  ]],
  fr: ["Confidentialité", "Kayn ne demande ni compte, ni nom, ni numéro de téléphone. Mise à jour : 26 décembre 2026.", [
    ["Uniquement sur votre téléphone", "Vos proches, votre fiche médicale, l'historique des alertes et vos réglages ne quittent jamais le téléphone. Réglages → Effacer mes données les supprime."],
    ["Votre position", "Utilisée seulement quand l'application est ouverte : pour montrer ce qui est près de vous et vérifier que vous signalez ou confirmez près du lieu (1 km). Le serveur vérifie la distance et ne garde pas votre position. Les alertes suivent la wilaya que vous choisissez, sans vous suivre."],
    ["Vos signalements", "Publics : le type, votre court texte, le lieu arrondi à environ 100 m et l'heure. Ils disparaissent une fois terminés et sont effacés au plus tard après 60 jours. Vous pouvez retirer les vôtres dans l'application."],
    ["Un numéro au hasard", "L'application crée un numéro au hasard pour qu'un téléphone ne compte qu'une fois. Le serveur n'en garde qu'une empreinte impossible à inverser, ainsi qu'une empreinte quotidienne de l'adresse réseau contre les abus."],
    ["Qui fait tourner Kayn", "Le serveur est chez Cloudflare, la base des signalements chez Supabase (en Irlande). Les feux viennent de la NASA, les séismes de l'EMSC et de l'USGS, la météo d'Open-Meteo, la carte d'OpenFreeMap et OpenStreetMap. Aucun d'eux ne reçoit votre nom."],
    ["Modération", "Un signalement faux ou insultant peut être masqué et le téléphone qui l'a envoyé bloqué. Les signalements ne nomment et n'accusent jamais personne."],
    ["Contact", "Telegram : @Saddex_x"],
  ]],
  ar: ["الخصوصية", "لا يطلب Kayn حسابًا ولا اسمًا ولا رقم هاتف. آخر تحديث: 26 ديسمبر 2026.", [
    ["في هاتفك فقط", "أرقام عائلتك وبطاقتك الطبية وسجل التنبيهات والإعدادات لا تغادر الهاتف أبدًا. الإعدادات ← حذف بياناتي يمحوها."],
    ["موقعك", "يُستعمل فقط والتطبيق مفتوح: لعرض ما يحدث قربك وللتأكد من أنك تبلّغ أو تؤكد قرب المكان (1 كم). يتحقق الخادم من المسافة ولا يحتفظ بموقعك. التنبيهات حسب الولاية التي تختارها، دون تتبعك."],
    ["البلاغات التي ترسلها", "علنية: نوع البلاغ ونصك القصير والمكان بدقة 100 م تقريبًا والوقت. تختفي حين تنتهي وتُحذف بعد 60 يومًا على الأكثر. يمكنك سحب بلاغاتك من التطبيق."],
    ["رقم عشوائي", "ينشئ التطبيق رقمًا عشوائيًا حتى يُحسب كل هاتف مرة واحدة. لا يحفظ الخادم إلا بصمة منه لا يمكن عكسها، وبصمة يومية لعنوان الشبكة لمنع الإساءة."],
    ["من يشغّل Kayn", "الخادم على Cloudflare وقاعدة البلاغات على Supabase (في إيرلندا). الحرائق من ناسا، والزلازل من EMSC وUSGS، والطقس من Open-Meteo، والخريطة من OpenFreeMap وOpenStreetMap. لا أحد منهم يعرف اسمك."],
    ["المراقبة", "يمكن إخفاء البلاغ الكاذب أو المسيء وحظر الهاتف الذي أرسله. البلاغات لا تذكر أحدًا بالاسم ولا تتهم أحدًا أبدًا."],
    ["التواصل", "تيليغرام: ‎@Saddex_x"],
  ]],
};

const GALLERY = ["map-duo", "emergency", "firstaid", "report", "wilaya", "alerts", "settings", "fires", "fire", "welcome"];
const SHOTS = [...GALLERY, "map"];

async function shot(env, name) {
  const key = name.replace(/\.webp$/, "");
  const file = SHOTS.includes(key) && (await env.STORE.get("shot-" + key, "arrayBuffer"));
  if (!file) return new Response("Not found", { status: 404 });
  return new Response(file, { headers: { "Content-Type": "image/webp", "Cache-Control": "public, max-age=86400" } });
}

const STYLE = `:root{color-scheme:light dark;--bg:light-dark(#fff,#000);--ink:light-dark(#000,#fff);--soft:light-dark(#555,#b5b5b5);--line:light-dark(#e4e4e4,#262626);--card:light-dark(#f4f4f4,#111);--red:#ff3d1f;--frame:light-dark(#111,#2a2a2a)}
*{box-sizing:border-box;min-width:0}html,body{margin:0}body{background:var(--bg);color:var(--ink);font:17px/1.65 "Readex Pro",system-ui,sans-serif;overflow-x:clip}
a{color:inherit}.w{max-width:1140px;margin:0 auto;padding-inline:max(5vw,20px,env(safe-area-inset-left,0px))}
header{display:flex;align-items:center;flex-wrap:wrap;gap:12px 14px;padding-top:max(32px,calc(env(safe-area-inset-top,0px) + 20px));padding-bottom:20px}
header svg{width:40px;height:40px}header b{font-size:25px}.brand{display:flex;align-items:center;gap:12px;text-decoration:none}
.tag{font-size:13px;border:1.5px solid var(--ink);border-radius:99px;padding:1px 10px}header nav{margin-inline-start:auto;display:flex;gap:4px;background:var(--card);border-radius:99px;padding:4px}
header nav a{font-size:14px;text-decoration:none;padding:7px 12px;border-radius:99px}header nav a[aria-current]{background:var(--ink);color:var(--bg)}
.hero{display:grid;grid-template-columns:minmax(0,1fr) minmax(0,1fr);gap:48px;align-items:center;padding:48px 0 72px}
h1{font-size:clamp(36px,5.6vw,60px);line-height:1.08;margin:0 0 20px;font-weight:700}.sub{color:var(--soft);margin:0 0 32px;max-width:32em;font-size:18px}
.get{display:inline-flex;align-items:center;gap:12px;background:var(--ink);color:var(--bg);text-decoration:none;font-weight:600;font-size:19px;padding:17px 30px;border-radius:18px;min-height:58px;transition:transform .2s}
.get:hover{transform:translateY(-2px)}.get:focus-visible{outline:3px solid var(--red);outline-offset:3px}.get[aria-disabled]{opacity:.45;pointer-events:none}
.get svg{width:22px;height:22px}.facts{color:var(--soft);font-size:14px;margin-top:14px}
.stage{position:relative;height:560px}.rings{position:absolute;inset:6% 4%;border-radius:50%;background:radial-gradient(circle,transparent 0 30%,var(--line) 30.3% 30.8%,transparent 31.2% 52%,var(--line) 52.3% 52.8%,transparent 53.2% 74%,var(--line) 74.3% 74.8%,transparent 75.2%)}
.ping{position:absolute;inset:6% 4%;border-radius:50%;border:2px solid var(--red);opacity:0;animation:ping 3.6s ease-out infinite}.ping+.ping{animation-delay:1.8s}
@keyframes ping{0%{transform:scale(.3);opacity:.55}100%{transform:scale(1);opacity:0}}
.phone{position:absolute;width:236px;aspect-ratio:9/19.5;border-radius:34px;background:var(--frame);padding:9px;box-shadow:0 30px 60px -20px rgba(0,0,0,.45)}
.phone.none,.gallery figure:has(.none){display:none}.gallery:not(:has(figure:not(:has(.none)))){display:none}.reveal:has(.gallery:not(:has(figure:not(:has(.none))))){display:none}
.phone img{display:block;width:100%;height:100%;object-fit:cover;object-position:top;border-radius:26px;background:var(--card)}
.p1{inset-inline-start:8%;top:40px;transform:rotate(-6deg);animation:float 7s ease-in-out infinite}.p2{inset-inline-end:6%;top:0;z-index:1;animation:float 7s ease-in-out -3.5s infinite}
@keyframes float{0%,100%{translate:0 0}50%{translate:0 -14px}}
h2{font-size:clamp(26px,3.4vw,36px);line-height:1.15;margin:0 0 24px}section{padding:64px 0;border-top:1px solid var(--line)}
.gallery{display:flex;gap:22px;overflow-x:auto;padding:8px 2px 26px;scroll-snap-type:x mandatory}.gallery figure{margin:0;flex:none;width:228px;scroll-snap-align:start}
.gallery .phone{position:static;width:100%;box-shadow:0 18px 40px -22px rgba(0,0,0,.5)}.gallery figcaption{margin-top:14px;font-weight:600;text-align:center}
ol{margin:0;padding-inline-start:1.3em;display:grid;gap:12px}.only{margin-top:18px;font-weight:600}
.grid{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,300px),1fr));gap:14px}.grid div{background:var(--card);border-radius:22px;padding:22px}
.grid b{display:block;margin-bottom:4px}.grid span{color:var(--soft);font-size:15px}
.rules{list-style:none;padding:0;display:grid;grid-template-columns:repeat(auto-fit,minmax(min(100%,240px),1fr));gap:14px}.rules li{border:1.5px solid var(--line);border-radius:22px;padding:22px;font-weight:600}
.rules li::before{content:"";display:block;width:12px;height:12px;border-radius:50%;background:var(--red);margin-bottom:12px}
footer{margin-top:24px;padding-top:40px;padding-bottom:max(56px,calc(env(safe-area-inset-bottom,0px) + 40px));border-top:1px solid var(--line);display:flex;flex-wrap:wrap;gap:14px 26px;font-size:15px;color:var(--soft)}
.doc{max-width:720px;padding-top:24px;padding-bottom:56px}.doc h3{margin:30px 0 6px;font-size:19px}.doc p{margin:0;color:var(--soft)}
.up{animation:up .8s cubic-bezier(.2,.7,.2,1) both}.up:nth-child(2){animation-delay:.1s}.up:nth-child(3){animation-delay:.2s}.up:nth-child(4){animation-delay:.3s}
@keyframes up{from{opacity:0;transform:translateY(18px)}to{opacity:1;transform:none}}
.reveal{opacity:0;transform:translateY(24px);transition:opacity .8s,transform .8s cubic-bezier(.2,.7,.2,1)}.reveal.seen{opacity:1;transform:none}
@media(max-width:860px){.hero{grid-template-columns:1fr;padding-top:24px;gap:24px}.stage{height:440px;order:-1}.phone{width:190px}.p1{inset-inline-start:4%}.p2{inset-inline-end:4%}}
@media(prefers-reduced-motion:reduce){*{animation:none!important;transition:none!important}.reveal{opacity:1;transform:none}}`;

// Arabic first for everybody. French and English stay one tap away.
function pickLanguage(request) {
  const asked = new URL(request.url).searchParams.get("lang");
  return WORDS[asked] ? asked : "ar";
}

const DOWN = `<svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 4v11M7 10.5l5 5 5-5M5 20h14"/></svg>`;
const REVEAL = `<script>{const o=new IntersectionObserver(e=>e.forEach(x=>{if(x.isIntersecting){x.target.classList.add("seen");o.unobserve(x.target)}}),{threshold:.15});document.querySelectorAll(".reveal").forEach(el=>o.observe(el))}</script>`;

async function page(request, env, which) {
  const l = pickLanguage(request);
  const w = WORDS[l];
  const info = which === "home" ? await env.STORE.get("apk-info", "json") : null;
  const langs = ["ar", "fr", "en"].map((x) => `<a href="?lang=${x}"${x === l ? ' aria-current="true"' : ""} hreflang="${x}">${{ ar: "العربية", fr: "Français", en: "English" }[x]}</a>`).join("");
  const top = `<header class="w"><a class="brand" href="/?lang=${l}">${MARK}<b>Kayn</b></a><span class="tag">${w.beta}</span><nav aria-label="${w.lang}">${langs}</nav></header>`;
  const foot = `<footer class="w"><a href="/privacy?lang=${l}">${w.privacy}</a><a href="https://t.me/Saddex_x">${w.contact}</a><span>© 2026 Kayn</span></footer>`;
  const phone = (name, alt, cls = "", old = "") => `<div class="phone ${cls}"><img src="/shots/${name}.webp" alt="${html(alt)}" width="420" height="933"${old && ` data-old="/shots/${old}.webp"`} onerror="const o=this.dataset.old;if(o){delete this.dataset.old;this.src=o}else this.closest('.phone').classList.add('none')"></div>`;
  let body;
  if (which === "privacy") {
    const [title, intro, parts] = PRIVACY[l];
    body = `<main class="w doc"><h1 class="up">${title}</h1><p class="up">${intro}</p>${parts.map(([h, p]) => `<h3>${h}</h3><p>${html(p)}</p>`).join("")}</main>`;
  } else {
    const button = info ? `<a class="get" href="/kayn.apk" download>${DOWN}${w.get}</a><div class="facts">${html(w.facts(info))}</div>`
      : `<a class="get" aria-disabled="true">${DOWN}${w.get}</a><div class="facts">${w.soon}</div>`;
    body = `<main class="w"><div class="hero"><div><h1 class="up">${w.lead}</h1><p class="sub up">${w.sub}</p><div class="up">${button}</div></div>
<div class="stage" aria-hidden="true"><div class="rings"></div><div class="ping"></div><div class="ping"></div>${phone("emergency", w.shots[1], "p1", "fire")}${phone("map-duo", w.shots[0], "p2", "map")}</div></div>
<section class="reveal"><h2>${w.look}</h2><div class="gallery">${GALLERY.map((s, i) => `<figure>${phone(s, w.shots[i], "", i ? "" : "map")}<figcaption>${w.shots[i]}</figcaption></figure>`).join("")}</div></section>
<section class="reveal"><h2>${w.what}</h2><div class="grid">${w.items.map(([b, s]) => `<div><b>${b}</b><span>${s}</span></div>`).join("")}</div></section>
<section class="reveal"><h2>${w.trust}</h2><ul class="rules">${w.rules.map((x) => `<li>${x}</li>`).join("")}</ul></section>
<section class="reveal"><h2>${w.how}</h2><ol>${w.steps.map((s) => `<li>${s}</li>`).join("")}</ol><p class="only">${w.only}</p></section></main>`;
  }
  const title = which === "privacy" ? `Kayn · ${PRIVACY[l][0]}` : w.title;
  return new Response(`<!DOCTYPE html><html lang="${l}" dir="${w.dir}"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<title>${title}</title><meta name="description" content="${html(w.sub)}"><meta property="og:title" content="${html(w.title)}"><meta property="og:description" content="${html(w.sub)}"><meta property="og:image" content="https://kayn.sdxrnx.xyz/shots/map-duo.webp"><meta name="theme-color" content="#000000">
<link rel="icon" href="data:image/svg+xml,${encodeURIComponent(MARK.replace('currentColor', '#000').replace('aria-hidden="true"', 'xmlns="http://www.w3.org/2000/svg"'))}">
<link rel="preconnect" href="https://fonts.googleapis.com"><link rel="preconnect" href="https://fonts.gstatic.com" crossorigin><link href="https://fonts.googleapis.com/css2?family=Readex+Pro:wght@400;600;700&display=swap" rel="stylesheet">
<style>${STYLE}</style></head><body>${top}${body}${foot}${which === "home" ? REVEAL : ""}</body></html>`, {
    headers: { "Content-Type": "text/html; charset=utf-8", "Cache-Control": "public, max-age=120", "Content-Language": l },
  });
}
