// 1090 block behavior assets: dungeon_chain chain/wall/end models + blockstate + textures,
// drone_waypoint radio-torch model/blockstate/item model, ash_digamma overlay texture,
// electricity damage type + tags + lang.
// Usage: node hbm_work/gen/gen_block_behaviors_1090.mjs
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources';
const A = RES + '/assets/hbm1201resource';
const CE = ROOT + '/hbm_work/tmp/comunity/cls/hbm-all/assets/hbm';

const writeJson = (p, obj) => {
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, JSON.stringify(obj, null, 2) + '\n');
};

// --- chain textures/models/blockstate ---
fs.mkdirSync(A + '/textures/block', { recursive: true });
for (const name of ['chain', 'chain_end']) {
  fs.copyFileSync(CE + '/textures/blocks/' + name + '.png', A + '/textures/block/' + name + '.png');
}
writeJson(A + '/models/block/template_chain.json', {
  parent: 'minecraft:block/cross',
  render_type: 'minecraft:cutout',
  textures: { cross: '#chain', particle: '#chain' },
});
writeJson(A + '/models/block/template_chain_wall.json', {
  ambientocclusion: false,
  render_type: 'minecraft:cutout',
  textures: { particle: '#chain' },
  elements: [{
    from: [0, 0, 15], to: [16, 16, 15], shade: false,
    faces: { north: { uv: [0, 0, 16, 16], texture: '#chain' } },
  }],
});
const chainModel = suffix => ({
  parent: 'hbm1201resource:block/template_chain' + (suffix.includes('wall') ? '_wall' : ''),
  textures: { chain: 'hbm1201resource:block/chain' + (suffix.includes('end') ? '_end' : '') },
});
writeJson(A + '/models/block/dungeon_chain.json', chainModel(''));
writeJson(A + '/models/block/dungeon_chain_end.json', chainModel('_end'));
writeJson(A + '/models/block/dungeon_chain_wall.json', chainModel('_wall'));
writeJson(A + '/models/block/dungeon_chain_wall_end.json', chainModel('_wall_end'));

const variants = {};
for (const [facing, y] of [['north', 0], ['east', 90], ['south', 180], ['west', 270]]) {
  for (const [wall, end] of [[false, false], [true, false], [false, true], [true, true]]) {
    const model = 'hbm1201resource:block/dungeon_chain'
      + (wall ? '_wall' : '') + (end ? '_end' : '');
    const v = { model };
    if (wall && y !== 0) v.y = y;
    variants[`facing=${facing},wall=${wall},end=${end}`] = v;
  }
}
writeJson(A + '/blockstates/dungeon_chain.json', { variants });
writeJson(A + '/models/item/dungeon_chain.json', {
  parent: 'minecraft:item/generated',
  textures: { layer0: 'hbm1201resource:block/chain' },
});

// --- drone_waypoint radio-torch model/blockstate ---
writeJson(A + '/models/block/radio_torch_template.json', {
  ambientocclusion: false,
  textures: { particle: '#torch' },
  elements: [
    {
      from: [7, 0, 7], to: [9, 10, 9], shade: false,
      faces: {
        down: { uv: [7, 13, 9, 15], texture: '#particle' },
        up: { uv: [7, 6, 9, 8], texture: '#particle' },
      },
    },
    {
      from: [7, 0, 0], to: [9, 16, 16], shade: false,
      faces: {
        west: { uv: [0, 0, 16, 16], texture: '#particle' },
        east: { uv: [0, 0, 16, 16], texture: '#particle' },
      },
    },
    {
      from: [0, 0, 7], to: [16, 16, 9], shade: false,
      faces: {
        north: { uv: [0, 0, 16, 16], texture: '#particle' },
        south: { uv: [0, 0, 16, 16], texture: '#particle' },
      },
    },
  ],
});
writeJson(A + '/models/block/drone_waypoint.json', {
  parent: 'hbm1201resource:block/radio_torch_template',
  textures: { torch: 'hbm1201resource:block/drone_waypoint' },
  render_type: 'minecraft:cutout',
});
writeJson(A + '/blockstates/drone_waypoint.json', {
  variants: {
    'facing=up': { model: 'hbm1201resource:block/drone_waypoint' },
    'facing=down': { model: 'hbm1201resource:block/drone_waypoint', x: 180 },
    'facing=north': { model: 'hbm1201resource:block/drone_waypoint', x: 90 },
    'facing=east': { model: 'hbm1201resource:block/drone_waypoint', x: 90, y: 90 },
    'facing=south': { model: 'hbm1201resource:block/drone_waypoint', x: 90, y: 180 },
    'facing=west': { model: 'hbm1201resource:block/drone_waypoint', x: 90, y: 270 },
  },
});
writeJson(A + '/models/item/drone_waypoint.json', {
  parent: 'minecraft:item/generated',
  textures: { layer0: 'hbm1201resource:block/drone_waypoint' },
});

// --- ash overlay texture (64x64 sparse semi-transparent flakes) ---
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
const W = 64, H = 64;
const px = Buffer.alloc(W * H * 4);
let seed = 1234567;
const rnd = () => (seed = (seed * 1664525 + 1013904223) >>> 0) / 4294967296;
for (let i = 0; i < 260; i++) {
  const x = Math.floor(rnd() * W), y = Math.floor(rnd() * H);
  const size = rnd() < 0.75 ? 1 : 2;
  const shade = 180 + Math.floor(rnd() * 60);
  const alpha = 70 + Math.floor(rnd() * 130);
  for (let dy = 0; dy < size; dy++) for (let dx = 0; dx < size; dx++) {
    const xx = (x + dx) % W, yy = (y + dy) % H;
    const idx = (yy * W + xx) * 4;
    px[idx] = shade; px[idx + 1] = shade; px[idx + 2] = shade; px[idx + 3] = alpha;
  }
}
fs.mkdirSync(A + '/textures/misc', { recursive: true });
fs.writeFileSync(A + '/textures/misc/overlay_ash.png', encodePng(W, H, px));

// --- electricity damage type + tags ---
const DATA = RES + '/data';
writeJson(DATA + '/hbm1201machine/damage_type/electricity.json', {
  exhaustion: 0.0,
  message_id: 'electricity',
  scaling: 'never',
});
const addTag = (rel, values) => {
  const p = DATA + '/minecraft/tags/damage_type/' + rel;
  let obj = fs.existsSync(p) ? JSON.parse(fs.readFileSync(p, 'utf8'))
    : { replace: false, values: [] };
  for (const v of values) if (!obj.values.includes(v)) obj.values.push(v);
  writeJson(p, obj);
};
addTag('bypasses_armor.json', ['hbm1201machine:electricity']);
addTag('bypasses_effects.json', ['hbm1201machine:electricity']);
addTag('bypasses_enchantments.json', ['hbm1201machine:electricity']);
addTag('no_knockback.json', ['hbm1201machine:electricity']);

// --- lang ---
for (const [file, key, value] of [
  ['en_us.json', 'death.attack.electricity', '%1$s was electrocuted'],
  ['zh_cn.json', 'death.attack.electricity', '%1$s 被电击身亡'],
]) {
  const p = RES + '/assets/hbm1201machine/lang/' + file;
  const lang = JSON.parse(fs.readFileSync(p, 'utf8'));
  lang[key] = value;
  fs.writeFileSync(p, JSON.stringify(lang, null, 2) + '\n');
}

console.log('1090 assets written: chain models/blockstate/textures, drone_waypoint model, ash overlay, electricity damage type');
