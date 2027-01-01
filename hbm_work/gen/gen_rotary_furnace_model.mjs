#!/usr/bin/env node
// Port the old rotary furnace TESR model into the port's canonical SOUTH frame.
//
//   node hbm_work/gen/gen_rotary_furnace_model.mjs
//
// Old RenderRotaryFurnace translates (x+0.5, y, z+0.5) and rotates 270 deg around Y for a
// south-facing machine, so the canonical model is R(-90) * p + (0.5, 0.5, 0.5):
//   x' = -z + 0.5, y' = y, z' = x + 0.5
// The script rewrites the OBJ with that transform, injects `usemtl hbm`, writes the MTL and
// prints the integer cells that the geometry actually touches (used for the render list).
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const SRC = path.join(ROOT, 'hbm_work/audit/jarclasses/assets/hbm/models/machines/rotary_furnace.obj');
const ASSETS = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const OUT_OBJ = path.join(ASSETS, 'models/machines/machine_rotary_furnace.obj');
const OUT_MTL = path.join(ASSETS, 'models/machines/machine_rotary_furnace.mtl');
const OUT_ITEM = path.join(ASSETS, 'models/machines/items/machine_rotary_furnace.obj');
const ITEM_SHIFT = [-0.5, 0, -3.5];

const tx = (x, y, z) => [-z + 0.5, y, x + 0.5];

const lines = fs.readFileSync(SRC, 'utf8').split(/\r?\n/);
const out = [
  '# Rotary Furnace, canonical SOUTH frame (old RenderRotaryFurnace 270deg Y + 0.5 offset)',
  'mtllib machine_rotary_furnace.mtl',
];
const cells = new Set();
let group = 'Furnace';

function touch(x, y, z) {
  const r = tx(x, y, z);
  const cx = Math.floor(r[0]);
  const cy = Math.floor(r[1]);
  const cz = Math.floor(r[2]);
  cells.add(`${cx},${cy},${cz}`);
}

for (const raw of lines) {
  const line = raw.trim();
  if (!line || line.startsWith('#')) continue;
  const p = line.split(/\s+/);
  if (p[0] === 'o' || p[0] === 'g') {
    group = p[1];
    out.push(`o ${group}`, 'usemtl hbm');
  } else if (p[0] === 'v') {
    const [x, y, z] = [+p[1], +p[2], +p[3]];
    const r = tx(x, y, z);
    out.push(`v ${r[0].toFixed(6)} ${r[1].toFixed(6)} ${r[2].toFixed(6)}`);
    touch(x, y, z);
  } else if (p[0] === 'vt') {
    out.push(line);
  } else if (p[0] === 'vn') {
    const [x, y, z] = [+p[1], +p[2], +p[3]];
    // 270 deg Y rotation on normals: (x, z) -> (-z, x)
    out.push(`vn ${(-z).toFixed(6)} ${y.toFixed(6)} ${x.toFixed(6)}`);
  } else if (p[0] === 'f') {
    out.push(line);
  } else if (p[0] === 'mtllib' || p[0] === 'usemtl' || p[0] === 's') {
    // dropped: the port injects its own single material
  }
}
fs.writeFileSync(OUT_OBJ, out.join('\n') + '\n');
fs.writeFileSync(OUT_ITEM, out.map(line => {
  if (!line.startsWith('v ')) return line;
  const p = line.split(/\s+/);
  return `v ${(+p[1] + ITEM_SHIFT[0]).toFixed(6)} ${(+p[2] + ITEM_SHIFT[1]).toFixed(6)} ${(+p[3] + ITEM_SHIFT[2]).toFixed(6)}`;
}).join('\n') + '\n');
fs.writeFileSync(OUT_MTL, 'newmtl hbm\nmap_Kd hbm1201machine:block/machine_rotary_furnace\n');

const pts = [...cells].map(s => s.split(',').map(Number));
const mn = [0, 1, 2].map(i => Math.min(...pts.map(p => p[i])));
const mx = [0, 1, 2].map(i => Math.max(...pts.map(p => p[i])));
console.log(`wrote ${OUT_OBJ}`);
console.log(`render cells n=${cells.size} min=${mn} max=${mx}`);
fs.writeFileSync(path.join(ROOT, 'hbm_work/gen/rotary_furnace_cells.txt'),
  [...cells].sort().join('\n') + '\n');
