#!/usr/bin/env node
// 852 ecology art pass: point the amethyst/sculk families at the generated PNGs, and write the
// blockstate/model/item model/loot/lang for the molten, giant apple/melon and food content.
// The PNGs themselves are produced by hbm_work/gen/tools/EcologyTextureGen.java.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources');
const NS = 'hbm1201nuclear';

const cubeAll = (texture) => ({
  parent: 'minecraft:block/cube_all',
  textures: { all: texture },
});
const cross = (texture) => ({
  parent: 'minecraft:block/cross',
  textures: { cross: texture },
});
const cubeColumn = (end, side) => ({
  parent: 'minecraft:block/cube_column',
  textures: { end, side },
});
const cubeBottomTop = (top, bottom, side) => ({
  parent: 'minecraft:block/cube_bottom_top',
  textures: { top, bottom, side },
});
const sculkVein = (texture) => ({
  ambientocclusion: false,
  textures: { particle: texture, sculk_vein: texture },
  elements: [{
    from: [0, 0, 0.1],
    to: [16, 16, 0.1],
    faces: {
      north: { uv: [0, 0, 16, 16], texture: '#sculk_vein' },
      south: { uv: [0, 0, 16, 16], texture: '#sculk_vein' },
    },
  }],
});

// Existing blocks whose placeholder vanilla texture is replaced by a generated PNG.
const overwriteBlocks = [
  ['scorched_amethyst_block', cubeAll('hbm1201nuclear:block/scorched_amethyst_block')],
  ['waste_amethyst_block', cubeAll('hbm1201nuclear:block/waste_amethyst_block')],
  ['radiant_amethyst_block', cubeAll('hbm1201nuclear:block/radiant_amethyst_block')],
  ['budding_waste_amethyst', cubeAll('hbm1201nuclear:block/budding_waste_amethyst')],
  ['budding_radiant_amethyst', cubeAll('hbm1201nuclear:block/budding_radiant_amethyst')],
  ['waste_amethyst_cluster', cross('hbm1201nuclear:block/waste_amethyst_cluster')],
  ['radiant_amethyst_cluster', cross('hbm1201nuclear:block/radiant_amethyst_cluster')],
  ['irradiated_sculk', cubeAll('hbm1201nuclear:block/irradiated_sculk')],
  ['irradiated_sculk_catalyst', cubeBottomTop(
    'hbm1201nuclear:block/irradiated_sculk_catalyst_top',
    'hbm1201nuclear:block/irradiated_sculk_catalyst_bottom',
    'hbm1201nuclear:block/irradiated_sculk_catalyst_side')],
  ['irradiated_sculk_vein', sculkVein('hbm1201nuclear:block/irradiated_sculk_vein')],
  ['scorched_limestone', cubeAll('hbm1201nuclear:block/scorched_limestone')],
  ['waste_limestone', cubeAll('hbm1201nuclear:block/waste_limestone')],
  ['scorched_calcite', cubeAll('hbm1201nuclear:block/scorched_calcite')],
  ['waste_calcite', cubeAll('hbm1201nuclear:block/waste_calcite')],
  ['dirt_dead', cubeAll('hbm1201nuclear:block/dirt_dead')],
  ['dirt_oily', cubeAll('hbm1201nuclear:block/dirt_oily')],
  ['plant_dead', cross('hbm1201nuclear:block/plant_dead')],
  ['plant_flower', cross('hbm1201nuclear:block/plant_flower')],
  ['plant_tall', cross('hbm1201nuclear:block/plant_tall')],
  ['plant_reeds', cross('hbm1201nuclear:block/plant_reeds')],
];

