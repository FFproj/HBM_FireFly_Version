#!/usr/bin/env node
// Read-only NBT dump for playerdata/level.dat debugging (top-level keys + Pos).
import fs from 'node:fs';
import zlib from 'node:zlib';

const file = process.argv[2];
if (!file) { console.error('usage: read_nbt_pos.mjs <file.dat> [key]'); process.exit(2); }
let buf = fs.readFileSync(file);
if (buf[0] === 0x1f && buf[1] === 0x8b) buf = zlib.gunzipSync(buf);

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
    case 9: {
      const elem = r.u8(); const n = r.i32(); const out = [];
      for (let i = 0; i < n; i++) out.push(payload(r, elem));
      return out;
    }
    case 10: {
      const out = {};
      for (;;) {
        const t = r.u8();
        if (t === 0) return out;
        const name = r.str();
        out[name] = payload(r, t);
      }
    }
    case 11: { const n = r.i32(); const out = []; for (let i = 0; i < n; i++) out.push(r.i32()); return out; }
    case 12: { const n = r.i32(); const out = []; for (let i = 0; i < n; i++) out.push(r.i64()); return out; }
    default: throw new Error('bad tag ' + type);
  }
}

const r = new R(buf);
const type = r.u8();
r.str(); // root name
const root = payload(r, type);
const pos = root.Pos || root.pos;
console.log('root keys:', Object.keys(root).join(', '));
if (pos) console.log('Pos:', pos.map(v => typeof v === 'bigint' ? v.toString() : v));
if (root.Dimension) console.log('Dimension:', root.Dimension);
const target = process.argv[3];
if (target && root[target] !== undefined) {
  console.log(target + ':', JSON.stringify(root[target], (k, v) => typeof v === 'bigint' ? v.toString() : v).slice(0, 2000));
}
