// Static asset audit for the HBM port.
// Checks JSON validity, blockstate->model refs, model->parent refs,
// model->texture refs, and blockstate coverage for registered blocks.
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(process.argv[2] ?? '.');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources');
const NAMESPACES = ['hbm1201machine', 'hbm1201nuclear', 'hbm1201resource'];
const issues = [];
const stats = { json: 0, badJson: 0, blockstates: 0, models: 0, texturesRefs: 0, loot: 0 };

function walk(dir, out = []) {
  if (!fs.existsSync(dir)) return out;
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) walk(p, out);
    else out.push(p);
  }
  return out;
}
const norm = (p) => p.replaceAll('\\', '/');
const rel = (p) => norm(path.relative(RES, p));

// ---------- 1. JSON validity ----------
const allJson = [];
for (const p of walk(RES)) {
  if (!p.endsWith('.json')) continue;
  allJson.push(p);
  stats.json++;
  try { JSON.parse(fs.readFileSync(p, 'utf8')); }
  catch (e) { stats.badJson++; issues.push({ sev: 'FATAL', kind: 'bad-json', file: rel(p), msg: e.message }); }
}

// ---------- index of asset files ----------
const assetRoot = (ns) => path.join(RES, 'assets', ns);
const fileSet = new Set();
for (const ns of NAMESPACES) for (const p of walk(assetRoot(ns))) fileSet.add(rel(p));

const modelPath = (id) => {
  const [ns, name] = id.includes(':') ? id.split(':') : ['minecraft', id];
  return `assets/${ns}/models/${name}.json`;
};
const texturePath = (id) => {
  const [ns, name] = id.includes(':') ? id.split(':') : ['minecraft', id];
  return `assets/${ns}/textures/${name}.png`;
};
const existsAsset = (p) => fileSet.has(p) || p.startsWith('assets/minecraft/');
// Textures/items owned by other mods (Forge, the core mod) are not ours to ship.
const isExternal = (id) => {
  const [ns] = id.includes(':') ? id.split(':') : ['minecraft'];
  return !NAMESPACES.includes(ns);
};

const modelCache = new Map();
function readModel(id) {
  if (modelCache.has(id)) return modelCache.get(id);
  const p = path.join(RES, modelPath(id));
  let m = null;
  if (fs.existsSync(p)) { try { m = JSON.parse(fs.readFileSync(p, 'utf8')); } catch { m = null; } }
  modelCache.set(id, m);
  return m;
}

// ---------- 2. blockstates ----------
const blockstates = new Map(); // id -> file rel
for (const ns of NAMESPACES) {
  const dir = path.join(RES, 'assets', ns, 'blockstates');
  for (const f of walk(dir)) {
    if (!f.endsWith('.json')) continue;
    stats.blockstates++;
    const id = `${ns}:${path.basename(f, '.json')}`;
    blockstates.set(id, rel(f));
    const bs = JSON.parse(fs.readFileSync(f, 'utf8'));
    const refs = new Set();
    if (bs.variants) for (const v of Object.values(bs.variants)) {
      (Array.isArray(v) ? v : [v]).forEach((x) => x.model && refs.add(x.model));
    }
    if (bs.multipart) for (const part of bs.multipart) {
      const arr = Array.isArray(part.apply) ? part.apply : [part.apply];
      arr.forEach((x) => x.model && refs.add(x.model));
    }
    for (const ref of refs) {
      const full = ref.includes(':') ? ref : `${ns}:${ref}`;
      const m = readModel(full);
      if (!m) { issues.push({ sev: 'ERROR', kind: 'missing-model', file: rel(f), msg: `blockstate->${full}` }); continue; }
      const pidBs = m.parent?.includes(':') ? m.parent : `minecraft:${m.parent}`;
      if (m.parent && !pidBs.startsWith('minecraft:') && !m.parent.startsWith('builtin/') && !readModel(pidBs)) {
        issues.push({ sev: 'ERROR', kind: 'missing-parent', file: rel(f), msg: `${full} parent ${m.parent}` });
      }
      const texs = m.textures ?? {};
      for (const [k, tv] of Object.entries(texs)) {
        const tid = tv.startsWith('#') ? (texs[tv.slice(1)] ?? tv) : tv;
        if (tid.startsWith('#')) { issues.push({ sev: 'ERROR', kind: 'unresolved-var', file: rel(f), msg: `${full} ${k}=${tid}` }); continue; }
        stats.texturesRefs++;
        if (!isExternal(tid) && !existsAsset(texturePath(tid))) {
          issues.push({ sev: 'ERROR', kind: 'missing-texture', file: rel(f), msg: `${full} ${k}=${tid}` });
        }
      }
    }
  }
}

// ---------- 3. all block/item models: texture + parent refs ----------
for (const ns of NAMESPACES) {
  const dir = path.join(RES, 'assets', ns, 'models');
  for (const f of walk(dir)) {
    if (!f.endsWith('.json')) continue;
    stats.models++;
    let m; try { m = JSON.parse(fs.readFileSync(f, 'utf8')); } catch { continue; }
    const mid = `${ns}:${norm(path.relative(path.join(assetRoot(ns), 'models'), f)).replace(/\.json$/, '')}`;
    if (m.parent && !m.parent.startsWith('builtin/')) {
      const pid = m.parent.includes(':') ? m.parent : `minecraft:${m.parent}`;
      if (!pid.startsWith('minecraft:') && !readModel(pid)) issues.push({ sev: 'ERROR', kind: 'missing-parent', file: rel(f), msg: `${mid} parent ${m.parent}` });
    }
    const texs = m.textures ?? {};
    for (const [k, tv] of Object.entries(texs)) {
      if (tv.startsWith('#')) continue;
      stats.texturesRefs++;
      if (!isExternal(tv) && !existsAsset(texturePath(tv))) issues.push({ sev: 'ERROR', kind: 'missing-texture', file: rel(f), msg: `${mid} ${k}=${tv}` });
    }
  }
}

