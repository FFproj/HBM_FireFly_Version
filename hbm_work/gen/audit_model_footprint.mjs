#!/usr/bin/env node
// Compares each machine's OBJ X/Z bounds with its declared multiblock footprint.
//
//   node hbm_work/gen/audit_model_footprint.mjs [--verbose]
//
// Footprints (MachineFootprints) are authored in block-local coordinates for facing=SOUTH, i.e.
// the master block occupies [0,1] and the model should span [minX,maxX] x [minZ,maxZ]. Machines
// whose model centre is not the footprint centre have their flanges/windows offset from the
// structure cells — that is exactly what makes port markers look misaligned.
//
// Exit code 1 when a model hangs off its footprint by more than 0.6 blocks (a real half-cell+
// shift); smaller overhangs are treated as decorative frames.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH_RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const FOOTPRINTS = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachineFootprints.java');
const TOLERANCE = 0.6;

const footprints = [];
for (const match of fs.readFileSync(FOOTPRINTS, 'utf8').matchAll(
  /m\.put\("([a-z0-9_]+)", new MultiblockHelper\.Footprint\((-?[\d.]+), (-?[\d.]+), (-?[\d.]+), (-?[\d.]+)\)\)/g)) {
  footprints.push({
    id: match[1],
    minX: Number(match[2]),
    maxX: Number(match[3]),
    minZ: Number(match[4]),
    maxZ: Number(match[5])
  });
}

function bounds(file) {
  const vertices = [];
  const used = new Set();
  for (const line of fs.readFileSync(file, 'utf8').split(/\r?\n/)) {
    if (line.startsWith('v ')) {
      vertices.push(line.slice(2).trim().split(/\s+/).map(Number));
    } else if (line.startsWith('f ')) {
      for (const token of line.slice(2).trim().split(/\s+/)) {
        used.add(Number(token.split('/')[0]) - 1);
      }
    }
  }
  const min = [Infinity, Infinity, Infinity];
  const max = [-Infinity, -Infinity, -Infinity];
  // Unused vertices (left over from the Blender export) must not widen the bounds.
  for (const index of used) {
    const p = vertices[index];
    if (!p) continue;
    for (let i = 0; i < 3; i++) {
      min[i] = Math.min(min[i], p[i]);
      max[i] = Math.max(max[i], p[i]);
    }
  }
  return { min, max };
}

const verbose = process.argv.includes('--verbose');
let failures = 0;
let checked = 0;
for (const fp of footprints) {
  const model = path.join(MACH_RES, 'models/machines', `${fp.id}.obj`);
  if (!fs.existsSync(model)) continue;
  const { min, max } = bounds(model);
  checked++;
  const dx = Math.max(0, fp.minX - min[0], max[0] - fp.maxX);
  const dz = Math.max(0, fp.minZ - min[2], max[2] - fp.maxZ);
  const off = Math.max(dx, dz);
  const centreOffX = (min[0] + max[0]) / 2 - (fp.minX + fp.maxX) / 2;
  const centreOffZ = (min[2] + max[2]) / 2 - (fp.minZ + fp.maxZ) / 2;
  const line = `${fp.id}: model x[${min[0].toFixed(2)},${max[0].toFixed(2)}] `
    + `z[${min[2].toFixed(2)},${max[2].toFixed(2)}] vs footprint `
    + `x[${fp.minX},${fp.maxX}] z[${fp.minZ},${fp.maxZ}] `
    + `centreOff=(${centreOffX.toFixed(2)},${centreOffZ.toFixed(2)}) hang=${off.toFixed(2)}`;
  if (off > TOLERANCE) {
    failures++;
    console.log(`FAIL ${line}`);
  } else if (verbose || Math.abs(centreOffX) > 0.01 || Math.abs(centreOffZ) > 0.01) {
    console.log(`ok   ${line}`);
  }
}
console.log(`model/footprint audit: checked=${checked} FAIL=${failures}`);
process.exit(failures ? 1 : 0);
