#!/usr/bin/env node
// Batch 1073 (Phase 5): convert CE generated bedrock ore chain recipes to the port schemas.
// Source: hbm_work/tmp/comunity/cls/hbm-all/data/hbm/recipes/{centrifuge,crystallizer,combination,
// arc_furnace,electrolyser_metal,shredder}/bedrock_ore_*.json and the 45 compression crafting JSONs.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const CE = path.join(ROOT, 'hbm_work/tmp/comunity/cls/hbm-all/data/hbm/recipes');
const MACHINE = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes');
const RESOURCE = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201resource/recipes');
const MODELS = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource/models/item');

const FRAGMENTS = {
  ra226: 'radium',
  rare: 'rareearth',
  red_phosphorus: 'phosphorus',
  niter: 'kno',
};
const MATERIALS = { ra226: 'radium' };
const RESULT_OVERRIDES = {
  'hbm:cinnabar': 'hbm1201resource:cinnebar',
  'hbm:stone_resource_bauxite': null, // no bauxite stone item in port; skipped (one compression row)
};

function mapItem(id) {
  if (RESULT_OVERRIDES[id] !== undefined) return RESULT_OVERRIDES[id];
  if (id.startsWith('hbm:bedrock_ore_fragment_')) {
    const mat = id.slice('hbm:bedrock_ore_fragment_'.length);
    return 'hbm1201resource:fragment_' + (FRAGMENTS[mat] || mat);
  }
  if (id.startsWith('hbm:')) return 'hbm1201resource:' + id.slice(4);
  return id;
}
function mapMaterial(mat) {
  return MATERIALS[mat] || mat;
}
function fluidId(id) {
  if (id.startsWith('minecraft:')) return id.slice('minecraft:'.length);
  if (id.startsWith('hbm:')) return id.slice(4);
  return id;
}
function write(file, value) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, JSON.stringify(value, null, 2) + '\n');
}
function inputItem(input) {
  if (typeof input === 'string') return mapItem(input);
  return mapItem(input.ingredient || input.item);
}
function countFor(input) {
  return typeof input === 'object' && input.count ? input.count : 1;
}

const knownModels = new Set(fs.readdirSync(MODELS).map(f => f.replace(/\.json$/, '')));
const missing = new Set();
function checkItem(full, ctx) {
  if (!full.startsWith('hbm1201resource:')) return;
  const id = full.slice('hbm1201resource:'.length);
  if (!knownModels.has(id)) missing.add(id + ' (' + ctx + ')');
}

const report = { centrifuge: 0, crystallizer: 0, combination: 0, pyroven: 0, arc_furnace_solid: 0, arc_furnace_molten: 0, electrolyser_metal: 0, shredder: 0, compression: 0, skipped: [] };

// --- centrifuge ---
for (const f of fs.readdirSync(path.join(CE, 'centrifuge')).filter(f => f.startsWith('bedrock_ore_'))) {
  const j = JSON.parse(fs.readFileSync(path.join(CE, 'centrifuge', f)));
  const input = inputItem(j.input); checkItem(input, f);
  const results = j.outputs.map(o => {
    const item = mapItem(typeof o === 'string' ? o : o.id); checkItem(item, f);
    return { item, count: typeof o === 'string' ? 1 : (o.count || 1) };
  });
  write(path.join(MACHINE, 'centrifuge', f), {
    type: 'hbm1201machine:centrifuge',
    input: { item: input },
    results,
  });
  report.centrifuge++;
}

// --- crystallizer ---
for (const f of fs.readdirSync(path.join(CE, 'crystallizer')).filter(f => f.startsWith('bedrock_ore_'))) {
  const j = JSON.parse(fs.readFileSync(path.join(CE, 'crystallizer', f)));
  const input = inputItem(j.input); checkItem(input, f);
  const output = mapItem(j.output); checkItem(output, f);
  const inputObj = { item: input };
  const count = countFor(j.input);
  if (count > 1) inputObj.count = count;
  write(path.join(MACHINE, 'crystallizer', f), {
    type: 'hbm1201machine:crystallizer',
    input: inputObj,
    fluid: { id: fluidId(j.acid.type), amount: j.acid.amount },
    result: { item: output, count: 1 },
    duration: j.duration,
  });
  report.crystallizer++;
}

// --- combination + pyrooven roasting (same 30 rows) ---
for (const f of fs.readdirSync(path.join(CE, 'combination')).filter(f => f.startsWith('bedrock_ore_'))) {
  const j = JSON.parse(fs.readFileSync(path.join(CE, 'combination', f)));
  const input = inputItem(j.input); checkItem(input, f);
  const output = mapItem(j.item_output); checkItem(output, f);
  const fluid = fluidId(j.fluid_output.type);
  write(path.join(MACHINE, 'combination', f), {
    type: 'hbm1201machine:combination',
    input: { item: input },
    output: { item: output, count: 1 },
    fluid: { fluid: 'hbm1201resource:' + fluid, amount: j.fluid_output.amount },
  });
  report.combination++;
  write(path.join(MACHINE, 'pyrooven', 'bedrock_ore_' + f.slice('bedrock_ore_'.length)), {
    type: 'hbm1201machine:pyrooven',
    input_item: { ingredient: { item: input }, count: 1 },
    output_fluid: { fluid: 'hbm1201resource:' + fluid, amount: j.fluid_output.amount },
    output_item: { item: output, count: 1 },
    duration: 10,
  });
  report.pyroven++;
}