// New blocks.
const newBlocks = [
  ['molten_amethyst', cubeAll('hbm1201nuclear:block/molten_amethyst')],
  ['molten_sculk', cubeAll('hbm1201nuclear:block/molten_sculk')],
  ['giant_apple', cubeBottomTop(
    'hbm1201nuclear:block/giant_apple_top',
    'hbm1201nuclear:block/giant_apple_bottom',
    'hbm1201nuclear:block/giant_apple_side')],
  ['giant_apple_schrabidium', cubeBottomTop(
    'hbm1201nuclear:block/giant_apple_schrabidium_top',
    'hbm1201nuclear:block/giant_apple_schrabidium_bottom',
    'hbm1201nuclear:block/giant_apple_schrabidium_side')],
  ['golden_melon', cubeColumn(
    'hbm1201nuclear:block/golden_melon_top',
    'hbm1201nuclear:block/golden_melon_side')],
  ['wildfire_melon', cubeColumn(
    'hbm1201nuclear:block/wildfire_melon_top',
    'hbm1201nuclear:block/wildfire_melon_side')],
  ['giant_melon_schrabidium', cubeColumn(
    'hbm1201nuclear:block/giant_melon_schrabidium_top',
    'hbm1201nuclear:block/giant_melon_schrabidium_side')],
  ['irradiated_bamboo', cross('hbm1201nuclear:block/irradiated_bamboo')],
  ['irradiated_kelp', cross('hbm1201nuclear:block/irradiated_kelp')],
  ['giant_pumpkin', cubeColumn(
    'hbm1201nuclear:block/giant_pumpkin_top',
    'hbm1201nuclear:block/giant_pumpkin_side')],
  ['sa_flame', cross('hbm1201nuclear:block/sa_flame')],
  ['explosion_cake', cubeBottomTop(
    'hbm1201nuclear:block/explosion_cake_top',
    'hbm1201nuclear:block/explosion_cake_bottom',
    'hbm1201nuclear:block/explosion_cake_side')],
];

// Existing item models that need the generated PNG instead of a vanilla layer0.
const overwriteItems = [
  ['radiant_amethyst_shard', 'hbm1201nuclear:item/radiant_amethyst_shard'],
  ['waste_amethyst_shard', 'hbm1201nuclear:item/waste_amethyst_shard'],
  ['radiant_lens', 'hbm1201nuclear:item/radiant_lens'],
  ['resonance_crystal', 'hbm1201nuclear:item/resonance_crystal'],
  ['resonant_sculk_cell', 'hbm1201nuclear:item/resonant_sculk_cell'],
  ['sculk_filter', 'hbm1201nuclear:item/sculk_filter'],
  ['plant_tobacco', 'hbm1201nuclear:item/plant_tobacco'],
  ['plant_rope', 'hbm1201nuclear:item/plant_rope'],
  ['plant_mustardwillow', 'hbm1201nuclear:item/plant_mustardwillow'],
];

// New plain items.
const newItems = [
  ['apple_wildfire', 'hbm1201nuclear:item/apple_wildfire'],
  ['melon_golden', 'hbm1201nuclear:item/melon_golden'],
  ['melon_wildfire', 'hbm1201nuclear:item/melon_wildfire'],
  ['melon_schrabidium', 'hbm1201nuclear:item/melon_schrabidium'],
  ['melon_schrabidium_ingot', 'hbm1201nuclear:item/melon_schrabidium_ingot'],
  ['melon_schrabidium_block', 'hbm1201nuclear:item/melon_schrabidium_block'],
  ['egg_sa328', 'hbm1201nuclear:item/egg_sa328'],
];

const spawnEggModels = [
  'wildfire_chicken_spawn_egg',
  'wildfire_phantom_spawn_egg',
  'sa328_chicken_spawn_egg',
  'sa328_phantom_spawn_egg',
];

function write(file, value) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, JSON.stringify(value, null, 2) + '\n');
}

function blockAssets(id, model) {
  const assets = path.join(RES, 'assets', NS);
  const data = path.join(RES, 'data', NS);
  write(path.join(assets, 'blockstates', `${id}.json`),
    { variants: { '': { model: `${NS}:block/${id}` } } });
  write(path.join(assets, 'models/block', `${id}.json`), model);
  write(path.join(assets, 'models/item', `${id}.json`), { parent: `${NS}:block/${id}` });
  write(path.join(data, 'loot_tables/blocks', `${id}.json`), {
    type: 'minecraft:block',
    pools: [{
      rolls: 1,
      bonus_rolls: 0,
      entries: [{ type: 'minecraft:item', name: `${NS}:${id}` }],
      conditions: [{ condition: 'minecraft:survives_explosion' }],
    }],
  });
}

for (const [id, model] of overwriteBlocks) {
  write(path.join(RES, 'assets', NS, 'models/block', `${id}.json`), model);
}
for (const [id, texture] of overwriteItems) {
  write(path.join(RES, 'assets', NS, 'models/item', `${id}.json`),
    { parent: 'minecraft:item/generated', textures: { layer0: texture } });
}
for (const [id, model] of newBlocks) blockAssets(id, model);

