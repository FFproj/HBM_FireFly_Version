#!/usr/bin/env node
// audit_port_types.mjs — validate the typed port table against the old setup styles.
//
// Fails when:
//   - old_port_types.tsv or MachinePortTypes.java is stale (run the generators);
//   - a typed cell is not in MachinePorts;
//   - a SEPARATE machine has no ENERGY/FLUID typed cells;
//   - a FLUID_ONLY machine has ENERGY typed cells (or POWER_ONLY has FLUID);
//   - a POWER_ONLY/FLUID_ONLY port cell is missing its derived type;
//   - the known legacy counts (industrial/gas/chungus/factory/solar/hephaestus/pump) differ.
//
// Warnings (not failures): role/style mismatches, typed entries on ALL/SAME_BOTH machines,
// typed machines not implemented yet.
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine');
const TYPES_TSV = path.join(ROOT, 'hbm_work/ports/old_port_types.tsv');
const STYLES_TSV = path.join(ROOT, 'hbm_work/ports/old_port_styles.tsv');
const COVERAGE = path.join(ROOT, 'hbm_work/audit/machine_coverage.tsv');
const PORTS_JAVA = path.join(MACH,
  'src/main/java/org/ffp/hbm1201machine/common/init/MachinePorts.java');
const REGISTRY_JAVA = path.join(MACH,
  'src/main/java/org/ffp/hbm1201machine/common/init/MachineRegistry.java');
const OUT = path.join(ROOT, 'hbm_work/audit/port_type_audit.tsv');

const read = (f) => fs.existsSync(f) ? fs.readFileSync(f, 'utf8') : '';
let fails = 0, warns = 0;
const fail = (m) => { console.error(`FAIL ${m}`); fails++; };
const warn = (m) => { console.warn(`WARN ${m}`); warns++; };

// --- typed TSV --------------------------------------------------------------------------------
const typed = new Map(); // machine -> Map(cell -> type)
{
  const rows = read(TYPES_TSV).trim().split(/\r?\n/);
  if (rows.shift() !== 'machine\tcell\ttype') fail('old_port_types.tsv: bad header');
  for (const line of rows) {
    if (!line.trim()) continue;
    const [machine, cell, type] = line.split('\t');
    if (!machine || !cell || !['ENERGY', 'FLUID', 'BOTH'].includes(type)) {
      fail(`old_port_types.tsv: bad row ${line}`);
      continue;
    }
    if (!typed.has(machine)) typed.set(machine, new Map());
    if (typed.get(machine).has(cell)) fail(`old_port_types.tsv: duplicate ${machine} ${cell}`);
    typed.get(machine).set(cell, type);
  }
}

// --- legacy cells in MachinePorts.java --------------------------------------------------------
const cellsByMachine = new Map();
for (const m of read(PORTS_JAVA).matchAll(/m\.put\("([^"]+)",\s*List\.of\(([\s\S]*?)\)\);/g)) {
  const cells = new Set();
  for (const c of m[2].matchAll(/new BlockPos\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)/g)) {
    cells.add(`${+c[1]},${+c[2]},${+c[3]}`);
  }
  cellsByMachine.set(m[1], cells);
}

// --- styles and roles -------------------------------------------------------------------------
const styles = new Map();
for (const line of read(STYLES_TSV).split(/\r?\n/).slice(1)) {
  const [machine, cls, te, style] = line.split('\t');
  if (machine) styles.set(machine, style);
}
const roles = new Map();
for (const m of read(REGISTRY_JAVA).matchAll(/new MachineDef\("([^"]+)",\s*MachineRole\.(\w+)/g)) {
  roles.set(m[1], m[2]);
}
const implemented = new Set();
for (const line of read(COVERAGE).split(/\r?\n/).slice(1)) {
  const [name, , status] = line.split('\t');
  if (name && status === 'IMPLEMENTED') implemented.add(name);
}

// --- generator freshness ----------------------------------------------------------------------
try {
  execFileSync(process.execPath, [path.join(ROOT, 'hbm_work/gen/derive_port_types.mjs'), '--check'],
    { stdio: 'pipe' });
} catch (e) {
  fail('old_port_types.tsv is stale (run derive_port_types.mjs)');
}
try {
  execFileSync(process.execPath, [path.join(ROOT, 'hbm_work/gen/emit_machine_port_types.mjs'), '--check'],
    { stdio: 'pipe' });
} catch (e) {
  fail('MachinePortTypes.java is stale (run emit_machine_port_types.mjs)');
}

