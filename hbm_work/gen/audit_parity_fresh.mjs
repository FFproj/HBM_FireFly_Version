// Fresh old <-> port name-level parity audit (2026-12-08).
// Over-approximates the port set (all quoted id-like tokens in port java + asset file names +
// generated material items), so counts are a floor for "missing", not a ceiling.
import fs from 'fs';
import path from 'path';

const ROOT = process.cwd();
const OLD = path.join(ROOT, '_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java/com/hbm');
const PORT = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main');

const read = p => fs.readFileSync(p, 'utf8');

const oldBlocksSrc = read(path.join(OLD, 'blocks/ModBlocks.java'));
const oldItemsSrc = read(path.join(OLD, 'items/ModItems.java'));

function extractVars(src) {
  const out = new Map();
  const re = /([A-Za-z_][A-Za-z0-9_]*)\s*=\s*new\s+([A-Za-z0-9_.]+)\s*\(/g;
  let m;
  while ((m = re.exec(src))) if (!out.has(m[1])) out.set(m[1], m[2]);
  return out;
}
const oldBlockVarClass = extractVars(oldBlocksSrc);
const oldItemVarClass = extractVars(oldItemsSrc);

function reggedVars(src, fn) {
  const out = [];
  const re = new RegExp(fn + '\\s*\\(\\s*([A-Za-z_][A-Za-z0-9_]*)', 'g');
  let m;
  while ((m = re.exec(src))) out.push(m[1]);
  return [...new Set(out)];
}
const oldBlockRegs = reggedVars(oldBlocksSrc, 'GameRegistry\\.registerBlock');
const oldItemRegs = reggedVars(oldItemsSrc, 'GameRegistry\\.registerItem');

function walk(dir, filter, acc = []) {
  if (!fs.existsSync(dir)) return acc;
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) walk(p, filter, acc);
    else if (filter(p)) acc.push(p);
  }
  return acc;
}

const portJava = walk(path.join(PORT, 'java/org/ffp'), p => p.endsWith('.java'));
const portAssets = walk(path.join(PORT, 'resources/assets'),
  p => p.endsWith('.json') || p.endsWith('.png') || p.endsWith('.mcmeta'));

const portTokens = new Set();
const idRe = /"([a-z0-9_]{2,})"/g;
for (const f of portJava) {
  const src = read(f);
  let m;
  while ((m = idRe.exec(src))) portTokens.add(m[1]);
}
for (const f of portAssets) {
  const base = path.basename(f).replace(/\.(json|png|mcmeta)$/, '');
  portTokens.add(base);
  // item/block model paths also encode ids in dirs; add the parent dir segment when generic
}

