// Merge the six 1.0.27 soyuz launcher OBJ pieces into one static machine model.
//   node hbm_work/gen/gen_soyuz_launcher_model.mjs
// The old RenderSoyuzLauncher draws at (x+0.5, y-4, z+0.5); the model is baked with that
// offset so the single launcher block (old core at y+4) sits on the pad base.
import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const JAR = path.join(ROOT, 'hbmold/HBM-NTM-[1.0.27_X5687].jar');
const OUT_OBJ = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/machines/soyuz_launcher.obj');
const OUT_MTL = OUT_OBJ.replace(/\.obj$/, '.mtl');

// [file, material, group]. Group names are the animation split used by
// render/machines/soyuz_launcher.json: the four fixed pieces stay chunk-baked, the tower and
// support arms are drawn by the BER (old SoyuzLauncherPronter rotates them by 45 degrees).
const PIECES = [
  ['soyuz_launcher_legs.obj', 'launcher_leg', 'legs'],
  ['soyuz_launcher_table.obj', 'launcher_table', 'table'],
  ['soyuz_launcher_tower_base.obj', 'launcher_tower_base', 'tower_base'],
  ['soyuz_launcher_tower.obj', 'launcher_tower', 'tower'],
  ['soyuz_launcher_support_base.obj', 'launcher_support_base', 'support_base'],
  ['soyuz_launcher_support.obj', 'launcher_support', 'support'],
];

const readJar = (entry) => execFileSync('unzip', ['-p', JAR, entry], { maxBuffer: 64 << 20 }).toString('utf8');

let vCount = 0, vtCount = 0, vnCount = 0;
const v = [], vt = [], vn = [], faces = [];

for (const [file, material, group] of PIECES) {
  const text = readJar(`assets/hbm/models/launch_table/${file}`);
  const vOff = vCount, vtOff = vtCount, vnOff = vnCount;
  let pieceV = 0, pieceVT = 0, pieceVN = 0;
  const pieceFaces = [];
  for (const raw of text.split(/\r?\n/)) {
    const line = raw.trim();
    if (line.startsWith('v ')) {
      const p = line.split(/\s+/).map(Number);
      v.push(`v ${(p[1] + 0.5).toFixed(6)} ${(p[2] - 4).toFixed(6)} ${(p[3] + 0.5).toFixed(6)}`);
      pieceV++;
    } else if (line.startsWith('vt ')) {
      vt.push(line); pieceVT++;
    } else if (line.startsWith('vn ')) {
      vn.push(line); pieceVN++;
    } else if (line.startsWith('f ')) {
      pieceFaces.push(line);
    }
  }
  vCount += pieceV; vtCount += pieceVT; vnCount += pieceVN;
  faces.push(`g ${group}`);
  faces.push(`usemtl ${material}`);
  for (const face of pieceFaces) {
    const parts = face.split(/\s+/).slice(1).map((token) => {
      const [vi, ti, ni] = token.split('/');
      const vv = Number(vi) + vOff;
      const tt = ti ? Number(ti) + vtOff : 0;
      const nn = ni ? Number(ni) + vnOff : 0;
      return ni ? `${vv}/${tt}/${nn}` : (ti ? `${vv}/${tt}` : `${vv}`);
    });
    faces.push(`f ${parts.join(' ')}`);
  }
}

fs.writeFileSync(OUT_OBJ, [
  '# Merged by gen_soyuz_launcher_model.mjs from 1.0.27 launch_table/*.obj',
  '# baked offset (+0.5, -4, +0.5) from RenderSoyuzLauncher',
  ...v, ...vt, ...vn, ...faces, ''
].join('\n'));

fs.writeFileSync(OUT_MTL, ['# Merged soyuz launcher materials',
  ...PIECES.map(([, mat]) => `newmtl ${mat}\nmap_Kd hbm1201machine:block/${mat}`), ''].join('\n'));

console.log(`obj ${OUT_OBJ}`);
console.log(`mtl ${OUT_MTL}`);
console.log(`verts=${vCount} vt=${vtCount} vn=${vnCount} faces=${faces.length}`);
