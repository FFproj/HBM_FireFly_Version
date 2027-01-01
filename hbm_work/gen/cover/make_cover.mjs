// Generates the 200x200 mod/modpack cover (and an 800x800 master).
// Style: HBM nuclear-industrial -- steel plate background, hazard stripe band,
// radiation trefoil disc, blocky wordmark. Uses the mod's own block textures.
//
// Usage: node make_cover.mjs [outDir]

import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '../../../');
const STEEL = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/textures/block/block_steel.png');
const OUT = process.argv[2] ? path.resolve(process.argv[2]) : path.join(__dirname, 'out');

/* ------------------------------------------------------------------ PNG I/O */

const CRC_TABLE = (() => {
    const t = new Int32Array(256);
    for (let n = 0; n < 256; n++) {
        let c = n;
        for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
        t[n] = c;
    }
    return t;
})();

function crc32(buf) {
    let c = -1;
    for (let i = 0; i < buf.length; i++) c = CRC_TABLE[(c ^ buf[i]) & 0xff] ^ (c >>> 8);
    return (c ^ -1) >>> 0;
}

function chunk(type, data) {
    const len = Buffer.alloc(4);
    len.writeUInt32BE(data.length);
    const td = Buffer.concat([Buffer.from(type, 'latin1'), data]);
    const crc = Buffer.alloc(4);
    crc.writeUInt32BE(crc32(td));
    return Buffer.concat([len, td, crc]);
}

function encodePNG(w, h, rgba) {
    const stride = w * 4;
    const raw = Buffer.alloc((stride + 1) * h);
    for (let y = 0; y < h; y++) {
        raw[y * (stride + 1)] = 0;
        rgba.copy(raw, y * (stride + 1) + 1, y * stride, (y + 1) * stride);
    }
    const ihdr = Buffer.alloc(13);
    ihdr.writeUInt32BE(w, 0);
    ihdr.writeUInt32BE(h, 4);
    ihdr[8] = 8;  // bit depth
    ihdr[9] = 6;  // RGBA
    return Buffer.concat([
        Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
        chunk('IHDR', ihdr),
        chunk('IDAT', zlib.deflateSync(raw, { level: 9 })),
        chunk('IEND', Buffer.alloc(0)),
    ]);
}

function paeth(a, b, c) {
    const p = a + b - c;
    const pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
    return pa <= pb && pa <= pc ? a : pb <= pc ? b : c;
}

function decodePNG(buf) {
    if (buf.readUInt32BE(0) !== 0x89504e47) throw new Error('not a png');
    let pos = 8, w = 0, h = 0, bd = 8, ct = 6, interlace = 0;
    let plte = null, trns = null;
    const idat = [];
    while (pos < buf.length) {
        const len = buf.readUInt32BE(pos);
        const type = buf.toString('latin1', pos + 4, pos + 8);
        const data = buf.subarray(pos + 8, pos + 8 + len);
        pos += 12 + len;
        if (type === 'IHDR') {
            w = data.readUInt32BE(0); h = data.readUInt32BE(4);
            bd = data[8]; ct = data[9]; interlace = data[12];
        } else if (type === 'PLTE') plte = data;
        else if (type === 'tRNS') trns = data;
        else if (type === 'IDAT') idat.push(data);
        else if (type === 'IEND') break;
    }
    if (interlace) throw new Error('interlaced png unsupported');
    const chans = { 0: 1, 2: 3, 3: 1, 4: 2, 6: 4 }[ct];
    const bitsPP = chans * bd;
    const bpp = Math.max(1, Math.ceil(bitsPP / 8));
    const stride = Math.ceil((w * bitsPP) / 8);
    const raw = zlib.inflateSync(Buffer.concat(idat));
    const px = Buffer.alloc(stride * h);
    for (let y = 0; y < h; y++) {
        const ft = raw[y * (stride + 1)];
        const src = raw.subarray(y * (stride + 1) + 1, y * (stride + 1) + 1 + stride);
        const dst = px.subarray(y * stride, (y + 1) * stride);
        const prev = y > 0 ? px.subarray((y - 1) * stride, y * stride) : null;
        for (let i = 0; i < stride; i++) {
            const a = i >= bpp ? dst[i - bpp] : 0;
            const b = prev ? prev[i] : 0;
            const c = prev && i >= bpp ? prev[i - bpp] : 0;
            let v = src[i];
            if (ft === 1) v += a;
            else if (ft === 2) v += b;
            else if (ft === 3) v += (a + b) >> 1;
            else if (ft === 4) v += paeth(a, b, c);
            dst[i] = v & 0xff;
        }
    }
    // Expand to RGBA8.
    const out = Buffer.alloc(w * h * 4);
    const getBits = (row, bitPos, n) => {
        // n <= 8
        const byte = row[(bitPos / 8) | 0];
        const shift = 8 - n - (bitPos % 8);
        return (byte >> shift) & ((1 << n) - 1);
    };
    for (let y = 0; y < h; y++) {
        const row = px.subarray(y * stride, (y + 1) * stride);
        for (let x = 0; x < w; x++) {
            let r, g, b, a = 255;
            if (ct === 6) {
                const i = x * 4;
                r = row[i]; g = row[i + 1]; b = row[i + 2]; a = row[i + 3];
            } else if (ct === 2) {
                const i = x * 3;
                r = row[i]; g = row[i + 1]; b = row[i + 2];
            } else if (ct === 0) {
                const v = bd === 8 ? row[x] : getBits(row, x * bd, bd) * (255 / ((1 << bd) - 1));
                r = g = b = v;
            } else if (ct === 4) {
                const i = x * 2;
                r = g = b = row[i]; a = row[i + 1];
            } else { // palette
                const idx = bd === 8 ? row[x] : getBits(row, x * bd, bd);
                if (!plte || idx * 3 + 2 >= plte.length) throw new Error('bad palette index');
                r = plte[idx * 3]; g = plte[idx * 3 + 1]; b = plte[idx * 3 + 2];
                if (trns && idx < trns.length) a = trns[idx];
            }
            const o = (y * w + x) * 4;
            out[o] = r; out[o + 1] = g; out[o + 2] = b; out[o + 3] = a;
        }
    }
    return { w, h, data: out };
}

