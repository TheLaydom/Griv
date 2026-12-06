const $ = s => document.querySelector(s);
const esc = s => String(s ?? "").replace(/[&<>"]/g, c => ({"&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;"}[c]));
const V = {
  frauda: {t: "Este o înșelătorie", c: "#C81E3A", bg: "#FDEEF0", line: "#F3C9D0"},
  suspect: {t: "Fiți atenți", c: "#A75A00", bg: "#FFF4E5", line: "#F5D9B0"},
  legitim: {t: "Pare în regulă", c: "#15803D", bg: "#EAF6EE", line: "#C5E6CF"}
};
const TOGGLES = [
  ["autoMail", "Verifică singur emailurile din Gmail", "Când deschideți un email"],
  ["autoChat", "Verifică mesajele din WhatsApp Web", "Mesajele noi primite"],
  ["guard", "Păzește datele cardului și parolele", "Pe site-urile care cer date secrete"],
  ["aiPrivacy", "Avertizează în ChatGPT și alți chatboți", "Dacă scrieți date personale"],
  ["bark", "Grivei latră de 2 ori la înșelătorii", ""],
  ["voice", "Citește avertizările cu voce", ""]
];

async function load() {
  const s = Object.assign({}, G_DEFAULTS, await chrome.storage.local.get([...Object.keys(G_DEFAULTS), "history"]));
  $("#toggles").innerHTML = TOGGLES.map(([k, t, d]) => `<div class="tog"><div>${t}${d ? `<small>${d}</small>` : ""}</div><label class="sw"><input type="checkbox" data-k="${k}" ${s[k] ? "checked" : ""}><span></span></label></div>`).join("");
  $("#toggles").querySelectorAll("input").forEach(i => i.onchange = () => chrome.storage.local.set({[i.dataset.k]: i.checked}));
  const h = s.history || [];
  $("#hist").innerHTML = h.length ? h.slice(0, 6).map(e => `<div><i class="dot" style="background:${(V[e.verdict] || V.suspect).c}"></i><span><b>${esc(e.source)}</b> · ${esc((e.text || "").replace(/\s+/g, " "))}</span></div>`).join("") : "Încă nu am verificat nimic.";
}

$("#paste").onclick = async () => {
  try { $("#txt").value = await navigator.clipboard.readText(); } catch (e) { $("#txt").focus(); }
};

$("#go").onclick = async () => {
  const text = $("#txt").value.trim();
  if (text.length < 5) { $("#txt").focus(); return; }
  $("#go").disabled = true;
  $("#go").textContent = "Verific…";
  const r = await chrome.runtime.sendMessage({type: "CHECK", text, source: "Verificare"}).catch(() => ({error: true}));
  $("#go").disabled = false;
  $("#go").textContent = "Verifică";
  const box = $("#res");
  box.style.display = "block";
  if (r.error) {
    box.style.cssText = "display:block;background:#F4EEEB;border-color:#EAE0DC";
    box.innerHTML = "<b>Nu am putut verifica</b><p>Verificați conexiunea la internet.</p>";
    return;
  }
  const v = V[r.verdict] || V.suspect;
  box.style.cssText = `display:block;background:${v.bg};border-color:${v.line}`;
  box.innerHTML = `<b style="color:${v.c}">${v.t}</b><p>${esc(r.explicatie)}</p><p class="step">${esc(r.pas)}</p>`;
  if (r.verdict !== "legitim") chrome.runtime.sendMessage({type: "SPEAK", text: `${v.t}. ${r.explicatie} ${r.pas}`});
  async function family() {
  const {familyToken, familyNames} = await chrome.storage.local.get(["familyToken", "familyNames"]);
  const box = $("#fam");
  if (familyToken) {
    box.innerHTML = `<p class="small" style="margin:0 0 10px;color:#15803D;font-weight:600">Conectat${familyNames?.length ? " cu " + esc(familyNames.join(", ")) : ""}. Familia primește avertizările.</p><button class="sec" id="famLeave" style="width:100%">Deconectează</button>`;
    $("#famLeave").onclick = async () => { await chrome.runtime.sendMessage({type: "FAMILY_LEAVE"}); family(); };
    return;
  }
  box.innerHTML = `<p class="small">Scrieți codul de 6 cifre de pe pagina Familie și cei dragi vor afla când Grivei găsește o înșelătorie.</p><input class="code" id="famCode" inputmode="numeric" maxlength="7" placeholder="000000"><div class="btns"><a class="sec" href="https://grivei-api.vercel.app/familie.html" target="_blank" style="text-decoration:none;color:inherit;border-radius:11px;padding:11px 14px;font-weight:600">Nu am cod</a><button class="pri" id="famGo">Conectează</button></div><div class="err" id="famErr"></div>`;
  $("#famGo").onclick = async () => {
    const code = $("#famCode").value.replace(/\D/g, "");
    if (code.length !== 6) { $("#famErr").textContent = "Codul are 6 cifre."; return; }
    $("#famGo").disabled = true;
    const r = await chrome.runtime.sendMessage({type: "FAMILY_JOIN", code});
    $("#famGo").disabled = false;
    if (!r?.ok) { $("#famErr").textContent = r?.error || "Nu am putut conecta."; return; }
    family();
  };
}

load();
family();
};

async function family() {
  const {familyToken, familyNames} = await chrome.storage.local.get(["familyToken", "familyNames"]);
  const box = $("#fam");
  if (familyToken) {
    box.innerHTML = `<p class="small" style="margin:0 0 10px;color:#15803D;font-weight:600">Conectat${familyNames?.length ? " cu " + esc(familyNames.join(", ")) : ""}. Familia primește avertizările.</p><button class="sec" id="famLeave" style="width:100%">Deconectează</button>`;
    $("#famLeave").onclick = async () => { await chrome.runtime.sendMessage({type: "FAMILY_LEAVE"}); family(); };
    return;
  }
  box.innerHTML = `<p class="small">Scrieți codul de 6 cifre de pe pagina Familie și cei dragi vor afla când Grivei găsește o înșelătorie.</p><input class="code" id="famCode" inputmode="numeric" maxlength="7" placeholder="000000"><div class="btns"><a class="sec" href="https://grivei-api.vercel.app/familie.html" target="_blank" style="text-decoration:none;color:inherit;border-radius:11px;padding:11px 14px;font-weight:600">Nu am cod</a><button class="pri" id="famGo">Conectează</button></div><div class="err" id="famErr"></div>`;
  $("#famGo").onclick = async () => {
    const code = $("#famCode").value.replace(/\D/g, "");
    if (code.length !== 6) { $("#famErr").textContent = "Codul are 6 cifre."; return; }
    $("#famGo").disabled = true;
    const r = await chrome.runtime.sendMessage({type: "FAMILY_JOIN", code});
    $("#famGo").disabled = false;
    if (!r?.ok) { $("#famErr").textContent = r?.error || "Nu am putut conecta."; return; }
    family();
  };
}

load();
family();
