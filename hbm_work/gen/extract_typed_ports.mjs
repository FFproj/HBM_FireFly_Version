#!/usr/bin/env node
// extract_typed_ports.mjs — extract old getPowerPorts/getFluidPorts cells + connection dirs.
//
// Evaluates the SOUTH-facing (dir=(0,0,1), rot=EAST) PortDef.make expressions and writes
// hbm_work/ports/old_typed_ports.tsv:
//   machine <tab> type <tab> x,y,z <tab> dirs(EAST,NORTH,...)
// Cells may appear twice for one machine (same cell, ENERGY and FLUID with different faces),
// which the chemical factory actually uses.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const OLD = path.join(ROOT, '_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java/com/hbm');
const OUT = path.join(ROOT, 'hbm_work/ports/old_typed_ports.tsv');

const TARGETS = [
  ['machine_industrial_turbine', 'tileentity/machine/TileEntityMachineIndustrialTurbine.java'],
  ['machine_turbinegas', 'tileentity/machine/TileEntityMachineTurbineGas.java'],
  ['machine_chungus', 'tileentity/machine/TileEntityChungus.java'],
  ['machine_chemical_factory', 'tileentity/machine/TileEntityMachineChemicalFactory.java']
];

const LIB = {
  'Library.POS_X': 'EAST', 'Library.NEG_X': 'WEST',
  'Library.POS_Y': 'UP', 'Library.NEG_Y': 'DOWN',
  'Library.POS_Z': 'SOUTH', 'Library.NEG_Z': 'NORTH',
  // Canonical SOUTH frame: dir=(0,0,1); the old TE's rot = dir.getRotation(UP) is WEST
  // (verified against the turbinegas multiblock geometry and model skin, 分析/194 + 195:
  // rot=EAST leaves the power port's attach cell inside the machine).
  'dir': 'SOUTH', 'dir.getOpposite()': 'NORTH',
  'rot': 'WEST', 'rot.getOpposite()': 'EAST'
};
const DIRS = new Set(['DOWN', 'UP', 'NORTH', 'SOUTH', 'WEST', 'EAST']);

function evalCoord(expr) {
  let e = expr
    .replace(/\bxCoord\b/g, '0').replace(/\byCoord\b/g, '0').replace(/\bzCoord\b/g, '0')
    .replace(/\bdir\.offsetX\b/g, '0').replace(/\bdir\.offsetY\b/g, '0')
    .replace(/\bdir\.offsetZ\b/g, '1')
    .replace(/\brot\.offsetX\b/g, '-1').replace(/\brot\.offsetY\b/g, '0')
    .replace(/\brot\.offsetZ\b/g, '0')
    .replace(/_/g, '');
  if (!/^[-+*/() 0-9.]+$/.test(e)) return null;
  try {
    const v = Function(`"use strict";return (${e})`)();
    return Number.isFinite(v) ? Math.round(v) : null;
  } catch { return null; }
}

function evalDirs(expr) {
  const out = [];
  for (const part of expr.split(',').map((s) => s.trim()).filter(Boolean)) {
    if (LIB[part]) { out.push(LIB[part]); continue; }
    const m = part.match(/ForgeDirection\.(\w+)(?:\.ordinal\(\))?/);
    if (m && DIRS.has(m[1])) out.push(m[1]);
    else return null;
  }
  return out.length ? out : null;
}

const rows = [['machine', 'type', 'cell', 'dirs'].join('\t')];
for (const [machine, rel] of TARGETS) {
  const file = path.join(OLD, rel);
  if (!fs.existsSync(file)) { console.error(`missing ${file}`); continue; }
  const src = fs.readFileSync(file, 'utf8');
  const methods = [
    ['ENERGY', /public\s+PortDef\[\]\s+getPowerPorts\s*\(\s*\)\s*\{([\s\S]*?)\n\t\}/],
    // TurbineGas names its fluid getter getPorts(); industrial/chungus use getFluidPorts().
    ['FLUID', /public\s+PortDef\[\]\s+(?:getFluidPorts|getPorts)\s*\(\s*\)\s*\{([\s\S]*?)\n\t\}/]
  ];
  for (const [type, re] of methods) {
    const m = src.match(re);
    if (!m) continue;
    for (const call of m[1].matchAll(/PortDef\.make\(((?:[^()]|\([^()]*\))*)\)/g)) {
      const args = call[1].split(',');
      if (args.length < 4) continue;
      const x = evalCoord(args[0]);
      const y = evalCoord(args[1]);
      const z = evalCoord(args[2]);
      const dirs = evalDirs(args.slice(3).join(','));
      if (x === null || y === null || z === null || !dirs) {
        console.warn(`unparsed ${machine} ${type}: ${call[0].replace(/\s+/g, ' ')}`);
        continue;
      }
      rows.push([machine, type, `${x},${y},${z}`, dirs.join(',')].join('\t'));
    }
  }
}
fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, rows.join('\n') + '\n');
console.log(`wrote ${OUT} (${rows.length - 1} entries)`);
