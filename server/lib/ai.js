const API = "https://generativelanguage.googleapis.com/v1beta";
const MODELS = ["gemini-3.5-flash-lite", "gemini-flash-lite-latest", "gemini-3.5-flash", "gemini-flash-latest"];
let good = null;

async function generate(system, parts, schema) {
  const key = process.env.GEMINI_API_KEY;
  if (!key) throw new Error("NOKEY");
  const body = {
    systemInstruction: { parts: [{ text: system }] },
    contents: [{ role: "user", parts }],
    generationConfig: { responseMimeType: "application/json", responseSchema: schema, temperature: 0.1 }
  };
  const order = good ? [good, ...MODELS.filter(m => m !== good)] : MODELS;
  let last = "fail";
  for (const model of order) {
    const r = await fetch(`${API}/models/${model}:generateContent?key=${key}`, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) });
    if (r.status === 404 || r.status === 429 || r.status >= 500) { last = `${model} ${r.status}`; continue; }
    if (!r.ok) throw new Error(`HTTP ${r.status}`);
    const j = await r.json();
    good = model;
    const text = (j.candidates?.[0]?.content?.parts || []).filter(p => !p.thought).map(p => p.text || "").join("").trim()
      .replace(/^```json/, "").replace(/^```/, "").replace(/```$/, "").trim();
    return { ...JSON.parse(text), model };
  }
  throw new Error(last);
}

module.exports = { generate };
