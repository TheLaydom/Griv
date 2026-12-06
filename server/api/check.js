const { cors, send, body, ip, hash } = require("../lib/http");
const { generate } = require("../lib/ai");
const { SYS } = require("../lib/prompts");
const R = require("../lib/rules");
const store = require("../lib/store");
const { lookup } = require("../lib/lookup");

const SCHEMA = { type: "OBJECT", properties: { verdict: { type: "STRING", enum: ["frauda", "suspect", "legitim"] }, semne: { type: "ARRAY", items: { type: "STRING", enum: Object.keys(R.G_SIGNS) } }, explicatie: { type: "STRING" }, pas: { type: "STRING" }, incredere: { type: "NUMBER" } }, required: ["verdict", "semne", "explicatie", "pas", "incredere"] };
const KW = ["codul", "parola", "pin", "cvv", "datele cardului", "iban", "cont sigur", "transfer", "urgent", "imediat", "accident", "cautiune", "garantat", "bitcoin", "anydesk", "blocat", "colet", "taxa"];

module.exports = async (req, res) => {
  if (cors(req, res)) return;
  if (req.method !== "POST") return send(res, 405, { error: "POST" });
  const b = body(req);
  const text = String(b.text || "").trim().slice(0, 8000);
  const sender = String(b.sender || "").trim().slice(0, 200);
  if (text.length < 3) return send(res, 400, { error: "Lipsește textul." });
  if (!(await store.limit("chk:" + ip(req), 150, 60))) return send(res, 429, { error: "Prea multe verificări. Încercați peste un minut." });

  const key = "chk:" + hash(sender + "|" + text);
  const cached = await store.get(key);
  if (cached) return send(res, 200, { ...cached, cached: true });

  const links = R.gLinkNotes(text + " " + sender);
  const num = /\d{6,}/.test(sender.replace(/\D/g, "")) && !/@/.test(sender) ? await lookup(sender) : null;
  const prompt = `${sender ? "Expeditor: " + R.gMask(sender) + "\n" : ""}Mesaj de analizat:\n"""\n${R.gMask(text)}\n"""` +
    (links.notes.length ? "\n\nVerificarea automată a link-urilor:\n" + links.notes.map(n => "- " + n).join("\n") : "") +
    (num && num.verdict !== "necunoscut" ? `\n\nNumărul expeditorului în baza Grivei: ${num.verdict}. ${num.reasons[0]}` : "");

  let out;
  try {
    const r = await generate(SYS, [{ text: prompt }], SCHEMA);
    out = { verdict: r.verdict, semne: r.semne || [], explicatie: r.explicatie, pas: r.pas, incredere: r.incredere, ai: true };
    if (out.verdict === "legitim" && links.score >= 3) out.verdict = "suspect";
  } catch (e) {
    const hits = KW.filter(k => R.gFold(text).includes(k)).length;
    if (links.score >= 2 || hits >= 2) out = { verdict: "suspect", semne: links.score ? ["link"] : ["urgenta"], explicatie: "Nu am putut verifica complet, dar mesajul are semne de înșelătorie. " + (links.notes.find(n => !n.includes("oficial")) || "Vă cere ceva urgent."), pas: "Nu apăsați pe niciun link și sunați pe cineva drag înainte să faceți ceva.", incredere: 0.5, ai: false };
    else return send(res, 503, { error: "Verificarea nu este disponibilă acum." });
  }
  if (num && num.verdict === "frauda") { out.verdict = "frauda"; out.explicatie = num.reasons[0] + " " + out.explicatie; }
  out.links = links.notes;
  if (num) out.numar = { verdict: num.verdict, reasons: num.reasons };
  if (out.ai) await store.set(key, out, 60 * 60 * 24);
  return send(res, 200, out);
};
