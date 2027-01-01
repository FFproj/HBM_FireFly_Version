#!/usr/bin/env node
// Batch 1073 (Phase 1): bedrock ore items, baked grade textures, models and lang.
// Reads the old NTM 1.0.27 textures/lang already extracted at hbm_work/tmp/bedrock_tex
// (extract with: unzip -o -q hbmold/HBM-NTM-[1.0.27_X5687].jar
//   "assets/hbm/textures/items/bedrock_ore*.png" "assets/hbm/textures/blocks/ore_random_*.png"
//   "assets/hbm/lang/en_US.lang" "assets/hbm/lang/zh_CN.lang" -d hbm_work/tmp/bedrock_tex).
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource');
const OLD = path.join(ROOT, 'hbm_work/tmp/bedrock_tex');
const OLD_ITEMS = path.join(OLD, 'assets/hbm/textures/items');
const OLD_BLOCKS = path.join(OLD, 'assets/hbm/textures/blocks');
const OUT_TEX = path.join(RES, 'textures/item');
const OUT_BLOCK_TEX = path.join(RES, 'textures/block');
const OUT_MODEL = path.join(RES, 'models/item');
const LANG_EN = path.join(RES, 'lang/en_us.json');
const LANG_ZH = path.join(RES, 'lang/zh_cn.json');
const REPORT = path.join(ROOT, 'hbm_work/ports/bedrock_ore_items.tsv');

const TYPES = [
  { id: 'light', suffix: 'light', light: 0xFFFFFF, dark: 0x353535 },
  { id: 'heavy', suffix: 'heavy', light: 0x868686, dark: 0x000000 },
  { id: 'rare', suffix: 'rare', light: 0xE6E6B6, dark: 0x1C1C00 },
  { id: 'actinide', suffix: 'actinide', light: 0xC1C7BD, dark: 0x2B3227 },
  { id: 'nonmetal', suffix: 'nonmetal', light: 0xAFAFAF, dark: 0x0F0F0F },
  { id: 'crystal', suffix: 'crystal', light: 0xE2FFFA, dark: 0x1E8A77 },
];
const GRADES = [
  ['base', 'base', 0xFFFFFF, []],
  ['base_roasted', 'base', 0xCFCFCF, ['roasted']],
  ['base_washed', 'base', 0xDBE2CB, ['washed']],
  ['primary', 'primary', 0xFFFFFF, ['centrifuged']],
  ['primary_roasted', 'primary', 0xCFCFCF, ['roasted']],
  ['primary_sulfuric', 'primary', 0xFFFFD3, ['sulfuric']],
  ['primary_nosulfuric', 'primary', 0xD3D4FF, ['centrifuged', 'sulfuric']],
  ['primary_solvent', 'primary', 0xD3F0FF, ['solvent']],
  ['primary_nosolvent', 'primary', 0xFFDED3, ['centrifuged', 'solvent']],
  ['primary_rad', 'primary', 0xECFFD3, ['rad']],
  ['primary_norad', 'primary', 0xEBD3FF, ['centrifuged', 'rad']],
  ['primary_first', 'primary', 0xFFD3D4, ['centrifuged']],
  ['primary_second', 'primary', 0xD3FFEB, ['centrifuged']],
  ['crumbs', 'crumbs', 0xFFFFFF, ['centrifuged']],
  ['sulfuric_byproduct', 'sulfuric', 0xFFFFFF, ['centrifuged', 'sulfuric']],
  ['sulfuric_roasted', 'sulfuric', 0xCFCFCF, ['roasted', 'sulfuric']],
  ['sulfuric_arc', 'sulfuric', 0xC3A2A2, ['arc', 'sulfuric']],
  ['sulfuric_washed', 'sulfuric', 0xDBE2CB, ['washed', 'sulfuric']],
  ['solvent_byproduct', 'solvent', 0xFFFFFF, ['centrifuged', 'solvent']],
  ['solvent_roasted', 'solvent', 0xCFCFCF, ['roasted', 'solvent']],
  ['solvent_arc', 'solvent', 0xC3A2A2, ['arc', 'solvent']],
  ['solvent_washed', 'solvent', 0xDBE2CB, ['washed', 'solvent']],
  ['rad_byproduct', 'rad', 0xFFFFFF, ['centrifuged', 'rad']],
  ['rad_roasted', 'rad', 0xCFCFCF, ['roasted', 'rad']],
  ['rad_arc', 'rad', 0xC3A2A2, ['arc', 'rad']],
  ['rad_washed', 'rad', 0xDBE2CB, ['washed', 'rad']],
];

