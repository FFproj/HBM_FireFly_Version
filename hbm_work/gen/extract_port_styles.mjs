#!/usr/bin/env node
// extract_port_styles.mjs — classify each implemented machine's old port setup style.
//
// Styles:
//   ALL        setupAllPorts(...) with an energy interface
//   SAME_BOTH  setupPowerPorts + setupFluid* on the same getter (e.g. chemical plant)
//   SEPARATE   setupPowerPorts(getPowerPorts) + setupFluidPorts(getFluidPorts)
//   POWER_ONLY power only
//   FLUID_ONLY fluid only (or setupAllPorts on a TE without an energy interface)
//   NONE       no setup calls / unresolved
//
// Output: hbm_work/ports/old_port_styles.tsv (machine, class, te, style)
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const OLD = path.join(ROOT, '_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java/com/hbm');
const OLD_WORK = 'C:/Users/Administrator/hbm_work/gen';
const OUT = path.join(ROOT, 'hbm_work/ports/old_port_styles.tsv');

const read = (f) => fs.existsSync(f) ? fs.readFileSync(f, 'utf8') : '';
const walk = (d, out = []) => {
  for (const e of fs.readdirSync(d, { withFileTypes: true })) {
    const p = path.join(d, e.name);
    if (e.isDirectory()) walk(p, out);
    else if (e.name.endsWith('.java')) out.push(p);
  }
  return out;
};

const classIndex = new Map();
for (const file of walk(OLD)) {
  const src = read(file);
  const m = src.match(/(?:public\s+)?(?:abstract\s+)?class\s+(\w+)/);
  if (m && !classIndex.has(m[1])) classIndex.set(m[1], { file, src });
}

const idToClass = new Map();
for (const line of read(path.join(OLD_WORK, 'old_machines.tsv')).split(/\r?\n/).slice(1)) {
  const [ids, cls] = line.split('\t');
  if (!ids || !cls) continue;
  for (const id of ids.split(',')) idToClass.set(id, cls);
}

const implemented = [];
for (const line of read(path.join(ROOT, 'hbm_work/audit/machine_coverage.tsv')).split(/\r?\n/).slice(1)) {
  const [name, , status] = line.split('\t');
  if (name && status === 'IMPLEMENTED') implemented.push(name);
}

function superName(src) {
  const m = src.match(/class\s+\w+\s+extends\s+([\w.]+)/);
  return m ? m[1].split('.').pop() : null;
}

function chain(cls) {
  const out = [];
  let cursor = cls;
  for (let i = 0; i < 6 && cursor; i++) {
    const info = classIndex.get(cursor);
    if (!info) break;
    out.push(info);
    cursor = superName(info.src);
  }
  return out;
}

function teNames(blockSrc) {
  return [...blockSrc.matchAll(/new\s+(TileEntity\w+)\s*\(/g)].map((m) => m[1]);
}

// Blocks may create several TEs behind metadata checks (e.g. MachinePump returns the steam or
// the electric TE depending on the block). Blindly taking the first one made pump_electric look
// like a fluid-only steam pump. Score the candidates against the machine id instead.
function pickTe(id, tes) {
  if (tes.length <= 1) return tes[0] ?? '';
  const tokens = id.split(/[^a-z0-9]+/i)
    .map((t) => t.toLowerCase())
    .filter((t) => t.length > 2 && !['machine', 'tile', 'entity'].includes(t));
  let best = tes[0];
  let bestScore = -1;
  for (const te of tes) {
    const low = te.toLowerCase();
    let score = 0;
    for (const token of tokens) if (low.includes(token)) score++;
    if (score > bestScore) {
      best = te;
      bestScore = score;
    }
  }
  return best;
}

function firstGetter(arg) {
  const m = arg.match(/(\w+)\s*\(/);
  return m ? m[1] : null;
}

function classify(chainInfos) {
  let all = false, power = false, fluid = false;
  let powerGetter = null, fluidGetter = null;
  let energyIface = false;
  for (const { src } of chainInfos) {
    // Skip the generic setup* helper definitions on TileEntityLoadedBase; their internal
    // this.setupPowerPorts(ports) calls are not a machine's actual port style.
    if (/void\s+setup(?:All|Power|Fluid)Ports\s*\(/.test(src)) continue;
    if (/implements[^{]*IEnergy(?:Provider|Receiver)MK2/.test(src)
      || /implements[^{]*IEnergyProviderMK2/.test(src)
      || /implements[^{]*IEnergyReceiverMK2/.test(src)) energyIface = true;
    // Match calls, not the method declarations on TileEntityLoadedBase.
    if (/this\.setupAllPorts\s*\(/.test(src)) all = true;
    for (const m of src.matchAll(/this\.setupPowerPorts\s*\(([^;]*?)\)\s*;/gs)) {
      power = true;
      const g = firstGetter(m[1]);
      if (g && g !== 'PortDef') powerGetter = g;
    }
    for (const m of src.matchAll(/this\.setup(?:FluidPorts|FluidInPorts|FluidOutPorts)\s*\(([^;]*?)\)\s*;/gs)) {
      fluid = true;
      fluidGetter = m[1].includes('getPorts(') ? 'getPorts' : firstGetter(m[1]);
    }
  }

  if (!all && !power && !fluid) return 'NONE';
  if (all) return energyIface ? 'ALL' : 'FLUID_ONLY';
  if (power && fluid) {
    if (!energyIface) return 'FLUID_ONLY';
    if (powerGetter && fluidGetter && powerGetter !== fluidGetter) return 'SEPARATE';
    return 'SAME_BOTH';
  }
  if (power) return energyIface ? 'POWER_ONLY' : 'FLUID_ONLY';
  return fluid ? 'FLUID_ONLY' : 'NONE';
}

const rows = [['machine', 'class', 'te', 'style'].join('\t')];
for (const id of implemented.sort()) {
  const cls = idToClass.get(id) ?? '';
  const block = cls ? classIndex.get(cls) : null;
  const tes = block ? teNames(block.src) : [];
  const te = block ? pickTe(id, tes) : '';
  const infos = te ? chain(te) : (block ? chain(cls) : []);
  const style = infos.length ? classify(infos) : 'NONE';
  rows.push([id, cls, te, style].join('\t'));
}
fs.writeFileSync(OUT, rows.join('\n') + '\n');
const counts = new Map();
for (const row of rows.slice(1)) {
  const style = row.split('\t')[3];
  counts.set(style, (counts.get(style) ?? 0) + 1);
}
console.log(`wrote ${OUT}`);
console.log([...counts.entries()].map(([k, v]) => `${k}=${v}`).join(' '));
