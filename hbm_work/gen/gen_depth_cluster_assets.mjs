#!/usr/bin/env node
// 872: old depth cluster blocks/loot and stone_depth ore features.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources');
const NS = 'hbm1201resource';

function write(file, value) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, JSON.stringify(value, null, 2) + '\n');
}

const clusters = [
  { id: 'iron', crystal: 'crystal_iron' },
  { id: 'titanium', crystal: 'crystal_titanium' },
  { id: 'tungsten', crystal: 'crystal_tungsten' },
];

for (const c of clusters) {
  const block = `cluster_depth_${c.id}`;
  write(path.join(RES, 'assets', NS, 'blockstates', `${block}.json`), {
    variants: { '': { model: `${NS}:block/${block}` } },
  });
  write(path.join(RES, 'assets', NS, 'models/block', `${block}.json`), {
    parent: 'minecraft:block/cube_all',
    textures: { all: `${NS}:block/${block}` },
  });
  write(path.join(RES, 'assets', NS, 'models/item', `${block}.json`),
    { parent: `${NS}:block/${block}` });
  write(path.join(RES, 'data', NS, 'loot_tables/blocks', `${block}.json`), {
    type: 'minecraft:block',
    pools: [{
      rolls: 1,
      bonus_rolls: 0,
      entries: [{ type: 'minecraft:item', name: `${NS}:${c.crystal}` }],
      conditions: [{ condition: 'minecraft:survives_explosion' }],
    }],
  });

  write(path.join(RES, 'data', NS, 'worldgen/configured_feature', `${block}.json`), {
    type: 'minecraft:ore',
    config: {
      size: 6,
      discard_chance_on_air_exposure: 0,
      targets: [{
        target: {
          predicate_type: 'minecraft:block_match',
          block: `${NS}:stone_depth`,
        },
        state: { Name: `${NS}:${block}` },
      }],
    },
  });
  write(path.join(RES, 'data', NS, 'worldgen/placed_feature', `${block}.json`), {
    feature: `${NS}:${block}`,
    placement: [
      { type: 'minecraft:rarity_filter', chance: 16 },
      { type: 'minecraft:in_square' },
      {
        type: 'minecraft:height_range',
        height: {
          type: 'minecraft:uniform',
          min_inclusive: { above_bottom: 0 },
          max_inclusive: { above_bottom: 3 },
        },
      },
      { type: 'minecraft:biome' },
    ],
  });
  write(path.join(RES, 'data', NS, 'forge/biome_modifier', `add_${block}.json`), {
    type: 'hbm1201machine:gated_add_features',
    biomes: '#minecraft:is_overworld',
    features: `${NS}:${block}`,
    step: 'underground_ores',
    flag: 'ores',
  });
}

console.log(`[depth-clusters] ${clusters.length}`);
