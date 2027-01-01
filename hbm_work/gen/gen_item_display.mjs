#!/usr/bin/env node
// Recomputes an OBJ block item's GUI/hand display transforms from the model bounding box.
//
//   node hbm_work/gen/gen_item_display.mjs <item ...> [--fill 0.85]
//
// The project convention (charger/ashpit/flare/foundry) is:
//   scale      = fill / longest model dimension
//   translation= Ry(225) * Rx(30) * (blockCentre - modelCentre) * 16 * scale   [item pixels]
// with rotation [30, 225, 0]. Models authored in different units (0..1 blocks or 0..16) work
// because both the centre offset and the scale derive from the same bbox.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const ASSETS = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const args = process.argv.slice(2);
const fillIndex = args.indexOf('--fill');
const FILL = fillIndex >= 0 ? Number(args[fillIndex + 1]) : 0.85;
const fillValueIndex = fillIndex >= 0 ? fillIndex + 1 : -1;
const items = args.filter((arg, index) =>
  arg !== '--fill' && index !== fillValueIndex);

const DEG = Math.PI / 180;

function objBounds(modelLocation) {
  const [namespace, ...rest] = modelLocation.split(':');
  const relative = rest.join(':');
  const base = namespace === 'hbm1201machine'
    ? ASSETS : path.join(ROOT, 'assets', namespace);
  const file = path.join(base, relative);
  const text = fs.readFileSync(file, 'utf8');
  const min = [Infinity, Infinity, Infinity];
  const max = [-Infinity, -Infinity, -Infinity];
  for (const line of text.split(/\r?\n/)) {
    if (!line.startsWith('v ')) continue;
    const p = line.slice(2).trim().split(/\s+/).map(Number);
    for (let i = 0; i < 3; i++) {
      min[i] = Math.min(min[i], p[i]);
      max[i] = Math.max(max[i], p[i]);
    }
  }
  return { min, max };
}

const round = (value) => Math.round(value * 1e4) / 1e4;

for (const item of items) {
  const file = path.join(ASSETS, 'models/item', `${item}.json`);
  const json = JSON.parse(fs.readFileSync(file, 'utf8'));
  if (!json.model) {
    console.error(`${item}: item model has no "model" (not an OBJ item)`);
    continue;
  }
  const { min, max } = objBounds(json.model);
  const centre = [0, 1, 2].map((i) => (min[i] + max[i]) / 2);
  const size = [0, 1, 2].map((i) => max[i] - min[i]);
  const longest = Math.max(...size);
  const scale = FILL / longest;

  // Rotate (blockCentre - modelCentre) * 16 * scale by Ry(225) then Rx(30).
  const dx = (0.5 - centre[0]) * 16 * scale;
  const dy = (0.5 - centre[1]) * 16 * scale;
  const dz = (0.5 - centre[2]) * 16 * scale;
  const yRad = 225 * DEG, xRad = 30 * DEG;
  const x1 = dx * Math.cos(yRad) + dz * Math.sin(yRad);
  const z1 = -dx * Math.sin(yRad) + dz * Math.cos(yRad);
  const y1 = dy;
  const y2 = y1 * Math.cos(xRad) - z1 * Math.sin(xRad);
  const z2 = y1 * Math.sin(xRad) + z1 * Math.cos(xRad);

  const transform = {
    rotation: [30, 225, 0],
    translation: [round(x1), round(y2), round(z2)],
    scale: [round(scale), round(scale), round(scale)]
  };
  json.display = {
    gui: transform,
    ground: transform,
    fixed: transform,
    thirdperson_righthand: transform,
    firstperson_righthand: transform
  };
  fs.writeFileSync(file, JSON.stringify(json, null, 2) + '\n');
  console.log(`${item}: size=${size.map(round).join('x')} scale=${round(scale)} ` +
    `translation=[${transform.translation.join(', ')}]`);
}
