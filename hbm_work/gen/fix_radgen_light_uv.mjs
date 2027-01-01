#!/usr/bin/env node
// fix_radgen_light_uv.mjs — the old RadGen "Light" group was rendered with texturing disabled
// (solid green in RenderRadGen), so its faces have no vt entries (`v//vn`). The modern static
// model loader requires a UV and fails to bake with IndexOutOfBounds(-1). Give those faces a
// constant sample from the orange indicator panel of machine_radgen.png so the model bakes.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const files = [
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/machines/machine_radgen.obj',
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/machines/items/machine_radgen.obj'
];

// Orange panel in machine_radgen.png: pixels around (156, 20) of 238x171. The loader uses
// flip_v=true, so the OBJ v coordinate is 1 - y/height.
const U = 0.655;
const V = 0.883;

for (const rel of files) {
  const file = path.join(ROOT, rel);
  const lines = fs.readFileSync(file, 'utf8').split(/\r?\n/);
  let vtCount = 0;
  let lastVt = -1;
  for (let i = 0; i < lines.length; i++) {
    if (lines[i].startsWith('vt ')) {
      vtCount++;
      lastVt = i;
    }
  }
  const newIndex = vtCount + 1;
  if (lastVt < 0) throw new Error(`${rel}: no vt lines; cannot append`);
  lines.splice(lastVt + 1, 0, `vt ${U.toFixed(3)} ${V.toFixed(3)}`);

  let replaced = 0;
  for (let i = 0; i < lines.length; i++) {
    if (!lines[i].startsWith('f ')) continue;
    if (!lines[i].includes('//')) continue;
    lines[i] = lines[i].replace(/(\d+)\/\/(\d+)/g, (_, v, vn) => {
      replaced++;
      return `${v}/${newIndex}/${vn}`;
    });
  }
  fs.writeFileSync(file, lines.join('\n'));
  console.log(`${rel}: vt=${newIndex}, tokens=${replaced}`);
}
