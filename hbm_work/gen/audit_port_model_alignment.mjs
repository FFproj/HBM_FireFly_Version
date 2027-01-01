#!/usr/bin/env node
// audit_port_model_alignment.mjs — compare every explicit port cell against the machine's OBJ
// geometry and slice manifest (plan 192 P1-1, report 分析/194).
//
// For each (machine, port cell, direction) it reports:
//   in_slice   cell is part of the slice manifest (a real machine cell)
//   in_bbox    cell is inside the model bounding box
//   tris       triangle centroids inside the cell (0 = the cell is empty air)
//   attach_*   same checks for P+d, the cell a cable/pipe must occupy
// and flags the useful diagnoses:
//   BURIED     the port cell is inside the model and has geometry -> overlay box is hidden
//              inside the body
//   FLOATING   the cell is outside the model bbox -> overlay box floats next to the machine
//   ATTACH_IN  P+d is inside the model bbox -> nothing can be placed / hint points into the body
//   NO_DIR     the cell has no direction table entry (overlay draws the box only)
//   NO_MODEL   the machine has no OBJ to compare against
//
// Output: hbm_work/audit/port_model_alignment.tsv (one row per port cell)
//         + a per-machine summary on stdout. Exit code is always 0: this is a report, not a gate.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine');
const JAVA = path.join(MACH, 'src/main/java/org/ffp/hbm1201machine/common/init');
const ASSETS = path.join(MACH, 'src/main/resources/assets/hbm1201machine/models/machines');
const OUT = path.join(ROOT, 'hbm_work/audit/port_model_alignment.tsv');
const TYPES_TSV = path.join(ROOT, 'hbm_work/ports/old_port_types.tsv');

const read = (f) => (fs.existsSync(f) ? fs.readFileSync(f, 'utf8') : '');
const cellKey = (x, y, z) => `${x},${y},${z}`;
const DIRS = {
  DOWN: [0, -1, 0], UP: [0, 1, 0], NORTH: [0, 0, -1], SOUTH: [0, 0, 1],
  WEST: [-1, 0, 0], EAST: [1, 0, 0],
};

// ---- port tables -------------------------------------------------------------------------
const ports = new Map(); // machine -> [[x,y,z], ...]
for (const m of read(path.join(JAVA, 'MachinePorts.java'))
  .matchAll(/m\.put\("([^"]+)",\s*List\.of\(([\s\S]*?)\)\);/g)) {
  ports.set(m[1], [...m[2].matchAll(/new BlockPos\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)/g)]
    .map((c) => [+c[1], +c[2], +c[3]]));
}

const dirs = new Map(); // machine -> cellKey -> [dir, ...]
for (const m of read(path.join(JAVA, 'MachinePortDirections.java'))
  .matchAll(/raw\.put\("([^"]+)",\s*"([^"]*)"\)/g)) {
  const map = new Map();
  for (const part of m[2].split(';').filter(Boolean)) {
    const [cell, list] = part.split('=');
    map.set(cell, (list ?? '').split('+').filter(Boolean));
  }
  dirs.set(m[1], map);
}

const types = new Map(); // machine -> cellKey -> type
for (const line of read(TYPES_TSV).trim().split(/\r?\n/).slice(1)) {
  if (!line.trim()) continue;
  const [machine, cell, type] = line.split('\t');
  if (!types.has(machine)) types.set(machine, new Map());
  types.get(machine).set(cell, type);
}

// ---- slice manifests ---------------------------------------------------------------------
// cells.put/solid.put/render.put("machine", List.of(new BlockPos(...), ...));
const slices = new Map(); // machine -> map kind -> Set(cellKey)
for (const kind of ['cells', 'solid', 'render']) {
  const re = new RegExp(`${kind}\\.put\\("([^"]+)",\\s*List\\.of\\(([\\s\\S]*?)\\)\\);`, 'g');
  for (const m of read(path.join(JAVA, 'SliceManifests.java')).matchAll(re)) {
    if (!slices.has(m[1])) slices.set(m[1], new Map());
    slices.get(m[1]).set(kind, new Set([...m[2].matchAll(/new BlockPos\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)/g)]
      .map((c) => cellKey(+c[1], +c[2], +c[3]))));
  }
}

