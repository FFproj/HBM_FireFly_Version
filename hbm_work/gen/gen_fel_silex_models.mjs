#!/usr/bin/env node
// Port the SILEX and FEL TESR models into the port's canonical SOUTH frame.
//
//   node hbm_work/gen/gen_fel_silex_models.mjs
//
// RenderSILEX rotates 270 deg around Y for SOUTH (x,z) -> (-z, x); RenderFEL rotates 180 deg
// (x,z) -> (-x, -z). Both translate (x+0.5, y, z+0.5). The item variants are shifted so their
// bounding box centre sits at the origin.
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const SRC = path.join(ROOT, 'hbm_work/audit/jarclasses/assets/hbm/models/machines');
const ASSETS = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const OUT = path.join(ASSETS, 'models/machines');
const ITEMS = path.join(OUT, 'items');

const MACHINES = {
  machine_silex: { file: 'silex.obj', rotate: '270' },
  machine_fel: { file: 'fel.obj', rotate: '180' },
};

function transform(name, x, y, z) {
  const rot = MACHINES[name].rotate;
  const [rx, rz] = rot === '270' ? [-z, x] : [-x, -z];
  return [rx + 0.5, y, rz + 0.5];
}

function convert(name, source, dest, shift = [0, 0, 0]) {
  const lines = fs.readFileSync(source, 'utf8').split(/\r?\n/);
  const out = [`# ${name}, canonical SOUTH frame`, `mtllib ${name}.mtl`];
  const cells = new Set();
  for (const raw of lines) {
    const line = raw.trim();
    if (!line || line.startsWith('#')) continue;
    const p = line.split(/\s+/);
    if (p[0] === 'o' || p[0] === 'g') {
      out.push(line, 'usemtl hbm');
    } else if (p[0] === 'v') {
      const r = transform(name, +p[1], +p[2], +p[3]);
      out.push(`v ${(r[0] + shift[0]).toFixed(6)} ${(r[1] + shift[1]).toFixed(6)} ${(r[2] + shift[2]).toFixed(6)}`);
      cells.add(`${Math.floor(r[0])},${Math.floor(r[1])},${Math.floor(r[2])}`);
    } else if (p[0] === 'vn') {
      const [x, y, z] = [+p[1], +p[2], +p[3]];
      const rot = MACHINES[name].rotate;
      const [nx, nz] = rot === '270' ? [-z, x] : [-x, -z];
      out.push(`vn ${nx.toFixed(6)} ${y.toFixed(6)} ${nz.toFixed(6)}`);
    } else if (p[0] === 'vt' || p[0] === 'f') {
      out.push(line);
    }
  }
  fs.writeFileSync(dest, out.join('\n') + '\n');
  return cells;
}

function bounds(file) {
  const lines = fs.readFileSync(file, 'utf8').split(/\r?\n/);
  let mn = [1e9, 1e9, 1e9], mx = [-1e9, -1e9, -1e9];
  for (const line of lines) {
    if (!line.startsWith('v ')) continue;
    const p = line.split(/\s+/).slice(1, 4).map(Number);
    for (let i = 0; i < 3; i++) {
      mn[i] = Math.min(mn[i], p[i]);
      mx[i] = Math.max(mx[i], p[i]);
    }
  }
  return { mn, mx };
}

for (const [name, cfg] of Object.entries(MACHINES)) {
  const source = path.join(SRC, cfg.file);
  const dest = path.join(OUT, `${name}.obj`);
  const cells = convert(name, source, dest);
  fs.writeFileSync(path.join(OUT, `${name}.mtl`),
    `newmtl hbm\nmap_Kd hbm1201machine:block/${name}\n`);
  const { mn, mx } = bounds(dest);
  const shift = [-(mn[0] + mx[0]) / 2, -mn[1], -(mn[2] + mx[2]) / 2];
  convert(name, source, path.join(ITEMS, `${name}.obj`), shift);
  const pts = [...cells].map(s => s.split(',').map(Number));
  const cmn = [0, 1, 2].map(i => Math.min(...pts.map(p => p[i])));
  const cmx = [0, 1, 2].map(i => Math.max(...pts.map(p => p[i])));
  console.log(`${name}: cells=${cells.size} min=${cmn} max=${cmx} model=${mn.map(v=>v.toFixed(2))}..${mx.map(v=>v.toFixed(2))}`);
}
