#!/usr/bin/env node
// Batch 1071: rebuild the CE-style deepslate twin textures from the stone ore textures.
// Same rule as make_deepslate_ore_textures.ps1 (kept for reference): replace the stone-grey
// background palette {0x68,0x74,0x7F,0x8F} with the vanilla deepslate pixel at the same
// coordinate. Pure Node (no PowerShell execution policy dependency).
//
//   node hbm_work/gen/make_deepslate_ore_textures.mjs
//
// Output: hbm_work/textures_work/deepslate_ores/<ore>_deepslate.png
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const SRC_DIR = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource/textures/block');
const DEEPSLATE = path.join(ROOT, 'hbm_work/textures_work/deepslate.png');
const OUT_DIR = path.join(ROOT, 'hbm_work/textures_work/deepslate_ores');
const IDS = [
  'ore_uranium', 'ore_titanium', 'ore_sulfur', 'ore_thorium', 'ore_niter', 'ore_copper',
  'ore_tungsten', 'ore_aluminium', 'ore_fluorite', 'ore_lead', 'ore_beryllium', 'ore_rare',
  'ore_cobalt', 'ore_cinnebar', 'ore_lignite', 'ore_asbestos',
];
const PALETTE = new Set([0x68, 0x74, 0x7F, 0x8F]);

function crc32(buffer) {
  let crc = 0xFFFFFFFF;
  for (const byte of buffer) {
    crc ^= byte;
    for (let bit = 0; bit < 8; bit++) crc = (crc >>> 1) ^ (0xEDB88320 & -(crc & 1));
  }
  return (crc ^ 0xFFFFFFFF) >>> 0;
}

function paeth(a, b, c) {
  const p = a + b - c;
  const pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
  if (pa <= pb && pa <= pc) return a;
  if (pb <= pc) return b;
  return c;
}

function decodePng(buf) {
  if (buf.readUInt32BE(0) !== 0x89504E47) throw new Error('not a PNG');
  let off = 8;
  let width = 0, height = 0, bitDepth = 0, colorType = 0, interlace = 0;
  let plte = null, trns = null;
  const idat = [];
  while (off < buf.length) {
    const len = buf.readUInt32BE(off);
    const type = buf.toString('ascii', off + 4, off + 8);
    const data = buf.subarray(off + 8, off + 8 + len);
    if (type === 'IHDR') {
      width = data.readUInt32BE(0); height = data.readUInt32BE(4);
      bitDepth = data[8]; colorType = data[9]; interlace = data[12];
    } else if (type === 'PLTE') plte = data;
    else if (type === 'tRNS') trns = data;
    else if (type === 'IDAT') idat.push(data);
    else if (type === 'IEND') break;
    off += 12 + len;
  }
  if (interlace !== 0) throw new Error('interlaced PNG unsupported');
  const channels = { 0: 1, 2: 3, 3: 1, 4: 2, 6: 4 }[colorType];
  if (!channels || !(bitDepth === 8 || (colorType === 3 && bitDepth === 4) || (colorType === 0 && bitDepth <= 8))) {
    throw new Error(`unsupported PNG format ct=${colorType} bd=${bitDepth}`);
  }
  const raw = zlib.inflateSync(Buffer.concat(idat));
  const bitsPerPixel = channels * bitDepth;
  const bpp = Math.max(1, Math.ceil(bitsPerPixel / 8));
  const rowBytes = Math.ceil(width * bitsPerPixel / 8);
  const out = Buffer.alloc(width * height * 4);
  const prev = Buffer.alloc(rowBytes, 0);
  let pos = 0;
  for (let y = 0; y < height; y++) {
    const filter = raw[pos++];
    const row = Buffer.from(raw.subarray(pos, pos + rowBytes));
    pos += rowBytes;
    for (let i = 0; i < rowBytes; i++) {
      const a = i >= bpp ? row[i - bpp] : 0;
      const b = prev[i];
      const c = i >= bpp ? prev[i - bpp] : 0;
      let add = 0;
      if (filter === 1) add = a;
      else if (filter === 2) add = b;
      else if (filter === 3) add = (a + b) >> 1;
      else if (filter === 4) add = paeth(a, b, c);
      else if (filter !== 0) throw new Error('bad PNG filter ' + filter);
      row[i] = (row[i] + add) & 0xFF;
    }
    for (let x = 0; x < width; x++) {
      let r = 0, g = 0, b = 0, al = 255;
      if (colorType === 6) {
        const p = x * 4;
        r = row[p]; g = row[p + 1]; b = row[p + 2]; al = row[p + 3];
      } else if (colorType === 2) {
        const p = x * 3;
        r = row[p]; g = row[p + 1]; b = row[p + 2];
      } else if (colorType === 3) {
        const perByte = 8 / bitDepth;
        const byte = row[Math.floor(x / perByte)];
        const shift = 8 - bitDepth * ((x % perByte) + 1);
        const idx = (byte >> shift) & ((1 << bitDepth) - 1);
        r = plte[idx * 3]; g = plte[idx * 3 + 1]; b = plte[idx * 3 + 2];
        if (trns && idx < trns.length) al = trns[idx];
      } else if (colorType === 0) {
        let v;
        if (bitDepth === 8) v = row[x];
        else {
          const perByte = 8 / bitDepth;
          const byte = row[Math.floor(x / perByte)];
          const shift = 8 - bitDepth * ((x % perByte) + 1);
          v = (byte >> shift) & ((1 << bitDepth) - 1);
          v = Math.round(v * 255 / ((1 << bitDepth) - 1));
        }
        r = g = b = v;
      }
      const o = (y * width + x) * 4;
      out[o] = r; out[o + 1] = g; out[o + 2] = b; out[o + 3] = al;
    }
    row.copy(prev);
  }
  return { width, height, pixels: out };
}