// --- checks -----------------------------------------------------------------------------------
const knownCounts = {
  machine_industrial_turbine: { ENERGY: 1, FLUID: 6 },
  machine_turbinegas: { ENERGY: 1, FLUID: 5 },
  machine_chungus: { ENERGY: 1, FLUID: 3 },
  machine_chemical_factory: { ENERGY: 14, FLUID: 14 },
  machine_solar_boiler: { ENERGY: 0, FLUID: 2 },
  machine_hephaestus: { ENERGY: 0, FLUID: 8 },
  pump_steam: { ENERGY: 0, FLUID: 4 }
};
const rows = [['machine', 'style', 'energy', 'fluid', 'both', 'status'].join('\t')];
for (const [machine, cellTypes] of [...typed.entries()].sort()) {
  const style = styles.get(machine) ?? 'UNKNOWN';
  const cells = cellsByMachine.get(machine);
  let energy = 0, fluid = 0, both = 0;
  for (const [cell, type] of cellTypes) {
    if (type === 'ENERGY') energy++;
    else if (type === 'FLUID') fluid++;
    else both++;
    if (!cells) fail(`${machine}: typed cell ${cell} but machine has no MachinePorts entry`);
    else if (!cells.has(cell)) fail(`${machine}: typed cell ${cell} is not in MachinePorts`);
  }
  const total = (cells?.size ?? 0);
  if (cells) both += Math.max(0, total - energy - fluid - both);
  let status = 'OK';
  if (!implemented.has(machine)) {
    warn(`${machine}: typed table exists but machine is not implemented`);
    status = 'WARN';
  }
  if (style === 'SEPARATE' && (energy === 0 || fluid === 0)) {
    fail(`${machine}: SEPARATE style but typed ENERGY=${energy} FLUID=${fluid}`);
    status = 'FAIL';
  }
  if (style === 'FLUID_ONLY' && energy > 0) {
    fail(`${machine}: FLUID_ONLY style but has ${energy} ENERGY cell(s)`);
    status = 'FAIL';
  }
  if (style === 'POWER_ONLY' && fluid > 0) {
    fail(`${machine}: POWER_ONLY style but has ${fluid} FLUID cell(s)`);
    status = 'FAIL';
  }
  if ((style === 'ALL' || style === 'SAME_BOTH') && (energy + fluid) > 0) {
    warn(`${machine}: ${style} style but has typed ENERGY=${energy} FLUID=${fluid}`);
    status = 'WARN';
  }
  const role = roles.get(machine);
  if (style === 'FLUID_ONLY' && role && role !== 'PASSIVE') {
    warn(`${machine}: FLUID_ONLY style but role=${role} (Phase 3 role fix candidate)`);
    status = status === 'FAIL' ? status : 'WARN';
  }
  const expected = knownCounts[machine];
  if (expected && (expected.ENERGY !== energy || expected.FLUID !== fluid)) {
    fail(`${machine}: typed counts ENERGY=${energy} FLUID=${fluid}, expected `
      + `ENERGY=${expected.ENERGY} FLUID=${expected.FLUID}`);
    status = 'FAIL';
  }
  rows.push([machine, style, energy, fluid, both, status].join('\t'));
}

// ALL / SAME_BOTH machines are verified by the *absence* of typed rows: every port stays BOTH
// (the loop above warns if such a machine ever gets a typed cell). Count them so the coverage
// figure reflects every implemented port machine, not only the ones with explicit rows.
for (const [machine, style] of [...styles.entries()].sort()) {
  if (style !== 'ALL' && style !== 'SAME_BOTH') continue;
  if (typed.has(machine) || !implemented.has(machine)) continue;
  const cells = cellsByMachine.get(machine);
  if (!cells || cells.size === 0) continue;
  rows.push([machine, style, 0, 0, cells.size, 'OK (BOTH)'].join('\t'));
}

// SEPARATE machines that never appear in the typed table are the biggest regression risk.
for (const [machine, style] of styles) {
  if (style === 'SEPARATE' && !typed.has(machine)) {
    warn(`${machine}: SEPARATE style but no typed port entries`);
  }
}

// Every explicit port of a single-network machine must carry its derived type. Without this
// check a new POWER_ONLY/FLUID_ONLY machine silently keeps the permissive BOTH default.
for (const [machine, style] of styles) {
  const expected = style === 'POWER_ONLY' ? 'ENERGY' : style === 'FLUID_ONLY' ? 'FLUID' : null;
  if (!expected) continue;
  const cells = cellsByMachine.get(machine);
  if (!cells || cells.size === 0) continue;
  const cellTypes = typed.get(machine);
  for (const cell of cells) {
    const got = cellTypes?.get(cell);
    if (got !== expected) {
      fail(`${machine}: ${style} cell ${cell} must be ${expected}, got ${got ?? 'BOTH (untyped)'}`);
    }
  }
}

fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, rows.join('\n') + '\n');
console.log(`port types: ${typed.size} typed machines, ${rows.length - 1} checked ` +
  `(incl. ALL/SAME_BOTH verified as BOTH)`);
console.log(`Report: ${OUT}`);
console.log(`FAIL=${fails} WARN=${warns}`);
process.exit(fails ? 1 : 0);
