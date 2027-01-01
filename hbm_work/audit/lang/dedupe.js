const fs = require('fs');
const path = require('path');
const cp = require('child_process');
const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const MOD = {
  hbm1201machine: 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/lang',
  hbm1201nuclear: 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201nuclear/lang',
  hbm1201resource: 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource/lang',
  fireflytechcore: 'hbm1.20.1_core/hbm1201core/src/main/resources/assets/fireflytechcore/lang',
};
const dups = fs.readFileSync(path.join(ROOT, 'hbm_work/audit/duplicate_names.tsv'), 'utf8')
  .trim().split('\n').filter(Boolean).map(l => l.split('\t'));
const cache = new Map();
function load(mod, lang, head) {
  const rel = MOD[mod] + '/' + lang + '.json';
  const ck = rel + '|' + head;
  if (cache.has(ck)) return cache.get(ck);
  let o;
  if (head) o = JSON.parse(cp.execFileSync('git', ['show', 'HEAD:' + rel], {cwd: ROOT, encoding: 'utf8'}));
  else o = JSON.parse(fs.readFileSync(path.join(ROOT, rel), 'utf8'));
  cache.set(ck, o);
  return o;
}
const dirty = new Map();
let changes = 0;
for (const [lang, kind, ns, name, ids] of dups) {
  const list = ids.split(/\s+/).filter(Boolean);
  for (let i = 1; i < list.length; i++) {
    let mod, key;
    if (kind === 'cross') {
      const [n, id] = list[i].split(':');
      mod = n; key = 'item.' + n + '.' + id;
    } else {
      mod = ns; key = 'item.' + ns + '.' + list[i];
    }
    if (!MOD[mod]) continue;
    const cur = load(mod, lang, false);
    const head = load(mod, lang, true);
    if (key in cur && key in head && cur[key] !== head[key]) {
      cur[key] = head[key];
      dirty.set(mod + '|' + lang, cur);
      changes++;
    }
  }
}
for (const [k, obj] of dirty) {
  const [mod, lang] = k.split('|');
  fs.writeFileSync(path.join(ROOT, MOD[mod], lang + '.json'), JSON.stringify(obj, null, 2) + '\n', 'utf8');
}
console.log('restored=' + changes, 'files=' + dirty.size);
