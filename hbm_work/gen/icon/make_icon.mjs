// 200x200 mod icons built from the mod's own helmet item textures.
// Variants: gasmask (M65), hazmat (yellow), liquidator.
// Usage: node make_icon.mjs [outDir]
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '../../../');
const ITEM = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201nuclear/textures/item');
const STEEL = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/textures/block/block_steel.png');
const OUT = process.argv[2] ? path.resolve(process.argv[2]) : path.join(__dirname, 'out');
fs.mkdirSync(OUT, { recursive: true });

/* ---------------------------------------------------------------- PNG I/O */
const CRC_TABLE = (() => {
  const t = new Int32Array(256);
  for (let n = 0; n < 256; n++) { let c = n; for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1; t[n] = c; }
  return t;
})();
function crc32(buf) { let c = -1; for (let i = 0; i < buf.length; i++) c = CRC_TABLE[(c ^ buf[i]) & 0xff] ^ (c >>> 8); return (c ^ -1) >>> 0; }
function chunk(type, data) {
  const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
  const td = Buffer.concat([Buffer.from(type, 'latin1'), data]);
  const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(td));
  return Buffer.concat([len, td, crc]);
}
function encodePNG(w, h, rgba) {
  const stride = w * 4;
  const raw = Buffer.alloc((stride + 1) * h);
  for (let y = 0; y < h; y++) { raw[y * (stride + 1)] = 0; rgba.copy(raw, y * (stride + 1) + 1, y * stride, (y + 1) * stride); }
  const ihdr = Buffer.alloc(13); ihdr.writeUInt32BE(w, 0); ihdr.writeUInt32BE(h, 4); ihdr[8] = 8; ihdr[9] = 6;
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk('IHDR', ihdr), chunk('IDAT', zlib.deflateSync(raw, { level: 9 })), chunk('IEND', Buffer.alloc(0)),
  ]);
}
function paeth(a, b, c) { const p = a + b - c; const pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c); return pa <= pb && pa <= pc ? a : pb <= pc ? b : c; }
function decodePNG(buf) {
  let pos = 8, w = 0, h = 0, bd = 8, ct = 6, interlace = 0, plte = null, trns = null; const idat = [];
  while (pos < buf.length) {
    const len = buf.readUInt32BE(pos); const type = buf.toString('latin1', pos + 4, pos + 8);
    const data = buf.subarray(pos + 8, pos + 8 + len); pos += 12 + len;
    if (type === 'IHDR') { w = data.readUInt32BE(0); h = data.readUInt32BE(4); bd = data[8]; ct = data[9]; interlace = data[12]; }
    else if (type === 'PLTE') plte = data; else if (type === 'tRNS') trns = data;
    else if (type === 'IDAT') idat.push(data); else if (type === 'IEND') break;
  }
  if (interlace) throw new Error('interlaced png unsupported');
  const chans = { 0: 1, 2: 3, 3: 1, 4: 2, 6: 4 }[ct]; const bitsPP = chans * bd;
  const bpp = Math.max(1, Math.ceil(bitsPP / 8)); const stride = Math.ceil((w * bitsPP) / 8);
  const raw = zlib.inflateSync(Buffer.concat(idat)); const px = Buffer.alloc(stride * h);
  for (let y = 0; y < h; y++) {
    const ft = raw[y * (stride + 1)]; const src = raw.subarray(y * (stride + 1) + 1, y * (stride + 1) + 1 + stride);
    const dst = px.subarray(y * stride, (y + 1) * stride); const prev = y > 0 ? px.subarray((y - 1) * stride, y * stride) : null;
    for (let i = 0; i < stride; i++) {
      const a = i >= bpp ? dst[i - bpp] : 0; const b = prev ? prev[i] : 0; const c = prev && i >= bpp ? prev[i - bpp] : 0;
      let v = src[i];
      if (ft === 1) v += a; else if (ft === 2) v += b; else if (ft === 3) v += (a + b) >> 1; else if (ft === 4) v += paeth(a, b, c);
      dst[i] = v & 0xff;
    }
  }
  const out = Buffer.alloc(w * h * 4);
  const getBits = (row, bitPos, n) => { const byte = row[(bitPos / 8) | 0]; const shift = 8 - n - (bitPos % 8); return (byte >> shift) & ((1 << n) - 1); };
  for (let y = 0; y < h; y++) {
    const row = px.subarray(y * stride, (y + 1) * stride);
    for (let x = 0; x < w; x++) {
      let r, g, b, a = 255;
      if (ct === 6) { const i = x * 4; r = row[i]; g = row[i + 1]; b = row[i + 2]; a = row[i + 3]; }
      else if (ct === 2) { const i = x * 3; r = row[i]; g = row[i + 1]; b = row[i + 2]; }
      else if (ct === 0) { const v = bd === 8 ? row[x] : getBits(row, x * bd, bd) * (255 / ((1 << bd) - 1)); r = g = b = v; }
      else if (ct === 4) { const i = x * 2; r = g = b = row[i]; a = row[i + 1]; }
      else { const idx = bd === 8 ? row[x] : getBits(row, x * bd, bd); r = plte[idx * 3]; g = plte[idx * 3 + 1]; b = plte[idx * 3 + 2]; if (trns && idx < trns.length) a = trns[idx]; }
      const o = (y * w + x) * 4; out[o] = r; out[o + 1] = g; out[o + 2] = b; out[o + 3] = a;
    }
  }
  return { w, h, data: out };
}

