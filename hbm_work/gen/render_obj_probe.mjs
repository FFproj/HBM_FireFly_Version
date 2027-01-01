#!/usr/bin/env node
// render_obj_probe.mjs — orthographic PNG render of a machine OBJ with its port cells drawn,
// so port-vs-model alignment can be inspected without launching the game.
//
// Usage: node hbm_work/gen/render_obj_probe.mjs <machine> [views]
//   views: comma list of +x,-x,+y,-y,+z,-z (default: +z,+x)
// Output: hbm_work/audit/probe/<machine>-<view>.png
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine');
const JAVA = path.join(MACH, 'src/main/java/org/ffp/hbm1201machine/common/init');
const ASSETS = path.join(MACH, 'src/main/resources/assets/hbm1201machine/models/machines');
const OUT = path.join(ROOT, 'hbm_work/audit/probe');
const read = (f) => (fs.existsSync(f) ? fs.readFileSync(f, 'utf8') : '');
const W = 900, H = 620;

// ---- data --------------------------------------------------------------------------------
const ports = new Map();
for (const m of read(path.join(JAVA, 'MachinePorts.java'))
  .matchAll(/m\.put\("([^"]+)",\s*List\.of\(([\s\S]*?)\)\);/g)) {
  ports.set(m[1], [...m[2].matchAll(/new BlockPos\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)/g)]
    .map((c) => [+c[1], +c[2], +c[3]]));
}
const dirs = new Map();
for (const m of read(path.join(JAVA, 'MachinePortDirections.java'))
  .matchAll(/raw\.put\("([^"]+)",\s*"([^"]*)"\)/g)) {
  const map = new Map();
  for (const part of m[2].split(';').filter(Boolean)) {
    const [cell, list] = part.split('=');
    map.set(cell, (list ?? '').split('+').filter(Boolean));
  }
  dirs.set(m[1], map);
}

function obj(file) {
  const verts = [], tris = [];
  for (const line of read(file).split(/\r?\n/)) {
    if (line.startsWith('v ')) {
      const [, x, y, z] = line.trim().split(/\s+/).map(Number);
      verts.push([x, y, z]);
    } else if (line.startsWith('f ')) {
      const idx = line.trim().split(/\s+/).slice(1).map((t) => parseInt(t.split('/')[0], 10));
      for (let i = 1; i < idx.length - 1; i++) {
        const a = verts[idx[0] - 1], b = verts[idx[i] - 1], c = verts[idx[i + 1] - 1];
        if (a && b && c) tris.push([a, b, c]);
      }
    }
  }
  return { verts, tris };
}

// ---- tiny PNG writer ---------------------------------------------------------------------
function png(width, height, rgba) {
  const raw = Buffer.alloc((width * 4 + 1) * height);
  for (let y = 0; y < height; y++) {
    raw[y * (width * 4 + 1)] = 0;
    rgba.copy(raw, y * (width * 4 + 1) + 1, y * width * 4, (y + 1) * width * 4);
  }
  const crcTable = Array.from({ length: 256 }, (_, n) => {
    let c = n;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    return c >>> 0;
  });
  const crc = (buf) => {
    let c = 0xffffffff;
    for (const b of buf) c = crcTable[(c ^ b) & 0xff] ^ (c >>> 8);
    return (c ^ 0xffffffff) >>> 0;
  };
  const chunk = (type, data) => {
    const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
    const body = Buffer.concat([Buffer.from(type, 'ascii'), data]);
    const c = Buffer.alloc(4); c.writeUInt32BE(crc(body));
    return Buffer.concat([len, body, c]);
  };
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(width, 0); ihdr.writeUInt32BE(height, 4);
  ihdr[8] = 8; ihdr[9] = 6; ihdr[10] = 0; ihdr[11] = 0; ihdr[12] = 0;
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk('IHDR', ihdr), chunk('IDAT', zlib.deflateSync(raw, { level: 9 })), chunk('IEND', Buffer.alloc(0)),
  ]);
}

