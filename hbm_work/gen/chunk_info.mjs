#!/usr/bin/env node
// Read-only: print a chunk's LastUpdate + block entities from a region file.
// Usage: node chunk_info.mjs <region.mca> <chunkX> <chunkZ>
import fs from 'node:fs';
import zlib from 'node:zlib';

const [file, cxArg, czArg] = process.argv.slice(2);
if (!file || cxArg === undefined || czArg === undefined) {
  console.error('usage: chunk_info.mjs <region.mca> <chunkX> <chunkZ>');
  process.exit(2);
}
const buf = fs.readFileSync(file);
const m = file.replace(/\\/g, '/').match(/r\.(-?\d+)\.(-?\d+)\.mca$/);
const baseX = m ? Number(m[1]) * 32 : 0;
const baseZ = m ? Number(m[2]) * 32 : 0;
const cx = Number(cxArg), cz = Number(czArg);

class R {
  constructor(b) { this.b = b; this.o = 0; }
  u8() { return this.b[this.o++]; }
  i16() { const v = this.b.readInt16BE(this.o); this.o += 2; return v; }
  u16() { const v = this.b.readUInt16BE(this.o); this.o += 2; return v; }
  i32() { const v = this.b.readInt32BE(this.o); this.o += 4; return v; }
  i64() { const v = this.b.readBigInt64BE(this.o); this.o += 8; return v; }
  f32() { const v = this.b.readFloatBE(this.o); this.o += 4; return v; }
  f64() { const v = this.b.readDoubleBE(this.o); this.o += 8; return v; }
  str() { const n = this.u16(); const s = this.b.toString('utf8', this.o, this.o + n); this.o += n; return s; }
}
function payload(r, type) {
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
    case 9: { const e = r.u8(); const n = r.i32(); const a = []; for (let i = 0; i < n; i++) a.push(payload(r, e)); return a; }
    case 10: { const o = {}; for (;;) { const t = r.u8(); if (t === 0) return o; const k = r.str(); o[k] = payload(r, t); } }
    case 11: { const n = r.i32(); const a = []; for (let i = 0; i < n; i++) a.push(r.i32()); return a; }
    case 12: { const n = r.i32(); const a = []; for (let i = 0; i < n; i++) a.push(r.i64()); return a; }
    default: throw new Error('bad tag ' + type);
  }
}

const idx = ((cx - baseX) % 32 + 32) % 32 + (((cz - baseZ) % 32 + 32) % 32) * 32;
const off = buf.readUInt32BE(idx * 4) >>> 8;
const sectors = buf.readUInt8(idx * 4 + 3);
if (!off || !sectors) { console.log(`chunk ${cx},${cz}: not present`); process.exit(0); }
const start = off * 4096;
const len = buf.readUInt32BE(start);
const comp = buf.readUInt8(start + 4);
const data = buf.subarray(start + 5, start + 4 + len);
const raw = comp === 1 ? zlib.gunzipSync(data) : comp === 2 ? zlib.inflateSync(data) : data;
const r = new R(raw); r.u8(); r.str();
const nbt = payload(r, 10);
console.log(`chunk ${cx},${cz}: LastUpdate=${nbt.LastUpdate} InhabitedTime=${nbt.InhabitedTime} Status=${nbt.Status}`);
for (const be of (nbt.block_entities || [])) {
  console.log(`BE ${be.id} x=${be.x} y=${be.y} z=${be.z}`);
  if (be.behavior) console.log('  behavior:', JSON.stringify(be.behavior));
}
