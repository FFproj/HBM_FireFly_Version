// Contact sheet of candidate helmet item textures (16x16 -> 10x nearest neighbour).
// Usage: node contact_sheet.mjs [outDir]
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '../../../');
const ITEM = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201nuclear/textures/item');
const JAR = path.join(ROOT, 'hbm_work/audit/jarclasses/assets/hbm/textures/items');
const OUT = process.argv[2] ? path.resolve(process.argv[2]) : path.join(__dirname, 'out');
fs.mkdirSync(OUT, { recursive: true });

/* PNG I/O (same implementation as make_cover.mjs) */
const CRC_TABLE = (() => {
  const t = new Int32Array(256);
  for (let n = 0; n < 256; n++) {
    let c = n;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    t[n] = c;
  }
  return t;
})();
function crc32(buf) {
  let c = -1;
  for (let i = 0; i < buf.length; i++) c = CRC_TABLE[(c ^ buf[i]) & 0xff] ^ (c >>> 8);
  return (c ^ -1) >>> 0;
}
function chunk(type, data) {
  const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
  const td = Buffer.concat([Buffer.from(type, 'latin1'), data]);
  const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(td));
  return Buffer.concat([len, td, crc]);
}
function encodePNG(w, h, rgba) {
  const stride = w * 4;
  const raw = Buffer.alloc((stride + 1) * h);
  for (let y = 0; y < h; y++) {
    raw[y * (stride + 1)] = 0;
    rgba.copy(raw, y * (stride + 1) + 1, y * stride, (y + 1) * stride);
  }
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(w, 0); ihdr.writeUInt32BE(h, 4);
  ihdr[8] = 8; ihdr[9] = 6;
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk('IHDR', ihdr),
    chunk('IDAT', zlib.deflateSync(raw, { level: 9 })),
    chunk('IEND', Buffer.alloc(0)),
  ]);
}
function paeth(a, b, c) {
  const p = a + b - c;
  const pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
  return pa <= pb && pa <= pc ? a : pb <= pc ? b : c;
}
function decodePNG(buf) {
  let pos = 8, w = 0, h = 0, bd = 8, ct = 6, interlace = 0, plte = null, trns = null;
  const idat = [];
  while (pos < buf.length) {
    const len = buf.readUInt32BE(pos);
    const type = buf.toString('latin1', pos + 4, pos + 8);
    const data = buf.subarray(pos + 8, pos + 8 + len);
    pos += 12 + len;
    if (type === 'IHDR') { w = data.readUInt32BE(0); h = data.readUInt32BE(4); bd = data[8]; ct = data[9]; interlace = data[12]; }
    else if (type === 'PLTE') plte = data;
    else if (type === 'tRNS') trns = data;
    else if (type === 'IDAT') idat.push(data);
    else if (type === 'IEND') break;
  }
  if (interlace) throw new Error('interlaced png unsupported');
  const chans = { 0: 1, 2: 3, 3: 1, 4: 2, 6: 4 }[ct];
  const bitsPP = chans * bd;
  const bpp = Math.max(1, Math.ceil(bitsPP / 8));
  const stride = Math.ceil((w * bitsPP) / 8);
  const raw = zlib.inflateSync(Buffer.concat(idat));
  const px = Buffer.alloc(stride * h);
  for (let y = 0; y < h; y++) {
    const ft = raw[y * (stride + 1)];
    const src = raw.subarray(y * (stride + 1) + 1, y * (stride + 1) + 1 + stride);
    const dst = px.subarray(y * stride, (y + 1) * stride);
    const prev = y > 0 ? px.subarray((y - 1) * stride, y * stride) : null;
    for (let i = 0; i < stride; i++) {
      const a = i >= bpp ? dst[i - bpp] : 0;
      const b = prev ? prev[i] : 0;
      const c = prev && i >= bpp ? prev[i - bpp] : 0;
      let v = src[i];
      if (ft === 1) v += a; else if (ft === 2) v += b;
      else if (ft === 3) v += (a + b) >> 1; else if (ft === 4) v += paeth(a, b, c);
      dst[i] = v & 0xff;
    }
  }
  const out = Buffer.alloc(w * h * 4);
  const getBits = (row, bitPos, n) => {
    const byte = row[(bitPos / 8) | 0];
    const shift = 8 - n - (bitPos % 8);
    return (byte >> shift) & ((1 << n) - 1);
  };
  for (let y = 0; y < h; y++) {
    const row = px.subarray(y * stride, (y + 1) * stride);
    for (let x = 0; x < w; x++) {
      let r, g, b, a = 255;
      if (ct === 6) { const i = x * 4; r = row[i]; g = row[i + 1]; b = row[i + 2]; a = row[i + 3]; }
      else if (ct === 2) { const i = x * 3; r = row[i]; g = row[i + 1]; b = row[i + 2]; }
      else if (ct === 0) { const v = bd === 8 ? row[x] : getBits(row, x * bd, bd) * (255 / ((1 << bd) - 1)); r = g = b = v; }
      else if (ct === 4) { const i = x * 2; r = g = b = row[i]; a = row[i + 1]; }
      else {
        const idx = bd === 8 ? row[x] : getBits(row, x * bd, bd);
        r = plte[idx * 3]; g = plte[idx * 3 + 1]; b = plte[idx * 3 + 2];
        if (trns && idx < trns.length) a = trns[idx];
      }
      const o = (y * w + x) * 4;
      out[o] = r; out[o + 1] = g; out[o + 2] = b; out[o + 3] = a;
    }
  }
  return { w, h, data: out };
}

