(() => {
  if (window.__griveiLoaded) return;
  window.__griveiLoaded = true;

  let TT = null;
  try { TT = window.trustedTypes?.createPolicy ? window.trustedTypes.createPolicy("grivei", {createHTML: x => x}) : null; } catch (e) {}
  const setH = (el, html) => { el.innerHTML = TT ? TT.createHTML(html) : html; };

  const HOST = location.hostname.replace(/^www\./, "");
  const IS_GMAIL = HOST === "mail.google.com";
  const IS_WA = HOST === "web.whatsapp.com";
  const AI_SITES = ["chatgpt.com", "chat.openai.com", "claude.ai", "gemini.google.com", "copilot.microsoft.com", "perplexity.ai", "chat.deepseek.com", "grok.com", "poe.com", "character.ai", "chat.mistral.ai", "meta.ai"];
  const IS_AI = AI_SITES.some(d => HOST === d || HOST.endsWith("." + d));
  let S = {...G_DEFAULTS};

  chrome.storage.local.get(Object.keys(G_DEFAULTS)).then(v => { S = {...S, ...v}; start(); });
  chrome.storage.onChanged.addListener(ch => { for (const k in ch) if (k in G_DEFAULTS) S[k] = ch[k].newValue; });

  const ICON = {
    shield: '<path d="M12 3 4.5 6v5.5c0 4.6 3.1 8.6 7.5 9.5 4.4-.9 7.5-4.9 7.5-9.5V6z"/>',
    stop: '<path d="M8.2 3h7.6L21 8.2v7.6L15.8 21H8.2L3 15.8V8.2z"/><path d="M12 7.5v5.5M12 16.5v.01"/>',
    alert: '<path d="M12 4 2.8 19.5h18.4z"/><path d="M12 10v4.5M12 17.5v.01"/>',
    check: '<circle cx="12" cy="12" r="9"/><path d="m8 12.3 2.7 2.7L16.2 9.5"/>',
    info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5.5M12 7.8v.01"/>',
    lock: '<rect x="5" y="10.5" width="14" height="10" rx="2.5"/><path d="M8.5 10.5V8a3.5 3.5 0 0 1 7 0v2.5"/>',
    speaker: '<path d="M4 9.5h3.5L12 5.5v13l-4.5-4H4z"/><path d="M15.5 9a4 4 0 0 1 0 6M18 6.5a7.5 7.5 0 0 1 0 11"/>',
    x: '<path d="m6.5 6.5 11 11M17.5 6.5l-11 11"/>'
  };
  const svg = (n, s = 18) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round">${ICON[n]}</svg>`;
  const esc = s => String(s ?? "").replace(/[&<>"]/g, c => ({"&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;"}[c]));
  const V = {
    frauda: {t: "Este o înșelătorie", c: "#C81E3A", bg: "#FDEEF0", line: "#F3C9D0", i: "stop"},
    suspect: {t: "Fiți atenți", c: "#A75A00", bg: "#FFF4E5", line: "#F5D9B0", i: "alert"},
    legitim: {t: "Pare în regulă", c: "#15803D", bg: "#EAF6EE", line: "#C5E6CF", i: "check"},
    info: {t: "Grivei", c: "#463B40", bg: "#F4EEEB", line: "#EAE0DC", i: "info"},
    wait: {t: "Grivei verifică…", c: "#463B40", bg: "#F4EEEB", line: "#EAE0DC", i: "shield"}
  };

  const CSS = `
  :host{all:initial}
  *{box-sizing:border-box;font-family:"Public Sans",-apple-system,"Segoe UI",Roboto,Arial,sans-serif}
  .stack{position:fixed;right:20px;bottom:20px;z-index:2147483647;display:flex;flex-direction:column;gap:12px;width:372px;max-width:calc(100vw - 32px)}
  .card{background:#fff;color:#120D10;border:1px solid #EAE0DC;border-radius:18px;box-shadow:0 18px 40px -22px rgba(18,13,16,.45);padding:16px 16px 14px;animation:in .32s cubic-bezier(.2,.9,.3,1.1)}
  @keyframes in{from{opacity:0;transform:translateY(12px) scale(.98)}}
  .out{animation:out .2s ease forwards}@keyframes out{to{opacity:0;transform:translateY(8px)}}
  .top{display:flex;gap:12px;align-items:flex-start}
  .ic{width:38px;height:38px;border-radius:12px;display:grid;place-items:center;flex:none}
  .ttl{font-family:Fraunces,Georgia,"Times New Roman",serif;font-size:20px;font-weight:500;line-height:1.2;letter-spacing:-.01em;margin:2px 0 4px}
  .src{font-size:11px;font-weight:700;letter-spacing:.1em;text-transform:uppercase;color:#7A6D72}
  .txt{font-size:15px;line-height:1.5;color:#463B40;margin:0}
  .step{margin-top:10px;padding:10px 12px;border-radius:12px;background:#FAF7F5;font-size:15px;font-weight:600;line-height:1.45}
  .row{display:flex;gap:8px;margin-top:12px;flex-wrap:wrap}
  button{all:unset;cursor:pointer;display:inline-flex;align-items:center;gap:7px;border-radius:11px;padding:9px 13px;font-size:14px;font-weight:600;transition:transform .15s,background .15s}
  button:active{transform:scale(.97)}
  .pri{background:#120D10;color:#fff}.pri:hover{background:#2A2226}
  .sec{background:#F4EEEB;color:#120D10}.sec:hover{background:#EAE0DC}
  .close{margin-left:auto;padding:6px;border-radius:9px;color:#7A6D72}.close:hover{background:#F4EEEB}
  .spin{width:16px;height:16px;border:2px solid #EAE0DC;border-top-color:#463B40;border-radius:50%;animation:sp .8s linear infinite}@keyframes sp{to{transform:rotate(360deg)}}
  .bar{display:flex;align-items:center;gap:10px;border-radius:14px;padding:10px 12px;margin:4px 0 12px;border:1px solid;font-size:14px;line-height:1.45;animation:in .3s ease}
  .bar b{font-family:Fraunces,Georgia,serif;font-weight:500;font-size:17px}
  .bar .grow{flex:1;min-width:0}
  .bar button{padding:7px 11px;font-size:13px}
  .chk{background:#fff;border:1px solid #EAE0DC;color:#120D10}.chk:hover{background:#FAF7F5}
  .gpill{display:inline-flex;align-items:center;gap:6px;background:#FFF4E5;color:#B25E00;border:1.5px solid #E06A1B;border-radius:12px;padding:6px 12px;margin:6px 0 8px;font-size:14px;font-weight:600;line-height:1.2}
  .gpill:hover{background:#FFE7CC}
  .pill{display:inline-flex;align-items:center;gap:6px;border-radius:999px;padding:3px 10px 3px 7px;font-size:12px;font-weight:700;border:1px solid;margin-top:4px;cursor:pointer}
  .links{margin:8px 0 0;padding:0;list-style:none;font-size:13px;color:#7A6D72}
  `;

  let stack;
  function root() {
    if (stack?.isConnected) return stack;
    const host = document.createElement("grivei-ui");
    const sh = host.attachShadow({mode: "open"});
    setH(sh, `<style>${CSS}</style><div class="stack"></div>`);
    document.documentElement.appendChild(host);
    stack = sh.querySelector(".stack");
    return stack;
  }

  function shadowHost(tag = "grivei-bar") {
    const host = document.createElement(tag);
    host.style.cssText = "display:block;all:initial;display:block";
    const sh = host.attachShadow({mode: "open"});
    setH(sh, `<style>${CSS}</style><div></div>`);
    return {host, box: sh.querySelector("div")};
  }

  function dismiss(el) { el.classList.add("out"); setTimeout(() => el.remove(), 200); }

  function card({kind, source, title, text, step, links, actions = [], speakText, timeout}) {
    const v = V[kind] || V.info;
    const el = document.createElement("div");
    el.className = "card";
    setH(el, `<div class="top"><div class="ic" style="background:${v.bg};color:${v.c}">${kind === "wait" ? '<div class="spin"></div>' : svg(v.i, 20)}</div>
      <div style="flex:1;min-width:0">${source ? `<div class="src">${esc(source)}</div>` : ""}<div class="ttl" style="color:${kind === "wait" || kind === "info" ? "#120D10" : v.c}">${esc(title || v.t)}</div>${text ? `<p class="txt">${esc(text)}</p>` : ""}</div>
      <button class="close" title="Închide">${svg("x", 16)}</button></div>
      ${step ? `<div class="step">${esc(step)}</div>` : ""}
      ${links?.length ? `<ul class="links">${links.slice(0, 3).map(l => `<li>${esc(l)}</li>`).join("")}</ul>` : ""}
      <div class="row"></div>`);
    el.querySelector(".close").onclick = () => dismiss(el);
    const row = el.querySelector(".row");
    if (speakText) actions = [{label: "Ascultă", icon: "speaker", fn: () => say(speakText)}, ...actions];
    actions.forEach((a, i) => {
      const b = document.createElement("button");
      b.className = i === 0 ? "pri" : "sec";
      setH(b, (a.icon ? svg(a.icon, 16) : "") + esc(a.label));
      b.onclick = () => { a.fn?.(); if (a.close !== false) dismiss(el); };
      row.appendChild(b);
    });
    if (!actions.length) row.remove();
    const st = root();
    while (st.children.length >= 3) st.firstElementChild.remove();
    st.appendChild(el);
    if (timeout) setTimeout(() => el.isConnected && dismiss(el), timeout);
    return el;
  }

  function say(text) { chrome.runtime.sendMessage({type: "SPEAK", text}).catch(() => {}); }

  function bark(then) {
    if (!S.bark) { then?.(); return; }
    try {
      const ac = new (window.AudioContext || window.webkitAudioContext)();
      const one = t0 => {
        const o = ac.createOscillator(), g = ac.createGain(), f = ac.createBiquadFilter();
        o.type = "sawtooth"; o.frequency.setValueAtTime(520, t0); o.frequency.exponentialRampToValueAtTime(240, t0 + .2);
        f.type = "lowpass"; f.frequency.value = 1800;
        g.gain.setValueAtTime(0.0001, t0); g.gain.exponentialRampToValueAtTime(.55, t0 + .012); g.gain.exponentialRampToValueAtTime(.0001, t0 + .22);
        o.connect(f).connect(g).connect(ac.destination); o.start(t0); o.stop(t0 + .24);
        const n = ac.createBufferSource(), b = ac.createBuffer(1, ac.sampleRate * .2, ac.sampleRate), d = b.getChannelData(0);
        for (let i = 0; i < d.length; i++) d[i] = (Math.random() * 2 - 1) * Math.exp(-i / (ac.sampleRate * .05)) * .35;
        n.buffer = b; n.connect(g); n.start(t0);
      };
      ac.resume().then(() => { const t = ac.currentTime + .03; one(t); one(t + .32); setTimeout(() => { ac.close(); then?.(); }, 800); });
    } catch (e) { then?.(); }
  }

  function alertVoice(r) {
    if (r.verdict === "frauda") bark(() => say(`Atenție! ${r.explicatie || "Acesta este o înșelătorie."} ${r.pas || ""}`));
  }

  function check(text, sender, source) {
    return chrome.runtime.sendMessage({type: "CHECK", text, sender, source}).catch(() => ({error: true}));
  }

  function resultCard(r, source) {
    if (!r || r.error) return card({kind: "info", source, title: "Nu am putut verifica acum", text: "Verificați conexiunea la internet și încercați din nou.", timeout: 6000});
    return card({kind: r.verdict, source, text: r.explicatie, step: r.pas, links: r.links?.filter(l => !l.includes("oficial")), speakText: `${V[r.verdict]?.t}. ${r.explicatie} ${r.pas}`, actions: [{label: "Am înțeles"}], timeout: r.verdict === "legitim" ? 9000 : 0});
  }

  const PILL = `<button class="gpill">${svg("shield", 16)}Verifică cu Grivei</button>`;

  function barHTML(state, r) {
    if (state === "idle") return "";
    if (state === "wait") return `<div class="bar" style="background:#FAF7F5;border-color:#EAE0DC;color:#463B40"><div class="spin"></div><div class="grow">Grivei verifică acest email…</div></div>`;
    if (!r || r.error) return `<div class="bar" style="background:#FAF7F5;border-color:#EAE0DC;color:#463B40"><span style="display:flex">${svg("info", 20)}</span><div class="grow">Nu am putut verifica acum. Apăsați din nou pe „Verifică cu Grivei”.</div></div>`;
    const v = V[r.verdict] || V.info;
    if (r.verdict === "legitim") return `<div class="bar" style="background:${v.bg};border-color:${v.line};color:${v.c}"><span style="display:flex">${svg(v.i, 20)}</span><div class="grow" style="color:#463B40"><b style="color:${v.c};font-size:15px">Pare în regulă.</b> ${esc(r.explicatie)}</div></div>`;
    return `<div class="bar" style="background:${v.bg};border-color:${v.line};color:${v.c};align-items:flex-start;padding:14px"><span style="display:flex;margin-top:2px">${svg(v.i, 22)}</span><div class="grow" style="color:#463B40"><b style="color:${v.c}">${v.t}</b><div>${esc(r.explicatie)}</div><div style="margin-top:6px;font-weight:600;color:#120D10">${esc(r.pas)}</div></div><button class="chk say">${svg("speaker", 15)}Ascultă</button></div>`;
  }

  function gmail() {
    for (const body of document.querySelectorAll("div.a3s.aiL")) {
      if (body.dataset.grivei) continue;
      body.dataset.grivei = "1";
      const {host, box} = shadowHost();
      body.parentElement.insertBefore(host, body);
      const container = body.closest(".gs") || body.closest("[role=listitem]") || document;
      const senderEl = container.querySelector(".gD");
      const sender = senderEl ? `${senderEl.textContent || ""} <${senderEl.getAttribute("email") || ""}>` : "";
      const subject = document.querySelector("h2.hP")?.textContent || "";
      const paint = (state, r) => {
        setH(box, PILL + barHTML(state, r));
        box.querySelector(".gpill").onclick = e => { e.stopPropagation(); run(); };
        box.querySelector(".say")?.addEventListener("click", () => say(`${V[r.verdict].t}. ${r.explicatie} ${r.pas}`));
      };
      const run = async () => {
        paint("wait");
        const text = `${subject ? "Subiect: " + subject + "\n\n" : ""}${body.innerText || ""}`;
        const r = await chrome.runtime.sendMessage({type: "CHECK", text, sender, source: "Gmail"}).catch(() => ({error: true}));
        paint("done", r);
        if (!r.error && r.verdict !== "legitim") alertVoice(r);
      };
      paint("idle");
      if (S.autoMail) run();
    }
  }

  let waReady = false;
  function whatsapp() {
    const rows = [...document.querySelectorAll("div.message-in")];
    rows.forEach((row, idx) => {
      if (row.dataset.grivei) return;
      const textEl = row.querySelector("span.selectable-text");
      if (!textEl) return;
      row.dataset.grivei = "1";
      const text = textEl.innerText || "";
      const meta = row.querySelector("[data-pre-plain-text]")?.getAttribute("data-pre-plain-text") || "";
      const anchor = textEl.closest(".copyable-text") || textEl.parentElement;
      const {host, box} = shadowHost("grivei-pill");
      anchor.appendChild(host);
      const draw = r => {
        if (!r || r.error || r.verdict === "legitim") { setH(box, ""); return; }
        const v = V[r.verdict];
        setH(box, `<span class="pill" style="background:${v.bg};border-color:${v.line};color:${v.c}">${svg(v.i, 13)}Grivei: ${v.t.toLowerCase()}</span>`);
        box.querySelector(".pill").onclick = e => { e.stopPropagation(); resultCard(r, "WhatsApp"); };
      };
      const run = async () => {
        const r = await check(text, meta, "WhatsApp");
        draw(r);
        if (!r.error && r.verdict !== "legitim") { resultCard(r, "WhatsApp"); alertVoice(r); }
      };
      const recent = idx >= rows.length - 2;
      if (S.autoChat && text.trim().length >= 15 && (waReady || recent)) run();
      else {
        setH(box, `<button class="chk" style="padding:4px 9px;font-size:12px;margin-top:4px;opacity:.85">${svg("shield", 13)}Verifică</button>`);
        box.querySelector("button").onclick = e => { e.stopPropagation(); setH(box, ""); run(); };
      }
    });
    if (rows.length) setTimeout(() => { waReady = true; }, 1500);
  }

  const SENS = /(card|cvv|cvc|csc|cod.?secur|security.?code|expir|iban|cnp|cod.?numeric|parol|password|passwd|\bpin\b|otp|one.?time|cod.?(sms|verific|unic|confirm)|3d.?secure)/i;
  const STRONG = /(card|cvv|cvc|csc|cod.?secur|security.?code|iban|cnp|otp|one.?time|cod.?(sms|verific|unic|confirm)|pin)/i;
  let guardDone = false;
  function fieldInfo(el) {
    if (!(el instanceof HTMLInputElement)) return null;
    const ac = (el.autocomplete || "").toLowerCase();
    const label = [el.name, el.id, el.placeholder, el.getAttribute("aria-label"), ac, el.labels?.[0]?.textContent].join(" ");
    if (el.type === "password") return {strong: STRONG.test(label)};
    if (/^cc-|one-time-code/.test(ac) || SENS.test(label)) return {strong: STRONG.test(label) || /^cc-|one-time-code/.test(ac)};
    return null;
  }
  function pageBrand() {
    const t = gFold((document.title || "") + " " + (document.body?.innerText || "").slice(0, 4000));
    for (const [k, name] of G_BRANDS) if (k.length > 3 && t.includes(k)) return name;
    return null;
  }
  async function guard(e) {
    if (!S.guard || guardDone || IS_GMAIL || IS_WA) return;
    const f = fieldInfo(e.target);
    if (!f) return;
    if (gOfficial(HOST) || (S.trusted || []).includes(HOST) || /^(localhost|127\.)/.test(HOST)) return;
    guardDone = true;
    const risk = gHostRisk(HOST);
    const brand = pageBrand();
    const insecure = location.protocol === "http:";
    const trust = {label: "Am încredere în acest site", fn: () => chrome.runtime.sendMessage({type: "TRUST", host: HOST})};
    const leave = {label: "Ies de pe site", fn: () => { if (history.length > 1) history.back(); else location.href = "about:blank"; }};
    let r = null;
    if (risk.score >= 3 || (brand && risk.score >= 1) || insecure) {
      r = {verdict: "frauda", explicatie: insecure ? "Acest site nu are conexiune sigură și vă cere date secrete." : (risk.note + (brand ? ` Pagina pretinde că este ${brand}.` : "")), pas: "Nu scrieți nimic aici. Intrați pe site-ul oficial scriind adresa singur."};
    } else if (f.strong || brand) {
      const w = card({kind: "wait", source: "Protecție date", title: "Grivei verifică site-ul…", text: "Acest site vă cere date secrete."});
      r = await chrome.runtime.sendMessage({type: "SITE", url: location.href, title: document.title, text: document.body?.innerText || ""}).catch(() => null);
      dismiss(w);
    }
    if (!r || r.verdict === "legitim" || r.verdict === "necunoscut") return;
    card({kind: r.verdict, source: "Protecție date · " + HOST, text: r.explicatie, step: r.pas, speakText: `${V[r.verdict].t}. ${r.explicatie} ${r.pas}`, actions: [leave, trust]});
    alertVoice(r);
  }

  const warned = new Set();
  let aiTimer;
  function aiWatch(e) {
    if (!S.aiPrivacy) return;
    const el = e.target;
    if (!(el instanceof HTMLTextAreaElement || el?.isContentEditable || el instanceof HTMLInputElement)) return;
    clearTimeout(aiTimer);
    aiTimer = setTimeout(() => {
      const text = e.type === "paste" ? (e.clipboardData?.getData("text") || "") + " " + (el.value || el.innerText || "") : (el.value ?? el.innerText ?? "");
      const found = gPrivate(text).filter(f => !warned.has(f));
      if (!found.length) return;
      found.forEach(f => warned.add(f));
      const what = found.join(" și ");
      card({kind: "suspect", source: "Date personale · " + HOST, title: "Nu trimiteți asta", text: `Ați scris ${what}. Un chatbot nu are nevoie de aceste date, iar ce trimiteți poate fi păstrat.`, step: "Ștergeți datele din mesaj înainte să-l trimiteți.", actions: [{label: "Am înțeles"}]});
    }, e.type === "paste" ? 50 : 600);
  }

  let timer;
  function scan() {
    try {
      if (IS_GMAIL) gmail();
      else if (IS_WA) whatsapp();
    } catch (e) {}
  }

  function start() {
    if (IS_GMAIL || IS_WA) {
      new MutationObserver(() => { clearTimeout(timer); timer = setTimeout(scan, 450); }).observe(document.documentElement, {childList: true, subtree: true});
      scan();
    }
    if (IS_AI) {
      document.addEventListener("input", aiWatch, true);
      document.addEventListener("paste", aiWatch, true);
    } else {
      document.addEventListener("focusin", guard, true);
    }
  }

  chrome.runtime.onMessage.addListener(msg => {
    if (msg.type !== "SHOW_CHECK" || window.top !== window) return;
    const w = card({kind: "wait", source: "Verificare", text: msg.text.slice(0, 140) + (msg.text.length > 140 ? "…" : "")});
    check(msg.text, "", "Selecție").then(r => { dismiss(w); resultCard(r, "Verificare"); if (!r.error) alertVoice(r); });
  });
})();
