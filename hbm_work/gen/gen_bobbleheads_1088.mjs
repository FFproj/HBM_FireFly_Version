// 1088 bobblehead collectibles: 32 items/assets/lang + 32 shredder rules -> typed plastic scrap
// + Clawd assembly recipe + random bobblehead dungeon chest loot modifier.
// Usage: node hbm_work/gen/gen_bobbleheads_1088.mjs
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources';
const ASSETS = RES + '/assets/hbm1201resource';
const RECIPES = RES + '/data/hbm1201machine/recipes';

// id, title, scrap suffix, accent colour
const TYPES = [
  ['strength', 'Strength', 'bridge_bios', 0xd4a017],
  ['perception', 'Perception', 'bridge_north', 0x3b7ddd],
  ['endurance', 'Endurance', 'bridge_south', 0x4caf50],
  ['charisma', 'Charisma', 'bridge_io', 0xe91e63],
  ['intelligence', 'Intelligence', 'bridge_bus', 0x00bcd4],
  ['agility', 'Agility', 'bridge_chipset', 0xff9800],
  ['luck', 'Luck', 'bridge_cmos', 0x9c27b0],
  ['bob', 'Robert "The Bobcat" Katzinsky', 'cpu_socket', 0x7a5c3a],
  ['frizzle', 'Frooz', 'cpu_clock', 0xc62828],
  ['pu238', 'Pu-238', 'cpu_register', 0x78909c],
  ['vt', 'VT-6/24', 'cpu_ext', 0x5c6bc0],
  ['doc', 'The Doctor', 'cpu_cache', 0x26a69a],
  ['bluehat', 'The Blue Hat', 'mem_16k_a', 0x1e88e5],
  ['pheo', 'Pheo', 'mem_16k_b', 0xff7043],
  ['adam29', 'Adam29', 'mem_16k_c', 0x8d6e63],
  ['uffr', 'UFFR', 'mem_socket', 0xe57373],
  ['vaer', 'vaer', 'mem_16k_d', 0x66bb6a],
  ['nos', 'Dr Nostalgia', 'board_transistor', 0xab47bc],
  ['drillgon', 'Drillgon200', 'cpu_logic', 0x546e7a],
  ['cirno', 'Cirno', 'board_blank', 0x4dd0e1],
  ['microwave', 'Microwave', 'board_converter', 0x9e9e9e],
  ['peep', 'Peep', 'card_board', 0xb0bec5],
  ['mellow', 'MELLOWARPEGGIATION', 'card_processor', 0xffca28],
  ['abel', 'Abel1502', 'cpu_register', 0x5e35b1],
  ['movblock', 'movblock', 'cpu_logic', 0x455a64],
  ['leafia', 'りー (Ri/Leafia)', 'board_blank', 0x7cb342],
  ['hacker6329', 'Hacker6329', 'card_board', 0x00897b],
  ['eos', 'EOS', 'mem_16k_a', 0x3949ab],
  ['golem', 'TheOriginalGolem', 'cpu_cache', 0x8e24aa],
  ['norwood', 'MrNorwood', 'cpu_clock', 0x6d4c41],
  ['silentyeti', 'SilentYeti', 'cpu_register', 0x90a4ae],
  ['clawd', 'Clawd', 'card_processor', 0xd97757],
];

