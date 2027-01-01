#!/usr/bin/env node
// Shifts every vertex of a machine OBJ so its (face-referenced) X/Z bounds are centred on the
// given point. Footprints are authored around the master block, so a model whose centre is off
// by half a block has its flanges/windows offset from the structure cells and the port markers
// look misaligned.
//
//   node hbm_work/gen/center_model_xz.mjs machine_orbus 0 0
//
// Idempotent: running it again with the same target is a no-op (it prints the measured centre).
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MODEL_DIR = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/machines');

const [, , machine, cxArg, czArg] = process.argv;
if (!machine || cxArg === undefined || czArg === undefined) {
  console.error('usage: center_model_xz.mjs <machine> <centreX> <centreZ>');
  process.exit(2);
}
const targetX = Number(cxArg);
const targetZ = Number(czArg);
const file = path.join(MODEL_DIR, `${machine}.obj`);
if (!fs.existsSync(file)) {
  console.error(`missing ${file}`);
  process.exit(2);
}

const lines = fs.readFileSync(file, 'utf8').split(/\r?\n/);
const vertices = [];
const used = new Set();
for (const line of lines) {
  if (line.startsWith('v ')) vertices.push(line.slice(2).trim().split(/\s+/).map(Number));
  else if (line.startsWith('f ')) {
    for (const token of line.slice(2).trim().split(/\s+/)) used.add(Number(token.split('/')[0]) - 1);
  }
}

const min = [Infinity, Infinity, Infinity];
const max = [-Infinity, -Infinity, -Infinity];
for (const index of used) {
  const p = vertices[index];
  if (!p) continue;
  for (let i = 0; i < 3; i++) {
    min[i] = Math.min(min[i], p[i]);
    max[i] = Math.max(max[i], p[i]);
  }
}
const centreX = (min[0] + max[0]) / 2;
const centreZ = (min[2] + max[2]) / 2;
const dx = targetX - centreX;
const dz = targetZ - centreZ;
console.log(`${machine}: centre (${centreX.toFixed(3)}, ${centreZ.toFixed(3)}) -> `
  + `(${targetX}, ${targetZ}) shift (${dx.toFixed(3)}, ${dz.toFixed(3)})`);
if (Math.abs(dx) < 0.001 && Math.abs(dz) < 0.001) {
  console.log('already centred');
  process.exit(0);
}

const round = (value) => Number(value.toFixed(6));
let shifted = 0;
for (let i = 0; i < lines.length; i++) {
  if (!lines[i].startsWith('v ')) continue;
  const p = lines[i].slice(2).trim().split(/\s+/).map(Number);
  lines[i] = `v ${round(p[0] + dx)} ${round(p[1])} ${round(p[2] + dz)}`;
  shifted++;
}
fs.writeFileSync(file, lines.join('\n'));
console.log(`shifted ${shifted} vertices`);
