#!/usr/bin/env node
// audit_port_attach.mjs — for every port whose P+d is another machine cell, compare the new
// slice manifest with the old multiblock extent (分析/194 §9.1, report 分析/195).
//
// The old block declares getDimensions() = {U, D, N, S, W, E} (see MultiblockHandlerXR: rotate
// returns dims unchanged for SOUTH), so the identity/SOUTH-frame body is:
//   x in [-W, +E], y in [-D, +U], z in [-N, +S]
// If a port's attach cell is inside the new slice but *outside* the old body, the slice grew a
// cell (or the whole shell shifted); if the port cell itself is outside the old body, the port
// moved. Both need a per-machine human decision.
//
// Output: hbm_work/audit/port_attach_audit.tsv + console summary. Always exits 0 (report only).
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine');
const JAVA = path.join(MACH, 'src/main/java/org/ffp/hbm1201machine/common/init');
const OLD_BLOCKS = path.join(ROOT,
  '_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java/com/hbm/blocks/machine');
const OLD_DIRS = path.join(ROOT, 'hbm_work/ports/old_port_dirs.tsv');
const OUT = path.join(ROOT, 'hbm_work/audit/port_attach_audit.tsv');

const read = (f) => (fs.existsSync(f) ? fs.readFileSync(f, 'utf8') : '');
const key = ([x, y, z]) => `${x},${y},${z}`;
const STEP = { DOWN: [0, -1, 0], UP: [0, 1, 0], NORTH: [0, 0, -1], SOUTH: [0, 0, 1], WEST: [-1, 0, 0], EAST: [1, 0, 0] };

// ---- current tables ----------------------------------------------------------------------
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
const slice = new Map(); // machine -> {cells:Set, solid:Set}
for (const kind of ['cells', 'solid']) {
  const re = new RegExp(`${kind}\\.put\\("([^"]+)",\\s*List\\.of\\(([\\s\\S]*?)\\)\\);`, 'g');
  for (const m of read(path.join(JAVA, 'SliceManifests.java')).matchAll(re)) {
    if (!slice.has(m[1])) slice.set(m[1], { cells: new Set(), solid: new Set() });
    for (const c of m[2].matchAll(/new BlockPos\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)/g)) {
      slice.get(m[1])[kind].add(key([+c[1], +c[2], +c[3]]));
    }
  }
}

// ---- old block classes -------------------------------------------------------------------
const oldClass = new Map();
for (const line of read(OLD_DIRS).trim().split(/\r?\n/).slice(1)) {
  if (!line.trim()) continue;
  const [machine, cls] = line.split('\t');
  if (cls) oldClass.set(machine, cls);
}

/**
 * {U,D,N,S,W,E} boxes -> identity-frame ranges (union when the class overrides
 * getAllDimensions(), e.g. the electrolyser's several banks). Null when not parseable.
 */
function oldBody(machine) {
  const cls = oldClass.get(machine);
  if (!cls) return null;
  const src = read(path.join(OLD_BLOCKS, `${cls}.java`));
  const toBox = (txt) => {
    const d = txt.split(',').map((n) => parseInt(n.trim(), 10));
    if (d.length !== 6 || d.some((n) => Number.isNaN(n))) return null;
    const [U, D, N, S, W, E] = d;
    return { x: [-W, E], y: [-D, U], z: [-N, S] };
  };
  const all = src.match(/int\[\]\[\]\s*getAllDimensions\s*\(\s*\)\s*\{([\s\S]*?)\n\t\}/);
  const boxes = [];
  if (all) {
    for (const b of all[1].matchAll(/new int\[\]\s*\{([^}]*)\}/g)) {
      const box = toBox(b[1]);
      if (box) boxes.push(box);
    }
  }
  if (!boxes.length) {
    const one = src.match(/int\[\]\s*getDimensions\s*\(\s*\)\s*\{[\s\S]*?return new int\[\]\s*\{([^}]*)\}/);
    const box = one ? toBox(one[1]) : null;
    if (box) boxes.push(box);
  }
  if (!boxes.length) return null;
  const union = {
    x: [Math.min(...boxes.map((b) => b.x[0])), Math.max(...boxes.map((b) => b.x[1]))],
    y: [Math.min(...boxes.map((b) => b.y[0])), Math.max(...boxes.map((b) => b.y[1]))],
    z: [Math.min(...boxes.map((b) => b.z[0])), Math.max(...boxes.map((b) => b.z[1]))],
  };
  return { cls, boxes, ...union };
}