// --- minimal RGBA PNG encoder ---
function crc32(buf) {
  let c, crc = 0xffffffff;
  for (let n = 0; n < buf.length; n++) {
    c = (crc ^ buf[n]) & 0xff;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    crc = c ^ (crc >>> 8);
  }
  return (crc ^ 0xffffffff) >>> 0;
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
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk('IHDR', header), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0)),
  ]);
}
const clamp = v => Math.max(0, Math.min(255, Math.round(v)));
function shade(hex, f) {
  const r = (hex >> 16) & 255, g = (hex >> 8) & 255, b = hex & 255;
  return [clamp(r * f), clamp(g * f), clamp(b * f)];
}
function makeIcon(accent) {
  const W = 16, H = 16, px = Buffer.alloc(W * H * 4);
  const put = (x, y, rgb, a = 255) => {
    if (x < 0 || x >= W || y < 0 || y >= H) return;
    const i = (y * W + x) * 4;
    px[i] = rgb[0]; px[i + 1] = rgb[1]; px[i + 2] = rgb[2]; px[i + 3] = a;
  };
  const base = shade(accent, 1.0);
  const body = shade(accent, 0.82);
  const bodyDark = shade(accent, 0.55);
  const bodyLight = shade(accent, 1.15);
  const skin = [232, 190, 140];
  const skinDark = [190, 145, 100];
  const metal = [96, 100, 108];
  const metalLight = [150, 154, 162];
  const ink = [38, 32, 32];
  // socket base (rows 13..15)
  for (let y = 13; y <= 15; y++) {
    for (let x = 4; x <= 11; x++) put(x, y, y === 13 ? metalLight : metal);
  }
  put(4, 15, metal); put(11, 15, metal);
  // torso (rows 9..12)
  for (let y = 9; y <= 12; y++) {
    const x0 = y === 12 ? 5 : 4, x1 = y === 12 ? 10 : 11;
    for (let x = x0; x <= x1; x++) put(x, y, x === x0 ? bodyLight : x === x1 ? bodyDark : body);
  }
  // arms
  for (let y = 9; y <= 11; y++) { put(3, y, body); put(12, y, bodyDark); }
  put(3, 11, skin); put(12, 11, skinDark);
  // head (rows 2..8), a little wider than the body for the bobble look
  for (let x = 5; x <= 10; x++) put(x, 1, base); // hair/hat cap
  put(4, 2, base); put(11, 2, bodyDark);
  for (let y = 2; y <= 7; y++) {
    for (let x = 4; x <= 11; x++) put(x, y, x === 11 || y === 7 ? skinDark : skin);
  }
  // eyes + smile
  put(6, 4, ink); put(9, 4, ink);
  put(6, 5, ink); put(9, 5, ink);
  put(7, 6, ink); put(8, 6, ink);
  // accent collar / emblem on torso
  put(7, 10, base); put(8, 10, base);
  put(7, 11, base); put(8, 11, base);
  return encodePng(W, H, px);
}

// --- assets ---
fs.mkdirSync(ASSETS + '/models/item', { recursive: true });
fs.mkdirSync(ASSETS + '/textures/item', { recursive: true });
const enPath = ASSETS + '/lang/en_us.json';
const zhPath = ASSETS + '/lang/zh_cn.json';
const en = JSON.parse(fs.readFileSync(enPath, 'utf8'));
const zh = JSON.parse(fs.readFileSync(zhPath, 'utf8'));
let modelsWritten = 0, texturesWritten = 0, langAdded = 0;
for (const [id, title, , accent] of TYPES) {
  const item = 'bobblehead_' + id;
  const mp = ASSETS + '/models/item/' + item + '.json';
  const model = { parent: 'minecraft:item/generated', textures: { layer0: 'hbm1201resource:item/' + item } };
  const nextModel = JSON.stringify(model, null, 2) + '\n';
  if (!fs.existsSync(mp) || fs.readFileSync(mp, 'utf8') !== nextModel) {
    fs.writeFileSync(mp, nextModel); modelsWritten++;
  }
  const cp = ASSETS + '/textures/item/' + item + '.png';
  if (!fs.existsSync(cp)) { fs.writeFileSync(cp, makeIcon(accent)); texturesWritten++; }
  const key = 'item.hbm1201resource.' + item;
  const enName = 'Bobblehead (' + title + ')';
  const zhName = '摇头娃娃（' + title + '）';
  if (!(key in en) || en[key] !== enName) { en[key] = enName; langAdded++; }
  if (!(key in zh) || zh[key] !== zhName) { zh[key] = zhName; }
}
fs.writeFileSync(enPath, JSON.stringify(en, null, 2) + '\n');
fs.writeFileSync(zhPath, JSON.stringify(zh, null, 2) + '\n');