// Giant carved pumpkin uses the vanilla orientable front model with four facing variants.
const carvedAssets = path.join(RES, 'assets', NS);
const carvedData = path.join(RES, 'data', NS);
write(path.join(carvedAssets, 'blockstates/giant_carved_pumpkin.json'), {
  variants: {
    'facing=east': { model: `${NS}:block/giant_carved_pumpkin`, y: 90 },
    'facing=north': { model: `${NS}:block/giant_carved_pumpkin` },
    'facing=south': { model: `${NS}:block/giant_carved_pumpkin`, y: 180 },
    'facing=west': { model: `${NS}:block/giant_carved_pumpkin`, y: 270 },
  },
});
write(path.join(carvedAssets, 'models/block/giant_carved_pumpkin.json'), {
  parent: 'minecraft:block/orientable',
  textures: {
    front: `${NS}:block/giant_carved_pumpkin_front`,
    side: `${NS}:block/giant_pumpkin_side`,
    top: `${NS}:block/giant_pumpkin_top`,
  },
});
write(path.join(carvedAssets, 'models/item/giant_carved_pumpkin.json'),
  { parent: `${NS}:block/giant_carved_pumpkin` });
write(path.join(carvedData, 'loot_tables/blocks/giant_carved_pumpkin.json'), {
  type: 'minecraft:block',
  pools: [{
    rolls: 1,
    bonus_rolls: 0,
    entries: [{ type: 'minecraft:item', name: `${NS}:giant_carved_pumpkin` }],
    conditions: [{ condition: 'minecraft:survives_explosion' }],
  }],
});

// --- shape-correct models for the placeholders ------------------------------------------------
// Bamboo: one 2x2 stalk, matching the 7..9 collision box in IrradiatedBambooBlock.
write(path.join(RES, 'assets', NS, 'models/block/irradiated_bamboo.json'), {
  textures: {
    all: `${NS}:block/irradiated_bamboo`,
    particle: `${NS}:block/irradiated_bamboo`,
  },
  elements: [{
    from: [7, 0, 7],
    to: [9, 16, 9],
    faces: {
      down: { uv: [13, 4, 15, 6], texture: '#all', cullface: 'down' },
      up: { uv: [13, 0, 15, 2], texture: '#all', cullface: 'up' },
      north: { uv: [0, 0, 2, 16], texture: '#all' },
      south: { uv: [0, 0, 2, 16], texture: '#all' },
      west: { uv: [0, 0, 2, 16], texture: '#all' },
      east: { uv: [0, 0, 2, 16], texture: '#all' },
    },
  }],
});
write(path.join(RES, 'assets', NS, 'models/item/irradiated_bamboo.json'),
  { parent: `${NS}:block/irradiated_bamboo` });

// SA flame: same cross + animated flame strip as the old green balefire, recoloured blue.
write(path.join(RES, 'assets', NS, 'models/block/sa_flame.json'), {
  parent: 'minecraft:block/cross',
  render_type: 'minecraft:cutout',
  textures: { cross: `${NS}:block/sa_flame` },
  ambientocclusion: false,
});
write(path.join(RES, 'assets', NS, 'blockstates/sa_flame.json'), {
  variants: { '': { model: `${NS}:block/sa_flame` } },
});
write(path.join(RES, 'assets', NS, 'models/item/sa_flame.json'),
  { parent: 'minecraft:item/generated', textures: { layer0: `${NS}:block/sa_flame` } });

// Explosion cake: the vanilla 8px cake model, not a full cube.
write(path.join(RES, 'assets', NS, 'models/block/explosion_cake.json'), {
  textures: {
    particle: `${NS}:block/explosion_cake_side`,
    bottom: `${NS}:block/explosion_cake_bottom`,
    top: `${NS}:block/explosion_cake_top`,
    side: `${NS}:block/explosion_cake_side`,
  },
  elements: [{
    from: [1, 0, 1],
    to: [15, 8, 15],
    faces: {
      down: { texture: '#bottom', cullface: 'down' },
      up: { texture: '#top' },
      north: { texture: '#side' },
      south: { texture: '#side' },
      west: { texture: '#side' },
      east: { texture: '#side' },
    },
  }],
});

