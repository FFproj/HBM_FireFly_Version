#!/usr/bin/env node
// Port the old runtime-computed fuel values (`Fluids.registerCalculatedFuel`) into FluidData.
//
// In 1.7.10 the literal FT_Combustible values on some fluids were overwritten later in
// Fluids.staticInit by registerCalculatedFuel. The old asset extractor only saw the literals, so
// FluidData.java lost the authoritative values for every calculated fuel (diesel, gasoline,
// kerosene, vacuum/reform oils, the GAS-grade fuels, ...). This script evaluates the old formulas
// and rewrites flammableEnergy / fuelGrade / combustionEnergy in place.
//
// Run: node hbm_work/gen/patch_calculated_fuels.mjs [--dry]
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const OLD = path.join(ROOT,
  '_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java/com/hbm/inventory/fluid/Fluids.java');
const DATA = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource/common/fluid/FluidData.java');
const DRY = process.argv.includes('--dry');

// Strip comments first: some formulas carry a comma inside an inline comment, which would trick
// the argument splitter below.
const src = fs.readFileSync(OLD, 'utf8').replace(/\/\*[\s\S]*?\*\//g, '');
const consts = {
  baseline: 100_000, demandVeryLow: 0.5, demandLow: 1.0, demandMedium: 1.5, demandHigh: 2.0,
  complexityRefinery: 1.1, complexityFraction: 1.05, complexityCracking: 1.25,
  complexityCoker: 1.25, complexityChemplant: 1.1, complexityLubed: 1.15, complexityLeaded: 1.5,
  complexityVacuum: 3.0, complexityReform: 2.5, complexityHydro: 2.0,
  flammabilityLow: 0.25, flammabilityNormal: 1.0, flammabilityHigh: 2.0, coalHeat: 400_000,
  // Local in Fluids.staticInit, computed from COALOIL's calculated flammable trait.
  coaloil: 1_100_000
};

const clean = (s) => s
  .replace(/\/\*[\s\S]*?\*\//g, '')
  .replace(/(\d)[dDfFlL]\b/g, '$1')
  .replace(/_/g, '');

/** Old Fluids.round(long). */
function round(l) {
  l = Math.trunc(l);
  if (l > 10_000_000) return l - (l % 100_000);
  if (l > 1_000_000) return l - (l % 10_000);
  if (l > 100_000) return l - (l % 1_000);
  if (l > 10_000) return l - (l % 100);
  if (l > 1_000) return l - (l % 10);
  return l;
}

const calls = [];
const re = /registerCalculatedFuel\((\w+),\s*([^,]+?),\s*([^,]+?),\s*([^)]+)\);/g;
let m;
while ((m = re.exec(src))) calls.push({ name: m[1], base: m[2], mult: m[3], grade: m[4].trim() });

// Pass 1: evaluate directly computable entries.
const fuels = new Map();
const pending = [];
for (const c of calls) {
  try {
    const base = Function(...Object.keys(consts), `return (${clean(c.base)})`)(...Object.values(consts));
    const mult = Function(`return (${clean(c.mult)})`)();
    fuels.set(c.name, { flammable: round(base), combustible: round(base * mult), grade: c.grade });
  } catch {
    pending.push(c);
  }
}

// Pass 2: entries referencing another fuel's (calculated) flammable trait.
// Every reference in Fluids.java is `X.getTrait(FT_Flammable.class).getHeatEnergy() * k`, where
// X itself is a calculated fuel resolved in pass 1.
for (const c of pending) {
  const ref = c.base.match(/(\w+)\.getTrait\(FT_Flammable\.class\)\.getHeatEnergy\(\)/);
  if (!ref || !fuels.has(ref[1])) {
    console.warn(`skip (unresolved): ${c.name} = ${c.base}`);
    continue;
  }
  const factored = c.base.replace(
    /(\w+)\.getTrait\(FT_Flammable\.class\)\.getHeatEnergy\(\)/, String(fuels.get(ref[1]).flammable));
  const base = Function(...Object.keys(consts), `return (${clean(factored)})`)(...Object.values(consts));
  const mult = Function(`return (${clean(c.mult)})`)();
  fuels.set(c.name, { flammable: round(base), combustible: round(base * mult), grade: c.grade });
}

const lines = fs.readFileSync(DATA, 'utf8').split(/\r?\n/);
const changes = [];
const out = lines.map((line) => {
  const m2 = line.match(/^(\s*new FluidInfo\("([^"]+)", "([^"]+)", )(.*)(\),?\s*)$/);
  if (!m2) return line;
  const id = m2[2];
  const oldName = m2[3];
  // Only rewrite known calculated fuels; other rows keep the extracted literals.
  const fuel = fuels.get(oldName);
  if (!fuel) return line;
  const args = m2[4].split(', ');
  if (args.length < 8) return line;
  // Prefix already consumed id/name/color? No: the prefix is up to the name, so args are
  // [color, temperature, traits, flammableEnergy, fuelGrade, combustionEnergy, ...].
  const before = args.slice(3, 6).join(', ');
  const grade = fuel.grade === 'null' ? 'FluidInfo.FuelGrade.NONE'
    : `FluidInfo.${fuel.grade}`;
  args[3] = `${fuel.flammable}L`;
  args[4] = grade;
  args[5] = `${fuel.combustible}L`;
  const after = args.slice(3, 6).join(', ');
  if (before !== after) changes.push(`${id}: ${before} -> ${after}`);
  return m2[1] + args.join(', ') + m2[5];
});

for (const change of changes) console.log(change);
console.log(`calculated fuels: ${fuels.size}, rows updated: ${changes.length}`);
if (!DRY && changes.length) fs.writeFileSync(DATA, out.join('\n'));
if (DRY) console.log('(dry run, nothing written)');