/* ------------------------------------------------------------------- canvas */

const FINAL = 200;
const SS = 4;                 // supersample factor
const S = FINAL * SS;         // 800

function newCanvas() {
    return { w: S, h: S, data: new Float32Array(S * S * 3) };
}

function put(cv, x, y, r, g, b) {
    if (x < 0 || y < 0 || x >= cv.w || y >= cv.h) return;
    const i = (y * cv.w + x) * 3;
    cv.data[i] = r; cv.data[i + 1] = g; cv.data[i + 2] = b;
}

function get(cv, x, y) {
    const i = (y * cv.w + x) * 3;
    return [cv.data[i], cv.data[i + 1], cv.data[i + 2]];
}

/* ------------------------------------------------------------------- palette */

const YELLOW = [245, 201, 22];
const BLACK = [12, 12, 12];
const WHITE = [244, 241, 230];

/* ---------------------------------------------------------------- background */

function drawBackground(cv, steel) {
    const tile = 16 * SS; // one block texel = 4 device px
    for (let y = 0; y < S; y++) {
        for (let x = 0; x < S; x++) {
            const sx = ((x / SS) | 0) % steel.w;
            const sy = ((y / SS) | 0) % steel.h;
            const i = (sy * steel.w + sx) * 4;
            const base = 0.30 + 0.26 * (1 - y / S);          // top brighter
            const d = Math.hypot(x - S / 2, y - S / 2) / (S * 0.72);
            const vig = 1 - Math.min(0.55, 0.55 * d * d);     // corner falloff
            // scrim behind the wordmark so the letters keep contrast
            const t = Math.min(1, Math.max(0, (y / SS - 112) / 46));
            const scrim = 1 - 0.28 * (t * t * (3 - 2 * t));
            const k = base * vig * scrim;
            put(cv, x, y, steel.data[i] * k, steel.data[i + 1] * k, steel.data[i + 2] * k);
        }
    }
    // Grime: a few soft dark stains + fine grain so the plate is not uniform.
    const stains = [[0.18, 0.30, 0.20], [0.86, 0.22, 0.16], [0.10, 0.78, 0.22], [0.72, 0.62, 0.18]];
    for (const [sx, sy, sr] of stains) {
        const cx = sx * S, cy2 = sy * S, rr = sr * S;
        for (let y = Math.max(0, cy2 - rr) | 0; y < Math.min(S, cy2 + rr); y++) {
            for (let x = Math.max(0, cx - rr) | 0; x < Math.min(S, cx + rr); x++) {
                const d = Math.hypot(x - cx, y - cy2) / rr;
                if (d >= 1) continue;
                const f = 1 - 0.35 * (1 - d * d);
                const [r, g, b] = get(cv, x, y);
                put(cv, x, y, r * f, g * f, b * f);
            }
        }
    }
    let seed = 1337;
    const rnd = () => (seed = (seed * 1664525 + 1013904223) >>> 0) / 4294967296;
    for (let n = 0; n < 26000; n++) {
        const x = (rnd() * S) | 0, y = (rnd() * S) | 0;
        const [r, g, b] = get(cv, x, y);
        const f = 0.93 + rnd() * 0.14;
        put(cv, x, y, r * f, g * f, b * f);
    }
    // Frame: thin dark border + inner yellow hairline.
    for (let y = 0; y < S; y++) {
        for (let x = 0; x < S; x++) {
            const edge = Math.min(x, y, S - 1 - x, S - 1 - y);
            if (edge < 2 * SS) {
                put(cv, x, y, 6, 6, 6);
            } else if (edge < 2 * SS + SS) {
                const [r, g, b] = get(cv, x, y);
                put(cv, x, y, r * 0.82, g * 0.76, b * 0.62);
            }
        }
    }
}