function load(name) {
  for (const dir of [ITEM, JAR]) {
    const p = path.join(dir, name + '.png');
    if (fs.existsSync(p)) return decodePNG(fs.readFileSync(p));
  }
  return null;
}

const names = process.argv.slice(3).length ? process.argv.slice(3) : [
  'gas_mask', 'gas_mask_m65', 'gas_mask_mono', 'gas_mask_olde',
  'hazmat_helmet', 'hazmat_helmet_red', 'hazmat_helmet_grey', 'liquidator_helmet',
  't51_helmet', 'rpa_helmet', 'ncrpa_helmet', 'envsuit_helmet',
  'schrabidium_helmet', 'euphemium_helmet', 'dnt_helmet', 'cmb_helmet',
  'alloy_helmet', 'titanium_helmet', 'cobalt_helmet', 'starmetal_helmet',
  'ajr_helmet', 'ajro_helmet', 'hev_helmet', 'fau_helmet',
];

const CELL = 160, PAD = 14, COLS = 4;
const rows = Math.ceil(names.length / COLS);
const W = COLS * (CELL + PAD) + PAD;
const H = rows * (CELL + PAD) + PAD;
const img = Buffer.alloc(W * H * 4);
for (let i = 0; i < W * H; i++) {
  const x = i % W, y = (i / W) | 0;
  const check = ((x >> 4) + (y >> 4)) & 1;
  const v = check ? 58 : 44;
  img[i * 4] = v; img[i * 4 + 1] = v; img[i * 4 + 2] = v; img[i * 4 + 3] = 255;
}
names.forEach((name, idx) => {
  const tex = load(name);
  if (!tex) { console.log('missing', name); return; }
  const cx = PAD + (idx % COLS) * (CELL + PAD);
  const cy = PAD + Math.floor(idx / COLS) * (CELL + PAD);
  const scale = CELL / tex.w;
  for (let y = 0; y < CELL; y++) {
    for (let x = 0; x < CELL; x++) {
      const sx = Math.min(tex.w - 1, (x / scale) | 0);
      const sy = Math.min(tex.h - 1, (y / scale) | 0);
      const si = (sy * tex.w + sx) * 4;
      const a = tex.data[si + 3] / 255;
      if (a === 0) continue;
      const di = ((cy + y) * W + cx + x) * 4;
      img[di] = Math.round(tex.data[si] * a + img[di] * (1 - a));
      img[di + 1] = Math.round(tex.data[si + 1] * a + img[di + 1] * (1 - a));
      img[di + 2] = Math.round(tex.data[si + 2] * a + img[di + 2] * (1 - a));
      img[di + 3] = 255;
    }
  }
});
const outFile = path.join(OUT, 'helmet_contact_sheet.png');
fs.writeFileSync(outFile, encodePNG(W, H, img));
console.log(outFile, `${W}x${H}`);
