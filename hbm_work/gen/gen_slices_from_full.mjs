#!/usr/bin/env node
// Regenerate the electrolyser/fluidtank slice OBJs from the full machine OBJ (same world frame),
// preserving group -> material assignment, clipping to the old structure box and writing both
// face windings (the old TESR renderers disabled backface culling).
//
//   node hbm_work/gen/gen_slices_from_full.mjs
//
// fluidtank: Frame -> material "hbm" (models/tank.png), Tank -> material "tank"
//            (block/machine_fluidtank_tank.png, a static tank_AIR surface).
// electrolyser: every group -> "hbm" (models/machines/electrolyser.png).
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const ASSETS = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const MODEL_DIR = path.join(ASSETS, 'models/machines');
const SLICE_DIR = path.join(MODEL_DIR, 'slices');

const MACHINES = {
  machine_electrolyser: {
    bounds: [-1, 0, -5, 3, 3, 5],
    groups: {},
    defaultMaterial: 'hbm',
  },
  machine_fluidtank: {
    bounds: [-2, 0, -1, 2, 2, 1],
    groups: { Frame: 'hbm', Tank: 'tank' },
    defaultMaterial: 'hbm',
  },
};

function parseObj(file) {
  const verts = [], uvs = [], norms = [];
  const faces = []; // {group, ids: [{v,t,n},...]}
  let group = '?';
  for (const raw of fs.readFileSync(file, 'utf8').split(/\r?\n/)) {
    const line = raw.trim();
    if (!line || line.startsWith('#')) continue;
    const p = line.split(/\s+/);
    if (p[0] === 'o' || p[0] === 'g') group = p[1];
    else if (p[0] === 'v') verts.push([+p[1], +p[2], +p[3]]);
    else if (p[0] === 'vt') uvs.push([+p[1], +p[2]]);
    else if (p[0] === 'vn') norms.push([+p[1], +p[2], +p[3]]);
    else if (p[0] === 'f') {
      const ids = p.slice(1).map(tok => {
        const s = tok.split('/');
        return {
          v: parseInt(s[0], 10) - 1,
          t: s[1] ? parseInt(s[1], 10) - 1 : -1,
          n: s[2] ? parseInt(s[2], 10) - 1 : -1,
        };
      });
      for (let i = 1; i + 1 < ids.length; i++) faces.push({ group, ids: [ids[0], ids[i], ids[i + 1]] });
    }
  }
  return { verts, uvs, norms, faces };
}

function point(v, t, n) {
  return {
    x: v[0], y: v[1], z: v[2],
    u: t ? t[0] : 0, vv: t ? t[1] : 0,
    nx: n ? n[0] : 0, ny: n ? n[1] : 0, nz: n ? n[2] : 0,
  };
}

function interp(a, b, t) {
  return {
    x: a.x + (b.x - a.x) * t,
    y: a.y + (b.y - a.y) * t,
    z: a.z + (b.z - a.z) * t,
    u: a.u + (b.u - a.u) * t,
    vv: a.vv + (b.vv - a.vv) * t,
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
    const cur = poly[i], prev = poly[(i + poly.length - 1) % poly.length];
    const ci = inside(cur), pi = inside(prev);
    if (ci) {
      if (!pi) {
        const d = coord(cur) - coord(prev);
        out.push(interp(prev, cur, Math.abs(d) < 1e-12 ? 0 : (value - coord(prev)) / d));
      }
      out.push(cur);
    } else if (pi) {
      const d = coord(cur) - coord(prev);
      out.push(interp(prev, cur, Math.abs(d) < 1e-12 ? 0 : (value - coord(prev)) / d));
    }
  }
  return out;
}

function area(a, b, c) {
  const ux = b.x - a.x, uy = b.y - a.y, uz = b.z - a.z;
  const vx = c.x - a.x, vy = c.y - a.y, vz = c.z - a.z;
  const cx = uy * vz - uz * vy, cy = uz * vx - ux * vz, cz = ux * vy - uy * vx;
  return Math.hypot(cx, cy, cz) * 0.5;
}

function key(p) {
  return [p.x, p.y, p.z, p.u, p.vv, p.nx, p.ny, p.nz]
    .map(v => Math.round(v * 10000) / 10000).join(',');
}

function cellOf(v, lo, hi) {
  return Math.max(lo, Math.min(hi, Math.floor(v + 1e-6)));
}

