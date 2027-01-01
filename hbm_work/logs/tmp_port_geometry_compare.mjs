// Diagnostic: are port cells covered by the slice's visible render cells / solid cells?
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const INIT = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init');
const read = (f) => fs.readFileSync(f, 'utf8');
const key = (x, y, z) => `${x},${y},${z}`;

function parsePut(src, listName) {
  const out = new Map();
  const re = new RegExp(`${listName}\\.put\\("([^"]+)",\\s*List\\.of\\(([\\s\\S]*?)\\)\\);`, 'g');
  for (const m of src.matchAll(re)) {
    const set = new Set();
    for (const c of m[2].matchAll(/new BlockPos\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)/g)) {
      set.add(key(+c[1], +c[2], +c[3]));
    }
    out.set(m[1], set);
  }
  return out;
}

const ports = new Map();
for (const m of read(path.join(INIT, 'MachinePorts.java'))
  .matchAll(/m\.put\("([^"]+)",\s*List\.of\(([\s\S]*?)\)\);/g)) {
  const set = new Set();
  for (const c of m[2].matchAll(/new BlockPos\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)/g)) {
    set.add(key(+c[1], +c[2], +c[3]));
  }
  ports.set(m[1], set);
}

const sliceSrc = read(path.join(INIT, 'SliceManifests.java'));
const cells = parsePut(sliceSrc, 'cells');
const solid = parsePut(sliceSrc, 'solid');
const render = parsePut(sliceSrc, 'render');

let notSolid = 0, notRender = 0, total = 0;
const rows = [];
for (const [machine, portCells] of [...ports.entries()].sort()) {
  const c = cells.get(machine);
  if (!c) continue;
  const s = solid.get(machine) ?? new Set();
  const r = render.get(machine) ?? new Set();
  const missingSolid = [...portCells].filter((p) => c.has(p) && !s.has(p));
  const missingRender = [...portCells].filter((p) => c.has(p) && !r.has(p));
  total += portCells.size;
  notSolid += missingSolid.length;
  notRender += missingRender.length;
  if (missingSolid.length || missingRender.length) {
    rows.push(`${machine}\tports=${portCells.size}\tnot_solid=${missingSolid.length}`
      + `${missingSolid.length ? ' [' + missingSolid.join(' ') + ']' : ''}`
      + `\tnot_render=${missingRender.length}`
      + `${missingRender.length ? ' [' + missingRender.join(' ') + ']' : ''}`);
  }
}
console.log(`port cells with slice=${total} not_in_solid=${notSolid} not_in_render=${notRender}`);
for (const row of rows) console.log(row);
