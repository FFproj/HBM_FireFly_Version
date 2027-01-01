#!/usr/bin/env node
// audit_port_positions.mjs — compare the exact old typed port cells against the current tables.
//
// Sources: ports/old_typed_ports.tsv (extract_typed_ports.mjs), MachinePorts.java,
// MachinePortDirections.java, ports/old_port_types.tsv. Reports missing/extra cells, type
// mismatches and direction mismatches. Not wired into dev_gate until Phase 4 fixes the data.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine');
const OLD = path.join(ROOT, 'hbm_work/ports/old_typed_ports.tsv');
const TYPES = path.join(ROOT, 'hbm_work/ports/old_port_types.tsv');
const PORTS_JAVA = path.join(MACH, 'src/main/java/org/ffp/hbm1201machine/common/init/MachinePorts.java');
const DIRS_JAVA = path.join(MACH, 'src/main/java/org/ffp/hbm1201machine/common/init/MachinePortDirections.java');
const OUT = path.join(ROOT, 'hbm_work/audit/port_position_audit.tsv');

const read = (f) => fs.existsSync(f) ? fs.readFileSync(f, 'utf8') : '';
const cellKey = (x, y, z) => `${x},${y},${z}`;

const old = new Map(); // machine -> cell -> {types:Set, dirs:Set}
for (const line of read(OLD).trim().split(/\r?\n/).slice(1)) {
  if (!line.trim()) continue;
  const [machine, type, cell, dirs] = line.split('\t');
  if (!old.has(machine)) old.set(machine, new Map());
  const map = old.get(machine);
  if (!map.has(cell)) map.set(cell, { types: new Set(), dirs: new Set() });
  map.get(cell).types.add(type);
  for (const d of (dirs ?? '').split(',').filter(Boolean)) map.get(cell).dirs.add(d);
}

const currentCells = new Map();
for (const m of read(PORTS_JAVA).matchAll(/m\.put\("([^"]+)",\s*List\.of\(([\s\S]*?)\)\);/g)) {
  currentCells.set(m[1], new Set(
    [...m[2].matchAll(/new BlockPos\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)/g)]
      .map((c) => cellKey(+c[1], +c[2], +c[3]))));
}

const currentDirs = new Map();
for (const m of read(DIRS_JAVA).matchAll(/raw\.put\("([^"]+)",\s*"([^"]*)"\)/g)) {
  const map = new Map();
  for (const part of m[2].split(';').filter(Boolean)) {
    const [cell, dirs] = part.split('=');
    map.set(cell, new Set((dirs ?? '').split('+').filter(Boolean)));
  }
  currentDirs.set(m[1], map);
}

const currentTypes = new Map();
for (const line of read(TYPES).trim().split(/\r?\n/).slice(1)) {
  if (!line.trim()) continue;
  const [machine, cell, type] = line.split('\t');
  if (!currentTypes.has(machine)) currentTypes.set(machine, new Map());
  currentTypes.get(machine).set(cell, type);
}

const rows = [['machine', 'cell', 'issue', 'old', 'current'].join('\t')];
let issues = 0;
for (const [machine, cells] of [...old.entries()].sort()) {
  const have = currentCells.get(machine) ?? new Set();
  const haveDirs = currentDirs.get(machine) ?? new Map();
  const haveTypes = currentTypes.get(machine) ?? new Map();
  for (const [cell, spec] of [...cells.entries()].sort()) {
    if (!have.has(cell)) {
      rows.push([machine, cell, 'MISSING_CELL', [...spec.types].join('+'), '(none)'].join('\t'));
      issues++;
      continue;
    }
    const oldType = spec.types.size > 1 ? 'BOTH' : [...spec.types][0];
    const curType = haveTypes.get(cell) ?? 'BOTH';
    if (oldType !== curType) {
      rows.push([machine, cell, 'TYPE', oldType, curType].join('\t'));
      issues++;
    }
    const oldDirs = [...spec.dirs].sort().join('+');
    const curDirs = [...(haveDirs.get(cell) ?? new Set())].sort().join('+');
    if (oldDirs !== curDirs) {
      rows.push([machine, cell, 'DIRS', oldDirs, curDirs].join('\t'));
      issues++;
    }
  }
  for (const cell of [...have].sort()) {
    if (!cells.has(cell)) {
      rows.push([machine, cell, 'EXTRA_CELL', '(none)', 'yes'].join('\t'));
      issues++;
    }
  }
}

fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, rows.join('\n') + '\n');
console.log(`wrote ${OUT}`);
console.log(`issues=${issues}`);
process.exit(issues ? 1 : 0);