// ---- OBJ geometry ------------------------------------------------------------------------
/** Parses an OBJ into {bbox, tris: [[x,y,z] centroid, ...]} in master-local block units. */
function parseObj(file) {
  const text = read(file);
  if (!text) return null;
  const verts = [];
  const tris = [];
  const faces = [];
  const bbox = { minX: Infinity, minY: Infinity, minZ: Infinity, maxX: -Infinity, maxY: -Infinity, maxZ: -Infinity };
  for (const line of text.split(/\r?\n/)) {
    if (line.startsWith('v ')) {
      const [, x, y, z] = line.trim().split(/\s+/).map(Number);
      verts.push([x, y, z]);
      bbox.minX = Math.min(bbox.minX, x); bbox.maxX = Math.max(bbox.maxX, x);
      bbox.minY = Math.min(bbox.minY, y); bbox.maxY = Math.max(bbox.maxY, y);
      bbox.minZ = Math.min(bbox.minZ, z); bbox.maxZ = Math.max(bbox.maxZ, z);
    } else if (line.startsWith('f ')) {
      const idx = line.trim().split(/\s+/).slice(1).map((t) => parseInt(t.split('/')[0], 10));
      // Triangulate fans (quads and larger).
      for (let i = 1; i < idx.length - 1; i++) {
        const a = verts[idx[0] - 1], b = verts[idx[i] - 1], c = verts[idx[i + 1] - 1];
        if (!a || !b || !c) continue;
        tris.push([(a[0] + b[0] + c[0]) / 3, (a[1] + b[1] + c[1]) / 3, (a[2] + b[2] + c[2]) / 3]);
        faces.push([a, b, c]);
      }
    }
  }
  return tris.length ? { bbox, tris, faces } : null;
}

const EPS = 1e-4;

/**
 * Cell faces crossed by an axis-aligned triangle overlapping the face rectangle. A port whose
 * direction face is not in this list points into the machine (no surface to attach through).
 */
function skinFaces(faces, [x, y, z]) {
  const hits = new Map();
  const rects = [
    ['WEST', 0, x, 2, z, 1, y], ['EAST', 0, x + 1, 2, z, 1, y],
    ['DOWN', 1, y, 0, x, 2, z], ['UP', 1, y + 1, 0, x, 2, z],
    ['NORTH', 2, z, 0, x, 1, y], ['SOUTH', 2, z + 1, 0, x, 1, y],
  ];
  for (const [p, q, r] of faces) {
    const u = [q[0] - p[0], q[1] - p[1], q[2] - p[2]];
    const v = [r[0] - p[0], r[1] - p[1], r[2] - p[2]];
    const n = [u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0]];
    const len = Math.hypot(...n);
    if (len < 1e-9) continue;
    const axis = n.map((c) => Math.abs(c / len)).findIndex((c) => c > 1 - 1e-4);
    if (axis < 0) continue;
    const lo = [0, 1, 2].filter((i) => i !== axis);
    const min = [Math.min(...[p, q, r].map((pt) => pt[lo[0]])), Math.min(...[p, q, r].map((pt) => pt[lo[1]]))];
    const max = [Math.max(...[p, q, r].map((pt) => pt[lo[0]])), Math.max(...[p, q, r].map((pt) => pt[lo[1]]))];
    for (const [name, ax, plane, a1, lo1, a2, lo2] of rects) {
      if (ax !== axis || Math.abs(p[axis] - plane) > EPS) continue;
      const i1 = lo.indexOf(a1), i2 = lo.indexOf(a2);
      if (max[i1] <= lo1 + EPS || min[i1] >= lo1 + 1 - EPS) continue;
      if (max[i2] <= lo2 + EPS || min[i2] >= lo2 + 1 - EPS) continue;
      hits.set(name, (hits.get(name) ?? 0) + 1);
    }
  }
  return hits;
}

function geometry(machine) {
  return parseObj(path.join(ASSETS, `${machine}.obj`))
    ?? parseObj(path.join(ASSETS, 'static', `${machine}.obj`));
}

/** Triangle centroids binned per cell (centroids, not volumes: good enough to spot solid cells). */
function triCounts(model) {
  const counts = new Map();
  for (const [x, y, z] of model.tris) {
    const key = cellKey(Math.floor(x), Math.floor(y), Math.floor(z));
    counts.set(key, (counts.get(key) ?? 0) + 1);
  }
  return counts;
}

const inBbox = (bbox, [x, y, z]) =>
  x >= bbox.minX - 1e-6 && x + 1 <= bbox.maxX + 1e-6
  && y >= bbox.minY - 1e-6 && y + 1 <= bbox.maxY + 1e-6
  && z >= bbox.minZ - 1e-6 && z + 1 <= bbox.maxZ + 1e-6;

const touchesBbox = (bbox, [x, y, z]) =>
  x + 1 > bbox.minX && x < bbox.maxX
  && y + 1 > bbox.minY && y < bbox.maxY
  && z + 1 > bbox.minZ && z < bbox.maxZ;

const fmt = (v) => (Number.isFinite(v) ? v.toFixed(2) : '-');

// ---- report ------------------------------------------------------------------------------
const rows = [['machine', 'cell', 'dir', 'type', 'in_slice', 'in_bbox', 'tris', 'skin', 'skin_has_dir',
  'attach', 'attach_in_slice', 'attach_in_bbox', 'attach_tris', 'flags'].join('\t')];
