// 1037 L19: chainlink fence, meteor pillar and the meteor static-electricity block.
import fs from 'fs';
import path from 'path';

const ROOT = process.cwd();
const SRC = path.join(ROOT, 'hbm_work/tmp/comunity/cls/hbm-all/assets/hbm/textures/blocks');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources');
const ASSETS = path.join(RES, 'assets/hbm1201machine');
const DATA = path.join(RES, 'data/hbm1201machine');
const NS = 'hbm1201machine';

const write = (rel, value) => {
  const file = path.join(ROOT, rel);
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, typeof value === 'string' ? value : JSON.stringify(value, null, 2) + '\n');
};
const copy = (name, dest) => {
  const src = path.join(SRC, name);
  if (!fs.existsSync(src)) throw new Error(`missing texture ${src}`);
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  fs.copyFileSync(src, dest);
};
const asset = (p) => `hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/${NS}/${p}`;
const data = (p) => `hbm1.20.1_machine/hbm1201machine/src/main/resources/data/${NS}/${p}`;

// --- fence --------------------------------------------------------------------
for (const t of ['fence_metal', 'fence_metal_post']) {
  copy(`${t}.png`, path.join(ASSETS, `textures/block/${t}.png`));
}
write(asset(`blockstates/fence_metal.json`), {
  multipart: [
    {
      when: {
        OR: [
          { north: 'true', south: 'false' },
          { north: 'false', south: 'true' },
          { west: 'true', east: 'false' },
          { west: 'false', east: 'true' },
          { north: 'false', south: 'false', west: 'false', east: 'false' },
          { north: 'true', south: 'true', west: 'true', east: 'true' },
        ],
      },
      apply: { model: `${NS}:block/fence_metal_post` },
    },
    { when: { north: 'true' }, apply: { model: `${NS}:block/fence_metal_side`, uvlock: true } },
    { when: { east: 'true' }, apply: { model: `${NS}:block/fence_metal_side`, y: 90, uvlock: true } },
    { when: { south: 'true' }, apply: { model: `${NS}:block/fence_metal_side`, y: 180, uvlock: true } },
    { when: { west: 'true' }, apply: { model: `${NS}:block/fence_metal_side`, y: 270, uvlock: true } },
  ],
});
write(asset('models/block/fence_metal_post.json'), {
  parent: 'minecraft:block/fence_post',
  render_type: 'minecraft:cutout',
  textures: { texture: `${NS}:block/fence_metal_post`, particle: `${NS}:block/fence_metal_post` },
});
write(asset('models/block/fence_metal_side.json'), {
  render_type: 'minecraft:cutout',
  ambientocclusion: false,
  textures: { particle: `${NS}:block/fence_metal`, texture: `${NS}:block/fence_metal` },
  elements: [{
    from: [8, 0, 0], to: [8, 16, 8],
    faces: {
      west: { uv: [0, 0, 8, 16], texture: '#texture' },
      east: { uv: [0, 0, 8, 16], texture: '#texture' },
    },
  }],
});
write(asset('models/item/fence_metal.json'), {
  parent: 'minecraft:item/generated',
  textures: { layer0: `${NS}:block/fence_metal` },
});

// --- meteor pillar / battery -------------------------------------------------
for (const t of ['meteor_pillar', 'meteor_pillar_top', 'meteor_power', 'meteor_spawner_side']) {
  copy(`${t}.png`, path.join(ASSETS, `textures/block/${t}.png`));
}
write(asset('blockstates/meteor_pillar.json'), {
  variants: {
    'axis=y': { model: `${NS}:block/meteor_pillar` },
    'axis=z': { model: `${NS}:block/meteor_pillar`, x: 90 },
    'axis=x': { model: `${NS}:block/meteor_pillar`, x: 90, y: 90 },
  },
});
write(asset('models/block/meteor_pillar.json'), {
  parent: 'minecraft:block/cube_column',
  textures: { end: `${NS}:block/meteor_pillar_top`, side: `${NS}:block/meteor_pillar` },
});
write(asset('models/item/meteor_pillar.json'), { parent: `${NS}:block/meteor_pillar` });
write(asset('blockstates/meteor_battery.json'), {
  variants: { '': { model: `${NS}:block/meteor_battery` } },
});
write(asset('models/block/meteor_battery.json'), {
  parent: 'minecraft:block/cube_column',
  textures: { end: `${NS}:block/meteor_power`, side: `${NS}:block/meteor_spawner_side` },
});
write(asset('models/item/meteor_battery.json'), { parent: `${NS}:block/meteor_battery` });

for (const id of ['fence_metal', 'meteor_pillar', 'meteor_battery']) {
  write(data(`loot_tables/blocks/${id}.json`), {
    type: 'minecraft:block',
    pools: [{
      rolls: 1,
      entries: [{ type: 'minecraft:item', name: `${NS}:${id}` }],
      conditions: [{ condition: 'minecraft:survives_explosion' }],
    }],
  });
}

write(data('recipes/crafting_deco/fence_metal.json'), {
  type: 'minecraft:crafting_shaped',
  category: 'misc',
  key: {
    B: { item: 'minecraft:iron_bars' },
    I: { item: 'minecraft:iron_ingot' },
  },
  pattern: ['BIB', 'BIB'],
  result: { count: 6, item: `${NS}:fence_metal` },
});

console.log('l19 assets: fence_metal, meteor_pillar, meteor_battery');
