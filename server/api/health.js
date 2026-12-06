const { cors, send } = require("../lib/http");
const store = require("../lib/store");

module.exports = async (req, res) => {
  if (cors(req, res)) return;
  send(res, 200, { ok: true, ai: Boolean(process.env.GEMINI_API_KEY), sharedDb: store.hasDb(), endpoints: ["/api/check", "/api/number", "/api/report", "/api/call", "/api/site", "/api/family", "/api/health"] });
};
