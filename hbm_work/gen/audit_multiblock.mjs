#!/usr/bin/env node
// Multiblock / slice manifest data audit (static).
//   node hbm_work/gen/audit_multiblock.mjs
// Checks: manifest consistency, RENDER->OBJ/MTL coverage, origin cell, master/part model
// loader + render settings, explicit ports -> CELLS, ports -> direction coverage.
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine');
const SRC = path.join(MACH, 'src/main/java/org/ffp/hbm1201machine/common/init');
const RES = path.join(MACH, 'src/main/resources/assets/hbm1201machine');
const slicesDir = path.join(RES, 'models/machines/slices');
const blockModels = path.join(RES, 'models/block');

const manifests = fs.readFileSync(path.join(SRC, 'SliceManifests.java'), 'utf8');
const portsSrc = fs.readFileSync(path.join(SRC, 'MachinePorts.java'), 'utf8');
const dirsSrc = fs.readFileSync(path.join(SRC, 'MachinePortDirections.java'), 'utf8');

function list(kind, name) {
  const key = `${kind}.put("${name}", List.of(`;
  const i = manifests.indexOf(key);
  if (i < 0) return null;
  const start = i + key.length, end = manifests.indexOf('));', start);
  return [...manifests.slice(start, end).matchAll(/new BlockPos\((-?\d+), (-?\d+), (-?\d+)\)/g)]
    .map(m => `${m[1]},${m[2]},${m[3]}`);
}
const names = [...manifests.matchAll(/cells\.put\("([^"]+)"/g)].map(m => m[1]);
let fail = 0;
const problem = (msg) => { console.log('FAIL ' + msg); fail++; };

for (const name of names) {
  const cells = list('cells', name) ?? [];
  const solid = list('solid', name) ?? [];
  const render = list('render', name) ?? [];
  const cellSet = new Set(cells);
  if (cellSet.size !== cells.length) problem(`${name}: duplicate CELLS`);
  if (!cellSet.has('0,0,0')) problem(`${name}: origin cell missing`);
  for (const [kind, listArr] of [['solid', solid], ['render', render]]) {
    for (const c of listArr) if (!cellSet.has(c)) problem(`${name}: ${kind} cell ${c} not in CELLS`);
  }
  const renderSet = new Set(render);
  const masterModelPath = path.join(blockModels, name + '.json');
  const partModelPath = path.join(blockModels, `machine_part_${name}.json`);
  if (!fs.existsSync(masterModelPath)) { problem(`${name}: master model missing`); continue; }
  if (!fs.existsSync(partModelPath)) problem(`${name}: part model missing`);
  const master = JSON.parse(fs.readFileSync(masterModelPath, 'utf8'));
  const part = fs.existsSync(partModelPath) ? JSON.parse(fs.readFileSync(partModelPath, 'utf8')) : null;
  const wantsSlice = render.length > 0;
  // R1 migrated slice masters to the unified static_machine loader with mode=slice; accept both
  // the old dedicated slice loader and the unified loader (mode is the source of truth).
  const masterSlice = /hbm1201machine:slice|fireflytechcore:slice/.test(master.loader || '')
    || (master.loader === 'fireflytechcore:static_machine'
        && String(master.mode || '').toLowerCase() === 'slice');
  // R5-0: a whole-model master may deliberately replace per-cell slices; the part model is then
  // a textures-only/invisible stub (same pattern as press). Accept that combination.
  const wholeMaster = master.loader === 'fireflytechcore:static_machine'
    && String(master.mode || '').toLowerCase() === 'whole';
  const partInvisible = part != null && !part.loader && !part.elements
    && !part.parent && !part.model;
  const wholeRendered = wholeMaster && partInvisible;
  if (wantsSlice !== masterSlice && !wholeRendered) {
    problem(`${name}: master loader mismatch (render=${render.length})`);
  }
  // Slice models use machine textures with alpha=0 padding; without a non-solid render type the
  // transparent pixels render opaque/black (see 分析/07, 119).
  if (masterSlice && !master.render_type) problem(`${name}: slice model without render_type`);
  // Footprint-driven machines render the whole OBJ from the master; their part model is unused.
  if (part && wantsSlice && !wholeRendered) {
    if ((master.render_type ?? '') !== (part.render_type ?? ''))
      problem(`${name}: render_type master/part differ`);
    if (master.ambientocclusion !== part.ambientocclusion)
      problem(`${name}: ambientocclusion master/part differ`);
    if (master.flip_v !== part.flip_v)
      problem(`${name}: flip_v master/part differ`);
    if (master.emissive_ambient !== part.emissive_ambient)
      problem(`${name}: emissive_ambient master/part differ`);
  }
  if (!wantsSlice) continue;
  const dir = path.join(slicesDir, name);
  if (!fs.existsSync(path.join(dir, 'shared.mtl'))) problem(`${name}: shared.mtl missing`);
  for (const c of renderSet) {
    const obj = path.join(dir, c.replace(/,/g, '_') + '.obj');
    if (!fs.existsSync(obj)) problem(`${name}: RENDER cell ${c} has no OBJ`);
  }
}

const portMap = new Map();
for (const m of portsSrc.matchAll(/m\.put\("([^"]+)", List\.of\(([\s\S]*?)\)\);/g)) {
  portMap.set(m[1], new Set([...m[2].matchAll(/new BlockPos\((-?\d+), (-?\d+), (-?\d+)\)/g)]
    .map(x => `${x[1]},${x[2]},${x[3]}`)));
}
const dirMap = new Map();
for (const m of dirsSrc.matchAll(/raw\.put\("([^"]+)", "([^"]*)"\)/g)) {
  const set = new Set();
  for (const part of m[2].split(';')) if (part.trim()) set.add(part.split('=')[0]);
  dirMap.set(m[1], set);
}
for (const [name, portCells] of portMap) {
  const cells = list('cells', name);
  if (cells) {
    const set = new Set(cells);
    const nums = cells.map((c) => c.split(',').map(Number));
    const minX = Math.min(...nums.map((n) => n[0]));
    const maxX = Math.max(...nums.map((n) => n[0]));
    const minY = Math.min(...nums.map((n) => n[1]));
    const maxY = Math.max(...nums.map((n) => n[1]));
    const minZ = Math.min(...nums.map((n) => n[2]));
    const maxZ = Math.max(...nums.map((n) => n[2]));
    for (const p of portCells) {
      if (set.has(p)) continue;
      // Outside-slice ports are deliberate old makeExtra cells (Phase 4b): they must sit
      // adjacent to the slice bounding box, not arbitrary far away.
      const [x, y, z] = p.split(',').map(Number);
      const adjacent = x >= minX - 1 && x <= maxX + 1
        && z >= minZ - 1 && z <= maxZ + 1
        && y >= minY && y <= maxY + 1;
      if (adjacent) console.log(`WARN ${name}: extension port ${p} outside CELLS`);
      else problem(`${name}: port ${p} far outside CELLS`);
    }
  }
  const dirs = dirMap.get(name);
  if (!dirs) { console.log(`WARN ${name}: ports without any direction entry`); continue; }
  for (const p of portCells) if (!dirs.has(p)) problem(`${name}: port ${p} has no direction entry`);
}

// Bounding sliced machines: every solid cell must have an explicit PER_CELL entry (an empty
// List.of() is fine and means "no collision"), otherwise cellShape's empty fallback is ambiguous.
const bounding = fs.readFileSync(path.join(SRC, 'MachineBounding.java'), 'utf8');
for (const name of ['machine_ore_slopper', 'machine_flare']) {
  const keys = new Set([...bounding.matchAll(
    new RegExp(`m_${name}\\.put\\(new BlockPos\\((-?\\d+), (-?\\d+), (-?\\d+)\\)`, 'g'))]
    .map(m => `${m[1]},${m[2]},${m[3]}`));
  for (const cell of list('solid', name) ?? []) {
    if (!keys.has(cell)) problem(`${name}: solid cell ${cell} has no PER_CELL entry`);
  }
}

console.log(`machines=${names.length} ports=${portMap.size} directions=${dirMap.size} FAIL=${fail}`);
process.exit(fail === 0 ? 0 : 1);