function run(name, cfg) {
  const [xMin, yMin, zMin, xMax, yMax, zMax] = cfg.bounds;
  const { verts, uvs, norms, faces } = parseObj(path.join(MODEL_DIR, name + '.obj'));
  const cells = new Map();
  const seen = new Set();
  let inTris = 0, outTris = 0, dup = 0;

  for (const face of faces) {
    const material = cfg.groups[face.group] ?? cfg.defaultMaterial;
    const points = face.ids.map(id => point(verts[id.v], id.t >= 0 ? uvs[id.t] : null,
      id.n >= 0 ? norms[id.n] : null));
    inTris++;
    // structure box
    let poly = points;
    poly = clipPlane(poly, 0, xMin, true);
    poly = clipPlane(poly, 0, xMax + 1, false);
    poly = clipPlane(poly, 1, yMin, true);
    poly = clipPlane(poly, 1, yMax + 1, false);
    poly = clipPlane(poly, 2, zMin, true);
    poly = clipPlane(poly, 2, zMax + 1, false);
    for (let i = 1; i + 1 < poly.length; i++) {
      const tri = [poly[0], poly[i], poly[i + 1]];
      if (area(tri[0], tri[1], tri[2]) < 1e-7) continue;
      // Split across every cell the triangle touches; clipping to a single centroid cell would
      // cut away geometry that belongs to the neighbouring cell and leave holes.
      const xs = tri.map(p => p.x), ys = tri.map(p => p.y), zs = tri.map(p => p.z);
      const cx0 = cellOf(Math.min(...xs), xMin, xMax), cx1 = cellOf(Math.max(...xs), xMin, xMax);
      const cy0 = cellOf(Math.min(...ys), yMin, yMax), cy1 = cellOf(Math.max(...ys), yMin, yMax);
      const cz0 = cellOf(Math.min(...zs), zMin, zMax), cz1 = cellOf(Math.max(...zs), zMin, zMax);
      for (let cx = cx0; cx <= cx1; cx++) {
        for (let cy = cy0; cy <= cy1; cy++) {
          for (let cz = cz0; cz <= cz1; cz++) {
            let cellPoly = tri;
            cellPoly = clipPlane(cellPoly, 0, cx, true);
            cellPoly = clipPlane(cellPoly, 0, cx + 1, false);
            cellPoly = clipPlane(cellPoly, 1, cy, true);
            cellPoly = clipPlane(cellPoly, 1, cy + 1, false);
            cellPoly = clipPlane(cellPoly, 2, cz, true);
            cellPoly = clipPlane(cellPoly, 2, cz + 1, false);
            for (let j = 1; j + 1 < cellPoly.length; j++) {
              const t = [cellPoly[0], cellPoly[j], cellPoly[j + 1]];
              if (area(t[0], t[1], t[2]) < 1e-7) continue;
              const k = material + '|' + t.map(key).sort().join('|');
              if (seen.has(k)) { dup++; continue; }
              seen.add(k);
              const cell = [cx, cy, cz];
              const ck = cell.join(',');
              if (!cells.has(ck)) cells.set(ck, []);
              cells.get(ck).push({ cell, material, tri: t });
              outTris++;
            }
          }
        }
      }
    }
  }

  const outDir = path.join(SLICE_DIR, name);
  fs.mkdirSync(outDir, { recursive: true });
  let cellsWith = 0;
  for (let x = xMin; x <= xMax; x++) {
    for (let y = yMin; y <= yMax; y++) {
      for (let z = zMin; z <= zMax; z++) {
        const tris = cells.get(`${x},${y},${z}`) ?? [];
        if (tris.length) cellsWith++;
        const out = [];
        let index = 1;
        for (const { cell, material, tri } of tris) {
          out.push(`usemtl ${material}`);
          const vertsOut = [];
          for (const p of tri) {
            vertsOut.push(`v ${(p.x - cell[0]).toFixed(6)} ${(p.y - cell[1]).toFixed(6)} ${(p.z - cell[2]).toFixed(6)}`);
            vertsOut.push(`vt ${p.u.toFixed(6)} ${p.vv.toFixed(6)}`);
            vertsOut.push(`vn ${p.nx.toFixed(6)} ${p.ny.toFixed(6)} ${p.nz.toFixed(6)}`);
          }
          out.push(...vertsOut);
          // both windings, matching the old renderers' glDisable(GL_CULL_FACE)
          out.push(`f ${index}/${index}/${index} ${index + 1}/${index + 1}/${index + 1} ${index + 2}/${index + 2}/${index + 2}`);
          out.push(`f ${index}/${index}/${index} ${index + 2}/${index + 2}/${index + 2} ${index + 1}/${index + 1}/${index + 1}`);
          index += 3;
        }
        fs.writeFileSync(path.join(outDir, `${x}_${y}_${z}.obj`), out.join('\n') + '\n');
      }
    }
  }
  console.log(`${name}: full tris ${inTris}, written ${outTris}, duplicate ${dup}, cells ${cellsWith}`);
}

for (const [name, cfg] of Object.entries(MACHINES)) run(name, cfg);
