// 1093 fidelity: pellet stage overlay models/textures, Tesla OBJ/texture assets,
// Radiation Absorber red/green/pink tiers (assets/recipes/loot/lang) + smoke checks.
// Usage: node hbm_work/gen/gen_fidelity_1093.mjs
import fs from 'node:fs';
import path from 'node:path';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const RES = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources';
const CE = ROOT + '/hbm_work/tmp/comunity/cls/hbm-all/assets/hbm';
const ITEM_A = RES + '/assets/hbm1201machine';
const RES_A = RES + '/assets/hbm1201resource';
const RECIPES = RES + '/data/hbm1201machine/recipes';

const writeJson = (p, obj) => {
  fs.mkdirSync(path.dirname(p), { recursive: true });
  fs.writeFileSync(p, JSON.stringify(obj, null, 2) + '\n');
};

// ---------- A. pellet stage overlays/models ----------
const PELLET_IDS = [
  'balefire', 'balefire_gold', 'drx', 'flashlead', 'hea241', 'hea242', 'heaus', 'hen',
  'hep239', 'hep241', 'hes', 'heu233', 'heu235', 'lea', 'leaus', 'lep', 'les', 'mea',
  'men', 'mep', 'mes', 'meu', 'mox', 'po210be', 'pu238be', 'ra226be', 'thmeu', 'ueu',
  'uzh', 'zfb_am_mix', 'zfb_bismuth', 'zfb_pu241',
];
fs.mkdirSync(ITEM_A + '/textures/item', { recursive: true });
for (const name of ['e0', 'e1', 'e2', 'e3', 'e4', 'xenon']) {
  fs.copyFileSync(CE + '/textures/items/rbmk_pellet_overlay_' + name + '.png',
    ITEM_A + '/textures/item/rbmk_pellet_overlay_' + name + '.png');
}
let pelletModels = 0;
for (const id of PELLET_IDS) {
  const base = 'hbm1201machine:item/rbmk_pellet_' + id;
  const baseTexture = 'hbm1201machine:item/rbmk_pellet_' + id;
  for (let stage = 1; stage <= 9; stage++) {
    const textures = {
      layer0: baseTexture,
      layer1: 'hbm1201machine:item/rbmk_pellet_overlay_e' + (stage % 5),
    };
    if (stage >= 5) textures.layer2 = 'hbm1201machine:item/rbmk_pellet_overlay_xenon';
    writeJson(ITEM_A + '/models/item/rbmk_pellet_' + id + '_s' + stage + '.json', {
      parent: 'minecraft:item/generated',
      textures,
    });
    pelletModels++;
  }
  writeJson(ITEM_A + '/models/item/rbmk_pellet_' + id + '.json', {
    parent: 'minecraft:item/generated',
    textures: {
      layer0: baseTexture,
      layer1: 'hbm1201machine:item/rbmk_pellet_overlay_e0',
    },
    overrides: Array.from({ length: 9 }, (_, i) => {
      const stage = i + 1;
      return {
        predicate: { custom_model_data: stage },
        model: 'hbm1201machine:item/rbmk_pellet_' + id + '_s' + stage,
      };
    }),
  });
}

// ---------- B. Tesla OBJ/texture ----------
fs.mkdirSync(ITEM_A + '/models', { recursive: true });
fs.mkdirSync(ITEM_A + '/textures/models', { recursive: true });
fs.copyFileSync(CE + '/models/tesla.obj', ITEM_A + '/models/tesla.obj');
fs.copyFileSync(CE + '/textures/models/tesla.png', ITEM_A + '/textures/models/tesla.png');

