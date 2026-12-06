importScripts("shared.js");

const API = "https://grivei-api.vercel.app/api/";
const cache = new Map();

async function post(path, payload) {
  const r = await fetch(API + path, {method: "POST", headers: {"Content-Type": "application/json"}, body: JSON.stringify(payload)});
  const j = await r.json().catch(() => ({}));
  if (!r.ok) throw new Error(j.error || "HTTP " + r.status);
  return j;
}

function hash(s) {
  let h = 0;
  for (let i = 0; i < s.length; i++) h = (h * 31 + s.charCodeAt(i)) | 0;
  return h;
}

async function checkMessage(text, sender) {
  const clean = (text || "").trim().slice(0, 6000);
  const key = "m" + hash(sender + "|" + clean);
  if (cache.has(key)) return cache.get(key);
  let res;
  try {
    res = await post("check", {text: clean, sender: sender || ""});
  } catch (e) {
    const links = gLinkNotes(clean + " " + (sender || ""));
    if (links.score >= 2) res = {verdict: "suspect", semne: ["link"], explicatie: "Nu am putut verifica pe internet, dar mesajul are un link periculos. " + (links.notes.find(n => !n.includes("oficial")) || ""), pas: "Nu apăsați pe link.", links: links.notes};
    else return {error: true};
  }
  cache.set(key, res);
  if (cache.size > 300) cache.delete(cache.keys().next().value);
  return res;
}

async function checkSite(url, title, text) {
  const host = new URL(url).hostname;
  const key = "s" + host;
  if (cache.has(key)) return cache.get(key);
  let res;
  try {
    res = await post("site", {url, title, text: (text || "").slice(0, 4000)});
  } catch (e) {
    const risk = gHostRisk(host);
    res = risk.score >= 2 ? {verdict: "suspect", explicatie: risk.note, pas: "Nu scrieți datele cardului pe acest site."} : {verdict: "necunoscut"};
  }
  cache.set(key, res);
  return res;
}

async function settings() {
  return Object.assign({}, G_DEFAULTS, await chrome.storage.local.get(Object.keys(G_DEFAULTS)));
}

async function speak(text) {
  const s = await settings();
  if (!s.voice || !text) return;
  chrome.tts.speak(text, {lang: "ro-RO", rate: 0.92});
}

async function remember(entry) {
  const {history = []} = await chrome.storage.local.get("history");
  history.unshift({...entry, t: Date.now()});
  await chrome.storage.local.set({history: history.slice(0, 40)});
}

const told = new Set();
async function tellFamily(source, text, r) {
  const {familyToken} = await chrome.storage.local.get("familyToken");
  if (!familyToken) return;
  const key = hash(text || "");
  if (told.has(key)) return;
  told.add(key);
  post("family", {op: "alert", token: familyToken, verdict: r.verdict, source, text: (text || "").slice(0, 280), explicatie: r.explicatie}).catch(() => {});
}

chrome.runtime.onInstalled.addListener(() => {
  chrome.contextMenus.removeAll(() => {
    chrome.contextMenus.create({id: "g-sel", title: "Verifică cu Grivei", contexts: ["selection"]});
    chrome.contextMenus.create({id: "g-link", title: "Verifică link-ul cu Grivei", contexts: ["link"]});
  });
});

chrome.contextMenus.onClicked.addListener((info, tab) => {
  const text = info.menuItemId === "g-link" ? info.linkUrl : info.selectionText;
  if (!text || !tab?.id) return;
  chrome.tabs.sendMessage(tab.id, {type: "SHOW_CHECK", text}).catch(() => {});
});

chrome.runtime.onMessage.addListener((msg, sender, reply) => {
  (async () => {
    if (msg.type === "CHECK") {
      const r = await checkMessage(msg.text, msg.sender || "");
      if (!r.error && msg.record !== false) remember({source: msg.source || "Mesaj", text: (msg.text || "").slice(0, 300), verdict: r.verdict, explicatie: r.explicatie});
      if (!r.error && (r.verdict === "frauda" || r.verdict === "suspect")) tellFamily(msg.source || "Mesaj", msg.text, r);
      reply(r);
    } else if (msg.type === "SITE") {
      reply(await checkSite(msg.url, msg.title || "", msg.text || ""));
    } else if (msg.type === "FAMILY_JOIN") {
      try {
        const j = await post("family", {op: "join", role: "protejat", code: msg.code, name: msg.name || "Calculatorul"});
        await chrome.storage.local.set({familyToken: j.token, familyNames: j.members.filter(m => m.id !== j.me.id).map(m => m.name)});
        reply({ok: true, names: j.members.filter(m => m.id !== j.me.id).map(m => m.name)});
      } catch (e) {
        reply({ok: false, error: e.message});
      }
    } else if (msg.type === "FAMILY_LEAVE") {
      const {familyToken} = await chrome.storage.local.get("familyToken");
      if (familyToken) await post("family", {op: "leave", token: familyToken}).catch(() => {});
      await chrome.storage.local.remove(["familyToken", "familyNames"]);
      reply(true);
    } else if (msg.type === "SPEAK") {
      await speak(msg.text);
      reply(true);
    } else if (msg.type === "TRUST") {
      const s = await settings();
      const trusted = [...new Set([...(s.trusted || []), msg.host])];
      await chrome.storage.local.set({trusted});
      reply(true);
    } else {
      reply(null);
    }
  })();
  return true;
});
