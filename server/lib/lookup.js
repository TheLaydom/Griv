const N = require("./numbers");
const store = require("./store");

async function lookup(raw) {
  const n = N.normalize(raw);
  const seed = N.SEED[n] || {};
  const community = await store.hgetall("num:" + n);
  const reports = (seed.reports || 0) + (community.fraud || 0);
  const legit = (seed.legit || 0) + (community.ok || 0);
  const cats = Object.entries(community).filter(([k]) => k.startsWith("cat_")).sort((a, b) => b[1] - a[1]);
  const cat = cats.length ? cats[0][0].slice(4) : seed.cat || null;
  const kind = N.kind(n);
  const official = N.OFFICIAL[n] || null;
  let verdict = "necunoscut";
  if (official) verdict = "legitim";
  else if (seed.src && legit < 3) verdict = "frauda";
  else if (reports >= 3 && reports > legit * 2) verdict = "frauda";
  else if (reports >= 1 && reports > legit) verdict = "suspect";
  else if (legit >= 3 && legit > reports) verdict = "legitim";
  else if (kind === "Format greșit" || kind === "Număr cu tarif special" || N.RISKY_CC.some(p => n.startsWith(p))) verdict = "suspect";

  const reasons = [];
  if (official) reasons.push(`Acesta este numărul oficial: ${official}.`);
  if (seed.src) reasons.push(`Apare pe o listă publică de numere folosite de escroci (${seed.src}).`);
  if (seed.note) reasons.push(seed.note + ".");
  if (reports) reasons.push(`Raportat de ${reports} ${reports === 1 ? "dată" : "ori"} pentru înșelătorie.`);
  if (cat && N.CATS[cat] && verdict !== "legitim") reasons.push(`De obicei: ${N.CATS[cat]}.`);
  if (legit && verdict === "legitim") reasons.push(`${legit} oameni au spus că este în regulă.`);
  if (seed.name) reasons.push(seed.name + ".");
  if (kind === "Format greșit") reasons.push("Numărul pare românesc, dar are o formă greșită. Poate fi falsificat.");
  if (kind === "Număr cu tarif special") reasons.push("Dacă sunați înapoi, apelul costă mult.");
  if (N.RISKY_CC.some(p => n.startsWith(p)) && !seed.src) reasons.push(`Apel din ${N.country(n)}. De aici vin des apeluri care sună o dată ca să sunați înapoi la tarif mare.`);
  if (!reasons.length) reasons.push("Nu avem informații despre acest număr.");
  return { number: n, country: N.country(n), kind, verdict, reports, legit, cat, catLabel: cat ? N.CATS[cat] || null : null, reasons, source: seed.src || null, demo: !!seed.demo };
}

module.exports = { lookup };