// --- arc furnace (solid + molten) ---
for (const f of fs.readdirSync(path.join(CE, 'arc_furnace')).filter(f => f.startsWith('bedrock_ore_'))) {
  const j = JSON.parse(fs.readFileSync(path.join(CE, 'arc_furnace', f)));
  const input = inputItem(j.input); checkItem(input, f);
  const outName = 'arc_furnace_bedrock_' + f.replace(/^bedrock_ore_/, '');
  if (j.solid_output) {
    const item = mapItem(j.solid_output.id); checkItem(item, f);
    write(path.join(MACHINE, outName), {
      type: 'hbm1201machine:arc_furnace',
      ingredient: { item: input },
      result: { item, count: j.solid_output.count || 1 },
      energy: 1000,
      processingTime: 400,
    });
    report.arc_furnace_solid++;
  } else if (j.molten_outputs) {
    write(path.join(MACHINE, outName), {
      type: 'hbm1201machine:arc_furnace',
      ingredient: { item: input },
      molten_outputs: j.molten_outputs.map(o => ({ material: mapMaterial(o.material), amount: o.amount })),
      energy: 1000,
      processingTime: 400,
    });
    report.arc_furnace_molten++;
  } else {
    report.skipped.push(f + ' (unrecognised arc shape)');
  }
}

// --- electrolyser_metal ---
for (const f of fs.readdirSync(path.join(CE, 'electrolyser_metal')).filter(f => f.startsWith('bedrock_ore_'))) {
  const j = JSON.parse(fs.readFileSync(path.join(CE, 'electrolyser_metal', f)));
  const input = mapItem(j.input); checkItem(input, f);
  const molten = (j.molten || []).map(m => [mapMaterial(m.material), m.amount]);
  const byproducts = [];
  for (const b of j.byproducts || []) {
    if (typeof b === 'string') {
      const item = mapItem(b); checkItem(item, f);
      byproducts.push({ item, count: 1 });
    } else {
      const item = mapItem(b.id); checkItem(item, f);
      byproducts.push({ item, count: b.count || 1 });
    }
  }
  const out = {
    type: 'hbm1201machine:electrolyser_metal',
    input,
    byproducts,
    duration: j.duration || 20,
  };
  if (molten[0]) out.output1 = molten[0];
  if (molten[1]) out.output2 = molten[1];
  if (molten.length > 2) report.skipped.push(f + ' (>2 molten)');
  write(path.join(MACHINE, 'electrolyser_metal', f), out);
  report.electrolyser_metal++;
}

// --- shredder ---
for (const f of fs.readdirSync(path.join(CE, 'shredder')).filter(f => f.startsWith('bedrock_ore_'))) {
  const j = JSON.parse(fs.readFileSync(path.join(CE, 'shredder', f)));
  const input = mapItem(j.input); checkItem(input, f);
  const output = mapItem(j.output); checkItem(output, f);
  write(path.join(MACHINE, 'shredder_bedrock_' + f.replace(/^bedrock_ore_/, '')), {
    type: 'hbm1201machine:shredder',
    ingredient: { item: input },
    result: { item: output, count: 1 },
  });
  report.shredder++;
}

// --- fragment compression (crafting) ---
for (const f of fs.readdirSync(CE).filter(f => f.startsWith('bedrock_ore_fragment_') && f.endsWith('_compression.json'))) {
  const j = JSON.parse(fs.readFileSync(path.join(CE, f)));
  const keyObj = Object.values(j.key)[0];
  let fragId;
  if (keyObj.tag) {
    const mat = keyObj.tag.split('/').pop();
    fragId = 'hbm1201resource:fragment_' + (FRAGMENTS[mat] || mat);
  } else {
    fragId = mapItem(keyObj.item);
  }
  const result = typeof j.result === 'string' ? j.result : j.result.item;
  const mapped = mapItem(result);
  if (mapped === null) { report.skipped.push(f + ' (missing port result stone_resource_bauxite)'); continue; }
  checkItem(fragId, f); checkItem(mapped, f);
  write(path.join(RESOURCE, f), {
    type: 'minecraft:crafting_shaped',
    category: 'misc',
    pattern: ['###', '###', '###'],
    key: { '#': { item: fragId } },
    result: { item: mapped, count: 1 },
  });
  report.compression++;
}

fs.writeFileSync(path.join(ROOT, 'hbm_work/ports/bedrock_ore_recipes_report.json'), JSON.stringify(report, null, 2) + '\n');
console.log(report);
console.log('missing item models:', missing.size ? [...missing] : 0);
