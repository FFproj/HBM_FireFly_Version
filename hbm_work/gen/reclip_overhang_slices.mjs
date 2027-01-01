#!/usr/bin/env node
// Re-clip the overhang slice models of machine_electrolyser / machine_fluidtank to the old
// structure box, moving boundary triangles into the kept cells instead of discarding them.
//
// Source is the untouched backup: hbm_work/backup/slices_original/<machine>/
// Output overwrites the kept-cell OBJs under assets/.../models/machines/slices/<machine>/.
//
//   node hbm_work/gen/reclip_overhang_slices.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const SRC_ROOT = path.join(ROOT, 'hbm_work/backup/slices_original');
const OUT_ROOT = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/machines/slices');

// cell bounds are inclusive; world box is [min, max+1].
const MACHINES = {
  machine_electrolyser: { min: [-1, 0, -5], max: [3, 3, 5] },
  machine_fluidtank: { min: [-2, 0, -1], max: [2, 2, 1] },
};

function parseObj(file) {
  const verts = [], uvs = [], norms = [], faces = [];
  for (const raw of fs.readFileSync(file, 'utf8').split(/\r?\n/)) {
    const line = raw.trim();
    if (!line || line.startsWith('#')) continue;
    const p = line.split(/\s+/);
    if (p[0] === 'v') verts.push([+p[1], +p[2], +p[3]]);
    else if (p[0] === 'vt') uvs.push([+p[1], p[2] === undefined ? 0 : +p[2]]);
    else if (p[0] === 'vn') norms.push([+p[1], +p[2], +p[3]]);
    else if (p[0] === 'f') {
      const poly = p.slice(1).map(tok => {
        const ids = tok.split('/');
        const vi = parseInt(ids[0], 10);
        const ti = ids[1] ? parseInt(ids[1], 10) : 0;
        const ni = ids[2] ? parseInt(ids[2], 10) : 0;
        return {
          v: vi < 0 ? verts.length + vi : vi - 1,
          t: ti < 0 ? uvs.length + ti : (ti > 0 ? ti - 1 : -1),
          n: ni < 0 ? norms.length + ni : (ni > 0 ? ni - 1 : -1),
        };
      });
      for (let i = 1; i + 1 < poly.length; i++) faces.push([poly[0], poly[i], poly[i + 1]]);
    }
  }
  return { verts, uvs, norms, faces };
}

function interpolate(a, b, t) {
  return {
    x: a.x + (b.x - a.x) * t,
    y: a.y + (b.y - a.y) * t,
    z: a.z + (b.z - a.z) * t,
    u: a.u + (b.u - a.u) * t,
    v: a.v + (b.v - a.v) * t,
    nx: a.nx + (b.nx - a.nx) * t,
    ny: a.ny + (b.ny - a.ny) * t,
    nz: a.nz + (b.nz - a.nz) * t,
  };
}

function clipPlane(poly, axis, value, keepGreater) {
  const out = [];
  const coord = p => axis === 0 ? p.x : axis === 1 ? p.y : p.z;
  const inside = p => keepGreater ? coord(p) >= value - 1e-9 : coord(p) <= value + 1e-9;
  for (let i = 0; i < poly.length; i++) {
    const cur = poly[i];
    const prev = poly[(i + poly.length - 1) % poly.length];
    const ci = inside(cur), pi = inside(prev);
    if (ci) {
      if (!pi) {
        const denom = coord(cur) - coord(prev);
        const t = Math.abs(denom) < 1e-12 ? 0 : (value - coord(prev)) / denom;
        out.push(interpolate(prev, cur, t));
      }
      out.push(cur);
    } else if (pi) {
      const denom = coord(cur) - coord(prev);
      const t = Math.abs(denom) < 1e-12 ? 0 : (value - coord(prev)) / denom;
      out.push(interpolate(prev, cur, t));
    }
  }
  return out;
}

function triArea(a, b, c) {
  const ux = b.x - a.x, uy = b.y - a.y, uz = b.z - a.z;
  const vx = c.x - a.x, vy = c.y - a.y, vz = c.z - a.z;
  const cx = uy * vz - uz * vy, cy = uz * vx - ux * vz, cz = ux * vy - uy * vx;
  return Math.sqrt(cx * cx + cy * cy + cz * cz) * 0.5;
}

function roundKey(p) {
  return [p.x, p.y, p.z, p.u, p.v, p.nx, p.ny, p.nz]
    .map(v => Math.round(v * 10000) / 10000).join(',');
}

function clampCell(v, lo, hi) {
  return Math.max(lo, Math.min(hi, Math.floor(v + 1e-6)));
}

