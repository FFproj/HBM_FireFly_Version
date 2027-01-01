#!/usr/bin/env node
// Old RenderUF6Tank/RenderPuF6Tank translated the OBJ by (+0.5, 0, +0.5) before drawing
// (glTranslated(x + 0.5, y, z + 0.5)). The ported static model has no such transform, so the
// tank rendered half a block towards -x/-z. Bake the old translation into the vertex data.
//
// Idempotent: only shifts when the model is still centred on the origin (min x or z < 0).
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(import.meta.dirname, '../..');
const MODELS = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/machines');

const files = ['machine_uf6_tank.obj', 'machine_puf6_tank.obj'];
let changed = 0;

for (const name of files) {
  const file = path.join(MODELS, name);
  const source = fs.readFileSync(file, 'utf8');
  const lines = source.split(/\r?\n/);

  let minX = Infinity;
  let minZ = Infinity;
  for (const line of lines) {
    if (!line.startsWith('v ')) continue;
    const parts = line.trim().split(/\s+/);
    minX = Math.min(minX, Number(parts[1]));
    minZ = Math.min(minZ, Number(parts[3]));
  }
  if (!Number.isFinite(minX) || !Number.isFinite(minZ)) {
    console.error(`[tank-offset] ${name}: no vertices found`);
    process.exitCode = 1;
    continue;
  }
  if (minX >= -1e-6 && minZ >= -1e-6) {
    console.log(`[tank-offset] ${name}: already centred (min x=${minX}, z=${minZ})`);
    continue;
  }

  const out = lines.map((line) => {
    if (!line.startsWith('v ')) return line;
    const parts = line.trim().split(/\s+/);
    const x = Number(parts[1]) + 0.5;
    const y = Number(parts[2]);
    const z = Number(parts[3]) + 0.5;
    return `v ${x.toFixed(6)} ${y.toFixed(6)} ${z.toFixed(6)}`;
  });
  fs.writeFileSync(file, out.join('\n'), 'utf8');
  changed++;
  console.log(`[tank-offset] ${name}: shifted x/z by +0.5`);
}

console.log(`[tank-offset] done, changed=${changed}`);
