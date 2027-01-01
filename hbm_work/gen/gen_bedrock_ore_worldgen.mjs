#!/usr/bin/env node
// Batch 1097: bedrock ore is now derived from chunk/coordinates on any vanilla bedrock block.
// Remove the legacy 1073 deposit features/modifiers that generated a dedicated ore_bedrock block.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const DATA = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201resource');

const legacy = [
  'worldgen/configured_feature/bedrock_ore.json',
  'worldgen/configured_feature/bedrock_ore_nether.json',
  'worldgen/placed_feature/bedrock_ore.json',
  'worldgen/placed_feature/bedrock_ore_nether.json',
  'forge/biome_modifier/add_bedrock_ore.json',
  'forge/biome_modifier/add_bedrock_ore_nether.json',
];
for (const relative of legacy) {
  fs.rmSync(path.join(DATA, relative), { force: true });
}
console.log(`[bedrock-ore-worldgen] removed ${legacy.length} legacy bedrock_ore files (coordinate-based mining)`);