function encodePng(width, height, pixels) {
  const chunk = (type, data) => {
    const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
    const body = Buffer.concat([Buffer.from(type, 'ascii'), data]);
    const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(body));
    return Buffer.concat([len, body, crc]);
  };
  const header = Buffer.alloc(13);
  header.writeUInt32BE(width, 0); header.writeUInt32BE(height, 4);
  header[8] = 8; header[9] = 6;
  const stride = width * 4;
  const raw = Buffer.alloc((stride + 1) * height);
  for (let y = 0; y < height; y++) {
    raw[y * (stride + 1)] = 0;
    pixels.copy(raw, y * (stride + 1) + 1, y * stride, (y + 1) * stride);
  }
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A]),
    chunk('IHDR', header),
    chunk('IDAT', zlib.deflateSync(raw)),
    chunk('IEND', Buffer.alloc(0)),
  ]);
}

fs.mkdirSync(OUT_DIR, { recursive: true });
const deep = decodePng(fs.readFileSync(DEEPSLATE));
for (const id of IDS) {
  const src = decodePng(fs.readFileSync(path.join(SRC_DIR, id + '.png')));
  if (src.width !== deep.width || src.height !== deep.height) {
    throw new Error(`size mismatch ${id}: ${src.width}x${src.height} vs ${deep.width}x${deep.height}`);
  }
  const outPixels = Buffer.alloc(src.pixels.length);
  for (let i = 0; i < src.pixels.length; i += 4) {
    const r = src.pixels[i], g = src.pixels[i + 1], b = src.pixels[i + 2];
    const bg = r === g && g === b && PALETTE.has(r);
    if (bg) {
      outPixels[i] = deep.pixels[i]; outPixels[i + 1] = deep.pixels[i + 1];
      outPixels[i + 2] = deep.pixels[i + 2]; outPixels[i + 3] = deep.pixels[i + 3];
    } else {
      src.pixels.copy(outPixels, i, i, i + 4);
    }
  }
  fs.writeFileSync(path.join(OUT_DIR, id + '_deepslate.png'),
    encodePng(src.width, src.height, outPixels));
}
console.log(`generated ${IDS.length} deepslate ore textures`);