// Sculk vein: copy the vanilla six-face multipart blockstate, pointing at our model.
const veinModel = `${NS}:block/irradiated_sculk_vein`;
const noFace = { down: 'false', east: 'false', north: 'false', south: 'false', up: 'false', west: 'false' };
const faceEntry = (when, extra = {}) => ({ apply: { model: veinModel, ...extra }, when });
write(path.join(RES, 'assets', NS, 'blockstates/irradiated_sculk_vein.json'), {
  multipart: [
    faceEntry({ north: 'true' }), faceEntry(noFace),
    faceEntry({ east: 'true' }, { uvlock: true, y: 90 }), faceEntry(noFace, { uvlock: true, y: 90 }),
    faceEntry({ south: 'true' }, { uvlock: true, y: 180 }), faceEntry(noFace, { uvlock: true, y: 180 }),
    faceEntry({ west: 'true' }, { uvlock: true, y: 270 }), faceEntry(noFace, { uvlock: true, y: 270 }),
    faceEntry({ up: 'true' }, { uvlock: true, x: 270 }), faceEntry(noFace, { uvlock: true, x: 270 }),
    faceEntry({ down: 'true' }, { uvlock: true, x: 90 }), faceEntry(noFace, { uvlock: true, x: 90 }),
  ],
});
for (const [id, texture] of newItems) {
  write(path.join(RES, 'assets', NS, 'models/item', `${id}.json`),
    { parent: 'minecraft:item/generated', textures: { layer0: texture } });
}
for (const id of spawnEggModels) {
  write(path.join(RES, 'assets', NS, 'models/item', `${id}.json`),
    { parent: 'minecraft:item/template_spawn_egg' });
}
const blockItemIcons = {
  irradiated_bamboo: `${NS}:item/irradiated_bamboo_item`,
  irradiated_kelp: `${NS}:item/irradiated_kelp_item`,
  sa_flame: `${NS}:item/sa_flame_item`,
  explosion_cake: `${NS}:block/explosion_cake_top`,
  irradiated_sculk_vein: `${NS}:block/irradiated_sculk_vein`,
};
for (const [id, texture] of Object.entries(blockItemIcons)) {
  write(path.join(RES, 'assets', NS, 'models/item', `${id}.json`),
    { parent: 'minecraft:item/generated', textures: { layer0: texture } });
}

// Kelp body: no item model (vanilla kelp_plant has no item); breaking it drops the head item.
write(path.join(RES, 'assets', NS, 'blockstates/irradiated_kelp_plant.json'),
  { variants: { '': { model: `${NS}:block/irradiated_kelp_plant` } } });
write(path.join(RES, 'assets', NS, 'models/block/irradiated_kelp_plant.json'),
  cross(`${NS}:block/irradiated_kelp_plant`));
write(path.join(RES, 'data', NS, 'loot_tables/blocks/irradiated_kelp_plant.json'), {
  type: 'minecraft:block',
  pools: [{
    rolls: 1,
    bonus_rolls: 0,
    entries: [{ type: 'minecraft:item', name: `${NS}:irradiated_kelp` }],
    conditions: [{ condition: 'minecraft:survives_explosion' }],
  }],
});

// --- permafrost tree variants ---------------------------------------------------------------
const frozenSpecies = [
  { id: 'oak', name: 'Oak', cn: '橡木' },
  { id: 'birch', name: 'Birch', cn: '桦木' },
  { id: 'spruce', name: 'Spruce', cn: '云杉' },
  { id: 'jungle', name: 'Jungle', cn: '丛林' },
  { id: 'acacia', name: 'Acacia', cn: '金合欢' },
  { id: 'dark_oak', name: 'Dark Oak', cn: '深色橡木' },
  { id: 'mangrove', name: 'Mangrove', cn: '红树' },
  { id: 'cherry', name: 'Cherry', cn: '樱花' },
];