function crc32(buffer) {
  let crc = 0xFFFFFFFF;
  for (const byte of buffer) {
    crc ^= byte;
    for (let bit = 0; bit < 8; bit++) crc = (crc >>> 1) ^ (0xEDB88320 & -(crc & 1));
  }
  return (crc ^ 0xFFFFFFFF) >>> 0;
}
function paeth(a, b, c) {
  const p = a + b - c, pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
  return pa <= pb && pa <= pc ? a : pb <= pc ? b : c;
}
function decodePng(buf) {
  let off = 8, w = 0, h = 0, ct = 0, bd = 0, idat = [];
  while (off < buf.length) {
    const len = buf.readUInt32BE(off), type = buf.toString('ascii', off + 4, off + 8);
    const data = buf.subarray(off + 8, off + 8 + len);
    if (type === 'IHDR') { w = data.readUInt32BE(0); h = data.readUInt32BE(4); bd = data[8]; ct = data[9]; }
    else if (type === 'IDAT') idat.push(data);
    else if (type === 'IEND') break;
    off += 12 + len;
  }
  if (ct !== 6 || bd !== 8) throw new Error(`expected RGBA8 png, got ct=${ct} bd=${bd}`);
  const raw = zlib.inflateSync(Buffer.concat(idat));
  const stride = w * 4;
  const out = Buffer.alloc(stride * h);
  let pos = 0, prev = Buffer.alloc(stride, 0);
  for (let y = 0; y < h; y++) {
    const filter = raw[pos++];
    const row = Buffer.from(raw.subarray(pos, pos + stride)); pos += stride;
    for (let i = 0; i < stride; i++) {
      const a = i >= 4 ? row[i - 4] : 0, b = prev[i], c = i >= 4 ? prev[i - 4] : 0;
      let add = 0;
      if (filter === 1) add = a; else if (filter === 2) add = b;
      else if (filter === 3) add = (a + b) >> 1; else if (filter === 4) add = paeth(a, b, c);
      row[i] = (row[i] + add) & 255;
    }
    row.copy(out, y * stride);
    prev = row;
  }
  return { w, h, pixels: out };
}
function encodePng(w, h, pixels) {
  const chunk = (type, data) => {
    const len = Buffer.alloc(4); len.writeUInt32BE(data.length);
    const body = Buffer.concat([Buffer.from(type, 'ascii'), data]);
    const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(body));
    return Buffer.concat([len, body, crc]);
  };
  const header = Buffer.alloc(13);
  header.writeUInt32BE(w, 0); header.writeUInt32BE(h, 4); header[8] = 8; header[9] = 6;
  const stride = w * 4;
  const raw = Buffer.alloc((stride + 1) * h);
  for (let y = 0; y < h; y++) {
    raw[y * (stride + 1)] = 0;
    pixels.copy(raw, y * (stride + 1) + 1, y * stride, (y + 1) * stride);
  }
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A]),
    chunk('IHDR', header), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0)),
  ]);
}

function remapChannel(v, srcDark, srcLight, dstDark, dstLight) {
  const t = Math.max(0, Math.min(1, (v - srcDark) / (srcLight - srcDark)));
  return Math.round(dstDark + t * (dstLight - dstDark));
}
function remapType(pixels, type) {
  const out = Buffer.from(pixels);
  for (let i = 0; i < out.length; i += 4) {
    out[i] = remapChannel(out[i], 0x35, 0xFF, (type.dark >> 16) & 255, (type.light >> 16) & 255);
    out[i + 1] = remapChannel(out[i + 1], 0x35, 0xFF, (type.dark >> 8) & 255, (type.light >> 8) & 255);
    out[i + 2] = remapChannel(out[i + 2], 0x35, 0xFF, type.dark & 255, type.light & 255);
  }
  return out;
}
function tint(pixels, color) {
  const r = (color >> 16) & 255, g = (color >> 8) & 255, b = color & 255;
  for (let i = 0; i < pixels.length; i += 4) {
    pixels[i] = Math.round(pixels[i] * r / 255);
    pixels[i + 1] = Math.round(pixels[i + 1] * g / 255);
    pixels[i + 2] = Math.round(pixels[i + 2] * b / 255);
  }
}
function over(base, overlay) {
  for (let i = 0; i < base.length; i += 4) {
    const a = overlay[i + 3] / 255;
    if (a <= 0) continue;
    const inv = 1 - a;
    base[i] = Math.round(overlay[i] * a + base[i] * inv);
    base[i + 1] = Math.round(overlay[i + 1] * a + base[i + 1] * inv);
    base[i + 2] = Math.round(overlay[i + 2] * a + base[i + 2] * inv);
    base[i + 3] = Math.round((overlay[i + 3] + base[i + 3] * inv));
  }
}

fs.mkdirSync(OUT_TEX, { recursive: true });
fs.mkdirSync(OUT_BLOCK_TEX, { recursive: true });
fs.mkdirSync(OUT_MODEL, { recursive: true });

const baseCache = new Map();
const overlayCache = new Map();
function baseTexture(prefix, type) {
  const key = prefix + '_' + type.suffix;
  if (!baseCache.has(key)) {
    const file = path.join(OLD_ITEMS, `bedrock_ore_${prefix}_${type.suffix}.png`);
    baseCache.set(key, decodePng(fs.readFileSync(file)));
  }
  return baseCache.get(key);
}
function overlayTexture(trait) {
  if (!overlayCache.has(trait)) {
    const file = path.join(OLD_ITEMS, `bedrock_ore_overlay.${trait}.png`);
    overlayCache.set(trait, decodePng(fs.readFileSync(file)));
  }
  return overlayCache.get(trait);
}