/* ---------------------------------------------------------------------- disc */

function drawTrefoilDisc(cv, cx, cy, radius) {
    const R = radius * 0.78;
    const rDot = R * 0.30;
    const rIn = R * 0.46;
    const bx = [90, 210, 330]; // blade centres (deg, 0 = right, 90 = up)
    const angDiff = (a, b) => {
        let d = ((a - b) % 360 + 360) % 360;
        if (d > 180) d = 360 - d;
        return d;
    };
    // soft shadow under the disc
    for (let y = cy - radius - 3 * SS; y <= cy + radius + 3 * SS; y++) {
        for (let x = cx - radius - 3 * SS; x <= cx + radius + 3 * SS; x++) {
            const d = Math.hypot(x - cx, y - cy);
            if (d > radius && d < radius + 3 * SS) {
                const [r, g, b] = get(cv, x, y);
                put(cv, x, y, r * 0.55, g * 0.55, b * 0.55);
            }
        }
    }
    for (let y = cy - radius; y <= cy + radius; y++) {
        for (let x = cx - radius; x <= cx + radius; x++) {
            const dx = x - cx, dy = y - cy;
            const d = Math.hypot(dx, dy);
            if (d > radius) continue;
            const ring = 2.5 * SS;
            if (d > radius - ring) {
                put(cv, x, y, ...BLACK); // outer black rim
                continue;
            }
            // yellow field with a gentle radial gradient
            const t = Math.min(1, d / radius);
            const k = 1 - 0.10 * t * t;
            let r = YELLOW[0] * k, g = YELLOW[1] * k, b = YELLOW[2] * k;
            // black trefoil
            const theta = Math.atan2(-dy, dx) * 180 / Math.PI;
            const onBlade = bx.some(c => angDiff(theta, c) <= 30) && d >= rIn && d <= R;
            const onDot = d <= rDot;
            if (onBlade || onDot) { r = BLACK[0]; g = BLACK[1]; b = BLACK[2]; }
            put(cv, x, y, r, g, b);
        }
    }
}

/* ---------------------------------------------------------------------- band */

function drawHazardBand(cv, topY) {
    const stripe = 8 * SS;  // 32 device px period
    for (let y = topY; y < S; y++) {
        for (let x = 0; x < S; x++) {
            if (y < topY + SS) {
                put(cv, x, y, ...BLACK); // thin black separator
                continue;
            }
            const p = ((x + y) % stripe + stripe) % stripe;
            if (p < stripe / 2) put(cv, x, y, ...YELLOW);
            else put(cv, x, y, ...BLACK);
        }
    }
}

/* ---------------------------------------------------------------------- font */

const FONT = {
    H: ['10001', '10001', '10001', '11111', '10001', '10001', '10001'],
    B: ['11110', '10001', '10001', '11110', '10001', '10001', '11110'],
    M: ['10001', '11011', '10101', '10101', '10001', '10001', '10001'],
    N: ['10001', '11001', '10101', '10011', '10001', '10001', '10001'],
    U: ['10001', '10001', '10001', '10001', '10001', '10001', '01110'],
    C: ['01110', '10001', '10000', '10000', '10000', '10001', '01110'],
    L: ['10000', '10000', '10000', '10000', '10000', '10000', '11111'],
    E: ['11111', '10000', '10000', '11110', '10000', '10000', '11111'],
    A: ['01110', '10001', '10001', '11111', '10001', '10001', '10001'],
    R: ['11110', '10001', '10001', '11110', '10100', '10010', '10001'],
    T: ['11111', '00100', '00100', '00100', '00100', '00100', '00100'],
    0: ['01110', '10001', '10011', '10101', '11001', '10001', '01110'],
    1: ['00100', '01100', '00100', '00100', '00100', '00100', '01110'],
    2: ['01110', '10001', '00001', '00010', '00100', '01000', '11111'],
    9: ['01110', '10001', '10001', '01111', '00001', '00010', '01100'],
    '.': ['00000', '00000', '00000', '00000', '00000', '01100', '01100'],
    ' ': ['00000', '00000', '00000', '00000', '00000', '00000', '00000'],
};

function textWidth(text, scale, gapTexels = 1) {
    const n = text.length;
    if (!n) return 0;
    return (n * 5 + (n - 1) * gapTexels) * scale;
}

