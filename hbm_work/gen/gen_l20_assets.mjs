// 1039 L20: brick_red, vinyl_tile_large/small, lantern and their assets/recipes/loot.
// Source textures and the lantern OBJ are from the community edition assets under hbm_work/tmp.
import fs from 'fs';
import path from 'path';

const ROOT = process.cwd();
const SRC = path.join(ROOT, 'hbm_work/tmp/comunity/cls/hbm-all/assets/hbm');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources');
const NS = 'hbm1201machine';

const write = (rel, value) => {
  const file = path.join(ROOT, rel);
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, typeof value === 'string' ? value : JSON.stringify(value, null, 2) + '\n');
};
const copy = (relSrc, relDst) => {
  const src = path.join(SRC, relSrc);
  if (!fs.existsSync(src)) throw new Error(`missing source ${src}`);
  const dst = path.join(ROOT, relDst);
  fs.mkdirSync(path.dirname(dst), { recursive: true });
  fs.copyFileSync(src, dst);
};
const asset = (p) => `hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/${NS}/${p}`;
const data = (p) => `hbm1.20.1_machine/hbm1201machine/src/main/resources/data/${NS}/${p}`;

// --- textures / model files ----------------------------------------------------
for (const [src, dst] of [
  ['textures/blocks/brick_base.png', 'textures/block/brick_base.png'],
  ['textures/blocks/brick_red.png', 'textures/block/brick_red.png'],
  ['textures/blocks/brick_red_top.png', 'textures/block/brick_red_top.png'],
  ['textures/blocks/vinyl_tile.large.png', 'textures/block/vinyl_tile_large.png'],
  ['textures/blocks/vinyl_tile.small.png', 'textures/block/vinyl_tile_small.png'],
  ['models/deco/lantern.obj', 'models/deco/lantern.obj'],
  ['textures/models/deco/lantern.png', 'textures/models/deco/lantern.png'],
  ['textures/models/misc/white.png', 'textures/models/misc/white.png'],
]) {
  copy(src, asset(dst));
}

const selfLoot = (id) => ({
  type: 'minecraft:block',
  pools: [{
    rolls: 1,
    bonus_rolls: 0,
    entries: [{ type: 'minecraft:item', name: `${NS}:${id}` }],
    conditions: [{ condition: 'minecraft:survives_explosion' }],
  }],
});

// --- brick_red ----------------------------------------------------------------
write(asset('blockstates/brick_red.json'), {
  variants: {
    'facing=up,plain=false': { model: `${NS}:block/brick_red_top` },
    'facing=down,plain=false': { model: `${NS}:block/brick_red_top`, x: 180 },
    'facing=north,plain=false': { model: `${NS}:block/brick_red` },
    'facing=east,plain=false': { model: `${NS}:block/brick_red`, y: 90 },
    'facing=south,plain=false': { model: `${NS}:block/brick_red`, y: 180 },
    'facing=west,plain=false': { model: `${NS}:block/brick_red`, y: 270 },
    'facing=up,plain=true': { model: `${NS}:block/brick_red_plain` },
    'facing=down,plain=true': { model: `${NS}:block/brick_red_plain` },
    'facing=north,plain=true': { model: `${NS}:block/brick_red_plain` },
    'facing=east,plain=true': { model: `${NS}:block/brick_red_plain` },
    'facing=south,plain=true': { model: `${NS}:block/brick_red_plain` },
    'facing=west,plain=true': { model: `${NS}:block/brick_red_plain` },
  },
});
write(asset('models/block/brick_red.json'), {
  parent: 'minecraft:block/cube',
  textures: {
    particle: `${NS}:block/brick_base`,
    down: `${NS}:block/brick_base`,
    up: `${NS}:block/brick_base`,
    north: `${NS}:block/brick_red`,
    south: `${NS}:block/brick_base`,
    west: `${NS}:block/brick_base`,
    east: `${NS}:block/brick_base`,
  },
});
write(asset('models/block/brick_red_top.json'), {
  parent: 'minecraft:block/cube_bottom_top',
  textures: {
    bottom: `${NS}:block/brick_base`,
    side: `${NS}:block/brick_base`,
    top: `${NS}:block/brick_red_top`,
  },
});
write(asset('models/block/brick_red_plain.json'), {
  parent: 'minecraft:block/cube_all',
  textures: { all: `${NS}:block/brick_base` },
});
write(asset('models/item/brick_red.json'), { parent: `${NS}:block/brick_red` });
write(data('loot_tables/blocks/brick_red.json'), {
  type: 'minecraft:block',
  pools: [{
    rolls: 1,
    bonus_rolls: 0,
    entries: [{
      type: 'minecraft:item',
      name: `${NS}:brick_red`,
      conditions: [{
        condition: 'minecraft:match_tool',
        predicate: {
          enchantments: [{
            enchantment: 'minecraft:silk_touch',
            levels: { min: 1 },
          }],
        },
      }],
    }],
    conditions: [{ condition: 'minecraft:survives_explosion' }],
  }],
});