// Raw sample texture: old bedrock_ore_new (16x16).
fs.copyFileSync(path.join(OLD_ITEMS, 'bedrock_ore_new.png'), path.join(OUT_TEX, 'bedrock_ore_base.png'));
fs.writeFileSync(path.join(OUT_MODEL, 'bedrock_ore_base.json'), JSON.stringify({
  parent: 'minecraft:item/generated', textures: { layer0: 'hbm1201resource:item/bedrock_ore_base' },
}, null, 2) + '\n');

const report = ['item_id\tgrade\ttype'];
for (const type of TYPES) {
  for (const [gradeId, prefix, tintColor, traits] of GRADES) {
    const base = baseTexture(prefix, type);
    const px = remapType(base.pixels, type);
    tint(px, tintColor);
    for (const trait of traits) {
      const ov = overlayTexture(trait);
      if (ov.w !== base.w || ov.h !== base.h) throw new Error('overlay size mismatch ' + trait);
      over(px, ov.pixels);
    }
    const id = `bedrock_ore_${gradeId}_${type.suffix}`;
    fs.writeFileSync(path.join(OUT_TEX, id + '.png'), encodePng(base.w, base.h, px));
    fs.writeFileSync(path.join(OUT_MODEL, id + '.json'), JSON.stringify({
      parent: 'minecraft:item/generated', textures: { layer0: 'hbm1201resource:item/' + id },
    }, null, 2) + '\n');
    report.push([id, gradeId, type.suffix].join('\t'));
  }
}
fs.writeFileSync(REPORT, report.join('\n') + '\n');

// Lang.
function parseOldLang(file) {
  const map = {};
  for (const line of fs.readFileSync(file, 'utf8').split(/\r?\n/)) {
    const m = line.match(/^([^#=]+)=(.*)$/);
    if (m) map[m[1].trim()] = m[2].trim();
  }
  return map;
}
const oldEn = parseOldLang(path.join(OLD, 'lang/en_US.lang'));
const oldZh = parseOldLang(path.join(OLD, 'lang/zh_CN.lang'));
const en = JSON.parse(fs.readFileSync(LANG_EN, 'utf8'));
const zh = JSON.parse(fs.readFileSync(LANG_ZH, 'utf8'));
delete en['item.hbm1201resource.bedrock_ore'];
delete zh['item.hbm1201resource.bedrock_ore'];
en['item.hbm1201resource.bedrock_ore_base'] = oldEn['item.bedrock_ore_base.name'] || 'Raw Bedrock Ore';
zh['item.hbm1201resource.bedrock_ore_base'] = oldZh['item.bedrock_ore_base.name'] || '基岩矿石原矿';
en['item.hbm1201resource.bedrock_ore_base.empty'] = 'Empty sample';
zh['item.hbm1201resource.bedrock_ore_base.empty'] = '空样本';
for (const type of TYPES) {
  en['item.hbm1201resource.bedrock_ore.type.' + type.id] =
    oldEn[`item.bedrock_ore.type.${type.suffix}.name`] || type.id;
  zh['item.hbm1201resource.bedrock_ore.type.' + type.id] =
    oldZh[`item.bedrock_ore.type.${type.suffix}.name`] || type.id;
}
for (const [gradeId] of GRADES) {
  en['item.hbm1201resource.bedrock_ore.grade.' + gradeId] =
    oldEn[`item.bedrock_ore.grade.${gradeId}.name`] || '%s Bedrock Ore';
  zh['item.hbm1201resource.bedrock_ore.grade.' + gradeId] =
    oldZh[`item.bedrock_ore.grade.${gradeId}.name`] || '%s基岩矿石';
}
for (const trait of ['arc', 'centrifuged', 'rad', 'roasted', 'solvent', 'sulfuric', 'washed']) {
  en['item.hbm1201resource.bedrock_ore.trait.' + trait] =
    oldEn[`item.bedrock_ore.trait.${trait}`] || trait;
  zh['item.hbm1201resource.bedrock_ore.trait.' + trait] =
    oldZh[`item.bedrock_ore.trait.${trait}`] || trait;
}
for (const key of ['verypoor', 'poor', 'low', 'moderate', 'high', 'veryhigh', 'excellent']) {
  en['item.hbm1201resource.ore_density_scanner.' + key] =
    oldEn[`item.ore_density_scanner.${key}`] || key;
  zh['item.hbm1201resource.ore_density_scanner.' + key] =
    oldZh[`item.ore_density_scanner.${key}`] || key;
}
fs.writeFileSync(LANG_EN, JSON.stringify(en, null, 2) + '\n');
fs.writeFileSync(LANG_ZH, JSON.stringify(zh, null, 2) + '\n');
console.log({ items: 1 + TYPES.length * GRADES.length, textures: TYPES.length * GRADES.length, models: 1 + TYPES.length * GRADES.length });
