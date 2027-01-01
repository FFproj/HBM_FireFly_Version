#!/usr/bin/env node
// Reports the alpha distribution of a PNG (8-bit RGBA/RGB, no interlace).
//
//   node hbm_work/gen/png_alpha_report.mjs <file.png>
//
// Used to tell whether a machine texture relies on transparent texels (glass/windows), which
// matters because machine models are baked with cutout render types.
import fs from 'node:fs';
import zlib from 'node:zlib';

const file = process.argv[2];
if (!file) {
  console.error('usage: png_alpha_report.mjs <file.png>');
  process.exit(2);
}
const buffer = fs.readFileSync(file);
let offset = 8;
let width = 0;
let height = 0;
let bitDepth = 0;
let colorType = 0;
const idat = [];
while (offset < buffer.length) {
  const length = buffer.readUInt32BE(offset);
  const type = buffer.toString('ascii', offset + 4, offset + 8);
  const data = buffer.subarray(offset + 8, offset + 8 + length);
  if (type === 'IHDR') {
    width = data.readUInt32BE(0);
    height = data.readUInt32BE(4);
    bitDepth = data[8];
    colorType = data[9];
    if (data[12] !== 0) throw new Error('interlaced PNG not supported');
  } else if (type === 'IDAT') idat.push(data);
  else if (type === 'IEND') break;
  offset += length + 12;
}
if (bitDepth !== 8 || (colorType !== 6 && colorType !== 2)) {
  throw new Error(`unsupported PNG (depth=${bitDepth}, colourType=${colorType})`);
}
const channels = colorType === 6 ? 4 : 3;
const raw = zlib.inflateSync(Buffer.concat(idat));
const stride = width * channels;
const out = Buffer.alloc(height * stride);
let previous = Buffer.alloc(stride);
for (let row = 0; row < height; row++) {
  const filter = raw[row * (stride + 1)];
  const line = raw.subarray(row * (stride + 1) + 1, (row + 1) * (stride + 1));
  const current = Buffer.alloc(stride);
  for (let i = 0; i < stride; i++) {
    const a = i >= channels ? current[i - channels] : 0;
    const b = previous[i];
    const c = i >= channels ? previous[i - channels] : 0;
    let value = line[i];
    if (filter === 1) value += a;
    else if (filter === 2) value += b;
    else if (filter === 3) value += (a + b) >> 1;
    else if (filter === 4) {
      const p = a + b - c;
      const pa = Math.abs(p - a);
      const pb = Math.abs(p - b);
      const pc = Math.abs(p - c);
      value += pa <= pb && pa <= pc ? a : (pb <= pc ? b : c);
    }
    current[i] = value & 0xFF;
  }
  current.copy(out, row * stride);
  previous = current;
}

if (channels === 3) {
  console.log(`${file}: ${width}x${height} RGB (no alpha)`);
  process.exit(0);
}
const buckets = [0, 0, 0, 0, 0];
for (let i = 3; i < out.length; i += 4) {
  const alpha = out[i];
  if (alpha === 0) buckets[0]++;
  else if (alpha < 64) buckets[1]++;
  else if (alpha < 192) buckets[2]++;
  else if (alpha < 255) buckets[3]++;
  else buckets[4]++;
}
const total = width * height;
console.log(`${file}: ${width}x${height} RGBA`);
console.log(`  alpha=0: ${buckets[0]} (${(buckets[0] * 100 / total).toFixed(1)}%)`);
console.log(`  0<a<64: ${buckets[1]}  a<192: ${buckets[2]}  a<255: ${buckets[3]}`);
console.log(`  alpha=255: ${buckets[4]} (${(buckets[4] * 100 / total).toFixed(1)}%)`);
