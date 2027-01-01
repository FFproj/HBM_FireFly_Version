// 1035: generate the 15 platemetal decorative blocks' assets, loot tables and recipes.
// Source textures are the community edition's extracted assets (hbm_work/tmp); the generated
// files are committed, the script is kept for reproducibility.
import fs from 'fs';
import path from 'path';

const ROOT = process.cwd();
const SRC = path.join(ROOT, 'hbm_work/tmp/comunity/cls/hbm-all/assets/hbm/textures/blocks');
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources');
const ASSETS = path.join(MACH, 'assets/hbm1201machine');
const DATA = path.join(MACH, 'data/hbm1201machine');

const COLORS = ['base', 'black', 'white', 'red', 'green', 'light_gray', 'blue', 'purple',
  'cyan', 'pink', 'lime', 'yellow', 'light_blue', 'magenta', 'orange'];
const DYES = {
  black: 'black', white: 'white', red: 'red', green: 'green', light_gray: 'light_gray',
  blue: 'blue', purple: 'purple', cyan: 'cyan', pink: 'pink', lime: 'lime', yellow: 'yellow',
  light_blue: 'light_blue', magenta: 'magenta', orange: 'orange',
};

const write = (rel, value) => {
  const file = path.join(ROOT, rel);
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, typeof value === 'string' ? value : JSON.stringify(value, null, 2) + '\n');
};

for (const color of COLORS) {
  const id = `platemetal_${color}`;
  const tex = path.join(SRC, `platemetal.${color}.png`);
  if (!fs.existsSync(tex)) throw new Error(`missing texture ${tex}`);
  const dst = path.join(ASSETS, 'textures/block', `${id}.png`);
  fs.mkdirSync(path.dirname(dst), { recursive: true });
  fs.copyFileSync(tex, dst);

  write(`hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/blockstates/${id}.json`, {
    variants: { '': { model: `hbm1201machine:block/${id}` } },
  });
  write(`hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/block/${id}.json`, {
    parent: 'minecraft:block/cube_all',
    textures: { all: `hbm1201machine:block/${id}` },
  });
  write(`hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/item/${id}.json`, {
    parent: `hbm1201machine:block/${id}`,
  });
  write(`hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/loot_tables/blocks/${id}.json`, {
    type: 'minecraft:block',
    pools: [{
      rolls: 1,
      entries: [{ type: 'minecraft:item', name: `hbm1201machine:${id}` }],
      conditions: [{ condition: 'minecraft:survives_explosion' }],
    }],
  });

  if (DYES[color]) {
    // 8 base + 1 dye -> 8 coloured (community edition recipe).
    write(`hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes/crafting_deco/${id}.json`, {
      type: 'minecraft:crafting_shaped',
      category: 'misc',
      key: {
        P: { item: 'hbm1201machine:platemetal_base' },
        D: { item: `minecraft:${DYES[color]}_dye` },
      },
      pattern: ['PPP', 'PDP', 'PPP'],
      result: { count: 8, item: `hbm1201machine:${id}` },
    });
    write(`hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes/crafting_deco/platemetal_base_from_${color}.json`, {
      type: 'minecraft:crafting_shapeless',
      category: 'misc',
      ingredients: [{ item: `hbm1201machine:${id}` }],
      result: { item: 'hbm1201machine:platemetal_base' },
    });
  }
}

// Anvil: iron plate -> 4 base; 4 base -> 1 iron plate.
write('hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes/anvil_construction/platemetal_base.json', {
  type: 'hbm1201machine:anvil_construction',
  tier: 1,
  inputs: [{ ingredient: { tag: 'forge:plates/iron' }, count: 1 }],
  outputs: [{ item: 'hbm1201machine:platemetal_base', count: 4, chance: 1 }],
});
write('hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes/anvil_construction/plate_iron_from_platemetal_base.json', {
  type: 'hbm1201machine:anvil_construction',
  tier: 1,
  inputs: [{ ingredient: { item: 'hbm1201machine:platemetal_base' }, count: 4 }],
  outputs: [{ item: 'hbm1201resource:plate_iron', count: 1, chance: 1 }],
});

console.log(`platemetal: ${COLORS.length} blocks, ${(COLORS.length - 1) * 2 + 2} recipes`);
