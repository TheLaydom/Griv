const { cors, send, body, ip, hash } = require("../lib/http");
const N = require("../lib/numbers");
const store = require("../lib/store");
const { lookup } = require("../lib/lookup");

module.exports = async (req, res) => {
  if (cors(req, res)) return;
  if (req.method !== "POST") return send(res, 405, { error: "POST" });
  const b = body(req);
  const n = N.normalize(b.number);
  if (n.replace(/\D/g, "").length < 3) return send(res, 400, { error: "Lipsește numărul." });
  const fraud = b.fraud === true || b.fraud === "true";
  const who = hash(ip(req) + "|" + n);
  if (await store.get("rep:" + who)) return send(res, 200, { ok: true, already: true, ...(await lookup(n)) });
  if (!(await store.limit("rep:" + ip(req), 20, 3600))) return send(res, 429, { error: "Prea multe raportări." });
  await store.set("rep:" + who, 1, 60 * 60 * 24 * 30);
  await store.hincr("num:" + n, fraud ? "fraud" : "ok", 1);
  if (fraud && b.cat && N.CATS[b.cat]) await store.hincr("num:" + n, "cat_" + b.cat, 1);
  return send(res, 200, { ok: true, ...(await lookup(n)) });
};
