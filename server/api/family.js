const crypto = require("crypto");
const { cors, send, body, ip } = require("../lib/http");
const store = require("../lib/store");
const N = require("../lib/numbers");
const R = require("../lib/rules");

const YEAR = 60 * 60 * 24 * 365;
const tok = () => crypto.randomBytes(24).toString("hex");
const code6 = () => String(crypto.randomInt(0, 1000000)).padStart(6, "0");

async function google(idToken) {
  const cid = process.env.GOOGLE_CLIENT_ID;
  if (!idToken || !cid) return null;
  const r = await fetch("https://oauth2.googleapis.com/tokeninfo?id_token=" + encodeURIComponent(idToken));
  if (!r.ok) return null;
  const j = await r.json();
  if (j.aud !== cid || j.email_verified === "false") return null;
  return { email: j.email, name: j.name || j.email, picture: j.picture || "" };
}

async function newCode(familyId) {
  for (let i = 0; i < 6; i++) {
    const c = code6();
    if (!(await store.get("code:" + c))) {
      await store.set("code:" + c, familyId, 60 * 60 * 24);
      return c;
    }
  }
  throw new Error("code");
}

async function member(familyId, role, name, g) {
  const t = tok();
  const fam = await store.get("fam:" + familyId);
  const m = { id: tok().slice(0, 10), role, name: (g?.name || name || (role === "protejat" ? "Bunicul" : "Nepotul")).slice(0, 40), email: g?.email || "", picture: g?.picture || "", joined: Date.now() };
  fam.members.push(m);
  await store.set("fam:" + familyId, fam, YEAR);
  await store.set("tok:" + t, { familyId, memberId: m.id, role }, YEAR);
  return { token: t, member: m, fam };
}

function view(fam, me) {
  return {
    familyId: fam.id,
    me,
    members: fam.members.map(({ id, role, name, email, picture, joined }) => ({ id, role, name, email, picture, joined })),
    trusted: fam.trusted,
    events: fam.events.slice(0, 50),
    googleClientId: process.env.GOOGLE_CLIENT_ID || ""
  };
}

module.exports = async (req, res) => {
  if (cors(req, res)) return;
  if (req.method === "GET") return send(res, 200, { googleClientId: process.env.GOOGLE_CLIENT_ID || "", sharedDb: store.hasDb() });
  if (req.method !== "POST") return send(res, 405, { error: "POST" });
  if (!(await store.limit("fam:" + ip(req), 60, 60))) return send(res, 429, { error: "Prea multe cereri." });
  const b = body(req);
  const role = b.role === "protejat" ? "protejat" : "familie";

  if (b.op === "create") {
    const g = await google(b.googleIdToken);
    const id = tok().slice(0, 16);
    await store.set("fam:" + id, { id, created: Date.now(), members: [], trusted: [], events: [] }, YEAR);
    const { token, member: m, fam } = await member(id, role, b.name, g);
    const code = await newCode(id);
    return send(res, 200, { token, code, ...view(fam, m) });
  }

  if (b.op === "join") {
    const c = String(b.code || "").replace(/\D/g, "");
    const id = await store.get("code:" + c);
    if (!id) return send(res, 404, { error: "Codul nu este bun sau a expirat. Cereți un cod nou." });
    const g = await google(b.googleIdToken);
    const { token, member: m, fam } = await member(id, role, b.name, g);
    fam.events.unshift({ t: Date.now(), kind: "membru", text: `${m.name} s-a alăturat familiei.` });
    await store.set("fam:" + id, fam, YEAR);
    return send(res, 200, { token, ...view(fam, m) });
  }

  const auth = b.token && (await store.get("tok:" + b.token));
  if (!auth) return send(res, 401, { error: "Nu sunteți conectat la o familie." });
  const fam = await store.get("fam:" + auth.familyId);
  if (!fam) return send(res, 404, { error: "Familia nu mai există." });
  const me = fam.members.find(m => m.id === auth.memberId);
  if (!me) return send(res, 401, { error: "Ați fost scos din familie." });
  const save = () => store.set("fam:" + fam.id, fam, YEAR);

  switch (b.op) {
    case "feed":
      return send(res, 200, view(fam, me));
    case "code":
      return send(res, 200, { code: await newCode(fam.id) });
    case "alert": {
      const v = ["frauda", "suspect"].includes(b.verdict) ? b.verdict : null;
      if (!v) return send(res, 200, { ok: true, skipped: true });
      fam.events.unshift({ t: Date.now(), kind: "alerta", by: me.name, verdict: v, source: String(b.source || "Mesaj").slice(0, 30), text: R.gMask(String(b.text || "")).slice(0, 280), explicatie: String(b.explicatie || "").slice(0, 300), number: b.number ? N.normalize(b.number) : "" });
      fam.events = fam.events.slice(0, 100);
      await save();
      return send(res, 200, { ok: true });
    }
    case "trust": {
      const n = N.normalize(b.number);
      if (n.replace(/\D/g, "").length < 3) return send(res, 400, { error: "Număr greșit." });
      fam.trusted = fam.trusted.filter(x => x.number !== n);
      fam.trusted.unshift({ number: n, name: String(b.name || "").slice(0, 40), by: me.name, t: Date.now() });
      fam.trusted = fam.trusted.slice(0, 200);
      await save();
      return send(res, 200, view(fam, me));
    }
    case "untrust":
      fam.trusted = fam.trusted.filter(x => x.number !== N.normalize(b.number));
      await save();
      return send(res, 200, view(fam, me));
    case "leave":
      fam.members = fam.members.filter(m => m.id !== me.id);
      await save();
      await store.set("tok:" + b.token, null, 1);
      return send(res, 200, { ok: true });
    default:
      return send(res, 400, { error: "Operație necunoscută." });
  }
};
