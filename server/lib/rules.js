const G_OFFICIAL = ["bancatransilvania.ro","bt.ro","bcr.ro","brd.ro","ing.ro","raiffeisen.ro","cec.ro","cecbank.ro","unicredit.ro","garantibbva.ro","libra.ro","otpbank.ro","revolut.com","anaf.ro","gov.ro","ghiseul.ro","posta-romana.ro","fancourier.ro","sameday.ro","cargus.ro","dpd.ro","gls-romania.ro","emag.ro","olx.ro","altex.ro","enel.ro","eon.ro","engie.ro","digi.ro","orange.ro","vodafone.ro","telekom.ro","paypal.com","google.com","gmail.com","apple.com","microsoft.com","whatsapp.com","facebook.com","amazon.com","amazon.de","netflix.com","stripe.com","checkout.stripe.com","netopia-payments.com","mobilpay.ro","payu.ro","euplatesc.ro","3dsecure.ro"];
const G_BRANDS = [["bancatransilvania","Banca Transilvania"],["transilvania","Banca Transilvania"],["bt24","Banca Transilvania"],["bcr","BCR"],["georgeapp","BCR"],["brd","BRD"],["raiffeisen","Raiffeisen"],["revolut","Revolut"],["cecbank","CEC Bank"],["anaf","ANAF"],["ghiseul","Ghișeul.ro"],["postaromana","Poșta Română"],["posta-ro","Poșta Română"],["posta","Poșta Română"],["posta-romana","Poșta Română"],["fancourier","FAN Courier"],["sameday","Sameday"],["cargus","Cargus"],["dpd","DPD"],["emag","eMAG"],["olx","OLX"],["paypal","PayPal"],["netflix","Netflix"],["enel","Enel"],["orange","Orange"],["vodafone","Vodafone"],["politia","Poliția"],["ing","ING"]];
const G_SHORT = ["bit.ly","tinyurl.com","t.co","goo.gl","ow.ly","is.gd","buff.ly","rb.gy","cutt.ly","shorturl.at","tiny.cc","t.ly"];
const G_RISKY = ["top","xyz","info","site","online","click","live","shop","icu","buzz","rest","cfd","sbs","vip","tk","cc","support","help"];

function gFold(s){return (s||"").toLowerCase().normalize("NFD").replace(/\p{M}/gu,"")}
function gOfficial(h){h=(h||"").toLowerCase().replace(/^www\./,"");return G_OFFICIAL.some(d=>h===d||h.endsWith("."+d))}
function gBrandIn(h){const labels=h.split(".").slice(0,-1);for(const [k,name] of G_BRANDS){const hit=labels.some(l=>k.length<=3?(l===k||l.startsWith(k+"-")||l.endsWith("-"+k)):l.includes(k));if(hit)return name}return null}
function gHostRisk(host){
  const h=(host||"").toLowerCase().replace(/^www\./,"");
  if(!h||gOfficial(h))return {score:0,note:""};
  const tld=h.split(".").pop();
  if(G_SHORT.includes(h))return {score:2,note:`${h} este un link scurtat care ascunde adresa reală.`};
  if(/(^|\.)xn--/.test(h))return {score:3,note:`${h} folosește litere care imită alte litere.`};
  const b=gBrandIn(h);
  if(b)return {score:3,note:`${h} folosește numele „${b}”, dar nu este site-ul oficial.`,brand:b};
  if(G_RISKY.includes(tld))return {score:2,note:`${h} are o terminație folosită des de escroci (.${tld}).`};
  if((h.match(/-/g)||[]).length>=2)return {score:1,note:`${h} are o adresă neobișnuită.`};
  return {score:0,note:`${h} nu este pe lista site-urilor oficiale cunoscute.`};
}
function gHosts(text){
  const out=new Set();const rx=/(?<![@\w.-])((?:https?:\/\/)?(?:[a-z0-9-]+\.)+[a-z]{2,})(?=[\/\s"'<>),.;:!?]|$)/gi;let m;
  while((m=rx.exec(text||""))){const h=m[1].toLowerCase().replace(/^https?:\/\//,"").replace(/^www\./,"");if(!/^[\d.]+$/.test(h)&&!/\.(png|jpe?g|gif|pdf|docx?|xlsx?)$/.test(h))out.add(h)}
  return [...out];
}
function gLinkNotes(text){let score=0;const notes=[];for(const h of gHosts(text)){if(gOfficial(h)){notes.push(`${h} este un site oficial.`);continue}const r=gHostRisk(h);score+=r.score;if(r.note)notes.push(r.note)}return {score,notes}}
function gMask(text){
  let t=(text||"").replace(/\bRO\d{2}\s?[A-Z]{4}(?:\s?[A-Z0-9]{4}){4}\b/gi,"[IBAN]");
  t=t.replace(/\b\d{4}[ -]?\d{4}[ -]?\d{4}[ -]?\d{4}(?:[ -]?\d{1,3})?\b/g,"[CARD]");
  t=t.replace(/\b[1-8]\d{12}\b/g,"[CNP]");
  t=t.replace(/(?:\+40|0040|\b0)\s?7\d{2}[\s.-]?\d{3}[\s.-]?\d{3}\b/g,"[TELEFON]");
  t=t.replace(/(?:\+40|0040|\b0)\s?[23]\d{1,2}[\s.-]?\d{3}[\s.-]?\d{3,4}\b/g,"[TELEFON]");
  t=t.replace(/\b[\w.+-]+@([\w-]+\.[\w.-]+)/g,(m,d)=>"[utilizator]@"+d);
  return t;
}
function gLuhn(d){let s=0,alt=false;for(let i=d.length-1;i>=0;i--){let n=+d[i];if(alt){n*=2;if(n>9)n-=9}s+=n;alt=!alt}return s%10===0}
function gPrivate(text){
  const found=[];const t=text||"";
  const cards=t.match(/\b(?:\d[ -]?){13,19}\b/g)||[];
  if(cards.some(c=>{const d=c.replace(/\D/g,"");return d.length>=13&&d.length<=19&&gLuhn(d)}))found.push("un număr de card");
  if(/\bRO\d{2}\s?[A-Z]{4}(?:\s?[A-Z0-9]{4}){4}\b/i.test(t))found.push("un IBAN");
  if(/\b[1-8]\d{2}(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\d|3[01])\d{6}\b/.test(t))found.push("un CNP");
  if(/\b(parola|password|pin|cvv|cvc)\b\s*(mea|este|e|:|=)\s*\S{3,}/i.test(gFold(t)))found.push("o parolă sau un PIN");
  if(/\b(serie|seria)\s+[a-z]{2}\s*(nr\.?|numar)?\s*\d{6}\b/i.test(gFold(t)))found.push("datele din buletin");
  return found;
}
const G_SIGNS={urgenta:"Vă grăbește",link:"Link",cerere_cod:"Cere un cod",cerere_bani:"Cere bani",date_personale:"Cere date personale",expeditor_suspect:"Expeditor fals",oferta_prea_buna:"Ofertă prea bună",amenintare:"Amenințare",emotional:"Rudă în pericol"};
const G_DEFAULTS={autoMail:true,autoChat:true,guard:true,aiPrivacy:true,bark:true,voice:true,trusted:[]};

module.exports = { G_OFFICIAL, G_BRANDS, gFold, gOfficial, gHostRisk, gHosts, gLinkNotes, gMask, gPrivate, G_SIGNS };
