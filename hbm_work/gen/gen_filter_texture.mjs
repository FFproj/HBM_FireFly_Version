#!/usr/bin/env node
// Draws the 16x16 icon of the fluid filter item (a small plate with a coloured band).
//
//   node hbm_work/gen/gen_filter_texture.mjs
//
// Output: hbm1.20.1_machine/.../textures/item/fluid_filter.png
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const OUT = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/textures/item/fluid_filter.png');
const SIZE = 16;

const CLEAR = [0, 0, 0, 0];
const BODY = [157, 163, 168, 255];
const EDGE = [88, 93, 97, 255];
const BAND = [232, 142, 40, 255];
const HOLE = [38, 40, 42, 255];
const LIGHT = [190, 196, 200, 255];

const pixels = [];
for (let y = 0; y < SIZE; y++) {
  const row = [];
  for (let x = 0; x < SIZE; x++) {
    let color = CLEAR;
    if (x >= 2 && x <= 13 && y >= 3 && y <= 12) color = BODY;
    if (x >= 2 && x <= 13 && (y === 3 || y === 12)) color = EDGE;
    if (y >= 3 && y <= 12 && (x === 2 || x === 13)) color = EDGE;
    if (y === 4 && x >= 3 && x <= 12) color = LIGHT;
    if (y >= 6 && y <= 8 && x >= 3 && x <= 12) color = BAND;
    if (x >= 7 && x <= 9 && y >= 6 && y <= 9) color = HOLE;
    row.push(color);
  }
  pixels.push(row);
}

function crc32(buffer) {
  let crc = 0xFFFFFFFF;
  for (const byte of buffer) {
    crc ^= byte;
    for (let bit = 0; bit < 8; bit++) crc = (crc >>> 1) ^ (0xEDB88320 & -(crc & 1));
  }
  return (crc ^ 0xFFFFFFFF) >>> 0;
}

function chunk(type, data) {
  const length = Buffer.alloc(4);
  length.writeUInt32BE(data.length);
  const body = Buffer.concat([Buffer.from(type, 'ascii'), data]);
  const crc = Buffer.alloc(4);
  crc.writeUInt32BE(crc32(body));
  return Buffer.concat([length, body, crc]);
}

const header = Buffer.alloc(13);
header.writeUInt32BE(SIZE, 0);
header.writeUInt32BE(SIZE, 4);
header[8] = 8;
header[9] = 6;
const raw = Buffer.alloc((SIZE * 4 + 1) * SIZE, 0);
for (let y = 0; y < SIZE; y++) {
  raw[y * (SIZE * 4 + 1)] = 0;
  for (let x = 0; x < SIZE; x++) {
    const [r, g, b, a] = pixels[y][x];
    const at = y * (SIZE * 4 + 1) + 1 + x * 4;
    raw[at] = r;
    raw[at + 1] = g;
    raw[at + 2] = b;
    raw[at + 3] = a;
  }
}

fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, Buffer.concat([
  Buffer.from([0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A]),
  chunk('IHDR', header),
  chunk('IDAT', zlib.deflateSync(raw)),
  chunk('IEND', Buffer.alloc(0))
]));
console.log(`wrote ${path.relative(ROOT, OUT)}`);
