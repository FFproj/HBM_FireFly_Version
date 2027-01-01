#!/usr/bin/env node
// Writes the flat white texture used to tint the Orbus fluid sphere
// (the old RenderOrbus drew `sphere_uv` with GL_TEXTURE_2D disabled and a GL colour).
//
//   node hbm_work/gen/gen_white_texture.mjs
//
// Output: textures/models/misc/fluid_white.png (16x16, opaque white, no mipmap noise).
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const OUT = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/textures/models/misc/fluid_white.png');
const SIZE = 16;

const chunk = (type, data) => {
  const length = Buffer.alloc(4);
  length.writeUInt32BE(data.length);
  const body = Buffer.concat([Buffer.from(type, 'ascii'), data]);
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(zlib.crc32 ? zlib.crc32(body) : crc32(body));
  return Buffer.concat([length, body, crc]);
};

function crc32(buffer) {
  let crc = 0xFFFFFFFF;
  for (const byte of buffer) {
    crc ^= byte;
    for (let bit = 0; bit < 8; bit++) crc = (crc >>> 1) ^ (0xEDB88320 & -(crc & 1));
  }
  return (crc ^ 0xFFFFFFFF) >>> 0;
}

const header = Buffer.alloc(13);
header.writeUInt32BE(SIZE, 0);
header.writeUInt32BE(SIZE, 4);
header[8] = 8;  // bit depth
header[9] = 6;  // RGBA
const raw = Buffer.alloc((SIZE * 4 + 1) * SIZE, 0xFF);
for (let row = 0; row < SIZE; row++) raw[row * (SIZE * 4 + 1)] = 0; // filter: none

fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, Buffer.concat([
  Buffer.from([0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A]),
  chunk('IHDR', header),
  chunk('IDAT', zlib.deflateSync(raw)),
  chunk('IEND', Buffer.alloc(0))
]));
console.log(`wrote ${path.relative(ROOT, OUT)}`);