// ---------- 4. loot tables ----------
const lootDir = (ns) => path.join(RES, 'data', ns, 'loot_tables');
for (const ns of NAMESPACES) {
  for (const f of walk(lootDir(ns))) {
    if (!f.endsWith('.json')) continue;
    stats.loot++;
    let t; try { t = JSON.parse(fs.readFileSync(f, 'utf8')); } catch { continue; }
    if (t.type === 'minecraft:block' && (!t.pools || t.pools.length === 0)) {
      issues.push({ sev: 'WARN', kind: 'empty-loot', file: rel(f), msg: 'block loot has no pools' });
    }
  }
}

// ---------- 5. blockstate <-> item model coverage ----------
// Only flag a missing item model when the id is also registered as an item in ModItems;
// otherwise it is a hidden/technical block (fluid source, structure part, ...).
const JAVA = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/java');
const registeredItems = new Set();
for (const ns of NAMESPACES) {
  const modDir = ns === 'hbm1201machine' ? 'org/ffp/hbm1201machine'
    : ns === 'hbm1201nuclear' ? 'org/ffp/hbm1201nuclear' : 'org/ffp/hbm1201resource';
  const file = path.join(JAVA, modDir, 'common/init/ModItems.java');
  if (!fs.existsSync(file)) continue;
  const src = fs.readFileSync(file, 'utf8');
  for (const m of src.matchAll(/ITEMS\.register\(\s*"([a-z0-9_]+)"/g)) registeredItems.add(`${ns}:${m[1]}`);
  for (const m of src.matchAll(/registerSpecialFood\(\s*"([a-z0-9_]+)"/g)) registeredItems.add(`${ns}:${m[1]}`);
}
for (const [id, bsFile] of blockstates) {
  const [ns, name] = id.split(':');
  const itemModel = `assets/${ns}/models/item/${name}.json`;
  if (!fileSet.has(itemModel) && registeredItems.has(id)) {
    issues.push({ sev: 'WARN', kind: 'missing-item-model', file: bsFile, msg: id });
  }
}
// item models whose blockstate is missing (block item without blockstate)
for (const ns of NAMESPACES) {
  const dir = path.join(RES, 'assets', ns, 'models', 'item');
  for (const f of walk(dir)) {
    if (!f.endsWith('.json')) continue;
    const name = path.basename(f, '.json');
    const id = `${ns}:${name}`;
    let m; try { m = JSON.parse(fs.readFileSync(f, 'utf8')); } catch { continue; }
    const isBlockItem = typeof m.parent === 'string' && m.parent.includes(':block/');
    if (isBlockItem && !blockstates.has(id) && !blockstates.has(m.parent.replace(':block/', ':') /*unlikely*/)) {
      // If the parent model is a block model, a blockstate should exist.
      const parentBlock = m.parent.includes(':') ? m.parent.split(':')[0] : ns;
      issues.push({ sev: 'WARN', kind: 'item-without-blockstate', file: rel(f), msg: `${id} parent ${m.parent} (block ${parentBlock})` });
    }
  }
}

// ---------- reviewed allowlist ----------
// Entries in hbm_work/gen/asset_allowlist.txt are intentional and reported separately.
// Format: "<kind> <file>" or "<file>"; "#" starts a comment.
const allowPath = path.join(ROOT, 'hbm_work/gen/asset_allowlist.txt');
const allow = new Set();
if (fs.existsSync(allowPath)) {
  for (const line of fs.readFileSync(allowPath, 'utf8').split(/\r?\n/)) {
    const t = line.trim();
    if (t && !t.startsWith('#')) allow.add(t);
  }
}
const isAllowed = (i) => allow.has(i.file) || allow.has(`${i.kind} ${i.file}`);
const reviewed = issues.filter(isAllowed).length;
const kept = issues.filter((i) => !isAllowed(i));
issues.length = 0;
issues.push(...kept);

// ---------- report ----------
const byKind = {};
for (const i of issues) byKind[i.kind] = (byKind[i.kind] ?? 0) + 1;
console.log(`stats: json=${stats.json} bad=${stats.badJson} blockstates=${stats.blockstates} models=${stats.models} texRefs=${stats.texturesRefs} loot=${stats.loot}`);
console.log(`issues: ${issues.length} reviewed: ${reviewed}`);
for (const [k, n] of Object.entries(byKind).sort((a, b) => b[1] - a[1])) console.log(`  ${k}: ${n}`);
const out = path.join(ROOT, 'hbm_work/acceptance/asset_audit.json');
fs.mkdirSync(path.dirname(out), { recursive: true });
fs.writeFileSync(out, JSON.stringify(issues, null, 2));
console.log(`report: ${out}`);
process.exit(issues.some((i) => i.sev === 'FATAL' || i.sev === 'ERROR') ? 1 : 0);