/* --------------------------------------------------------------- canvas 200 */
const N = 200;
function blank() { return Buffer.alloc(N * N * 4); }
function px(img, x, y, r, g, b, a = 255) {
  if (x < 0 || y < 0 || x >= N || y >= N) return;
  const i = (y * N + x) * 4;
  const na = a / 255, ia = 1 - na;
  img[i] = Math.round(r * na + img[i] * ia);
  img[i + 1] = Math.round(g * na + img[i + 1] * ia);
  img[i + 2] = Math.round(b * na + img[i + 2] * ia);
  img[i + 3] = 255;
}

const steel = decodePNG(fs.readFileSync(STEEL));

function backdrop(img, tint) {
  // steel plate, darkened, vignette, tinted glow behind the subject
  for (let y = 0; y < N; y++) {
    for (let x = 0; x < N; x++) {
      const sx = (x >> 1) % steel.w, sy = (y >> 1) % steel.h;
      const si = (sy * steel.w + sx) * 4;
      const d = Math.hypot(x - N / 2, y - N / 2) / (N * 0.72);
      const vig = 1 - Math.min(0.62, 0.62 * d * d);
      const top = 0.26 + 0.16 * (1 - y / N);
      const i = (y * N + x) * 4;
      img[i] = Math.round(steel.data[si] * top * vig * tint[0]);
      img[i + 1] = Math.round(steel.data[si + 1] * top * vig * tint[1]);
      img[i + 2] = Math.round(steel.data[si + 2] * top * vig * tint[2]);
      img[i + 3] = 255;
    }
  }
  // radial glow behind the mask
  const glow = [N / 2, N / 2 + 4];
  for (let y = 0; y < N; y++) {
    for (let x = 0; x < N; x++) {
      const d = Math.hypot(x - glow[0], y - glow[1]) / 86;
      const k = Math.max(0, 1 - d) ** 2 * 0.33;
      if (k <= 0) continue;
      const i = (y * N + x) * 4;
      img[i] = Math.min(255, Math.round(img[i] + tint[0] * 40 * k));
      img[i + 1] = Math.min(255, Math.round(img[i + 1] + tint[1] * 40 * k));
      img[i + 2] = Math.min(255, Math.round(img[i + 2] + tint[2] * 40 * k));
    }
  }
  // grain
  let seed = 0x9e3779b9;
  const rnd = () => { seed ^= seed << 13; seed ^= seed >>> 17; seed ^= seed << 5; return (seed >>> 0) / 4294967296; };
  for (let y = 0; y < N; y++) for (let x = 0; x < N; x++) {
    const i = (y * N + x) * 4; const g = (rnd() - 0.5) * 10;
    img[i] = Math.max(0, Math.min(255, img[i] + g));
    img[i + 1] = Math.max(0, Math.min(255, img[i + 1] + g));
    img[i + 2] = Math.max(0, Math.min(255, img[i + 2] + g));
  }
}

function hazardFrame(img) {
  const W = 7;
  const Y = [233, 190, 30], K = [22, 20, 16];
  for (let y = 0; y < N; y++) {
    for (let x = 0; x < N; x++) {
      const edge = Math.min(x, y, N - 1 - x, N - 1 - y);
      if (edge >= W) continue;
      // diagonal stripe, 10 px period
      const s = ((x + y) % 16) < 8 ? Y : K;
      px(img, x, y, s[0], s[1], s[2], 255);
    }
  }
  // bevel line between frame and art
  for (let y = W; y < N - W; y++) for (let x = W; x < N - W; x++) {
    const edge = Math.min(x - W, y - W, N - 1 - W - x, N - 1 - W - y);
    if (edge === 0) px(img, x, y, 8, 8, 8, 230);
  }
}

