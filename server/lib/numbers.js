const NW = "Newsweek România, 2024";
const SEED = {
  "+40712345678": { reports: 37, legit: 1, cat: "banca", demo: true },
  "+40731555444": { reports: 9, legit: 0, cat: "ruda", demo: true },
  "+40213000999": { reports: 12, legit: 0, cat: "politie", demo: true },
  "+2250701234567": { reports: 58, legit: 0, cat: "wangiri", demo: true },
  "+40799000111": { reports: 5, legit: 2, cat: "colet", demo: true },
  "+447700900123": { reports: 21, legit: 0, cat: "investitii", demo: true },
  "+40744111222": { reports: 0, legit: 14, name: "Cabinet medical", demo: true },
  "+221776302506": { src: NW, note: "Apel internațional nesolicitat", cat: "wangiri" },
  "+436646329056": { src: NW, note: "Înșelătorie raportată" },
  "+390409899154": { src: NW, note: "Vă pun să sunați înapoi la tarif mare", cat: "wangiri" },
  "+4940756748009": { src: NW, note: "Se dau drept furnizor de energie" },
  "+493025555462": { src: NW, note: "Vă pun să sunați înapoi la tarif mare", cat: "wangiri" },
  "+493025555463": { src: NW, note: "Vă pun să sunați înapoi la tarif mare", cat: "wangiri" },
  "+493025555454": { src: NW, note: "Vă pun să sunați înapoi la tarif mare", cat: "wangiri" },
  "+491627361698": { src: NW, note: "Vă pun să sunați înapoi la tarif mare", cat: "wangiri" },
  "+49208306730": { src: NW, note: "Spam" },
  "+498001144661": { src: NW, note: "Spam" }
};
const OFFICIAL = { "+401911": "DNSC, linia pentru raportarea fraudelor (1911)", "1911": "DNSC, linia pentru raportarea fraudelor (1911)", "112": "Numărul unic de urgență" };
const CATS = { banca: "Fals angajat de bancă", politie: "Fals polițist", colet: "Colet fals", ruda: "Rudă în pericol", investitii: "Investiții", wangiri: "Sună o dată și închide", premiu: "Premiu fals", altul: "Altceva" };
const COUNTRIES = [["+40", "România"], ["+49", "Germania"], ["+43", "Austria"], ["+39", "Italia"], ["+44", "Marea Britanie"], ["+33", "Franța"], ["+34", "Spania"], ["+36", "Ungaria"], ["+373", "Republica Moldova"], ["+380", "Ucraina"], ["+359", "Bulgaria"], ["+221", "Senegal"], ["+225", "Coasta de Fildeș"], ["+234", "Nigeria"], ["+247", "Insula Ascension"], ["+1", "SUA sau Canada"], ["+7", "Rusia"], ["+90", "Turcia"], ["+31", "Țările de Jos"], ["+32", "Belgia"], ["+41", "Elveția"], ["+48", "Polonia"], ["+30", "Grecia"], ["+353", "Irlanda"]];
const RISKY_CC = ["+225", "+221", "+247", "+234", "+232", "+222", "+252", "+881", "+882"];

function normalize(raw) {
  let d = String(raw || "").replace(/[^\d+]/g, "");
  if (d.startsWith("00")) d = "+" + d.slice(2);
  if (/^\d{3,4}$/.test(d)) return d;
  if (d.startsWith("0")) d = "+40" + d.slice(1);
  if (!d.startsWith("+") && /^7\d{8}$/.test(d)) d = "+40" + d;
  if (!d.startsWith("+") && /^40\d{9}$/.test(d)) d = "+" + d;
  return d;
}

function country(n) {
  const c = [...COUNTRIES].sort((a, b) => b[0].length - a[0].length).find(([p]) => n.startsWith(p));
  return c ? c[1] : n.startsWith("+") ? "Alt stat" : "România";
}

function kind(n) {
  if (/^\d{3,4}$/.test(n)) return "Număr scurt";
  if (n.startsWith("+40")) {
    const r = n.slice(3);
    if (/^7\d{8}$/.test(r)) return "Mobil";
    if (/^9\d{8}$/.test(r)) return "Număr cu tarif special";
    if (/^8\d{8}$/.test(r)) return "Număr gratuit";
    if (/^21\d{7}$|^31\d{7}$/.test(r)) return "Fix București";
    if (/^[23]\d{8}$/.test(r)) return "Fix";
    return "Format greșit";
  }
  return "Internațional";
}

module.exports = { SEED, OFFICIAL, CATS, RISKY_CC, normalize, country, kind };
