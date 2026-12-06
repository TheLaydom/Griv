const URL_ = process.env.UPSTASH_REDIS_REST_URL || process.env.KV_REST_API_URL || "";
const TOKEN = process.env.UPSTASH_REDIS_REST_TOKEN || process.env.KV_REST_API_TOKEN || "";
const mem = global.__griveiMem || (global.__griveiMem = new Map());

async function redis(cmd) {
  const r = await fetch(URL_, { method: "POST", headers: { Authorization: `Bearer ${TOKEN}`, "Content-Type": "application/json" }, body: JSON.stringify(cmd) });
  if (!r.ok) throw new Error("db " + r.status);
  return (await r.json()).result;
}

const hasDb = () => Boolean(URL_ && TOKEN);

async function get(key) {
  if (hasDb()) { try { const v = await redis(["GET", key]); return v == null ? null : JSON.parse(v); } catch (e) {} }
  const m = mem.get(key);
  return m && (!m.exp || m.exp > Date.now()) ? m.v : null;
}

async function set(key, value, ttlSec) {
  if (hasDb()) { try { await redis(ttlSec ? ["SET", key, JSON.stringify(value), "EX", ttlSec] : ["SET", key, JSON.stringify(value)]); return; } catch (e) {} }
  mem.set(key, { v: value, exp: ttlSec ? Date.now() + ttlSec * 1000 : 0 });
}

async function hincr(key, field, by = 1) {
  if (hasDb()) { try { return await redis(["HINCRBY", key, field, by]); } catch (e) {} }
  const o = (await get(key)) || {};
  o[field] = (o[field] || 0) + by;
  await set(key, o);
  return o[field];
}

async function hgetall(key) {
  if (hasDb()) {
    try {
      const arr = await redis(["HGETALL", key]);
      const o = {};
      for (let i = 0; i < (arr || []).length; i += 2) o[arr[i]] = Number(arr[i + 1]);
      return o;
    } catch (e) {}
  }
  return (await get(key)) || {};
}

async function limit(id, max, windowSec) {
  const key = `rl:${id}:${Math.floor(Date.now() / 1000 / windowSec)}`;
  if (hasDb()) {
    try {
      const n = await redis(["INCR", key]);
      if (n === 1) await redis(["EXPIRE", key, windowSec]);
      return n <= max;
    } catch (e) { return true; }
  }
  const m = mem.get(key);
  const n = (m ? m.v : 0) + 1;
  mem.set(key, { v: n, exp: Date.now() + windowSec * 1000 });
  return n <= max;
}

module.exports = { get, set, hincr, hgetall, limit, hasDb };
