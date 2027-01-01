#!/usr/bin/env node
// Rail family assets (CMD-307). The four old rail blocks became real vanilla-style rail blocks,
// so their blockstates/models are the vanilla rail templates with HBM textures:
//
//   blockstates/<name>.json          vanilla rail shape variants
//   models/block/<name>.json         flat        (minecraft:block/rail_flat)
//   models/block/<name>_corner.json  curve       (minecraft:block/rail_curved)
//   models/block/<name>_raised_ne|sw raised ends (minecraft:block/template_rail_raised_*)
//   models/item/<name>.json          icon        (minecraft:item/generated)
//
// Old RailGeneric used a `_turned` icon only when flexible (wood/narrow); the inflexible
// highspeed/booster keep the flat texture for the curve model, matching old getIcon().
//
//   node hbm_work/gen/gen_rail_assets.mjs
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const ASSETS = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const NS = 'hbm1201machine';

const RAILS = [
  { name: 'rail_wood', turned: true },
  { name: 'rail_narrow', turned: true },
  { name: 'rail_highspeed', turned: false },
  { name: 'rail_booster', turned: false }
];

const write = (relative, json) => {
  const file = path.join(ASSETS, relative);
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, JSON.stringify(json, null, 2) + '\n');
};

for (const rail of RAILS) {
  const texture = `${NS}:block/${rail.name}`;
  const curveTexture = rail.turned ? `${NS}:block/${rail.name}_turned` : texture;

  // Rails use cutout: the 16x16 sheet is mostly transparent; without it the holes render black.
  write(`models/block/${rail.name}.json`,
    { parent: 'minecraft:block/rail_flat', render_type: 'cutout', textures: { rail: texture } });
  write(`models/block/${rail.name}_corner.json`,
    { parent: 'minecraft:block/rail_curved', render_type: 'cutout', textures: { rail: curveTexture } });
  write(`models/block/${rail.name}_raised_ne.json`,
    { parent: 'minecraft:block/template_rail_raised_ne', render_type: 'cutout',
      textures: { rail: texture } });
  write(`models/block/${rail.name}_raised_sw.json`,
    { parent: 'minecraft:block/template_rail_raised_sw', render_type: 'cutout',
      textures: { rail: texture } });

  write(`models/item/${rail.name}.json`,
    { parent: 'minecraft:item/generated', textures: { layer0: texture } });

  // Vanilla assets/minecraft/blockstates/rail.json, model ids swapped for this rail.
  write(`blockstates/${rail.name}.json`, {
    variants: {
      'shape=ascending_east': { model: `${NS}:block/${rail.name}_raised_ne`, y: 90 },
      'shape=ascending_north': { model: `${NS}:block/${rail.name}_raised_ne` },
      'shape=ascending_south': { model: `${NS}:block/${rail.name}_raised_sw` },
      'shape=ascending_west': { model: `${NS}:block/${rail.name}_raised_sw`, y: 90 },
      'shape=east_west': { model: `${NS}:block/${rail.name}`, y: 90 },
      'shape=north_east': { model: `${NS}:block/${rail.name}_corner`, y: 270 },
      'shape=north_south': { model: `${NS}:block/${rail.name}` },
      'shape=north_west': { model: `${NS}:block/${rail.name}_corner`, y: 180 },
      'shape=south_east': { model: `${NS}:block/${rail.name}_corner` },
      'shape=south_west': { model: `${NS}:block/${rail.name}_corner`, y: 90 }
    }
  });
  console.log(`rail assets: ${rail.name}${rail.turned ? ' (+turned)' : ''}`);
}
