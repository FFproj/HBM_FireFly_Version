const fs = require('fs');
const path = require('path');
const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const OLD = path.join(ROOT, '_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/resources/assets/hbm/lang');
const OUT = path.join(ROOT, 'hbm_work/audit/lang');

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
const norm = s => s.toLowerCase().replace(/[^a-z0-9]/g, '');
const CAT = {tile: 'block'};
function splitOld(k) {
  const parts = k.split('.');
  if (parts.length < 2) return null;
  const cat = CAT[parts[0]] || parts[0];
  let name = parts[1];
  for (const suf of ['.name', '.desc']) if (name.endsWith(suf)) name = name.slice(0, -suf.length);
  return [cat, norm(name)];
}
function splitNew(k) {
  const parts = k.split('.');
  if (parts.length < 3) return null;
  return [parts[0], norm(parts[2])];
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
let matched = 0;
const missingZh = [], asciiZh = [], diffEn = [], diffZh = [];
for (const [mod, dir] of Object.entries(modules)) {
  const en = JSON.parse(fs.readFileSync(path.join(ROOT, dir, 'en_us.json'), 'utf8'));
  const zh = JSON.parse(fs.readFileSync(path.join(ROOT, dir, 'zh_cn.json'), 'utf8'));
  for (const k of Object.keys(en)) if (!(k in zh)) missingZh.push([mod, k]);
  for (const [k, v] of Object.entries(zh)) {
    if (k in en && /[A-Za-z]/.test(v) && !/[\u4e00-\u9fff]/.test(v)) asciiZh.push([mod, k, v.slice(0, 60)]);
  }
  for (const [k, ev] of Object.entries(en)) {
    const s = splitNew(k);
    if (!s) continue;
    const cands = idx.get(s[0] + '|' + s[1]);
    if (!cands) continue;
    matched++;
    const ok = cands[0];
    const oe = oldEn.get(ok), oz = oldZh.get(ok);
    if (oe !== undefined && ev.trim() !== oe.trim()) diffEn.push([mod, k, ok, ev.slice(0, 60), oe.slice(0, 60)]);
    if (oz !== undefined && k in zh && String(zh[k]).trim() !== oz.trim()) diffZh.push([mod, k, ok, String(zh[k]).slice(0, 60), oz.slice(0, 60)]);
  }
}
const w = (name, rows) => fs.writeFileSync(path.join(OUT, name), rows.map(r => r.join('\t')).join('\n') + '\n', 'utf8');
w('missing_zh.tsv', missingZh);
w('ascii_zh.tsv', asciiZh);
w('diff_en.tsv', diffEn);
w('diff_zh.tsv', diffZh);
console.log('matched=' + matched, 'oldEn=' + oldEn.size, 'oldZh=' + oldZh.size,
  'missingZh=' + missingZh.length, 'asciiZh=' + asciiZh.length,
  'diffEn=' + diffEn.length, 'diffZh=' + diffZh.length);
