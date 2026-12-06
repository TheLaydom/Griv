const { cors, send, body, ip } = require("../lib/http");
const { generate } = require("../lib/ai");
const { SYS_CALL } = require("../lib/prompts");
const R = require("../lib/rules");
const N = require("../lib/numbers");
const store = require("../lib/store");

const SCHEMA = { type: "OBJECT", properties: { transcriere: { type: "STRING" }, verdict: { type: "STRING", enum: ["frauda", "suspect", "legitim"] }, categorie: { type: "STRING", enum: Object.keys(N.CATS) }, explicatie: { type: "STRING" }, pas: { type: "STRING" }, fraze: { type: "ARRAY", items: { type: "OBJECT", properties: { text: { type: "STRING" }, motiv: { type: "STRING" } }, required: ["text", "motiv"] } } }, required: ["transcriere", "verdict", "categorie", "explicatie", "pas", "fraze"] };
const SYS_AUDIO = SYS_CALL + `\n- "transcriere": tot ce s-a auzit, în română, fiecare replică pe un rând nou. Dacă primești deja o transcriere, copiaz-o neschimbată.`;

module.exports = async (req, res) => {
  if (cors(req, res)) return;
  if (req.method !== "POST") return send(res, 405, { error: "POST" });
  if (!(await store.limit("call:" + ip(req), 10, 60))) return send(res, 429, { error: "Prea multe cereri." });
  const b = body(req);
  const parts = [];
  if (b.audio) {
    if (String(b.audio).length > 14_000_000) return send(res, 413, { error: "Înregistrarea este prea lungă." });
    parts.push({ text: `Înregistrarea unui apel${b.number ? " de la " + b.number : ""}. Transcrie și analizează ce spune apelantul.` });
    parts.push({ inline_data: { mime_type: b.mime || "audio/mp4", data: b.audio } });
  } else if (b.transcript && String(b.transcript).trim().length > 10) {
    parts.push({ text: `Transcrierea apelului:\n"""\n${R.gMask(String(b.transcript).slice(0, 12000))}\n"""` });
  } else return send(res, 400, { error: "Trimiteți transcrierea sau înregistrarea." });
  try {
    const r = await generate(SYS_AUDIO, parts, SCHEMA);
    const tx = String(r.transcriere || b.transcript || "");
    const ft = R.gFold(tx);
    r.fraze = (r.fraze || []).filter(f => f && f.text && ft.includes(R.gFold(f.text.trim()))).slice(0, 6);
    return send(res, 200, r);
  } catch (e) {
    return send(res, 503, { error: "Analiza nu este disponibilă acum." });
  }
};
