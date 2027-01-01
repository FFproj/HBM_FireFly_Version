#!/usr/bin/env node
// Radgen model: RenderRadGen rotates 270 deg for SOUTH, translate (0.5, 0, 0.5).
import fs from 'node:fs';
import path from 'node:path';
const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const SRC = path.join(ROOT, 'hbm_work/audit/jarclasses/assets/hbm/models/machines/radgen.obj');
const OUT = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/machines');
const lines = fs.readFileSync(SRC, 'utf8').split(/\r?\n/);
const canvas = [];
for (const line of lines) {
  const p = line.trim().split(/\s+/);
  if (p[0] === 'mtllib') continue;
  if (p[0] === 'usemtl') { canvas.push('usemtl hbm'); continue; }
  if (p[0] === 'o' || p[0] === 'g') {
    canvas.push(line);
    canvas.push('usemtl hbm');
    continue;
  }
  if (p[0] === 'v') {
    canvas.push(`v ${(-(+p[3]) + 0.5).toFixed(6)} ${p[2]} ${((+p[1]) + 0.5).toFixed(6)}`);
    continue;
  }
  if (line.trim() !== '') canvas.push(line);
}
fs.writeFileSync(path.join(OUT, 'machine_radgen.obj'), canvas.join('\n') + '\n');
fs.writeFileSync(path.join(OUT, 'machine_radgen.mtl'), 'newmtl hbm\nmap_Kd hbm1201machine:block/machine_radgen\n');
let mn=[1e9,1e9,1e9], mx=[-1e9,-1e9,-1e9];
for (const line of canvas) { if (!line.startsWith('v ')) continue; const p=line.split(/\s+/).slice(1,4).map(Number); for(let i=0;i<3;i++){mn[i]=Math.min(mn[i],p[i]);mx[i]=Math.max(mx[i],p[i]);} }
const shift=[-(mn[0]+mx[0])/2, -mn[1], -(mn[2]+mx[2])/2];
fs.writeFileSync(path.join(OUT, 'items/machine_radgen.obj'), canvas.map(line => { if(!line.startsWith('v ')) return line; const p=line.split(/\s+/); return `v ${(+p[1]+shift[0]).toFixed(6)} ${(+p[2]+shift[1]).toFixed(6)} ${(+p[3]+shift[2]).toFixed(6)}`; }).join('\n') + '\n');
console.log('radgen', mn.map(v=>v.toFixed(2)), mx.map(v=>v.toFixed(2)));
