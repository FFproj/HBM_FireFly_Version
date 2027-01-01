#!/usr/bin/env node
// Generates the pipe flow visuals: an 8-frame animated band texture plus the "flowing" variants of
// the six arm models and the core model, and rewrites the pipe blockstate so a flowing pipe uses
// them.
//
//   node hbm_work/gen/gen_pipe_flow_assets.mjs
//
// The animation is a normal atlas animation (.mcmeta), so the motion costs nothing per frame —
// the pipes still render as baked models.
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const TEX = path.join(RES, 'textures/block/fluid_pipe_flow.png');
const MODELS = path.join(RES, 'models/block');
const STATE = path.join(RES, 'blockstates/fluid_pipe.json');
const DIRS = ['down', 'up', 'north', 'south', 'west', 'east'];
const FRAMES = 8;
const SIZE = 16;

// ---------------------------------------------------------------- texture (16 x 16*8)
const CLEAR = [0, 0, 0, 0];
const BASE = [176, 176, 176, 255];
const DARK = [120, 120, 120, 255];
const BRIGHT = [255, 255, 255, 255];
const EDGE = [225, 225, 225, 255];

const pixels = [];
for (let frame = 0; frame < FRAMES; frame++) {
  for (let y = 0; y < SIZE; y++) {
    for (let x = 0; x < SIZE; x++) {
      // Three chevron bands scrolling downwards one pixel every two frames.
      const phase = (y + frame * 2) % 16;
      let color = BASE;
      if (phase < 4) color = BRIGHT;
      else if (phase < 6) color = EDGE;
      else if (phase < 8) color = BASE;
      else if (phase < 10) color = DARK;
      // Diagonal notch so the bands read as flow rather than stripes.
      if (phase >= 2 && phase < 6 && (x + frame) % 8 < 2) color = DARK;
      pixels.push(color);
    }
  }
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

const height = SIZE * FRAMES;
const header = Buffer.alloc(13);
header.writeUInt32BE(SIZE, 0);
header.writeUInt32BE(height, 4);
header[8] = 8;
header[9] = 6;
const raw = Buffer.alloc((SIZE * 4 + 1) * height, 0);
for (let y = 0; y < height; y++) {
  raw[y * (SIZE * 4 + 1)] = 0;
  for (let x = 0; x < SIZE; x++) {
    const [r, g, b, a] = pixels[y * SIZE + x];
    const at = y * (SIZE * 4 + 1) + 1 + x * 4;
    raw[at] = r;
    raw[at + 1] = g;
    raw[at + 2] = b;
    raw[at + 3] = a;
  }
}
fs.writeFileSync(TEX, Buffer.concat([
  Buffer.from([0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A]),
  chunk('IHDR', header),
  chunk('IDAT', zlib.deflateSync(raw)),
  chunk('IEND', Buffer.alloc(0))
]));
fs.writeFileSync(`${TEX}.mcmeta`, `${JSON.stringify({ animation: { frametime: 2, interpolate: true } }, null, 2)}\n`);
console.log(`wrote ${path.relative(ROOT, TEX)} (${SIZE}x${height} x ${FRAMES} frames)`);

// ---------------------------------------------------------------- flowing models
const FLOW = 'hbm1201machine:block/fluid_pipe_flow';
function flowVersion(source) {
  const model = JSON.parse(fs.readFileSync(source, 'utf8'));
  model.textures = { ...(model.textures ?? {}), flow: FLOW };
  for (const element of model.elements ?? []) {
    for (const face of Object.values(element.faces ?? {})) {
      face.texture = '#flow';
      face.tintindex = 0;
    }
  }
  return model;
}

for (const dir of DIRS) {
  const source = path.join(MODELS, `fluid_pipe_arm_${dir}.json`);
  const target = path.join(MODELS, `fluid_pipe_arm_${dir}_flow.json`);
  fs.writeFileSync(target, `${JSON.stringify(flowVersion(source), null, 2)}\n`);
}
fs.writeFileSync(path.join(MODELS, 'fluid_pipe_core_flowing.json'),
  `${JSON.stringify(flowVersion(path.join(MODELS, 'fluid_pipe_core.json')), null, 2)}\n`);
console.log('wrote 7 flowing models');

// ---------------------------------------------------------------- blockstate
const state = JSON.parse(fs.readFileSync(STATE, 'utf8'));
const parts = [
  { when: { filtered: 'true' },
    apply: { model: 'hbm1201machine:block/fluid_pipe_core_filtered' } },
  { when: { filtered: 'false', flowing: 'true' },
    apply: { model: 'hbm1201machine:block/fluid_pipe_core_flowing' } },
  { when: { filtered: 'false', flowing: 'false' },
    apply: { model: 'hbm1201machine:block/fluid_pipe_core' } }
];
for (const dir of DIRS) {
  parts.push({
    when: { [dir]: 'true', flowing: 'false' },
    apply: { model: `hbm1201machine:block/fluid_pipe_arm_${dir}` }
  });
  parts.push({
    when: { [dir]: 'true', flowing: 'true' },
    apply: { model: `hbm1201machine:block/fluid_pipe_arm_${dir}_flow` }
  });
}
state.multipart = parts;
fs.writeFileSync(STATE, `${JSON.stringify(state, null, 2)}\n`);
console.log(`blockstate parts=${state.multipart.length}`);
