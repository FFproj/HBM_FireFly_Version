#!/usr/bin/env node
// Storage drum model: RenderStorageDrum translates (0.5, 0, 0.5), no rotation.
import fs from 'node:fs';
import path from 'node:path';
const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const SRC = path.join(ROOT, 'hbm_work/audit/jarclasses/assets/hbm/models/machines/drum.obj');
const OUT = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/machines');
const lines = fs.readFileSync(SRC, 'utf8').split(/\r?\n/);
const canvas = [];
for (const line of lines) {
  const p = line.trim().split(/\s+/);
  if (p[0] === 'mtllib') continue;
  if (p[0] === 'usemtl') { canvas.push('usemtl hbm'); continue; }
  if (p[0] === 'o' || p[0] === 'g') { canvas.push(line); canvas.push('usemtl hbm'); continue; }
  if (p[0] === 'v') { canvas.push(`v ${(+p[1] + 0.5).toFixed(6)} ${p[2]} ${(+p[3] + 0.5).toFixed(6)}`); continue; }
  if (line.trim() !== '') canvas.push(line);
}
fs.writeFileSync(path.join(OUT, 'machine_storage_drum.obj'), canvas.join('\n') + '\n');
fs.writeFileSync(path.join(OUT, 'machine_storage_drum.mtl'), 'newmtl hbm\nmap_Kd hbm1201machine:block/machine_storage_drum\n');
console.log('storage drum model written');
