const { cors, send, body, ip } = require("../lib/http");
const { lookup } = require("../lib/lookup");
const store = require("../lib/store");

module.exports = async (req, res) => {
  if (cors(req, res)) return;
  const raw = req.method === "GET" ? (req.query?.n || new URL(req.url, "http://x").searchParams.get("n")) : body(req).number;
  if (!raw || String(raw).replace(/\D/g, "").length < 3) return send(res, 400, { error: "Lipsește numărul." });
  if (!(await store.limit("num:" + ip(req), 120, 60))) return send(res, 429, { error: "Prea multe căutări." });
  const out = await lookup(raw);
  const t = req.method === "GET" ? (req.query?.t || new URL(req.url, "http://x").searchParams.get("t")) : body(req).token;
  if (t) {
    const auth = await store.get("tok:" + t);
    const fam = auth && (await store.get("fam:" + auth.familyId));
    const hit = fam?.trusted?.find(x => x.number === out.number);
    if (hit) {
      out.verdict = "legitim";
      out.trusted = true;
      out.reasons = [`Salvat ca sigur de ${hit.by}${hit.name ? ": " + hit.name : ""}.`];
    }
  }
  return send(res, 200, out);
};
