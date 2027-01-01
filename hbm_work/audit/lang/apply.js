const fs = require('fs');
const path = require('path');
const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const OLD = path.join(ROOT, '_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/resources/assets/hbm/lang');
const norm = s => s.toLowerCase().replace(/[^a-z0-9]/g, '');
const CAT = {tile: 'block'};
function readLang(p) {
  const d = new Map();
  for (const raw of fs.readFileSync(p, 'utf8').split(/\r?\n/)) {
    const line = raw.trim();
    if (!line || line.startsWith('#') || !line.includes('=')) continue;
    const i = line.indexOf('=');
    d.set(line.slice(0, i).trim(), line.slice(i + 1).trim());
  }
  return d;
}
function splitOld(k) {
  const parts = k.split('.');
  if (parts.length < 2) return null;
  const cat = CAT[parts[0]] || parts[0];
  let name = parts[1];
  for (const s of ['.name', '.desc']) if (name.endsWith(s)) name = name.slice(0, -s.length);
  return [cat, norm(name)];
}
function exactNew(k) {
  const p = k.split('.');
  if (p.length !== 3) return null; // only base name keys, not .desc/.tip
  return [p[0], norm(p[2])];
}
const oldEn = readLang(path.join(OLD, 'en_US.lang'));
const oldZh = readLang(path.join(OLD, 'zh_CN.lang'));
const idx = new Map();
for (const k of oldEn.keys()) {
  const s = splitOld(k);
  if (!s) continue;
  const key = s[0] + '|' + s[1];
  if (!idx.has(key)) idx.set(key, []);
  idx.get(key).push(k);
}
const modules = {
  machine: 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/lang',
  nuclear: 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201nuclear/lang',
  resource: 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource/lang',
  core: 'hbm1.20.1_core/hbm1201core/src/main/resources/assets/fireflytechcore/lang',
};
let changedEn = 0, changedZh = 0, addedZh = 0, legacySkipped = 0;
const samples = [];
for (const [mod, dir] of Object.entries(modules)) {
  const enPath = path.join(ROOT, dir, 'en_us.json');
  const zhPath = path.join(ROOT, dir, 'zh_cn.json');
  const en = JSON.parse(fs.readFileSync(enPath, 'utf8'));
  const zh = JSON.parse(fs.readFileSync(zhPath, 'utf8'));
  for (const k of Object.keys(en)) {
    const s = exactNew(k);
    if (s) {
      const cands = idx.get(s[0] + '|' + s[1]);
      if (cands) {
        const ok = cands[0];
        const oe = oldEn.get(ok), oz = oldZh.get(ok);
        const legacy = oe && /\(legacy\)/i.test(oe) && !/\(legacy\)/i.test(en[k]);
        if (legacy) { legacySkipped++; }
        else {
          if (oe !== undefined && en[k] !== oe) {
            if (samples.length < 25) samples.push([mod, k, en[k], oe]);
            en[k] = oe; changedEn++;
          }
          if (oz !== undefined && zh[k] !== undefined && zh[k] !== oz) {
            zh[k] = oz; changedZh++;
          }
        }
      }
    }
  }
  for (const k of Object.keys(en)) {
    if (!(k in zh)) { zh[k] = en[k]; addedZh++; }
  }
  // Keep key order: rebuild zh in en order + extra keys.
  const zhOut = {};
  for (const k of Object.keys(en)) zhOut[k] = zh[k];
  for (const k of Object.keys(zh)) if (!(k in zhOut)) zhOut[k] = zh[k];
  fs.writeFileSync(enPath, JSON.stringify(en, null, 2) + '\n', 'utf8');
  fs.writeFileSync(zhPath, JSON.stringify(zhOut, null, 2) + '\n', 'utf8');
}
console.log('changedEn=' + changedEn, 'changedZh=' + changedZh, 'addedZh=' + addedZh, 'legacySkipped=' + legacySkipped);
for (const s of samples) console.log(s.join('\t'));
