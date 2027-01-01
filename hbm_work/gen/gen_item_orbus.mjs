#!/usr/bin/env node
// Builds the Orbus inventory model from the machine OBJ.
//
//   node hbm_work/gen/gen_item_orbus.mjs
//
// machine_orbus.obj was re-centred on its footprint (x/z -2..2, so the machine is centred on the
// master block *corner* — the old RenderOrbus frame). The inventory/hand transforms are authored
// around the previous block-centre frame, so the item copy shifts the geometry back by +0.5 and
// drops the `Fluid` sphere group (the item shows the empty tank).
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MODELS = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/machines');
const SOURCE = path.join(MODELS, 'machine_orbus.obj');
const OUT = path.join(MODELS, 'items/machine_orbus.obj');
const SHIFT = 0.5;

const round = (value) => Number(value.toFixed(6));
const lines = fs.readFileSync(SOURCE, 'utf8').split(/\r?\n/);
const out = [];
let skip = false;
for (const line of lines) {
  const marker = /^(?:o|g)\s+(.+?)\s*$/.exec(line);
  if (marker) skip = marker[1] === 'Fluid';
  if (skip) continue;
  if (line.startsWith('v ')) {
    const p = line.slice(2).trim().split(/\s+/).map(Number);
    out.push(`v ${round(p[0] + SHIFT)} ${round(p[1])} ${round(p[2] + SHIFT)}`);
  } else if (line.startsWith('f ')) {
    // Faces still reference the full vertex list; keep every `v` and only drop the group's faces.
    out.push(line);
  } else {
    out.push(line);
  }
}

// Holes where the dropped group's faces were: the vertex lines stay (they are harmless and keep
// the face indices valid).
fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, out.join('\n'));
console.log(`wrote ${path.relative(ROOT, OUT)}`);
