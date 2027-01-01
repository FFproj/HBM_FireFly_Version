#!/usr/bin/env node
// Read-only: print the block name at a world coordinate from a region file.
// Usage: node block_at.mjs <region.mca> <x> <y> <z>
import fs from 'node:fs';
import zlib from 'node:zlib';

const [file, xArg, yArg, zArg] = process.argv.slice(2);
if (!file || xArg === undefined) {
  console.error('usage: block_at.mjs <region.mca> <x> <y> <z>');
  process.exit(2);
}
const buf = fs.readFileSync(file);
const m = file.replace(/\\/g, '/').match(/r\.(-?\d+)\.(-?\d+)\.mca$/);
const baseX = m ? Number(m[1]) * 32 : 0;
const baseZ = m ? Number(m[2]) * 32 : 0;
const x = Number(xArg), y = Number(yArg), z = Number(zArg);
const cx = x >> 4, cz = z >> 4;
const idx = ((cx - baseX) % 32 + 32) % 32 + (((cz - baseZ) % 32 + 32) % 32) * 32;
const off = buf.readUInt32BE(idx * 4) >>> 8;
const sectors = buf.readUInt8(idx * 4 + 3);
if (!off || !sectors) { console.log(`chunk ${cx},${cz}: not present`); process.exit(0); }
const start = off * 4096;
const len = buf.readUInt32BE(start);
const comp = buf.readUInt8(start + 4);
const data = buf.subarray(start + 5, start + 4 + len);
const raw = comp === 1 ? zlib.gunzipSync(data) : comp === 2 ? zlib.inflateSync(data) : data;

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
const rr = new R(raw); rr.u8(); rr.str();
const nbt = payload(rr, 10);
const secY = y >> 4;
const sec = (nbt.sections || []).find(s => {
  const sy = s.Y > 127 ? s.Y - 256 : s.Y;
  return sy === secY;
});
if (!sec) { console.log(`${x},${y},${z}: no section ${secY} (air)`); process.exit(0); }
const states = sec.block_states || sec.Palette || [];
const pal = states.palette || sec.Palette || [];
const dataArr = states.data || sec.BlockStates;
if (!pal.length || !dataArr) { console.log(`${x},${y},${z}: empty section`); process.exit(0); }
const bits = Math.max(4, Math.ceil(Math.log2(pal.length)));
const perLong = Math.floor(64 / bits);
const li = Math.floor(((y & 15) * 256 + (z & 15) * 16 + (x & 15)) / perLong);
const shift = BigInt((((y & 15) * 256 + (z & 15) * 16 + (x & 15)) % perLong) * bits);
const pi = Number((BigInt(dataArr[li]) >> shift) & ((1n << BigInt(bits)) - 1n));
const p = pal[pi];
console.log(`${x},${y},${z}: ${p.Name || p.name} ${JSON.stringify(p.Properties || {})}`);
