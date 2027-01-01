#!/usr/bin/env node
// 871: surface cluster blocks, models, loot and ore features.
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
  { id: 'iron', count: 4, min: 15, max: 59, crystal: 'crystal_iron' },
  { id: 'titanium', count: 2, min: 15, max: 44, crystal: 'crystal_titanium' },
  { id: 'aluminium', count: 3, min: 15, max: 49, crystal: 'crystal_aluminium' },
  { id: 'copper', count: 4, min: 15, max: 34, crystal: 'crystal_copper' },
];

for (const c of clusters) {
  const block = `cluster_${c.id}`;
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

  write(path.join(RES, 'data', NS, 'worldgen/configured_feature', `cluster_${c.id}.json`), {
    type: 'minecraft:ore',
    config: {
      size: 6,
      discard_chance_on_air_exposure: 0,
      targets: [{
        target: {
          predicate_type: 'minecraft:tag_match',
          tag: 'minecraft:stone_ore_replaceables',
        },
        state: { Name: `${NS}:${block}` },
      }],
    },
  });
  write(path.join(RES, 'data', NS, 'worldgen/placed_feature', `cluster_${c.id}.json`), {
    feature: `${NS}:cluster_${c.id}`,
    placement: [
      { type: 'minecraft:count', count: c.count },
      { type: 'minecraft:in_square' },
      {
        type: 'minecraft:height_range',
        height: {
          type: 'minecraft:uniform',
          min_inclusive: { absolute: c.min },
          max_inclusive: { absolute: c.max },
        },
      },
      { type: 'minecraft:biome' },
    ],
  });
  write(path.join(RES, 'data', NS, 'forge/biome_modifier', `add_cluster_${c.id}.json`), {
    type: 'forge:add_features',
    biomes: '#minecraft:is_overworld',
    features: `${NS}:cluster_${c.id}`,
    step: 'underground_ores',
  });
}

console.log(`[cluster-assets] clusters=${clusters.length}`);
