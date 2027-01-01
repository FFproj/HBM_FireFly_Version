// Diagnostic: compare MachinePorts cells / directions against SliceManifests cells.
// Reports ports outside the slice (rendered as invisible extension parts) and ports without
// direction data. Not part of the build.
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const INIT = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init');
const read = (f) => fs.readFileSync(f, 'utf8');
const key = (x, y, z) => `${x},${y},${z}`;

// ports
const ports = new Map();
for (const m of read(path.join(INIT, 'MachinePorts.java'))
  .matchAll(/m\.put\("([^"]+)",\s*List\.of\(([\s\S]*?)\)\);/g)) {
  const set = new Set();
  for (const c of m[2].matchAll(/new BlockPos\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)/g)) {
    set.add(key(+c[1], +c[2], +c[3]));
  }
  ports.set(m[1], set);
}

// directions
const dirs = new Map();
{
  const src = read(path.join(INIT, 'MachinePortDirections.java'));
  for (const m of src.matchAll(/raw\.put\("([^"]+)",\s*"([^"]*)"\);/g)) {
    const cells = new Set();
    for (const part of m[2].split(';')) {
      const [cell, d] = part.split('=');
      if (cell && d) cells.add(cell);
    }
    dirs.set(m[1], cells);
  }
}

// slice cells
const slices = new Map();
{
  const src = read(path.join(INIT, 'SliceManifests.java'));
  for (const m of src.matchAll(/cells\.put\("([^"]+)",\s*List\.of\(([\s\S]*?)\)\);/g)) {
    const set = new Set();
    for (const c of m[2].matchAll(/new BlockPos\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)/g)) {
      set.add(key(+c[1], +c[2], +c[3]));
    }
    slices.set(m[1], set);
  }
}

const rows = [];
let totalPorts = 0, totalOutside = 0, totalNoDir = 0, machinesOutside = 0;
for (const [machine, cells] of [...ports.entries()].sort()) {
  const slice = slices.get(machine);
  if (!slice) continue; // single-block / no slice
  const outside = [...cells].filter((c) => !slice.has(c));
  const noDir = [...cells].filter((c) => !dirs.get(machine)?.has(c));
  totalPorts += cells.size;
  totalOutside += outside.length;
  totalNoDir += noDir.length;
  if (outside.length) machinesOutside++;
  if (outside.length || noDir.length) {
    rows.push(`${machine}\tports=${cells.size}\toutside=${outside.length}${outside.length ? ' [' + outside.join(' ') + ']' : ''}\tno_dir=${noDir.length}${noDir.length ? ' [' + noDir.join(' ') + ']' : ''}`);
  }
}
console.log(`machines with slice+ports=${[...ports.keys()].filter((m) => slices.has(m)).length}`);
console.log(`ports=${totalPorts} outside_slice=${totalOutside} no_direction=${totalNoDir} machines_with_outside=${machinesOutside}`);
for (const r of rows) console.log(r);