function drawHelmet(img, name, scale, cx, cy, glow) {
  const tex = decodePNG(fs.readFileSync(path.join(ITEM, name + '.png')));
  const w = tex.w * scale;
  const x0 = Math.round(cx - w / 2), y0 = Math.round(cy - w / 2);
  // drop shadow
  for (let y = 0; y < w; y++) for (let x = 0; x < w; x++) {
    const sx = (x / scale) | 0, sy = (y / scale) | 0;
    const a = tex.data[(sy * tex.w + sx) * 4 + 3];
    if (a > 32) px(img, x0 + x + 4, y0 + y + 6, 0, 0, 0, 70);
  }
  // halo: fuzz the silhouette so the dark mask separates from the plate
  if (glow) {
    for (let y = 0; y < w; y++) for (let x = 0; x < w; x++) {
      const sx = (x / scale) | 0, sy = (y / scale) | 0;
      const a = tex.data[(sy * tex.w + sx) * 4 + 3];
      if (a < 32) continue;
      for (let j = -3; j <= 3; j++) for (let i = -3; i <= 3; i++) {
        if (i * i + j * j > 10) continue;
        px(img, x0 + x + i, y0 + y + j, glow[0], glow[1], glow[2], 26);
      }
    }
  }
  // subject
  for (let y = 0; y < w; y++) for (let x = 0; x < w; x++) {
    const sx = (x / scale) | 0, sy = (y / scale) | 0;
    const si = (sy * tex.w + sx) * 4;
    const a = tex.data[si + 3];
    if (a === 0) continue;
    px(img, x0 + x, y0 + y, tex.data[si], tex.data[si + 1], tex.data[si + 2], a);
  }
}

function trefoil(img, cx, cy, R, color) {
  const blades = [90, 210, 330];
  for (let y = -R; y <= R; y++) for (let x = -R; x <= R; x++) {
    const dx = x, dy = y, r = Math.hypot(dx, dy);
    if (r > R) continue;
    let on = false;
    if (r <= R * 0.30) on = true;
    else {
      const ang = (Math.atan2(dy, dx) * 180 / Math.PI + 360) % 360;
      for (const b of blades) {
        let da = Math.abs(ang - b); if (da > 180) da = 360 - da;
        if (da <= 30 && r >= R * 0.46) { on = true; break; }
      }
    }
    if (!on) continue;
    const edge = r > R - 1.2 ? 0.45 : 1;
    px(img, cx + x, cy + y, color[0] * edge, color[1] * edge, color[2] * edge, 235);
  }
}

function badge(img, x, y, w, h) {
  for (let j = 0; j < h; j++) for (let i = 0; i < w; i++) px(img, x + i, y + j, 12, 12, 12, 190);
}

const variants = {
  gasmask: { tex: 'gas_mask_m65', scale: 9, tint: [0.95, 1.08, 0.92], tre: [178, 255, 120], glow: [120, 220, 90] },
  hazmat: { tex: 'hazmat_helmet', scale: 9, tint: [1.05, 1.02, 0.86], tre: [255, 214, 64], glow: [255, 200, 60] },
  liquidator: { tex: 'liquidator_helmet', scale: 9, tint: [0.92, 0.96, 1.06], tre: [150, 220, 255], glow: [140, 200, 255] },
};

for (const [key, v] of Object.entries(variants)) {
  const img = blank();
  backdrop(img, v.tint);
  hazardFrame(img);
  drawHelmet(img, v.tex, v.scale, 100, 96, v.glow);
  // dark disc behind the trefoil for contrast
  for (let y = -22; y <= 22; y++) for (let x = -22; x <= 22; x++) {
    if (x * x + y * y <= 22 * 22) px(img, 168 + x, 168 + y, 10, 10, 10, 110);
  }
  trefoil(img, 168, 168, 16, v.tre);
  const file = path.join(OUT, `icon_${key}_200.png`);
  fs.writeFileSync(file, encodePNG(N, N, img));
  console.log(file);
  // 400 master (nearest 2x)
  const big = Buffer.alloc(400 * 400 * 4);
  for (let y = 0; y < 400; y++) for (let x = 0; x < 400; x++) {
    const si = (((y / 2) | 0) * N + ((x / 2) | 0)) * 4; const di = (y * 400 + x) * 4;
    big[di] = img[si]; big[di + 1] = img[si + 1]; big[di + 2] = img[si + 2]; big[di + 3] = 255;
  }
  fs.writeFileSync(path.join(OUT, `icon_${key}_400.png`), encodePNG(400, 400, big));
}
