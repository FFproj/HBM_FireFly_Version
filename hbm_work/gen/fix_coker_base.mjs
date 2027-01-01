// Coker bottom layer: keep the central 3x3 and the four 5x5 corner pillars only.
// Removes the 12 non-corner ring cells at y=0 from CELLS/SOLID/RENDER.
// Run from project root: node hbm_work/gen/fix_coker_base.mjs
import fs from 'node:fs';

const FILE = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案/hbm1.20.1_machine/hbm1201machine/' +
  'src/main/java/org/ffp/hbm1201machine/common/init/SliceManifests.java';
const MACHINE = 'machine_coker';

function keep(x, y, z) {
  if (y !== 0) return true;
  if (Math.abs(x) <= 1 && Math.abs(z) <= 1) return true;      // central 3x3
  if (Math.abs(x) === 2 && Math.abs(z) === 2) return true;    // four corner pillars
  return false;
}

let source = fs.readFileSync(FILE, 'utf8');
for (const kind of ['cells', 'solid', 'render']) {
  const marker = `${kind}.put("${MACHINE}", List.of(`;
  const start = source.indexOf(marker);
  if (start < 0) throw new Error('missing ' + kind);
  const end = source.indexOf('));', start);
  const entries = [];
  for (const m of source.slice(start, end).matchAll(/new BlockPos\((-?\d+), (-?\d+), (-?\d+)\)/g)) {
    entries.push([Number(m[1]), Number(m[2]), Number(m[3])]);
  }
  const filtered = entries.filter(([x, y, z]) => keep(x, y, z));
  const body = filtered.map(([x, y, z]) => `            new BlockPos(${x}, ${y}, ${z})`).join(',\n');
  source = source.slice(0, start) + `${marker}\n${body}\n        ` + source.slice(end);
  console.log(`${kind}: ${entries.length} -> ${filtered.length}`);
}
fs.writeFileSync(FILE, source);