const perMachine = new Map();
let missingModels = 0;

for (const [machine, cells] of [...ports.entries()].sort()) {
  const model = geometry(machine);
  if (!model) missingModels++;
  const counts = model ? triCounts(model) : null;
  const sliceCells = slices.get(machine)?.get('cells');
  const summary = { ports: 0, offSkin: 0, interior: 0, floating: 0, attachOcc: 0, attachIn: 0,
    noDir: 0, noModel: !model };
  perMachine.set(machine, summary);

  for (const cell of cells) {
    const key = cellKey(...cell);
    const list = dirs.get(machine)?.get(key) ?? [];
    const type = types.get(machine)?.get(key) ?? 'BOTH';
    const tris = counts?.get(key) ?? 0;
    const sliceOk = sliceCells ? sliceCells.has(key) : false;
    const boxOk = model ? inBbox(model.bbox, cell) : false;
    summary.ports++;

    if (summary.noModel) {
      rows.push([machine, key, list.join('+') || '-', type, sliceOk, '-', '-', '-', '-', '-', '-', '-', '-', 'NO_MODEL'].join('\t'));
      continue;
    }

    const skin = skinFaces(model.faces, cell);
    const skinStr = [...skin.keys()].sort().join('+') || '-';

    if (!list.length) {
      summary.noDir++;
      const flags = ['NO_DIR'];
      if (!skin.size) { flags.push('INTERIOR'); summary.interior++; }
      if (!touchesBbox(model.bbox, cell)) { flags.push('FLOATING'); summary.floating++; }
      rows.push([machine, key, '-', type, sliceOk, boxOk, tris, skinStr, '-', '-', '-', '-', '-',
        flags.join(',')].join('\t'));
      continue;
    }

    for (const dir of list) {
      const step = DIRS[dir];
      if (!step) continue;
      const attach = [cell[0] + step[0], cell[1] + step[1], cell[2] + step[2]];
      const attachKey = cellKey(...attach);
      const attachTris = counts?.get(attachKey) ?? 0;
      const attachIn = inBbox(model.bbox, attach);
      const attachSlice = sliceCells ? sliceCells.has(attachKey) : false;
      const onSkin = skin.has(dir);
      const flags = [];
      if (!onSkin) {
        // Interior cells (no geometry at all) are a different defect from a wrong face.
        if (!skin.size) { flags.push('INTERIOR'); summary.interior++; }
        else { flags.push('DIR_OFF_SKIN'); summary.offSkin++; }
      }
      if (!touchesBbox(model.bbox, cell)) { flags.push('FLOATING'); summary.floating++; }
      // A part block in P+d is the hard failure; merely being inside the model is visual.
      if (attachSlice) { flags.push('ATTACH_OCCUPIED'); summary.attachOcc++; }
      else if (attachIn && attachTris > 0) { flags.push('ATTACH_IN_MODEL'); summary.attachIn++; }
      rows.push([machine, key, dir, type, sliceOk, boxOk, tris, skinStr, onSkin, attachKey,
        attachSlice, attachIn, attachTris, flags.join(',') || 'ok'].join('\t'));
    }
  }
}

fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, `${rows.join('\n')}\n`);

// ---- console summary ---------------------------------------------------------------------
const flagged = [...perMachine.entries()].filter(([, s]) =>
  s.offSkin || s.interior || s.floating || s.attachOcc || s.attachIn || s.noDir || s.noModel)
  .sort((a, b) => (b[1].attachOcc * 10 + b[1].offSkin + b[1].interior + b[1].floating + b[1].attachIn)
    - (a[1].attachOcc * 10 + a[1].offSkin + a[1].interior + a[1].floating + a[1].attachIn));

console.log(`port model alignment: ${ports.size} machines, ${perMachine.size} with ports, ` +
  `${missingModels} without OBJ`);
console.log(`flagged machines: ${flagged.length} ` +
  `(ATTACH_OCCUPIED = hard failure, ATTACH_IN_MODEL = visual only)`);
for (const [machine, s] of flagged) {
  console.log(`  ${machine.padEnd(30)} ports=${String(s.ports).padStart(3)} ` +
    `occupied=${String(s.attachOcc).padStart(3)} in_model=${String(s.attachIn).padStart(3)} ` +
    `off_skin=${String(s.offSkin).padStart(3)} interior=${String(s.interior).padStart(3)} ` +
    `floating=${String(s.floating).padStart(3)} no_dir=${String(s.noDir).padStart(3)} ` +
    `${s.noModel ? 'NO_MODEL' : ''}`);
}
console.log(`report: ${path.relative(ROOT, OUT)}`);