// ---- renderer ----------------------------------------------------------------------------
const VIEWS = {
  '+z': { right: [1, 0, 0], up: [0, 1, 0], depth: [0, 0, 1] },
  '-z': { right: [-1, 0, 0], up: [0, 1, 0], depth: [0, 0, -1] },
  '+x': { right: [0, 0, -1], up: [0, 1, 0], depth: [1, 0, 0] },
  '-x': { right: [0, 0, 1], up: [0, 1, 0], depth: [-1, 0, 0] },
  '+y': { right: [1, 0, 0], up: [0, 0, 1], depth: [0, 1, 0] },
  '-y': { right: [1, 0, 0], up: [0, 0, -1], depth: [0, -1, 0] },
};
const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
const COLORS = { ENERGY: [80, 255, 110], FLUID: [90, 160, 255], BOTH: [80, 230, 230] };

function render(machine, viewName, tris, cells) {
  const view = VIEWS[viewName];
  // bounds in view space
  let minU = Infinity, maxU = -Infinity, minV = Infinity, maxV = -Infinity;
  const project = (p) => [dot(p, view.right), dot(p, view.up), dot(p, view.depth)];
  for (const { cell } of cells) {
    for (const dx of [0, 1]) for (const dy of [0, 1]) for (const dz of [0, 1]) {
      const [u, v] = project([cell[0] + dx, cell[1] + dy, cell[2] + dz]);
      minU = Math.min(minU, u); maxU = Math.max(maxU, u);
      minV = Math.min(minV, v); maxV = Math.max(maxV, v);
    }
  }
  for (const tri of tris) for (const p of tri) {
    const [u, v] = project(p);
    minU = Math.min(minU, u); maxU = Math.max(maxU, u);
    minV = Math.min(minV, v); maxV = Math.max(maxV, v);
  }
  const pad = 0.5;
  minU -= pad; maxU += pad; minV -= pad; maxV += pad;
  const scale = Math.min(W / (maxU - minU), H / (maxV - minV));
  const toPx = (p) => {
    const [u, v, d] = project(p);
    return [Math.round((u - minU) * scale), Math.round(H - (v - minV) * scale), d];
  };

  const rgba = Buffer.alloc(W * H * 4);
  for (let i = 0; i < W * H; i++) {
    rgba[i * 4] = 24; rgba[i * 4 + 1] = 26; rgba[i * 4 + 2] = 30; rgba[i * 4 + 3] = 255;
  }
  const put = (x, y, r, g, b) => {
    if (x < 0 || y < 0 || x >= W || y >= H) return;
    const i = (y * W + x) * 4;
    rgba[i] = r; rgba[i + 1] = g; rgba[i + 2] = b; rgba[i + 3] = 255;
  };
  const line = (a, b, col) => {
    const steps = Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1])) * 2;
    for (let s = 0; s <= steps; s++) {
      const t = steps ? s / steps : 0;
      put(Math.round(a[0] + (b[0] - a[0]) * t), Math.round(a[1] + (b[1] - a[1]) * t), ...col);
    }
  };

  // Painter's algorithm over triangles.
  const order = tris.map((tri) => {
    const pts = tri.map(toPx);
    return { pts, d: (pts[0][2] + pts[1][2] + pts[2][2]) / 3 };
  }).sort((a, b) => a.d - b.d);

  const light = [0.35, 0.8, 0.5];
  for (const { pts } of order) {
    const [p, q, r] = pts;
    const ux = q[0] - p[0], uy = q[1] - p[1], uz = q[2] - p[2];
    const vx = r[0] - p[0], vy = r[1] - p[1], vz = r[2] - p[2];
    let nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
    const len = Math.hypot(nx, ny, nz) || 1;
    nx /= len; ny /= len; nz /= len;
    const shade = 0.35 + 0.65 * Math.abs(dot([nx, ny, nz], light));
    const col = [Math.round(150 * shade), Math.round(158 * shade), Math.round(170 * shade)];
    const minX = Math.min(p[0], q[0], r[0]), maxX = Math.max(p[0], q[0], r[0]);
    const minY = Math.min(p[1], q[1], r[1]), maxY = Math.max(p[1], q[1], r[1]);
    const area = (q[0] - p[0]) * (r[1] - p[1]) - (r[0] - p[0]) * (q[1] - p[1]);
    if (Math.abs(area) < 1e-6) { line(p, q, col); line(q, r, col); line(r, p, col); continue; }
    for (let y = minY; y <= maxY; y++) {
      for (let x = minX; x <= maxX; x++) {
        const w0 = ((q[0] - p[0]) * (y - p[1]) - (q[1] - p[1]) * (x - p[0])) / area;
        const w1 = ((r[0] - q[0]) * (y - q[1]) - (r[1] - q[1]) * (x - q[0])) / area;
        const w2 = ((p[0] - r[0]) * (y - r[1]) - (p[1] - r[1]) * (x - r[0])) / area;
        if (w0 < -1e-9 || w1 < -1e-9 || w2 < -1e-9) continue;
        put(x, y, ...col);
      }
    }
  }

  // Cell grid (thin, dim) so block coordinates can be read off the image.
  {
    const grid = [40, 40, 46];
    for (let g = Math.ceil(minU); g <= Math.floor(maxU); g++) {
      const px = (g - minU) * scale;
      line([px, 0], [px, H], grid);
    }
    for (let g = Math.ceil(minV); g <= Math.floor(maxV); g++) {
      const py = H - (g - minV) * scale;
      line([0, py], [W, py], grid);
    }
  }

  // Port cells: 12 edges each in the type colour, plus the direction arrow to P+d.
  for (const { cell, d, type } of cells) {
    const col = COLORS[type] ?? COLORS.BOTH;
    const c = (dx, dy, dz) => toPx([cell[0] + dx, cell[1] + dy, cell[2] + dz]);
    const E = [
      [c(0, 0, 0), c(1, 0, 0)], [c(1, 0, 0), c(1, 1, 0)], [c(1, 1, 0), c(0, 1, 0)], [c(0, 1, 0), c(0, 0, 0)],
      [c(0, 0, 1), c(1, 0, 1)], [c(1, 0, 1), c(1, 1, 1)], [c(1, 1, 1), c(0, 1, 1)], [c(0, 1, 1), c(0, 0, 1)],
      [c(0, 0, 0), c(0, 0, 1)], [c(1, 0, 0), c(1, 0, 1)], [c(1, 1, 0), c(1, 1, 1)], [c(0, 1, 0), c(0, 1, 1)],
    ];
    for (const [a, b] of E) line(a, b, col);
    if (d) {
      const center = c(0.5, 0.5, 0.5);
      const end = c(0.5 + d[0] * 0.5, 0.5 + d[1] * 0.5, 0.5 + d[2] * 0.5);
      line(center, end, [255, 220, 60]);
    }
  }
  return png(W, H, rgba);
}

// ---- main --------------------------------------------------------------------------------
const machine = process.argv[2];
if (!machine) {
  console.error('usage: node hbm_work/gen/render_obj_probe.mjs <machine> [views]');
  process.exit(2);
}
const views = (process.argv[3] ?? '+z,+x').split(',');
const { tris } = obj(path.join(ASSETS, `${machine}.obj`));
const cells = (ports.get(machine) ?? []).map((cell) => {
  const list = dirs.get(machine)?.get(`${cell[0]},${cell[1]},${cell[2]}`) ?? [];
  const d = list.length ? { NORTH: [0, 0, -1], SOUTH: [0, 0, 1], EAST: [1, 0, 0], WEST: [-1, 0, 0], UP: [0, 1, 0], DOWN: [0, -1, 0] }[list[0]] : null;
  return { cell, d, type: 'BOTH' };
});
fs.mkdirSync(OUT, { recursive: true });
for (const view of views) {
  const file = path.join(OUT, `${machine}-${view.replace('+', 'p').replace('-', 'm')}.png`);
  fs.writeFileSync(file, render(machine, view, tris, cells));
  console.log(`wrote ${path.relative(ROOT, file)}`);
}
