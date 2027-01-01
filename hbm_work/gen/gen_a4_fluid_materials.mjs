#!/usr/bin/env node
// R5-0: per-group materials for the A4 fluid machines.
//   Fluid -> white (tinted by fluid color at runtime)
//   Glass -> vanilla glass texture (visible glass-like surface)
//   Main  -> machine texture
// Writes the updated OBJ + MTL in place; safe to re-run (strips old usemtl first).
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/machines');

const materialFor = (group) => {
  if (group === 'Fluid') return 'fluid';
  if (group === 'Glass') return 'glass';
  return 'hbm';
};

for (const machine of ['machine_liquefactor', 'machine_solidifier', 'machine_mixer']) {
  const objFile = path.join(RES, `${machine}.obj`);
  const lines = fs.readFileSync(objFile, 'utf8').split(/\r?\n/);
  const out = [];
  for (const line of lines) {
    const trimmed = line.trim();
    if (trimmed.startsWith('usemtl ')) continue; // re-added per group below
    out.push(line);
    if (trimmed.startsWith('o ') || trimmed.startsWith('g ')) {
      out.push(`usemtl ${materialFor(trimmed.slice(2).trim())}`);
    }
  }
  fs.writeFileSync(objFile, out.join('\n'));
  // The mixer's Fluid group needs a liquid-looking sprite; the flat white tint reads as a solid
  // white block for near-white fluids (coolant/solvent). The other two keep the plain white tint.
  const fluidTexture = machine === 'machine_mixer'
    ? 'minecraft:block/water_still' : 'minecraft:block/white_concrete';
  const mtl = [
    'newmtl hbm',
    `map_Kd hbm1201machine:block/${machine}`,
    'newmtl fluid',
    `map_Kd ${fluidTexture}`,
    'newmtl glass',
    'map_Kd minecraft:block/glass',
    ''
  ].join('\n');
  fs.writeFileSync(path.join(RES, `${machine}.mtl`), mtl);
  console.log(`${machine}: materials hbm + fluid + glass`);
}
