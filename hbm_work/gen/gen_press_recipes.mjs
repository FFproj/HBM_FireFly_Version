// Press-family recipe JSON generator.
// Source: old PressRecipes.registerDefaults(). Only recipes whose inputs/outputs exist in the
// current resource module are generated; the rest are recorded in the report with a reason.
import fs from 'node:fs';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const OUT = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes';
const RES_ITEMS = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource/models/item';
const RES_TAGS = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/data';
fs.mkdirSync(OUT, { recursive: true });

const itemExists = id => fs.existsSync(`${RES_ITEMS}/${id}.json`);
const tagExists = tag => fs.existsSync(`${RES_TAGS}/${tag}.json`);
const report = [['old_recipe', 'stamp', 'input', 'output', 'status', 'note'].join('\t')];
const written = [];

function write(id, stamp, ingredient, result, old, note = '') {
  const json = {
    type: 'hbm1201machine:press',
    stamp,
    ingredient,
    result
  };
  fs.writeFileSync(`${OUT}/press_${id}.json`, JSON.stringify(json, null, 2) + '\n');
  written.push(id);
  report.push([old, stamp, JSON.stringify(ingredient), JSON.stringify(result), 'GENERATED', note].join('\t'));
}
function skip(old, stamp, input, output, note) {
  report.push([old, stamp, input, output, 'SKIPPED', note].join('\t'));
}

// --- FLAT ---
const flats = [
  ['quartz', 'FLAT', { tag: 'forge:dusts/quartz' }, { item: 'minecraft:quartz' }, 'NETHERQUARTZ.dust -> quartz'],
  ['lapis', 'FLAT', { tag: 'forge:dusts/lapis' }, { item: 'minecraft:lapis_lazuli' }, 'LAPIS.dust -> lapis'],
  ['diamond', 'FLAT', { tag: 'forge:dusts/diamond' }, { item: 'minecraft:diamond' }, 'DIAMOND.dust -> diamond'],
  ['emerald', 'FLAT', { tag: 'forge:dusts/emerald' }, { item: 'minecraft:emerald' }, 'EMERALD.dust -> emerald'],
  ['biomass', 'FLAT', { item: 'hbm1201resource:biomass' }, { item: 'hbm1201resource:biomass_compressed' }, 'biomass -> biomass_compressed'],
  ['coke', 'FLAT', { tag: 'hbm1201machine:chemplant/coke' }, { item: 'hbm1201resource:ingot_graphite' }, 'ANY_COKE.gem -> ingot_graphite'],
  ['briquette_coal', 'FLAT', { tag: 'forge:dusts/coal' }, { item: 'hbm1201resource:briquette_coal' }, 'COAL.dust -> briquette(coal)'],
  ['briquette_lignite', 'FLAT', { tag: 'forge:dusts/lignite' }, { item: 'hbm1201resource:briquette_lignite' }, 'LIGNITE.dust -> briquette(lignite)'],
  ['briquette_wood', 'FLAT', { tag: 'forge:dusts/sawdust' }, { item: 'hbm1201resource:briquette_wood' }, 'powder_sawdust -> briquette(wood)']
];
for (const [id, stamp, input, result, old] of flats) write(`flat_${id}`, stamp, input, result, old);

// --- PLATE ---
const plates = ['iron', 'gold', 'titanium', 'aluminium', 'steel', 'lead', 'copper',
  'schrabidium', 'combine_steel', 'gunmetal', 'weaponsteel', 'saturnite', 'dura_steel'];
for (const mat of plates) {
  const out = `hbm1201resource:plate_${mat}`;
  const itemId = out.split(':')[1];
  const ingotTag = `forge:ingots/${mat}`;
  if (!itemExists(itemId)) { skip(`PLATE ${mat}`, 'PLATE', ingotTag, out, 'output item missing'); continue; }
  // Vanilla iron/gold tags are provided by Forge itself, not by our datapack.
  const vanilla = mat === 'iron' || mat === 'gold';
  if (!vanilla && !tagExists(`forge/tags/items/ingots/${mat}`)) {
    skip(`PLATE ${mat}`, 'PLATE', ingotTag, out, 'ingot tag missing');
    continue;
  }
  write(`plate_${mat}`, 'PLATE', { tag: ingotTag }, { item: out }, `${mat} ingot -> plate_${mat}`);
}

// --- WIRE ---
// Old loop: every material with WIRE autogen and an INGOT. Keep only pairs we actually have.
const wires = [['aluminium', 'aluminium', 'aluminium'], ['copper', 'copper', 'copper'],
  ['mingrade', 'mingrade', 'red_copper'], ['gold', 'gold', 'gold'],
  ['tungsten', 'tungsten', 'tungsten'], ['schrabidium', 'schrabidium', 'schrabidium'],
  ['steel', 'steel', 'steel'], ['lead', 'lead', 'lead'],
  ['zirconium', 'zirconium', 'zirconium'], ['magtung', 'magtung', 'magnetized_tungsten']];
for (const [itemMat, oldMat, tagMat] of wires) {
  const out = `hbm1201resource:wire_${itemMat}`;
  const outId = out.split(':')[1];
  const ingotTag = `forge:ingots/${tagMat}`;
  if (!itemExists(outId)) { skip(`WIRE ${oldMat}`, 'WIRE', ingotTag, out, 'wire item missing'); continue; }
  const vanilla = tagMat === 'gold';
  if (!vanilla && !tagExists(`forge/tags/items/ingots/${tagMat}`)) {
    skip(`WIRE ${oldMat}`, 'WIRE', ingotTag, out, 'ingot tag missing');
    continue;
  }
  write(`wire_${itemMat}`, 'WIRE', { tag: ingotTag }, { item: out, count: 8 }, `${oldMat} ingot -> 8 wire_fine`);
}

// --- CIRCUIT ---
if (itemExists('billet_silicon') && itemExists('circuit_silicon')) {
  write('circuit_silicon', 'CIRCUIT', { item: 'hbm1201resource:billet_silicon' },
    { item: 'hbm1201resource:circuit_silicon' }, 'SI.billet -> circuit silicon');
} else {
  skip('CIRCUIT silicon', 'CIRCUIT', 'SI.billet', 'circuit_silicon', 'item missing');
}

// --- known skipped groups ---
skip('FLAT meteorite sword hardened', 'FLAT', 'meteorite_sword_reforged', 'meteorite_sword_hardened', 'item missing');
skip('FLAT log -> ball_resin', 'FLAT', 'log', 'ball_resin', 'item missing');
skip('C9 gunmetal plate -> casing', 'C9', 'GUNMETAL.plate', 'casing(small)', 'casing item missing');
skip('C50 gunmetal plate -> casing', 'C50', 'GUNMETAL.plate', 'casing(large)', 'casing item missing');
skip('C9 weaponsteel plate -> casing', 'C9', 'WEAPONSTEEL.plate', 'casing(small_steel)', 'casing item missing');
skip('C50 weaponsteel plate -> casing', 'C50', 'WEAPONSTEEL.plate', 'casing(large_steel)', 'casing item missing');
for (let i = 1; i <= 8; i++) {
  skip(`PRINTING${i} paper -> page_of_${i}`, `PRINTING${i}`, 'paper', `page_of_${i}`, 'printing stamps/page items missing');
}

fs.writeFileSync(ROOT + '/hbm_work/ports/press_recipes_report.tsv', report.join('\n') + '\n');
console.log({ generated: written.length, skipped: report.length - 1 - written.length });
