#!/usr/bin/env node
// R5-0 glass fix: the old Glass group has a constant UV on every vertex, so a real glass texture
// samples one pixel (looks solid or invisible). Re-project each Glass face onto its dominant axis
// and normalize to 0..1 over the Glass group's bbox, giving a proper glass pattern.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/machines');

for (const machine of ['machine_liquefactor', 'machine_solidifier']) {
  const file = path.join(RES, `${machine}.obj`);
  const lines = fs.readFileSync(file, 'utf8').split(/\r?\n/);
  const verts = [];
  const vts = [];
  const faces = [];
  const parsed = [];
  let group = null;
  for (const line of lines) {
    const t = line.trim();
    if (t.startsWith('v ')) verts.push(t.slice(2).trim().split(/\s+/).map(Number));
    else if (t.startsWith('vt ')) vts.push(t.slice(3).trim());
    if (t.startsWith('o ') || t.startsWith('g ')) group = t.slice(2).trim();
    if (t.startsWith('f ')) {
      const tokens = t.slice(2).trim().split(/\s+/).map((tok) => {
        const [v, vt, vn] = tok.split('/');
        return { v: Number(v), vt: vt ? Number(vt) : null, vn: vn ? Number(vn) : null };
      });
      faces.push({ group, tokens });
    }
  }

  // Glass bbox
  const gv = [];
  for (const face of faces) {
    if (face.group !== 'Glass') continue;
    for (const tok of face.tokens) gv.push(verts[tok.v - 1]);
  }
  if (gv.length === 0) { console.log(`${machine}: no Glass group`); continue; }
  const min = [Infinity, Infinity, Infinity];
  const max = [-Infinity, -Infinity, -Infinity];
  for (const p of gv) for (let k = 0; k < 3; k++) {
    min[k] = Math.min(min[k], p[k]); max[k] = Math.max(max[k], p[k]);
  }
  const span = [0, 1, 2].map((k) => Math.max(1e-6, max[k] - min[k]));

  const newVts = [...vts];
  for (const face of faces) {
    if (face.group !== 'Glass') continue;
    const p0 = verts[face.tokens[0].v - 1];
    const p1 = verts[face.tokens[1].v - 1];
    const p2 = verts[face.tokens[2].v - 1];
    const ux = p1[0] - p0[0], uy = p1[1] - p0[1], uz = p1[2] - p0[2];
    const wx = p2[0] - p0[0], wy = p2[1] - p0[1], wz = p2[2] - p0[2];
    const nx = uy * wz - uz * wy;
    const ny = uz * wx - ux * wz;
    const nz = ux * wy - uy * wx;
    const ax = Math.abs(nx), ay = Math.abs(ny), az = Math.abs(nz);
    let axis = 2;
    if (ax >= ay && ax >= az) axis = 0;
    else if (ay >= ax && ay >= az) axis = 1;
    for (const tok of face.tokens) {
      const p = verts[tok.v - 1];
      let u, v;
      if (axis === 0) { u = (p[2] - min[2]) / span[2]; v = (p[1] - min[1]) / span[1]; }
      else if (axis === 1) { u = (p[0] - min[0]) / span[0]; v = (p[2] - min[2]) / span[2]; }
      else { u = (p[0] - min[0]) / span[0]; v = (p[1] - min[1]) / span[1]; }
      // UVs are appended; remember the index for this token.
      tok.vt = newVts.length + 1;
      newVts.push(`${u.toFixed(6)} ${v.toFixed(6)}`);
    }
  }

  // Re-emit: keep original header/geometry, replace all vt with newVts, and rewrite Glass faces.
  const out = [];
  let faceIndex = 0;
  for (const line of lines) {
    const t = line.trim();
    if (t.startsWith('vt ')) continue;
    if (t.startsWith('f ')) {
      const face = faces[faceIndex++];
      if (face.group === 'Glass') {
        out.push('f ' + face.tokens.map((tok) =>
          `${tok.v}/${tok.vt}${tok.vn ? '/' + tok.vn : ''}`).join(' '));
        continue;
      }
    }
    out.push(line);
    if (t.startsWith('v ')) {
      // insert all vt after the last vertex? Simpler: emit vts at the end of the vertex block.
    }
  }
  // Emit new vt entries just before the first face.
  const firstFace = out.findIndex((l) => l.trim().startsWith('f '));
  const vtsText = newVts.map((vt) => `vt ${vt}`);
  out.splice(firstFace < 0 ? out.length : firstFace, 0, ...vtsText);
  fs.writeFileSync(file, out.join('\n'));
  console.log(`${machine}: Glass UVs remapped (${gv.length} vertices)`);
}