// ---------- C. Radiation absorber tiers ----------
const TIERS = [
  ['red', 'Enhanced Radiation Absorber', '增强型辐射吸收器'],
  ['green', 'Advanced Radiation Absorber', '高级辐射吸收器'],
  ['pink', 'Elite Radiation Absorber', '精英辐射吸收器'],
];
fs.mkdirSync(RES_A + '/textures/block', { recursive: true });
for (const [tier, enName, zhName] of TIERS) {
  fs.copyFileSync(CE + '/textures/blocks/absorber_' + tier + '.png',
    RES_A + '/textures/block/absorber_' + tier + '.png');
  const blockModel = {
    parent: 'minecraft:block/cube_all',
    textures: { all: 'hbm1201resource:block/absorber_' + tier },
  };
  writeJson(RES_A + '/models/block/rad_absorber_' + tier + '.json', blockModel);
  writeJson(RES_A + '/blockstates/rad_absorber_' + tier + '.json', {
    variants: { '': { model: 'hbm1201resource:block/rad_absorber_' + tier } },
  });
  writeJson(RES_A + '/models/item/rad_absorber_' + tier + '.json', {
    parent: 'hbm1201resource:block/rad_absorber_' + tier,
  });
  writeJson(RES + '/data/hbm1201resource/loot_tables/blocks/rad_absorber_' + tier + '.json', {
    type: 'minecraft:block',
    pools: [{
      rolls: 1,
      entries: [{ type: 'minecraft:item', name: 'hbm1201resource:rad_absorber_' + tier }],
      conditions: [{ condition: 'minecraft:survives_explosion' }],
    }],
  });
  for (const [lang, value] of [['en_us.json', enName], ['zh_cn.json', zhName]]) {
    const p = RES_A + '/lang/' + lang;
    const json = JSON.parse(fs.readFileSync(p, 'utf8'));
    json['block.hbm1201resource.rad_absorber_' + tier] = value;
    fs.writeFileSync(p, JSON.stringify(json, null, 2) + '\n');
  }
}

// CE shaped recipes: base + red + green + pink.
const shaped = (key, result) => ({
  type: 'minecraft:crafting_shaped',
  pattern: ['ICI', 'CPC', 'ICI'],
  key,
  result: { item: result, count: 1 },
});
const absorberRecipes = {
  'crafting_materials/rad_absorber.json': shaped({
    I: { tag: 'forge:ingots/copper' },
    C: { tag: 'forge:dusts/coal' },
    P: { tag: 'forge:dusts/lead' },
  }, 'hbm1201resource:rad_absorber'),
  'crafting_materials/rad_absorber_red.json': shaped({
    I: { tag: 'forge:ingots/titanium' },
    C: { tag: 'forge:dusts/coal' },
    P: { item: 'hbm1201resource:rad_absorber' },
  }, 'hbm1201resource:rad_absorber_red'),
  'crafting_materials/rad_absorber_green.json': shaped({
    I: { item: 'hbm1201resource:ingot_pc' },
    C: { item: 'hbm1201resource:powder_desh_mix' },
    P: { item: 'hbm1201resource:rad_absorber_red' },
  }, 'hbm1201resource:rad_absorber_green'),
  'crafting_materials/rad_absorber_pink.json': shaped({
    I: { tag: 'forge:ingots/saturnite' },
    C: { item: 'hbm1201resource:powder_nitan_mix' },
    P: { item: 'hbm1201resource:rad_absorber_green' },
  }, 'hbm1201resource:rad_absorber_pink'),
};
let recipesWritten = 0;
for (const [rel, recipe] of Object.entries(absorberRecipes)) {
  const p = path.join(RECIPES, rel);
  const next = JSON.stringify(recipe, null, 2) + '\n';
  if (fs.existsSync(p)) {
    if (fs.readFileSync(p, 'utf8') === next) continue;
    throw new Error('refusing to overwrite ' + rel);
  }
  writeJson(p, recipe);
  recipesWritten++;
}

// ---------- D. smoke assertions ----------
const smokePath = ROOT + '/hbm_work/gen/smoke_machine_crafting.sh';
let smoke = fs.readFileSync(smokePath, 'utf8');
const marker = '# 1093: absorber tiers + pellet stage icon assets.';
if (!smoke.includes(marker)) {
  const lines = ['', '', marker,
    'check_recipe "hbm1201machine:crafting_materials/rad_absorber" "hbm1201resource:rad_absorber" 1',
    'check_recipe "hbm1201machine:crafting_materials/rad_absorber_red" "hbm1201resource:rad_absorber_red" 1',
    'check_recipe "hbm1201machine:crafting_materials/rad_absorber_green" "hbm1201resource:rad_absorber_green" 1',
    'check_recipe "hbm1201machine:crafting_materials/rad_absorber_pink" "hbm1201resource:rad_absorber_pink" 1',
    'check_block "hbm1201resource:rad_absorber_red"',
    'check_block "hbm1201resource:rad_absorber_green"',
    'check_block "hbm1201resource:rad_absorber_pink"',
  ];
  const anchor = 'if grep -qE "Failed to parse';
  if (!smoke.includes(anchor)) throw new Error('smoke anchor not found');
  smoke = smoke.replace(anchor, lines.join('\n') + '\n\n' + anchor);
  fs.writeFileSync(smokePath, smoke);
}

console.log(`1093 pelletModels=${pelletModels + PELLET_IDS.length} teslaAssets=2 absorberRecipesWritten=${recipesWritten} tiers=${TIERS.length}`);
