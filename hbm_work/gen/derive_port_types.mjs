#!/usr/bin/env node
// derive_port_types.mjs — merge hand-authored typed cells with cells derived from legacy styles.
//
// Inputs:
//   ports/old_port_types_manual.tsv  hand-authored seed (SEPARATE machines and special cases)
//   ports/old_port_styles.tsv        old setup style per implemented machine
//   common/init/MachinePorts.java    generated legacy port cells
// Output:
//   ports/old_port_types.tsv         input for emit_machine_port_types.mjs
//
// Rules:
//   POWER_ONLY -> every explicit port cell is ENERGY
//   FLUID_ONLY -> every explicit port cell is FLUID
//   ALL / SAME_BOTH / SEPARATE / NONE -> no derived rows; the manual seed stays authoritative
//   A manual row always wins; a manual row that contradicts the style is an error.
//
// Use --check to detect drift without writing (wired into audit_port_types.mjs).
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MANUAL = path.join(ROOT, 'hbm_work/ports/old_port_types_manual.tsv');
const STYLES = path.join(ROOT, 'hbm_work/ports/old_port_styles.tsv');
const PORTS_JAVA = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachinePorts.java');
const OUT = path.join(ROOT, 'hbm_work/ports/old_port_types.tsv');
const CHECK = process.argv.includes('--check');
const TYPES = new Set(['ENERGY', 'FLUID', 'BOTH']);

function readTsv(file, header) {
  const rows = fs.readFileSync(file, 'utf8').trim().split(/\r?\n/);
  if (rows.shift() !== header) die(`${path.basename(file)}: bad header`);
  return rows.filter((line) => line.trim());
}

function die(message) {
  console.error(message);
  process.exit(1);
}

// machine -> Map(cell -> type)
const merged = new Map();
const manual = new Map();
for (const line of readTsv(MANUAL, 'machine\tcell\ttype')) {
  const [machine, cell, type] = line.split('\t');
  if (!machine || !cell || !TYPES.has(type)) die(`${path.basename(MANUAL)}: bad row ${line}`);
  if (!manual.has(machine)) manual.set(machine, new Map());
  if (manual.get(machine).has(cell)) die(`${path.basename(MANUAL)}: duplicate ${machine} ${cell}`);
  manual.get(machine).set(cell, type);
  merged.set(machine, new Map(manual.get(machine)));
}

// machine -> style
const styles = new Map();
for (const line of readTsv(STYLES, 'machine\tclass\tte\tstyle')) {
  const [machine, , , style] = line.split('\t');
  if (machine) styles.set(machine, style);
}

// machine -> Set(cell), parsed from the generated position table
const cellsByMachine = new Map();
const java = fs.readFileSync(PORTS_JAVA, 'utf8');
for (const m of java.matchAll(/m\.put\("([^"]+)",\s*List\.of\(([\s\S]*?)\)\);/g)) {
  const cells = new Set();
  for (const c of m[2].matchAll(/new BlockPos\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)/g)) {
    cells.add(`${+c[1]},${+c[2]},${+c[3]}`);
  }
  cellsByMachine.set(m[1], cells);
}

const derived = new Map(); // machine -> Map(cell -> type), only newly derived rows
const skipped = [];
for (const [machine, style] of [...styles.entries()].sort()) {
  const expected = style === 'POWER_ONLY' ? 'ENERGY' : style === 'FLUID_ONLY' ? 'FLUID' : null;
  if (!expected) continue;
  const cells = cellsByMachine.get(machine);
  if (!cells || cells.size === 0) {
    skipped.push(`${machine} (${style}, no explicit ports)`);
    continue;
  }
  const manualCells = manual.get(machine);
  for (const cell of cells) {
    const existing = manualCells?.get(cell);
    if (existing && existing !== expected) {
      die(`${machine} ${cell}: manual type ${existing} contradicts style ${style}`);
    }
    if (existing) continue;
    if (!derived.has(machine)) derived.set(machine, new Map());
    derived.get(machine).set(cell, expected);
    if (!merged.has(machine)) merged.set(machine, new Map());
    merged.get(machine).set(cell, expected);
  }
}

const cellKey = (cell) => cell.split(',').map(Number);
const compareCell = (a, b) => {
  const [ax, ay, az] = cellKey(a);
  const [bx, by, bz] = cellKey(b);
  return ax - bx || ay - by || az - bz;
};
const lines = ['machine\tcell\ttype'];
for (const machine of [...merged.keys()].sort()) {
  for (const cell of [...merged.get(machine).keys()].sort(compareCell)) {
    lines.push([machine, cell, merged.get(machine).get(cell)].join('\t'));
  }
}
const generated = lines.join('\n') + '\n';
const derivedRows = [...derived.values()].reduce((sum, cells) => sum + cells.size, 0);

if (CHECK) {
  const current = fs.existsSync(OUT) ? fs.readFileSync(OUT, 'utf8') : '';
  if (current !== generated) {
    die('old_port_types.tsv is stale; run node hbm_work/gen/derive_port_types.mjs');
  }
  console.log(`old_port_types.tsv up to date (${merged.size} machines)`);
} else {
  fs.writeFileSync(OUT, generated);
  console.log(`wrote old_port_types.tsv (${merged.size} machines, ${lines.length - 1} rows; `
    + `${derivedRows} derived from styles)`);
  if (skipped.length) console.log(`skipped: ${skipped.join(', ')}`);
}