function processMachine(name, bounds) {
  const srcDir = path.join(SRC_ROOT, name);
  const outDir = path.join(OUT_ROOT, name);
  const [xMin, yMin, zMin] = bounds.min;
  const [xMax, yMax, zMax] = bounds.max;
  const bx0 = xMin, bx1 = xMax + 1;
  const by0 = yMin, by1 = yMax + 1;
  const bz0 = zMin, bz1 = zMax + 1;

  const cells = new Map(); // cellKey -> triangle list
  const seen = new Set();
  let readTris = 0, clippedOut = 0, duplicate = 0;

  for (const file of fs.readdirSync(srcDir)) {
    if (!file.endsWith('.obj')) continue;
    const m = file.slice(0, -4).match(/^(-?\d+)_(-?\d+)_(-?\d+)$/);
    if (!m) continue;
    const cell = [Number(m[1]), Number(m[2]), Number(m[3])];
    const { verts, uvs, norms, faces } = parseObj(path.join(srcDir, file));
    for (const [ia, ib, ic] of faces) {
      const mk = ids => ({
        x: verts[ids.v][0] + cell[0],
        y: verts[ids.v][1] + cell[1],
        z: verts[ids.v][2] + cell[2],
        u: ids.t >= 0 ? uvs[ids.t][0] : 0,
        v: ids.t >= 0 ? uvs[ids.t][1] : 0,
        nx: ids.n >= 0 ? norms[ids.n][0] : 0,
        ny: ids.n >= 0 ? norms[ids.n][1] : 0,
        nz: ids.n >= 0 ? norms[ids.n][2] : 0,
      });
      readTris++;
      let poly = [mk(ia), mk(ib), mk(ic)];
      poly = clipPlane(poly, 0, bx0, true);
      poly = clipPlane(poly, 0, bx1, false);
      poly = clipPlane(poly, 1, by0, true);
      poly = clipPlane(poly, 1, by1, false);
      poly = clipPlane(poly, 2, bz0, true);
      poly = clipPlane(poly, 2, bz1, false);
      for (let i = 1; i + 1 < poly.length; i++) {
        const tri = [poly[0], poly[i], poly[i + 1]];
        if (triArea(tri[0], tri[1], tri[2]) < 1e-7) { clippedOut++; continue; }
        const cx = (tri[0].x + tri[1].x + tri[2].x) / 3;
        const cy = (tri[0].y + tri[1].y + tri[2].y) / 3;
        const cz = (tri[0].z + tri[1].z + tri[2].z) / 3;
        const c = [clampCell(cx, xMin, xMax), clampCell(cy, yMin, yMax), clampCell(cz, zMin, zMax)];
        const key = [tri[0], tri[1], tri[2]].map(roundKey).sort().join('|');
        if (seen.has(key)) { duplicate++; continue; }
        seen.add(key);
        const ck = c.join(',');
        if (!cells.has(ck)) cells.set(ck, []);
        cells.get(ck).push({ cell: c, tri });
      }
    }
  }

  // Write every cell in the structure box; kept RENDER cells get their merged geometry.
  fs.mkdirSync(outDir, { recursive: true });
  let writtenTris = 0, cellsWithGeometry = 0;
  for (let x = xMin; x <= xMax; x++) {
    for (let y = yMin; y <= yMax; y++) {
      for (let z = zMin; z <= zMax; z++) {
        const key = `${x},${y},${z}`;
        const tris = cells.get(key) ?? [];
        if (tris.length) cellsWithGeometry++;
        const out = ['usemtl hbm'];
        let index = 1;
        for (const { tri } of tris) {
          for (const p of tri) {
            out.push(`v ${(p.x - x).toFixed(6)} ${(p.y - y).toFixed(6)} ${(p.z - z).toFixed(6)}`);
            out.push(`vt ${p.u.toFixed(6)} ${p.v.toFixed(6)}`);
            out.push(`vn ${p.nx.toFixed(6)} ${p.ny.toFixed(6)} ${p.nz.toFixed(6)}`);
          }
          out.push(`f ${index}/${index}/${index} ${index + 1}/${index + 1}/${index + 1} ${index + 2}/${index + 2}/${index + 2}`);
          index += 3;
          writtenTris++;
        }
        fs.writeFileSync(path.join(outDir, `${x}_${y}_${z}.obj`), out.join('\n') + '\n');
      }
    }
  }
  console.log(`${name}: read ${readTris} tris, kept ${writtenTris}, duplicate ${duplicate}, ` +
    `degenerate ${clippedOut}, cells-with-geometry ${cellsWithGeometry}`);
}

for (const [name, bounds] of Object.entries(MACHINES)) processMachine(name, bounds);