function drawText(cv, text, x, y, scale, color, gapTexels = 1) {
    let cx = x;
    for (const ch of text) {
        const g = FONT[ch];
        if (g) {
            for (let gy = 0; gy < 7; gy++) {
                for (let gx = 0; gx < 5; gx++) {
                    if (g[gy][gx] === '1') {
                        for (let py = 0; py < scale; py++) {
                            for (let px = 0; px < scale; px++) {
                                put(cv, cx + gx * scale + px, y + gy * scale + py, ...color);
                            }
                        }
                    }
                }
            }
        }
        cx += (5 + gapTexels) * scale;
    }
}

function drawTextShadowed(cv, text, x, y, scale, color, gapTexels, shadow, off) {
    drawText(cv, text, x + off, y + off, scale, shadow, gapTexels);
    drawText(cv, text, x, y, scale, color, gapTexels);
}

/* -------------------------------------------------------------------- render */

function render(steel, opts) {
    const o = Object.assign({ wm: WHITE, sub: YELLOW, cy: 64, wmY: 123, subY: 161 }, opts);
    const cv = newCanvas();
    drawBackground(cv, steel);

    // warm glow behind the disc
    const cx = S / 2, cy = o.cy * SS, rDisc = 50 * SS;
    for (let y = 0; y < S; y++) {
        for (let x = 0; x < S; x++) {
            const d = Math.hypot(x - cx, y - cy);
            const glow = Math.exp(-Math.pow(d / (rDisc * 1.9), 2)) * 0.22;
            if (glow > 0.002) {
                const [r, g, b] = get(cv, x, y);
                put(cv, x, y, r + 90 * glow, g + 74 * glow, b + 18 * glow);
            }
        }
    }

    drawTrefoilDisc(cv, cx, cy, rDisc);

    // wordmark
    const wmScale = 4 * SS; // 5x7 texel = 20 device px => 5 final px
    const wm = 'HBM';
    const wmW = textWidth(wm, wmScale, 1);
    drawTextShadowed(cv, wm, (S - wmW) / 2, o.wmY * SS, wmScale, o.wm, 1, BLACK, SS);

    // subtitle
    const subScale = SS; // 1 final px per texel
    const sub = 'NUCLEAR TECH';
    const subW = textWidth(sub, subScale, 1);
    drawTextShadowed(cv, sub, (S - subW) / 2, o.subY * SS, subScale, o.sub, 1, BLACK, SS);

    drawHazardBand(cv, 178 * SS);
    return cv;
}

function toRGBA(cv) {
    const out = Buffer.alloc(cv.w * cv.h * 4);
    for (let i = 0, o = 0; i < cv.data.length; i += 3, o += 4) {
        out[o] = Math.min(255, Math.max(0, Math.round(cv.data[i])));
        out[o + 1] = Math.min(255, Math.max(0, Math.round(cv.data[i + 1])));
        out[o + 2] = Math.min(255, Math.max(0, Math.round(cv.data[i + 2])));
        out[o + 3] = 255;
    }
    return out;
}

function downsample(cv, factor) {
    const w = cv.w / factor, h = cv.h / factor;
    const out = Buffer.alloc(w * h * 4);
    for (let y = 0; y < h; y++) {
        for (let x = 0; x < w; x++) {
            let r = 0, g = 0, b = 0;
            for (let dy = 0; dy < factor; dy++) {
                for (let dx = 0; dx < factor; dx++) {
                    const i = ((y * factor + dy) * cv.w + (x * factor + dx)) * 3;
                    r += cv.data[i]; g += cv.data[i + 1]; b += cv.data[i + 2];
                }
            }
            const n = factor * factor;
            const o = (y * w + x) * 4;
            out[o] = Math.min(255, Math.round(r / n));
            out[o + 1] = Math.min(255, Math.round(g / n));
            out[o + 2] = Math.min(255, Math.round(b / n));
            out[o + 3] = 255;
        }
    }
    return { w, h, data: out };
}

/* ---------------------------------------------------------------------- main */

const steelTex = decodePNG(fs.readFileSync(STEEL));
fs.mkdirSync(OUT, { recursive: true });

const variants = [
    ['a', {}],
    ['b', { wm: YELLOW, sub: [214, 208, 190] }],
    ['c', { wm: YELLOW, sub: [232, 226, 208] }],
];
for (const [name, opts] of variants) {
    const cv = render(steelTex, opts);
    const small = downsample(cv, SS);
    fs.writeFileSync(path.join(OUT, `cover_200_${name}.png`), encodePNG(small.w, small.h, small.data));
    fs.writeFileSync(path.join(OUT, `cover_800_${name}.png`), encodePNG(cv.w, cv.h, toRGBA(cv)));
}
console.log(`wrote variants to ${OUT}`);
