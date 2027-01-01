#!/usr/bin/env node
// Generates the fluid tag files for the ported fluid table.
//
//   node hbm_work/gen/gen_fluid_tags.mjs
//
// Output: hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201resource/tags/fluids/*.json
//
// Tags are the modern replacement for the old integer fluid ids when code wants a *class* of
// fluid (any gas, any corrosive liquid, any fuel) instead of one exact type. They are derived from
// the same FluidInfo flags the legacy traits used, so they cannot drift from FluidData.java.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const FLUID_DATA = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource/common/fluid/FluidData.java');
const OUT_DIR = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201resource/tags/fluids');
const NS = 'hbm1201resource';

// FluidInfo flag bits (duplicated from the Java record; a mismatch is a build-time bug).
const GASEOUS = 1, GASEOUS_ART = 1 << 1, LIQUID = 1 << 2, VISCOUS = 1 << 3, PLASMA = 1 << 4,
  ANTIMATTER = 1 << 5, LEAD_CONTAINER = 1 << 6, NO_CONTAINER = 1 << 7, UNSIPHONABLE = 1 << 9,
  POISON = 1 << 11, POLLUTING = 1 << 13, HEATABLE = 1 << 14, COOLABLE = 1 << 15;

/** name -> predicate over a parsed FluidInfo row. */
const TAGS = {
  liquid: (f) => (f.traits & LIQUID) !== 0,
  gaseous: (f) => (f.traits & (GASEOUS | GASEOUS_ART)) !== 0,
  plasma: (f) => (f.traits & PLASMA) !== 0,
  antimatter: (f) => (f.traits & ANTIMATTER) !== 0,
  viscous: (f) => (f.traits & VISCOUS) !== 0,
  corrosive: (f) => f.corrosive > 0,
  highly_corrosive: (f) => f.corrosive > 50,
  radioactive: (f) => f.radiation > 0,
  flammable: (f) => f.flammableEnergy > 0,
  polluting: (f) => (f.traits & POLLUTING) !== 0,
  poison: (f) => (f.traits & POISON) !== 0 || f.poison > 0,
  smoke: (f) => f.id === 'smoke' || f.id === 'smoke_leaded' || f.id === 'smoke_poison',
  lead_container: (f) => (f.traits & LEAD_CONTAINER) !== 0,
  heatable: (f) => (f.traits & HEATABLE) !== 0,
  coolable: (f) => (f.traits & COOLABLE) !== 0
};

const FUEL_TAGS = {
  'fuel/high': 'HIGH',
  'fuel/medium': 'MEDIUM',
  'fuel/low': 'LOW'
};

const text = fs.readFileSync(FLUID_DATA, 'utf8');
const rows = [];
for (const match of text.matchAll(/new FluidInfo\(([\s\S]*?)\)\s*,?\s*\n/g)) {
  const args = match[1].split(',').map((s) => s.trim());
  if (args.length < 16) continue;
  rows.push({
    id: args[0].replace(/"/g, ''),
    traits: evalTraits(args[4]),
    // Java literals carry suffixes (256000000L, 0.1F) — parseFloat stops at them, Number does not.
    flammableEnergy: parseFloat(args[5]) || 0,
    fuelGrade: args[6].replace('FluidInfo.FuelGrade.', ''),
    corrosive: parseFloat(args[8]) || 0,
    poison: parseFloat(args[9]) || 0,
    radiation: parseFloat(args[10]) || 0
  });
}

/** Evaluates the traits expression, e.g. `FluidInfo.LIQUID | FluidInfo.VISCOUS`. */
function evalTraits(expr) {
  const cleaned = expr.replace(/FluidInfo\./g, '').replace(/\b[A-Z][A-Z_]*\b/g, (name) =>
    String({
      GASEOUS, GASEOUS_ART, LIQUID, VISCOUS, PLASMA, ANTIMATTER, LEAD_CONTAINER, NO_CONTAINER,
      UNSIPHONABLE, POISON, POLLUTING, HEATABLE, COOLABLE
    }[name] ?? 0));
  try {
    return Function(`"use strict";return (${cleaned});`)();
  } catch {
    return 0;
  }
}

fs.mkdirSync(OUT_DIR, { recursive: true });
for (const file of fs.readdirSync(OUT_DIR, { recursive: true })) {
  if (String(file).endsWith('.json')) fs.rmSync(path.join(OUT_DIR, String(file)));
}

let written = 0;
const summary = [];
for (const [tag, predicate] of Object.entries(TAGS)) {
  const values = rows.filter(predicate).map((row) => fluidKey(row.id));
  writeTag(tag, values);
  summary.push(`${tag}=${values.length}`);
  written++;
}
for (const [tag, grade] of Object.entries(FUEL_TAGS)) {
  const values = rows.filter((row) => row.fuelGrade === grade).map((row) => fluidKey(row.id));
  writeTag(tag, values);
  summary.push(`${tag}=${values.length}`);
  written++;
}

/** Water/lava are vanilla fluids registered as minecraft:water / minecraft:lava. */
function fluidKey(id) {
  return id === 'water' || id === 'lava' ? `minecraft:${id}` : `${NS}:${id}`;
}

function writeTag(tag, values) {
  const file = path.join(OUT_DIR, `${tag}.json`);
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, `${JSON.stringify({ replace: false, values }, null, 2)}\n`);
}

console.log(`fluids=${rows.length} tags=${written}`);
console.log(summary.join(' '));
