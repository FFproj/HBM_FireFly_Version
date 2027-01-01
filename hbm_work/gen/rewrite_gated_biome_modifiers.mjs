// 1032: switch the ore/geyser/cluster and meteor-impact biome modifiers from Forge's
// unconditioned forge:add_features to the mod's gated serializer. Idempotent.
import fs from 'fs';
import path from 'path';

const ROOT = process.cwd();
const DATA = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/data');

const jobs = [
  [path.join(DATA, 'hbm1201resource/forge/biome_modifier'), 'ores'],
  [path.join(DATA, 'hbm1201machine/forge/biome_modifier'), 'meteorImpacts'],
];

let changed = 0;
for (const [dir, flag] of jobs) {
  if (!fs.existsSync(dir)) continue;
  for (const name of fs.readdirSync(dir)) {
    if (!name.endsWith('.json')) continue;
    const file = path.join(dir, name);
    const src = JSON.parse(fs.readFileSync(file, 'utf8'));
    if (src.type !== 'forge:add_features' && src.type !== 'hbm1201machine:gated_add_features') {
      console.log(`skip (non add_features): ${path.relative(ROOT, file)}`);
      continue;
    }
    const out = {
      type: 'hbm1201machine:gated_add_features',
      biomes: src.biomes,
      features: src.features,
      step: src.step,
      flag,
    };
    fs.writeFileSync(file, JSON.stringify(out, null, 2) + '\n');
    changed++;
  }
}
console.log(`rewrote ${changed} biome modifiers`);