const bounds = (cells) => {
  const xs = [...cells].map((k) => k.split(',').map(Number));
  const lo = [0, 1, 2].map((i) => Math.min(...xs.map((c) => c[i])));
  const hi = [0, 1, 2].map((i) => Math.max(...xs.map((c) => c[i])));
  return { x: [lo[0], hi[0]], y: [lo[1], hi[1]], z: [lo[2], hi[2]] };
};
const fmt = (r) => `[${r[0]},${r[1]}]`;
const contains = (r, v) => v >= r[0] && v <= r[1];
const inside = (body, [x, y, z]) =>
  contains(body.x, x) && contains(body.y, y) && contains(body.z, z);

// ---- report ------------------------------------------------------------------------------
const rows = [['machine', 'old_class', 'old_x', 'old_y', 'old_z', 'new_x', 'new_y', 'new_z',
  'port', 'dir', 'attach', 'attach_in_new_cells', 'attach_in_new_solid', 'attach_in_old_body',
  'verdict'].join('\t')];
const summary = [];

for (const [machine, cells] of [...ports.entries()].sort()) {
  const sl = slice.get(machine);
  if (!sl || !sl.cells.size) continue;
  const list = dirs.get(machine) ?? new Map();
  const occupied = [];
  for (const cell of cells) {
    for (const dir of list.get(key(cell)) ?? []) {
      const step = STEP[dir];
      if (!step) continue;
      const attach = [cell[0] + step[0], cell[1] + step[1], cell[2] + step[2]];
      if (sl.cells.has(key(attach))) occupied.push({ cell, dir, attach });
    }
  }
  if (!occupied.length) continue;

  const body = oldBody(machine);
  const nb = bounds(sl.cells);
  for (const { cell, dir, attach } of occupied) {
    const inSolid = sl.solid.has(key(attach));
    const inOld = body ? inside(body, attach) : null;
    let verdict;
    if (!body) verdict = 'NO_OLD_DIMS';
    else if (inOld) verdict = 'OLD_ALSO_INSIDE';
    else if (!inside(body, cell)) verdict = 'PORT_OUTSIDE_OLD';
    else verdict = 'SLICE_GREW';
    rows.push([machine, body?.cls ?? '-', body ? fmt(body.x) : '-', body ? fmt(body.y) : '-',
      body ? fmt(body.z) : '-', fmt(nb.x), fmt(nb.y), fmt(nb.z), key(cell), dir, key(attach),
      true, inSolid, inOld ?? '-', verdict].join('\t'));
  }
  const counts = {};
  for (const r of rows.filter((r) => r.startsWith(`${machine}\t`))) {
    const v = r.split('\t').pop();
    counts[v] = (counts[v] ?? 0) + 1;
  }
  summary.push([machine, body?.cls ?? '-',
    body ? `${fmt(body.x)} ${fmt(body.y)} ${fmt(body.z)}` : '-',
    `${fmt(nb.x)} ${fmt(nb.y)} ${fmt(nb.z)}`,
    Object.entries(counts).map(([k, v]) => `${k}=${v}`).join(' ')]);
}

fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, `${rows.join('\n')}\n`);

console.log(`port attach audit: ${summary.length} machines with P+d inside their own slice (FAIL=${summary.length})`);
for (const [m, cls, oldB, newB, verdicts] of summary) {
  console.log(`  ${m.padEnd(28)} ${cls.padEnd(28)} old ${oldB.padEnd(20)} new ${newB.padEnd(20)} ${verdicts}`);
}
console.log(`report: ${path.relative(ROOT, OUT)}`);
console.log('verdict: SLICE_GREW = new shell reaches further than the old body | ' +
  'PORT_OUTSIDE_OLD = the port cell itself is outside the old body | ' +
  'OLD_ALSO_INSIDE = the old machine had the same P+d inside (port likely correct, slice is the issue)');
// Hard invariant (分析/195 §3): a port must be the outermost machine cell along its direction,
// so P+d is never one of the machine's own cells. Wired into dev_gate.sh.
process.exit(summary.length === 0 ? 0 : 1);