for (const species of frozenSpecies) {
  const s = species.id;
  const log = `frozen_${s}_log`;
  const logTop = `frozen_${s}_log_top`;
  const leaves = `frozen_${s}_leaves`;
  const planks = `frozen_${s}_planks`;
  const assets = path.join(RES, 'assets', NS);
  const data = path.join(RES, 'data', NS);

  // Vertical/horizontal log models.
  write(path.join(assets, 'models/block', `${log}.json`), {
    parent: 'minecraft:block/cube_column',
    textures: { end: `${NS}:block/${logTop}`, side: `${NS}:block/${log}` },
  });
  write(path.join(assets, 'models/block', `${log}_horizontal.json`), {
    parent: 'minecraft:block/cube_column_horizontal',
    textures: { end: `${NS}:block/${logTop}`, side: `${NS}:block/${log}` },
  });
  write(path.join(assets, 'blockstates', `${log}.json`), {
    variants: {
      'axis=x': { model: `${NS}:block/${log}_horizontal`, x: 90, y: 90 },
      'axis=y': { model: `${NS}:block/${log}` },
      'axis=z': { model: `${NS}:block/${log}_horizontal`, x: 90 },
    },
  });
  write(path.join(assets, 'models/item', `${log}.json`),
    { parent: `${NS}:block/${log}` });

  write(path.join(assets, 'models/block', `${leaves}.json`),
    { parent: 'minecraft:block/leaves', textures: { all: `${NS}:block/${leaves}` } });
  write(path.join(assets, 'blockstates', `${leaves}.json`),
    { variants: { '': { model: `${NS}:block/${leaves}` } } });
  write(path.join(assets, 'models/item', `${leaves}.json`),
    { parent: `${NS}:block/${leaves}` });

  write(path.join(assets, 'models/block', `${planks}.json`),
    cubeAll(`${NS}:block/${planks}`));
  write(path.join(assets, 'blockstates', `${planks}.json`),
    { variants: { '': { model: `${NS}:block/${planks}` } } });
  write(path.join(assets, 'models/item', `${planks}.json`),
    { parent: `${NS}:block/${planks}` });

  for (const [id, texture] of [[log, log], [leaves, leaves], [planks, planks]]) {
    write(path.join(data, 'loot_tables/blocks', `${id}.json`), {
      type: 'minecraft:block',
      pools: [{
        rolls: 1,
        bonus_rolls: 0,
        entries: [{ type: 'minecraft:item', name: `${NS}:${id}` }],
        conditions: [{ condition: 'minecraft:survives_explosion' }],
      }],
    });
  }

  addLang(path.join(assets, 'lang/en_us.json'), {
    [`block.${NS}.${log}`]: `Frozen ${species.name} Log`,
    [`block.${NS}.${leaves}`]: `Frozen ${species.name} Leaves`,
    [`block.${NS}.${planks}`]: `Frozen ${species.name} Planks`,
  });
  addLang(path.join(assets, 'lang/zh_cn.json'), {
    [`block.${NS}.${log}`]: `永冻${species.cn}原木`,
    [`block.${NS}.${leaves}`]: `永冻${species.cn}树叶`,
    [`block.${NS}.${planks}`]: `永冻${species.cn}木板`,
  });
}

// The limestone block lives in the resource namespace; point its model at the generated PNG.
write(path.join(RES, 'assets/hbm1201resource/models/block/limestone.json'),
  cubeAll(`${NS}:block/limestone`));

