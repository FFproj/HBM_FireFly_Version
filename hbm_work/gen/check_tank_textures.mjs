#!/usr/bin/env node
// Cross-check the legacy fluid table against the old per-fluid tank model textures.
//
//   node hbm_work/gen/check_tank_textures.mjs [--copy]
//
// The old RenderFluidTank chose a tank shell texture per fluid:
//   renderWithTint (custom/foreign) -> tank_NONE.png x fluid tint
//   antimatter | corrosive rating > 50 -> tank_DANGER.png
//   otherwise -> tank_<NAME>.png, NAME = old FluidType.getName()
//
// The source names are upper-case, which a 1.20 ResourceLocation cannot reference, so --copy
// writes them lower-case (tank_balefire.png); FluidTankSurfaceController lower-cases the lookup the
// same way. Textures without a fluid row (the old gaps, 分析/200) fall back to tank_NONE x tint.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const FLUID_DATA = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201resource/common/fluid/FluidData.java');
const SRC_TEX = 'C:/Users/Administrator/hbm_jar_x/assets/hbm/textures/models/tank';
const DEST_TEX = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/textures/models/tank');

const lower = (file) => file.toLowerCase();

const rows = [...fs.readFileSync(FLUID_DATA, 'utf8')
  .matchAll(/new FluidInfo\(\s*"([^"]+)",\s*"([^"]+)"/g)]
  .map((m) => ({ id: m[1], name: m[2] }));

const textures = new Map(fs.readdirSync(SRC_TEX)
  .filter((f) => f.endsWith('.png'))
  .map((f) => [lower(f), f]));
const missing = rows.filter((row) => !textures.has(lower(`tank_${row.name}.png`)));
const unused = [...textures.keys()].filter((f) =>
  !rows.some((row) => lower(`tank_${row.name}.png`) === f));

console.log(`fluids=${rows.length} textures=${textures.size}`);
console.log(`missing texture for ${missing.length} fluid(s) (tank_NONE x tint fallback):`);
for (const row of missing) console.log(`  ${row.id} -> tank_${row.name.toLowerCase()}.png`);
console.log(`textures without a fluid (${unused.length}): ${unused.join(', ')}`);

if (process.argv.includes('--copy')) {
  fs.mkdirSync(DEST_TEX, { recursive: true });
  for (const file of fs.readdirSync(DEST_TEX)) {
    if (file.endsWith('.png') && !textures.has(file)) fs.rmSync(path.join(DEST_TEX, file));
  }
  let copied = 0;
  for (const [target, source] of textures) {
    fs.copyFileSync(path.join(SRC_TEX, source), path.join(DEST_TEX, target));
    copied++;
  }
  console.log(`copied ${copied} textures -> ${path.relative(ROOT, DEST_TEX)} (lower-case names)`);
}