// --- recipes ---
const recipes = {};
const checks = [];
for (const [id, , scrap] of TYPES) {
  const rel = 'shredder_bobblehead_' + id + '.json';
  recipes[rel] = {
    type: 'hbm1201machine:shredder',
    ingredient: { item: 'hbm1201resource:bobblehead_' + id },
    result: { item: 'hbm1201resource:scrap_plastic_' + scrap, count: 1 },
  };
  checks.push({
    id: 'hbm1201machine:' + rel.replace(/\.json$/, ''),
    item: 'hbm1201resource:scrap_plastic_' + scrap,
    count: 1,
  });
}
// CE assembly_machine/bobbleclawd.json
recipes['assembly_machines/ass_bobbleclawd.json'] = {
  type: 'hbm1201machine:assembly_machine',
  inputs: [
    { ingredient: { item: 'hbm1201machine:drive_klaus' }, count: 1 },
    { ingredient: { item: 'hbm1201resource:ingot_pc' }, count: 4 },
    { ingredient: { item: 'hbm1201resource:circuit_advanced' }, count: 1 },
    { ingredient: { item: 'minecraft:orange_dye' }, count: 2 },
    { ingredient: { item: 'minecraft:black_dye' }, count: 1 },
  ],
  fluid_input: { fluid: 'hbm1201resource:slop', amount: 1000 },
  result: { item: 'hbm1201resource:bobblehead_clawd', count: 1 },
  duration: 200,
  power: 100,
};
checks.push({
  id: 'hbm1201machine:assembly_machines/ass_bobbleclawd',
  item: 'hbm1201resource:bobblehead_clawd',
  count: 1,
});

// --- loot modifier: one random bobblehead per dungeon-type chest with 12% chance ---
const lootModifier = {
  type: 'hbm1201machine:add_random_item',
  conditions: [],
  tables: [
    'minecraft:chests/simple_dungeon',
    'minecraft:chests/abandoned_mineshaft',
    'minecraft:chests/desert_pyramid',
    'minecraft:chests/stronghold_library',
    'minecraft:chests/stronghold_corridor',
    'minecraft:chests/stronghold_crossing',
    'minecraft:chests/woodland_mansion',
  ],
  items: TYPES.map(([id]) => 'hbm1201resource:bobblehead_' + id),
  chance: 0.12,
};
const lootPath = RES + '/data/hbm1201machine/loot_modifiers/bobblehead.json';
fs.mkdirSync(path.dirname(lootPath), { recursive: true });
fs.writeFileSync(lootPath, JSON.stringify(lootModifier, null, 2) + '\n');
const globalPath = RES + '/data/forge/loot_modifiers/global_loot_modifiers.json';
const global = JSON.parse(fs.readFileSync(globalPath, 'utf8'));
if (!global.entries.includes('hbm1201machine:bobblehead')) {
  global.entries.push('hbm1201machine:bobblehead');
  fs.writeFileSync(globalPath, JSON.stringify(global, null, 2) + '\n');
}

// --- write recipes ---
let written = 0, unchanged = 0;
for (const [rel, r] of Object.entries(recipes)) {
  const p = path.join(RECIPES, rel);
  const next = JSON.stringify(r, null, 2) + '\n';
  if (fs.existsSync(p)) {
    if (fs.readFileSync(p, 'utf8') === next) { unchanged++; continue; }
    throw new Error('refusing to overwrite ' + rel);
  }
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, next);
  written++;
}

// --- smoke assertions (idempotent) ---
const smokePath = ROOT + '/hbm_work/gen/smoke_machine_crafting.sh';
let smoke = fs.readFileSync(smokePath, 'utf8');
const marker = '# 1088: bobbleheads -> typed plastic scrap + Clawd assembly.';
if (!smoke.includes(marker)) {
  const lines = ['', '', marker];
  for (const c of checks) lines.push(`check_recipe "${c.id}" "${c.item}" ${c.count}`);
  const anchor = 'if grep -qE "Failed to parse';
  if (!smoke.includes(anchor)) throw new Error('smoke anchor not found');
  smoke = smoke.replace(anchor, lines.join('\n') + '\n\n' + anchor);
  fs.writeFileSync(smokePath, smoke);
}

fs.writeFileSync(ROOT + '/hbm_work/ports/bobbleheads_1088.json', JSON.stringify({
  types: TYPES.length,
  modelsWritten, texturesWritten, langAdded,
  recipesWritten: written, recipesUnchanged: unchanged,
  checks,
}, null, 2) + '\n');
console.log(`1088 types=${TYPES.length} modelsWritten=${modelsWritten} texturesWritten=${texturesWritten} langAdded=${langAdded} recipesWritten=${written} unchanged=${unchanged} checks=${checks.length}`);
