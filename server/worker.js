// Radar DZ data server.
// Every 15 minutes it asks NASA, the earthquake service and the weather service once,
// and keeps the answers as one small document. Phones only ever read that document,
// so the number of users doesn't change how often the sources are asked,
// and the NASA key never leaves this server.

const ALGERIA = "-8.7,18.9,12,37.2"; // west, south, east, north
const SATELLITES = { "NOAA-21": "VIIRS_NOAA21_NRT", "NOAA-20": "VIIRS_NOAA20_NRT", "Suomi NPP": "VIIRS_SNPP_NRT" };
// Main towns of the 69 wilayas, in the order of their codes.
const LAT = "27.874,36.165,33.800,35.875,35.556,36.756,34.850,31.617,36.470,36.375,22.785,35.404,34.878,35.371,36.712,36.732,34.673,36.821,36.191,34.830,36.876,35.190,36.900,36.462,36.365,36.264,35.931,35.709,35.397,31.949,35.699,33.683,26.483,36.074,36.766,36.767,27.671,35.607,33.356,35.436,36.286,36.590,36.450,36.264,33.267,35.297,32.491,35.737,29.264,21.330,34.430,30.133,27.197,19.574,33.111,24.555,33.951,30.576,34.113,35.389,35.220,34.745,34.220,35.212,35.451,34.154,35.889,35.209,32.893";
const LNG = "-0.294,1.335,2.865,7.114,6.174,5.084,5.728,-2.217,2.828,3.902,5.523,8.124,-1.315,1.317,4.046,3.087,3.263,5.763,5.414,0.152,6.909,-0.631,7.767,7.426,6.615,2.754,0.089,4.537,0.140,5.325,-0.636,1.019,8.467,4.761,3.477,8.314,-8.147,1.811,6.863,7.143,7.951,2.449,6.264,1.968,-0.317,-1.140,3.674,0.556,0.236,0.950,5.061,-2.166,2.479,5.768,6.070,9.485,5.922,2.884,2.102,5.366,5.710,8.060,-1.260,2.319,2.906,3.503,2.749,4.174,0.548";
const AGENT = { "User-Agent": "RadarDZ-server/1.0 (+https://github.com/SaddexRnx)" };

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
      return json({ error: "not found" }, 404);
    }
    if (request.method !== "GET" && request.method !== "HEAD") return json({ error: "method" }, 405);
    if (path === "/v1/live") return stored("live", 60, request, env);
    if (path === "/v1/reports") return stored("reports", 20, request, env);
    if (path === "/v1/status") return status(env);
    return new Response("Radar DZ", { status: path === "/" ? 200 : 404 });
  },

  async scheduled(event, env) {
    const now = new Date(event.scheduledTime);
    if (event.cron === "*/2 * * * *") await syncReports(env, true);
    else await refresh(env, now.getTime(), now.getUTCMinutes() < 15);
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

const addReport = (who, net, b) =>
  typeof b.kind === "string" && Number.isFinite(b.lat) && Number.isFinite(b.lng)
    ? database("radar_add", { ...who, p_net: net, p_kind: b.kind, p_body: String(b.text ?? ""), p_lat: b.lat, p_lng: b.lng })
    : { error: "format" };
const vote = (who, net, b) =>
  DEVICE.test(b.id ?? "") ? database("radar_vote", { ...who, p_id: b.id, p_vote: String(b.vote) }) : { error: "format" };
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
