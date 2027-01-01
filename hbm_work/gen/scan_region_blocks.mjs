#!/usr/bin/env node
// Read-only region scanner for heater-family debugging.
// Usage: node hbm_work/gen/scan_region_blocks.mjs <region.mca> [block-substring]
// Prints block entities and palette hits; no world mutation.
import fs from 'node:fs';
import zlib from 'node:zlib';

const file = process.argv[2];
const needle = (process.argv[3] || 'heater_oilburner').toLowerCase();
if (!file) {
  console.error('usage: node scan_region_blocks.mjs <region.mca> [block-substring]');
  process.exit(2);
}
const buf = fs.readFileSync(file);

class Reader {
  constructor(b, o = 0) { this.b = b; this.o = o; }
  u8() { return this.b[this.o++]; }
  i16() { const v = this.b.readInt16BE(this.o); this.o += 2; return v; }
  u16() { const v = this.b.readUInt16BE(this.o); this.o += 2; return v; }
  i32() { const v = this.b.readInt32BE(this.o); this.o += 4; return v; }
  i64() { const v = this.b.readBigInt64BE(this.o); this.o += 8; return v; }
  f32() { const v = this.b.readFloatBE(this.o); this.o += 4; return v; }
  f64() { const v = this.b.readDoubleBE(this.o); this.o += 8; return v; }
  str() { const n = this.u16(); const s = this.b.toString('utf8', this.o, this.o + n); this.o += n; return s; }
}

function parsePayload(r, type) {
  switch (type) {
    case 0: return null;
    case 1: return r.u8();
    case 2: return r.i16();
    case 3: return r.i32();
    case 4: return r.i64();
    case 5: return r.f32();
    case 6: return r.f64();
    case 7: { const n = r.i32(); const a = r.b.subarray(r.o, r.o + n); r.o += n; return a; }
    case 8: return r.str();
    case 9: {
      const elem = r.u8(); const n = r.i32(); const out = [];
      for (let i = 0; i < n; i++) out.push(parsePayload(r, elem));
      return out;
    }
    case 10: {
      const out = {};
      for (;;) {
        const t = r.u8(); if (t === 0) break;
        const name = r.str(); out[name] = parsePayload(r, t);
      }
      return out;
    }
    case 11: { const n = r.i32(); const a = []; for (let i = 0; i < n; i++) a.push(r.i32()); return a; }
    case 12: { const n = r.i32(); const a = []; for (let i = 0; i < n; i++) a.push(r.i64()); return a; }
    default: throw new Error('unknown NBT type ' + type);
  }
}

function parseRoot(b) {
  const r = new Reader(b, 0);
  const t = r.u8();
  if (t !== 10) throw new Error('root not compound: ' + t);
  r.str();
  return parsePayload(r, 10);
}

function chunkPayloads() {
  const out = [];
  const m = file.replace(/\\/g, '/').match(/r\.(-?\d+)\.(-?\d+)\.mca$/);
  const baseX = m ? Number(m[1]) * 32 : 0;
  const baseZ = m ? Number(m[2]) * 32 : 0;
  for (let i = 0; i < 1024; i++) {
    const off = buf.readUInt32BE(i * 4) >>> 8;
    const sectors = buf.readUInt8(i * 4 + 3);
    if (!off || !sectors) continue;
    const start = off * 4096;
    const len = buf.readUInt32BE(start);
    const comp = buf.readUInt8(start + 4);
    const data = buf.subarray(start + 5, start + 4 + len);
    let raw;
    try {
      raw = comp === 1 ? zlib.gunzipSync(data) : comp === 2 ? zlib.inflateSync(data) : data;
    } catch (e) {
      console.error(`chunk ${i} decompress failed: ${e.message}`);
      continue;
    }
    out.push({ cx: baseX + (i % 32), cz: baseZ + Math.floor(i / 32), raw });
  }
  return out;
}

const stringify = (v) => JSON.stringify(v, (k, x) => typeof x === 'bigint' ? x.toString() : x).slice(0, 500);

function positions(section, paletteIndex) {
  const data = section.block_states?.data;
  const pal = section.block_states?.palette || [];
  if (!data || !pal.length) return [];
  const bits = Math.max(4, Math.ceil(Math.log2(pal.length)));
  const perLong = Math.floor(64 / bits);
  const mask = (1n << BigInt(bits)) - 1n;
  const out = [];
  for (let i = 0; i < 4096; i++) {
    const li = Math.floor(i / perLong);
    const shift = BigInt((i % perLong) * bits);
    const idx = Number((data[li] >> shift) & mask);
    if (idx === paletteIndex) out.push(i);
  }
  return out;
}

let hits = 0;
for (const c of chunkPayloads()) {
  let nbt;
  try { nbt = parseRoot(c.raw); } catch (e) { continue; }
  const bes = nbt.block_entities || nbt.TileEntities || [];
  const beAt = new Map();
  for (const be of bes) {
    const id = be.id || '(no id)';
    beAt.set(`${be.x},${be.y},${be.z}`, be);
    if (String(id).toLowerCase().includes(needle) || needle === 'all') {
      console.log(`BE ${id} x=${be.x} y=${be.y} z=${be.z} nbt=${stringify(be)}`);
      hits++;
    }
  }
  for (const sec of nbt.sections || []) {
    const pal = sec.block_states?.palette || sec.Palette || [];
    for (let pi = 0; pi < pal.length; pi++) {
      const p = pal[pi];
      const name = p.Name || p.name || '';
      if (!String(name).toLowerCase().includes(needle) || needle === 'all') continue;
      const ys = sec.Y > 127 ? sec.Y - 256 : sec.Y;
      const local = positions(sec, pi);
      console.log(`PALETTE ${name} chunk=${c.cx},${c.cz} sectionY=${ys} count=${local.length} props=${stringify(p.Properties || {})}`);
      for (const idx of local) {
        const x = c.cx * 16 + (idx & 15);
        const z = c.cz * 16 + ((idx >> 4) & 15);
        const y = ys * 16 + (idx >> 8);
        const be = beAt.get(`${x},${y},${z}`);
        console.log(`  POS ${x},${y},${z} BE=${be ? be.id : 'MISSING'} ${be ? stringify(be) : ''}`);
      }
      hits += local.length;
    }
  }
}
console.log(`hits=${hits}`);
