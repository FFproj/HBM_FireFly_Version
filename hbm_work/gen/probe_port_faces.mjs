#!/usr/bin/env node
// probe_port_faces.mjs — for the given machines, list which faces of each port cell lie on the
// OBJ skin (triangle vertices on the cell's face plane, inside the face rectangle).
// Usage: node hbm_work/gen/probe_port_faces.mjs machine_a machine_b
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine');
const JAVA = path.join(MACH, 'src/main/java/org/ffp/hbm1201machine/common/init');
const ASSETS = path.join(MACH, 'src/main/resources/assets/hbm1201machine/models/machines');
const read = (f) => (fs.existsSync(f) ? fs.readFileSync(f, 'utf8') : '');
const EPS = 1e-4;

const ports = new Map();
for (const m of read(path.join(JAVA, 'MachinePorts.java'))
  .matchAll(/m\.put\("([^"]+)",\s*List\.of\(([\s\S]*?)\)\);/g)) {
  ports.set(m[1], [...m[2].matchAll(/new BlockPos\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)/g)]
    .map((c) => [+c[1], +c[2], +c[3]]));
}
const dirs = new Map();
for (const m of read(path.join(JAVA, 'MachinePortDirections.java'))
  .matchAll(/raw\.put\("([^"]+)",\s*"([^"]*)"\)/g)) {
  const map = new Map();
  for (const part of m[2].split(';').filter(Boolean)) {
    const [cell, list] = part.split('=');
    map.set(cell, (list ?? '').split('+').filter(Boolean));
  }
  dirs.set(m[1], map);
}

function obj(file) {
  const verts = [];
  const tris = [];
  for (const line of read(file).split(/\r?\n/)) {
    if (line.startsWith('v ')) {
      const [, x, y, z] = line.trim().split(/\s+/).map(Number);
      verts.push([x, y, z]);
    } else if (line.startsWith('f ')) {
      const idx = line.trim().split(/\s+/).slice(1).map((t) => parseInt(t.split('/')[0], 10));
      for (let i = 1; i < idx.length - 1; i++) {
        const a = verts[idx[0] - 1], b = verts[idx[i] - 1], c = verts[idx[i + 1] - 1];
        if (a && b && c) tris.push([a, b, c]);
      }
    }
  }
  return { verts, tris };
}

/**
 * Faces of the cell whose plane is crossed by an axis-aligned triangle overlapping the face
 * rectangle. Counts triangle area, so a wall spanning several cells is detected in each cell.
 */
function skinFaces(tris, [x, y, z]) {
  const hits = new Map();
  const rects = [
    ['WEST', 0, x, 2, z, 1, y], ['EAST', 0, x + 1, 2, z, 1, y],
    ['DOWN', 1, y, 0, x, 2, z], ['UP', 1, y + 1, 0, x, 2, z],
    ['NORTH', 2, z, 0, x, 1, y], ['SOUTH', 2, z + 1, 0, x, 1, y],
  ];
  for (const tri of tris) {
    const [p, q, r] = tri;
    const u = [q[0] - p[0], q[1] - p[1], q[2] - p[2]];
    const v = [r[0] - p[0], r[1] - p[1], r[2] - p[2]];
    const n = [u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0]];
    const len = Math.hypot(...n);
    if (len < 1e-9) continue;
    const axis = n.map((c) => Math.abs(c / len)).findIndex((c) => c > 1 - 1e-4);
    if (axis < 0) continue; // not axis-aligned
    const lo = [0, 1, 2].filter((i) => i !== axis);
    const min = [Math.min(...tri.map((pt) => pt[lo[0]])), Math.min(...tri.map((pt) => pt[lo[1]]))];
    const max = [Math.max(...tri.map((pt) => pt[lo[0]])), Math.max(...tri.map((pt) => pt[lo[1]]))];
    for (const [name, ax, plane, a1, lo1, a2, lo2] of rects) {
      if (ax !== axis) continue;
      if (Math.abs(p[axis] - plane) > EPS) continue; // whole triangle sits on the plane
      const i1 = lo.indexOf(a1), i2 = lo.indexOf(a2);
      if (max[i1] <= lo1 + EPS || min[i1] >= lo1 + 1 - EPS) continue;
      if (max[i2] <= lo2 + EPS || min[i2] >= lo2 + 1 - EPS) continue;
      hits.set(name, (hits.get(name) ?? 0) + 1);
    }
  }
  return [...hits.entries()].sort().map(([f, n]) => `${f}:${n}`);
}

for (const arg of process.argv.slice(2)) {
  // "machine" or "machine@x,y,z;x,y,z" to probe arbitrary candidate cells
  const [machine, extra] = arg.split('@');
  const cells = extra
    ? extra.split(';').filter(Boolean).map((s) => s.split(',').map(Number))
    : ports.get(machine) ?? [];
  const { verts, tris } = obj(path.join(ASSETS, `${machine}.obj`));
  console.log(`\n== ${machine} (${cells.length} ports, ${verts.length} verts, ${tris.length} tris)`);
  for (const cell of cells) {
    const key = `${cell[0]},${cell[1]},${cell[2]}`;
    const list = dirs.get(machine)?.get(key) ?? [];
    const faces = skinFaces(tris, cell);
    const dirOk = list.length ? faces.some((f) => f.startsWith(list[0])) : null;
    console.log(`  ${key.padEnd(10)} dir=${(list.join('+') || '-').padEnd(6)} ` +
      `skin=[${faces.join(' ')}] ${dirOk === false ? '<-- DIR NOT ON SKIN' : ''}`);
  }
}