// generated material items (prefix_material)
const matSrc = read(path.join(PORT, 'java/org/ffp/hbm1201resource/common/material/MaterialData.java'));
const matRe = /new MaterialInfo\("([a-z0-9_]+)"([\s\S]*?)\)\s*,\s*$/gm;
const prefixes = {
  FRAGMENT: 'fragment', DUST: 'powder', DUSTTINY: 'dust_tiny', NUGGET: 'nugget',
  WIRE: 'wire', BOLT: 'bolt', BILLET: 'billet', INGOT: 'ingot', GEM: 'gem',
  CRYSTAL: 'crystal', PLATE: 'plate', CASTPLATE: 'plate_cast',
  WELDEDPLATE: 'plate_welded', SHELL: 'shell', PIPE: 'pipe',
  DENSEWIRE: 'wire_dense', BLOCK: 'block',
};
let matCount = 0;
{
  // each MaterialInfo line: new MaterialInfo("id", ..., List.of(SHAPE, ...)),
  const lineRe = /new MaterialInfo\("([a-z0-9_]+)"[^\n]*\n?/g;
  let m;
  while ((m = lineRe.exec(matSrc))) {
    const id = m[1];
    matCount++;
    portTokens.add('block_' + id);
    const shapesPart = m[0].slice(m[0].indexOf('List.of('));
    for (const [k, v] of Object.entries(prefixes)) {
      if (new RegExp('MaterialShape\\.' + k + '\\b').test(shapesPart)) portTokens.add(v + '_' + id);
    }
  }
}

// legacy item ids
for (const f of walk(path.join(PORT, 'java/org/ffp'),
  p => /Legacy.*Data\.java$/.test(p) || /ItemData\.java$/.test(p))) {
  const src = read(f);
  let m;
  const re = /new LegacyItemInfo\("([a-z0-9_]+)"/g;
  while ((m = re.exec(src))) portTokens.add(m[1]);
}
// ore ids
for (const f of portJava.filter(p => p.endsWith('OreData.java'))) {
  const src = read(f);
  let m;
  const re = /new OreInfo\("([a-z0-9_]+)"/g;
  while ((m = re.exec(src))) portTokens.add(m[1]);
}
// machine ids
{
  const src = read(path.join(PORT, 'java/org/ffp/hbm1201machine/common/init/MachineRegistry.java'));
  let m;
  const re = /new MachineDef\("([a-z0-9_]+)"/g;
  while ((m = re.exec(src))) portTokens.add(m[1]);
}

function variants(n) {
  const out = new Set([n]);
  out.add(n.replace(/_off$/, ''));
  out.add(n.replace(/_on$/, ''));
  out.add(n.replace(/_damaged$/, ''));
  out.add(n.replace(/_destroyed$/, ''));
  out.add(n.replace(/_alt$/, ''));
  out.add(n.replace(/^block_/, ''));
  out.add('block_' + n);
  out.add(n.replace(/_stairs$/, ''));
  out.add(n.replace(/_slab$/, ''));
  out.add(n.replace(/_fluid$/, ''));
  out.add(n.replace(/^ore_/, ''));
  if (n.startsWith('bucket_')) out.add(n.slice(7) + '_bucket');
  if (n.startsWith('block_')) out.add(n.slice(6));
  return out;
}

// Old meta-multi items were split into one registry id per variant (part_generic -> part_generic_*),
// so a name also counts as covered when some port id starts with "<name>_".
function prefixMatch(n) {
  const prefixes = new Set([n, n.replace(/_off$/, ''), n.replace(/_on$/, '')]);
  for (const p of prefixes) {
    const pref = p + '_';
    for (const t of portTokens) if (t.startsWith(pref)) return true;
  }
  return false;
}

// resolve simple class name -> package through the import block of ModItems / ModBlocks
function importMap(src) {
  const map = new Map();
  let m;
  const re = /import\s+([\w.]+)\.([A-Za-z0-9_]+);/g;
  while ((m = re.exec(src))) map.set(m[2], m[1]);
  return map;
}
const itemImports = importMap(oldItemsSrc);
const blockImports = importMap(oldBlocksSrc);

function pkgOf(cls, imports) {
  if (!cls) return '';
  const simple = cls.split('.').pop();
  return imports.get(simple) || '';
}

function category(cls, imports) {
  const pkg = pkgOf(cls, imports);
  const s = pkg + '.' + cls;
  if (/weapon|sedna|gunfactory|grenade|turret/i.test(s)) return 'weapons(OUT)';
  if (/items\.bomb|nuke/i.test(s)) return 'bombs(OUT)';
  if (/items\.armor|armor/i.test(s)) return 'armor';
  if (/items\.machine|machine/i.test(s) && !/weapon/i.test(s)) return 'machine/parts';
  if (/items\.food|food|apple|conserve|drink|canteen/i.test(s)) return 'food/medical';
  if (/items\.tool|tool/i.test(s)) return 'tools';
  if (/items\.missile|missile_part|custommissile/i.test(s)) return 'missiles(OUT)';
  if (/blocks\.machine/i.test(s)) return 'machine blocks';
  if (/blocks\.bomb|test/i.test(s)) return 'bombs(OUT)';
  if (/blocks\.network|rail|fluid|gas/i.test(s)) return 'logistics/fluids';
  if (/blocks\.turret/i.test(s)) return 'weapons(OUT)';
  if (/blocks\.generic/i.test(s)) return 'deco/generic blocks';
  return 'other';
}

const missingBlocks = [];
const missingItems = [];
for (const v of oldBlockRegs) {
  const cls = oldBlockVarClass.get(v) || '';
  let hit = false;
  for (const cand of variants(v)) if (portTokens.has(cand)) { hit = true; break; }
  if (!hit && prefixMatch(v)) hit = true;
  if (!hit) missingBlocks.push([v, cls, category(cls, blockImports)]);
}
for (const v of oldItemRegs) {
  const cls = oldItemVarClass.get(v) || '';
  let hit = false;
  for (const cand of variants(v)) if (portTokens.has(cand)) { hit = true; break; }
  if (!hit && prefixMatch(v)) hit = true;
  if (!hit) missingItems.push([v, cls, category(cls, itemImports)]);
}

const group = list => {
  const g = {};
  for (const [, , c] of list) g[c] = (g[c] || 0) + 1;
  return g;
};

console.log('OLD registered blocks:', oldBlockRegs.length, '| fields:', oldBlockVarClass.size);
console.log('OLD registered items :', oldItemRegs.length, '| fields:', oldItemVarClass.size);
console.log('PORT tokens:', portTokens.size, '| MaterialData rows:', matCount);
console.log('MISSING blocks:', missingBlocks.length, group(missingBlocks));
console.log('MISSING items :', missingItems.length, group(missingItems));

fs.writeFileSync(path.join(ROOT, 'hbm_work/audit/parity/missing_blocks_20261208.tsv'),
  missingBlocks.map(a => a.join('\t')).join('\n'));
fs.writeFileSync(path.join(ROOT, 'hbm_work/audit/parity/missing_items_20261208.tsv'),
  missingItems.map(a => a.join('\t')).join('\n'));