// --- language ---------------------------------------------------------------------------------
const en = {
  'block.hbm1201nuclear.molten_amethyst': 'Molten Amethyst',
  'block.hbm1201nuclear.molten_sculk': 'Molten Sculk',
  'block.hbm1201nuclear.giant_apple': 'Giant Apple',
  'block.hbm1201nuclear.giant_apple_schrabidium': 'Giant Schrabidium Apple',
  'block.hbm1201nuclear.golden_melon': 'Golden Melon',
  'block.hbm1201nuclear.wildfire_melon': 'Wildfire Melon',
  'block.hbm1201nuclear.giant_melon_schrabidium': 'Giant Schrabidium Melon',
  'item.hbm1201nuclear.apple_wildfire': 'Wildfire Apple',
  'item.hbm1201nuclear.melon_golden': 'Golden Melon Slice',
  'item.hbm1201nuclear.melon_wildfire': 'Wildfire Melon Slice',
  'item.hbm1201nuclear.melon_schrabidium': 'Schrabidium Melon',
  'item.hbm1201nuclear.melon_schrabidium_ingot': 'Schrabidium Melon (Ingot)',
  'item.hbm1201nuclear.melon_schrabidium_block': 'Schrabidium Melon (Block)',
  'item.hbm1201nuclear.egg_sa328': 'SA328 Egg',
  'block.hbm1201nuclear.irradiated_bamboo': 'Irradiated Bamboo',
  'block.hbm1201nuclear.irradiated_kelp': 'Irradiated Kelp',
  'block.hbm1201nuclear.giant_pumpkin': 'Giant Pumpkin',
  'block.hbm1201nuclear.giant_carved_pumpkin': 'Giant Carved Pumpkin',
  'block.hbm1201nuclear.sa_flame': 'SA Flame',
  'block.hbm1201nuclear.explosion_cake': 'Explosion Cake',
  'entity.hbm1201nuclear.wildfire_chicken': 'Wildfire Chicken',
  'entity.hbm1201nuclear.wildfire_phantom': 'Wildfire Phantom',
  'entity.hbm1201nuclear.sa328_chicken': 'SA328 Chicken',
  'entity.hbm1201nuclear.sa328_phantom': 'SA328 Phantom',
  'item.hbm1201nuclear.wildfire_chicken_spawn_egg': 'Wildfire Chicken Spawn Egg',
  'item.hbm1201nuclear.wildfire_phantom_spawn_egg': 'Wildfire Phantom Spawn Egg',
  'item.hbm1201nuclear.sa328_chicken_spawn_egg': 'SA328 Chicken Spawn Egg',
  'item.hbm1201nuclear.sa328_phantom_spawn_egg': 'SA328 Phantom Spawn Egg',
};
const zh = {
  'block.hbm1201nuclear.molten_amethyst': '熔融紫水晶',
  'block.hbm1201nuclear.molten_sculk': '熔融幽匿',
  'block.hbm1201nuclear.giant_apple': '巨型苹果',
  'block.hbm1201nuclear.giant_apple_schrabidium': '巨型Sa326苹果',
  'block.hbm1201nuclear.golden_melon': '金西瓜',
  'block.hbm1201nuclear.wildfire_melon': '野火西瓜',
  'block.hbm1201nuclear.giant_melon_schrabidium': '巨型Sa326西瓜',
  'item.hbm1201nuclear.apple_wildfire': '野火苹果',
  'item.hbm1201nuclear.melon_golden': '金西瓜片',
  'item.hbm1201nuclear.melon_wildfire': '野火西瓜片',
  'item.hbm1201nuclear.melon_schrabidium': 'Sa326西瓜',
  'item.hbm1201nuclear.melon_schrabidium_ingot': 'Sa326西瓜（锭）',
  'item.hbm1201nuclear.melon_schrabidium_block': 'Sa326西瓜（块）',
  'item.hbm1201nuclear.egg_sa328': 'Sa328蛋',
  'block.hbm1201nuclear.irradiated_bamboo': '辐射竹',
  'block.hbm1201nuclear.irradiated_kelp': '辐射海带',
  'block.hbm1201nuclear.giant_pumpkin': '巨型南瓜',
  'block.hbm1201nuclear.giant_carved_pumpkin': '巨型雕刻南瓜',
  'block.hbm1201nuclear.sa_flame': 'SA火焰',
  'block.hbm1201nuclear.explosion_cake': '爆炸蛋糕',
  'entity.hbm1201nuclear.wildfire_chicken': '野火鸡',
  'entity.hbm1201nuclear.wildfire_phantom': '野火幻翼',
  'entity.hbm1201nuclear.sa328_chicken': 'Sa328鸡',
  'entity.hbm1201nuclear.sa328_phantom': 'Sa328幻翼',
  'item.hbm1201nuclear.wildfire_chicken_spawn_egg': '野火鸡刷怪蛋',
  'item.hbm1201nuclear.wildfire_phantom_spawn_egg': '野火幻翼刷怪蛋',
  'item.hbm1201nuclear.sa328_chicken_spawn_egg': 'Sa328鸡刷怪蛋',
  'item.hbm1201nuclear.sa328_phantom_spawn_egg': 'Sa328幻翼刷怪蛋',
};

function addLang(file, entries) {
  if (!fs.existsSync(file)) return 0;
  let text = fs.readFileSync(file, 'utf8');
  const missing = Object.entries(entries).filter(([key]) => !text.includes(`"${key}"`));
  if (missing.length === 0) return 0;
  const close = text.lastIndexOf('}');
  let head = text.slice(0, close).replace(/\s*$/, '');
  if (!head.endsWith('{')) head += ',';
  const body = missing.map(([key, value]) => `  ${JSON.stringify(key)}: ${JSON.stringify(value)}`)
    .join(',\n');
  fs.writeFileSync(file, `${head}\n${body}\n${text.slice(close)}`);
  return missing.length;
}

let lang = 0;
lang += addLang(path.join(RES, 'assets', NS, 'lang/en_us.json'), en);
lang += addLang(path.join(RES, 'assets', NS, 'lang/zh_cn.json'), zh);
console.log(`[ecology-art] overwriteBlocks=${overwriteBlocks.length} newBlocks=${newBlocks.length} `
  + `overwriteItems=${overwriteItems.length} newItems=${newItems.length} lang+${lang}`);