// --- vinyl tiles --------------------------------------------------------------
for (const [id, tex] of [['vinyl_tile_large', 'vinyl_tile_large'], ['vinyl_tile_small', 'vinyl_tile_small']]) {
  write(asset(`blockstates/${id}.json`), {
    variants: { '': { model: `${NS}:block/${id}` } },
  });
  write(asset(`models/block/${id}.json`), {
    parent: 'minecraft:block/cube_all',
    textures: { all: `${NS}:block/${tex}` },
  });
  write(asset(`models/item/${id}.json`), { parent: `${NS}:block/${id}` });
  write(data(`loot_tables/blocks/${id}.json`), selfLoot(id));
}

// --- lantern ------------------------------------------------------------------
// 4 cells above the core; block state is facing (horizontal) x cell.
write(asset('blockstates/lantern.json'), {
  variants: {
    'facing=north,cell=false': { model: `${NS}:block/lantern` },
    'facing=east,cell=false': { model: `${NS}:block/lantern` },
    'facing=south,cell=false': { model: `${NS}:block/lantern` },
    'facing=west,cell=false': { model: `${NS}:block/lantern` },
    'facing=north,cell=true': { model: `${NS}:block/lantern` },
    'facing=east,cell=true': { model: `${NS}:block/lantern` },
    'facing=south,cell=true': { model: `${NS}:block/lantern` },
    'facing=west,cell=true': { model: `${NS}:block/lantern` },
  },
});
// Rendered by LanternRenderer (INVISIBLE block); only the particle model is needed.
write(asset('models/block/lantern.json'), { parent: 'minecraft:block/air' });
// 3D item icon via LanternItemRenderer + builtin/entity display transforms.
write(asset('models/item/lantern.json'), { parent: `${NS}:item/launch_3d_base` });
write(data('loot_tables/blocks/lantern.json'), {
  type: 'minecraft:block',
  pools: [{
    rolls: 1,
    bonus_rolls: 0,
    entries: [{
      type: 'minecraft:item',
      name: `${NS}:lantern`,
      conditions: [{
        condition: 'minecraft:block_state_property',
        block: `${NS}:lantern`,
        properties: { cell: 'false' },
      }],
    }],
    conditions: [{ condition: 'minecraft:survives_explosion' }],
  }],
});

// --- recipes ------------------------------------------------------------------
write(data('recipes/crafting_deco/lantern.json'), {
  type: 'minecraft:crafting_shaped',
  category: 'misc',
  pattern: ['PGP', ' S ', ' S '],
  key: {
    P: { tag: 'minecraft:glass_panes' },
    G: { item: 'minecraft:glowstone_dust' },
    S: { item: 'hbm1201machine:steel_beam' },
  },
  result: { item: `${NS}:lantern` },
});
write(data('recipes/crafting_deco/vinyl_tile_large.json'), {
  type: 'minecraft:crafting_shaped',
  category: 'misc',
  pattern: [' I ', 'IBI', ' I '],
  key: {
    I: { item: 'hbm1201resource:plate_polymer' },
    B: { item: 'hbm1201machine:brick_light' },
  },
  result: { item: `${NS}:vinyl_tile_large`, count: 4 },
});
write(data('recipes/crafting_deco/vinyl_tile_small.json'), {
  type: 'minecraft:crafting_shaped',
  category: 'misc',
  pattern: ['BB', 'BB'],
  key: { B: { item: `${NS}:vinyl_tile_large` } },
  result: { item: `${NS}:vinyl_tile_small`, count: 4 },
});
write(data('recipes/crafting_deco/vinyl_tile_large_from_small.json'), {
  type: 'minecraft:crafting_shapeless',
  category: 'misc',
  ingredients: [{ item: `${NS}:vinyl_tile_small` }],
  result: { item: `${NS}:vinyl_tile_large` },
});

console.log('l20 assets: brick_red, vinyl_tile_large/small, lantern + 4 recipes');
