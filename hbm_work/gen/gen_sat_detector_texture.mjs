// Creates assets/hbm1201nuclear? No: hbm1201machine:item/sat_detector.png from sat_radar.png by
// swapping the red and blue channels, so the 1.7.10 UWB detector satellite is visually distinct
// from the radar satellite. The detector type does not exist in the 1.12.2 community edition, so
// there is no upstream texture to copy.
import fs from 'node:fs';
import zlib from 'node:zlib';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const TEX = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/textures/item';
const src = TEX + '/sat_radar.png';
const dst = TEX + '/sat_detector.png';

const buffer = fs.readFileSync(src);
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
const pixels = Buffer.alloc(height * stride);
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
  current.copy(pixels, row * stride);
  previous = current;
}

// Recolour: swap R and B. Fully transparent texels stay untouched.
const out = Buffer.alloc(height * width * 4);
for (let i = 0; i < width * height; i++) {
  const r = pixels[i * channels];
  const g = pixels[i * channels + 1];
  const b = pixels[i * channels + 2];
  const a = channels === 4 ? pixels[i * channels + 3] : 255;
  out[i * 4] = b;
  out[i * 4 + 1] = g;
  out[i * 4 + 2] = r;
  out[i * 4 + 3] = a;
}

const chunk = (type, data) => {
  const len = Buffer.alloc(4);
  len.writeUInt32BE(data.length);
  const body = Buffer.concat([Buffer.from(type, 'ascii'), data]);
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(zlib.crc32(body) >>> 0);
  return Buffer.concat([len, body, crc]);
};
const ihdr = Buffer.alloc(13);
ihdr.writeUInt32BE(width, 0);
ihdr.writeUInt32BE(height, 4);
ihdr[8] = 8;
ihdr[9] = 6;
const rows = [];
for (let row = 0; row < height; row++) {
  rows.push(Buffer.from([0]));
  rows.push(out.subarray(row * width * 4, (row + 1) * width * 4));
}
const png = Buffer.concat([
  Buffer.from([0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A]),
  chunk('IHDR', ihdr),
  chunk('IDAT', zlib.deflateSync(Buffer.concat(rows))),
  chunk('IEND', Buffer.alloc(0)),
]);
fs.writeFileSync(dst, png);
console.log(`wrote ${dst} (${width}x${height})`);
