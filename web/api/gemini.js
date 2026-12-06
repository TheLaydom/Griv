const API = "https://generativelanguage.googleapis.com/v1beta";

export default async function handler(req, res) {
  const origin = req.headers.origin || "";
  const allowed =
    !origin ||
    origin.startsWith("chrome-extension://") ||
    /localhost|127\.0\.0\.1/.test(origin) ||
    origin.endsWith(".vercel.app");

  if (allowed && origin) {
    res.setHeader("Access-Control-Allow-Origin", origin);
  } else {
    res.setHeader("Access-Control-Allow-Origin", "*");
  }
  res.setHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
  res.setHeader("Access-Control-Allow-Headers", "Content-Type");

  if (req.method === "OPTIONS") return res.status(204).end();
  if (req.method !== "POST") return res.status(405).json({ error: { message: "POST only" } });

  const key = process.env.GEMINI_API_KEY;
  if (!key) return res.status(500).json({ error: { message: "NOKEY" } });

  const data = typeof req.body === "string" ? JSON.parse(req.body) : req.body || {};

  try {
    if (data.op === "models") {
      const r = await fetch(`${API}/models?pageSize=200&key=${encodeURIComponent(key)}`);
      const text = await r.text();
      return res.status(r.status).setHeader("Content-Type", "application/json").send(text);
    }

    if (!/^gemini-[\w.-]+$/.test(data.model || "")) {
      return res.status(400).json({ error: { message: "Bad model" } });
    }

    const r = await fetch(
      `${API}/models/${data.model}:generateContent?key=${encodeURIComponent(key)}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(data.body)
      }
    );
    const text = await r.text();
    return res.status(r.status).setHeader("Content-Type", "application/json").send(text);
  } catch (err) {
    return res.status(502).json({ error: { message: String(err && err.message ? err.message : err) } });
  }
}
