// 1036 L18: porous stone, block of s'more and the insulation roll.
import fs from 'fs';
import path from 'path';

const ROOT = process.cwd();
const SRC = path.join(ROOT, 'hbm_work/tmp/comunity/cls/hbm-all/assets/hbm/textures/blocks');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources');
const ASSETS = path.join(RES, 'assets/hbm1201resource');
const DATA_RES = path.join(RES, 'data/hbm1201resource');
const RECIPES = path.join(RES, 'data/hbm1201machine/recipes/crafting_materials');

const write = (file, value) => {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, typeof value === 'string' ? value : JSON.stringify(value, null, 2) + '\n');
};
const copy = (name, dest) => {
  const src = path.join(SRC, name);
  if (!fs.existsSync(src)) throw new Error(`missing texture ${src}`);
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  fs.copyFileSync(src, dest);
};

// --- porous stone: plain cube -------------------------------------------------
copy('stone_porous.png', path.join(ASSETS, 'textures/block/stone_porous.png'));
write(path.join(ASSETS, 'blockstates/stone_porous.json'), {
  variants: { '': { model: 'hbm1201resource:block/stone_porous' } },
});
write(path.join(ASSETS, 'models/block/stone_porous.json'), {
  parent: 'minecraft:block/cube_all',
  textures: { all: 'hbm1201resource:block/stone_porous' },
});
write(path.join(ASSETS, 'models/item/stone_porous.json'), {
  parent: 'hbm1201resource:block/stone_porous',
});

// --- block of s'more: fixed column (top/bottom + side) ------------------------
copy('block_smore_top.png', path.join(ASSETS, 'textures/block/block_smore_top.png'));
copy('block_smore_side.png', path.join(ASSETS, 'textures/block/block_smore_side.png'));
write(path.join(ASSETS, 'blockstates/block_smore.json'), {
  variants: { '': { model: 'hbm1201resource:block/block_smore' } },
});
write(path.join(ASSETS, 'models/block/block_smore.json'), {
  parent: 'minecraft:block/cube_column',
  textures: {
    end: 'hbm1201resource:block/block_smore_top',
    side: 'hbm1201resource:block/block_smore_side',
  },
});
write(path.join(ASSETS, 'models/item/block_smore.json'), {
  parent: 'hbm1201resource:block/block_smore',
});

// --- insulation roll: axis pillar ---------------------------------------------
copy('block_insulator_top.png', path.join(ASSETS, 'textures/block/block_insulator_top.png'));
copy('block_insulator_side.png', path.join(ASSETS, 'textures/block/block_insulator_side.png'));
write(path.join(ASSETS, 'blockstates/block_insulator.json'), {
  variants: {
    'axis=y': { model: 'hbm1201resource:block/block_insulator' },
    'axis=z': { model: 'hbm1201resource:block/block_insulator', x: 90 },
    'axis=x': { model: 'hbm1201resource:block/block_insulator', x: 90, y: 90 },
  },
});
write(path.join(ASSETS, 'models/block/block_insulator.json'), {
  parent: 'minecraft:block/cube_column',
  textures: {
    end: 'hbm1201resource:block/block_insulator_top',
    side: 'hbm1201resource:block/block_insulator_side',
  },
});
write(path.join(ASSETS, 'models/item/block_insulator.json'), {
  parent: 'hbm1201resource:block/block_insulator',
});

// --- loot ---------------------------------------------------------------------
for (const id of ['stone_porous', 'block_smore', 'block_insulator']) {
  write(path.join(DATA_RES, `loot_tables/blocks/${id}.json`), {
    type: 'minecraft:block',
    pools: [{
      rolls: 1,
      entries: [{ type: 'minecraft:item', name: `hbm1201resource:${id}` }],
      conditions: [{ condition: 'minecraft:survives_explosion' }],
    }],
  });
}

// --- recipes ------------------------------------------------------------------
write(path.join(RECIPES, 'block_smore.json'), {
  type: 'minecraft:crafting_shaped',
  category: 'misc',
  key: { '#': { item: 'hbm1201resource:ingot_smore' } },
  pattern: ['###', '###', '###'],
  result: { item: 'hbm1201resource:block_smore' },
});
write(path.join(RECIPES, 'ingot_smore_from_block.json'), {
  type: 'minecraft:crafting_shapeless',
  category: 'misc',
  ingredients: [{ item: 'hbm1201resource:block_smore' }],
  result: { count: 9, item: 'hbm1201resource:ingot_smore' },
});
write(path.join(RECIPES, 'block_insulator.json'), {
  type: 'minecraft:crafting_shaped',
  category: 'misc',
  key: { '#': { item: 'hbm1201resource:plate_polymer' } },
  pattern: ['###', '###', '###'],
  result: { item: 'hbm1201resource:block_insulator' },
});
write(path.join(RECIPES, 'plate_polymer_from_insulator.json'), {
  type: 'minecraft:crafting_shapeless',
  category: 'misc',
  ingredients: [{ item: 'hbm1201resource:block_insulator' }],
  result: { count: 9, item: 'hbm1201resource:plate_polymer' },
});

console.log('l18 assets: stone_porous, block_smore, block_insulator + 4 recipes');
