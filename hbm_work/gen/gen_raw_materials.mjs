// Modern 1.17+ raw-ore support (batch 1042): raw item assets/lang plus raw -> ingot
// smelting/blasting recipes and HBM raw-material processing recipes.
//
// Sources:
//   - raw_* item textures/models/names: Community Edition assets
//     (hbm_work/tmp/comunity/cls/hbm-all/assets/hbm/{textures/items,lang}/...)
//   - recipe values follow Community Edition's modern raw-material recipes, adapted to this
//     port's recipe schemas (centrifuge/crystallizer/blast furnace as flat JSON files).
import fs from 'node:fs';
const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const MOD = ROOT + '/hbm1.20.1_machine/hbm1201machine';
const RES = MOD + '/src/main/resources';
const ASSET = RES + '/assets/hbm1201resource';
const DATA = RES + '/data/hbm1201resource/recipes';
const MACH = RES + '/data/hbm1201machine/recipes';
const COMMUNITY = ROOT + '/hbm_work/tmp/comunity/cls/hbm-all/assets/hbm';
const NS = 'hbm1201resource';
const R = NS + ':';

// material, zh name, smelt/blast result (resource id), xp, acid for crystallizer
const RAW = [
  ['aluminium', '粗铝', 'chunk_ore_cryolite', 2.5, 'peroxide'],
  ['beryllium', '粗铍', 'ingot_beryllium', 2.0, 'peroxide'],
  ['cobalt', '粗钴', 'ingot_cobalt', 2.0, 'sulfuric_acid'],
  ['lead', '粗铅', 'ingot_lead', 3.0, 'peroxide'],
  ['lithium', '粗锂', 'lithium', 10.0, 'sulfuric_acid'],
  ['plutonium', '粗钚', 'ingot_plutonium', 24.0, 'sulfuric_acid'],
  ['schrabidium', '粗Sa326', 'ingot_schrabidium', 128.0, 'sulfuric_acid'],
  ['thorium', '粗钍', 'ingot_th232', 3.0, 'sulfuric_acid'],
  ['titanium', '粗钛', 'ingot_titanium', 3.0, 'sulfuric_acid'],
  ['tungsten', '粗钨', 'ingot_tungsten', 6.0, 'sulfuric_acid'],
  ['uranium', '粗铀', 'ingot_uranium', 6.0, 'sulfuric_acid'],
];
const EN = {
  aluminium: 'Raw Aluminium', beryllium: 'Raw Beryllium', cobalt: 'Raw Cobalt',
  lead: 'Raw Lead', lithium: 'Raw Lithium', plutonium: 'Raw Plutonium',
  schrabidium: 'Raw Schrabidium', thorium: 'Raw Thorium', titanium: 'Raw Titanium',
  tungsten: 'Raw Tungsten', uranium: 'Raw Uranium',
};

fs.mkdirSync(ASSET + '/textures/item', { recursive: true });
fs.mkdirSync(ASSET + '/models/item', { recursive: true });
fs.mkdirSync(DATA, { recursive: true });
fs.mkdirSync(MACH + '/centrifuge', { recursive: true });
fs.mkdirSync(MACH + '/crystallizer', { recursive: true });
fs.mkdirSync(MACH + '/blast_furnace', { recursive: true });

// --- item textures/models/lang -----------------------------------------------------------
const enPath = ASSET + '/lang/en_us.json';
const zhPath = ASSET + '/lang/zh_cn.json';
const en = JSON.parse(fs.readFileSync(enPath, 'utf8'));
const zh = JSON.parse(fs.readFileSync(zhPath, 'utf8'));
let copied = 0;
for (const [mat, zhName] of RAW) {
  const id = 'raw_' + mat;
  const src = COMMUNITY + '/textures/items/' + id + '.png';
  if (!fs.existsSync(src)) throw new Error('missing community texture ' + src);
  fs.copyFileSync(src, ASSET + '/textures/item/' + id + '.png');
  copied++;
  fs.writeFileSync(ASSET + '/models/item/' + id + '.json', JSON.stringify({
    parent: 'minecraft:item/generated',
    textures: { layer0: R + 'item/' + id },
  }, null, 2) + '\n');
  en['item.' + NS + '.' + id] = EN[mat];
  zh['item.' + NS + '.' + id] = zhName;
}
fs.writeFileSync(enPath, JSON.stringify(en, null, 2) + '\n');
fs.writeFileSync(zhPath, JSON.stringify(zh, null, 2) + '\n');

// --- vanilla smelting/blasting: raw -> ingot ---------------------------------------------
let smelt = 0;
for (const [mat, , out, xp] of RAW) {
  const inId = R + 'raw_' + mat;
  const result = out.includes(':') ? out : out === 'lithium' ? R + 'lithium' : R + out;
  fs.writeFileSync(DATA + '/smelting_hbm1201resource_raw_' + mat + '.json', JSON.stringify({
    type: 'minecraft:smelting', category: 'misc', ingredient: { item: inId }, result,
    experience: xp, cookingtime: 200,
  }, null, 2) + '\n');
  fs.writeFileSync(DATA + '/blasting_hbm1201resource_raw_' + mat + '.json', JSON.stringify({
    type: 'minecraft:blasting', category: 'misc', ingredient: { item: inId }, result,
    experience: xp, cookingtime: 100,
  }, null, 2) + '\n');
  smelt += 2;
}

// --- centrifuge raw tag recipes (modern raw equivalents) ---------------------------------
const item = (id, count = 1) => ({
  item: id.startsWith('minecraft:') ? id : id.startsWith(NS + ':') ? id : R + id,
  count,
});
const CENT = {
  aluminium: [item('chunk_ore_cryolite', 2), item('powder_titanium'), item('powder_iron'), item('minecraft:gravel')],
  beryllium: [item('powder_beryllium'), item('powder_beryllium'), item('powder_emerald'), item('minecraft:gravel')],
  cobalt: [item('powder_cobalt', 2), item('powder_iron'), item('powder_copper'), item('minecraft:gravel')],
  copper: [item('powder_copper'), item('powder_copper'), item('powder_gold'), item('minecraft:gravel')],
  gold: [item('powder_gold'), item('powder_gold'), item('powder_gold'), item('minecraft:gravel')],
  iron: [item('powder_iron'), item('powder_iron'), item('powder_iron'), item('minecraft:gravel')],
  lead: [item('powder_lead'), item('powder_lead'), item('powder_gold'), item('minecraft:gravel')],
  plutonium: [item('powder_plutonium'), item('powder_plutonium'), item('nugget_polonium', 3), item('minecraft:gravel')],
  schrabidium: [item('powder_schrabidium'), item('powder_schrabidium'), item('nugget_solinium'), item('minecraft:gravel')],
  thorium: [item('powder_thorium'), item('powder_thorium'), item('powder_uranium'), item('minecraft:gravel')],
  titanium: [item('powder_titanium'), item('chunk_ore_ilmenite', 2), item('powder_iron'), item('minecraft:gravel')],
  tungsten: [item('powder_tungsten'), item('powder_tungsten'), item('powder_iron'), item('minecraft:gravel')],
  uranium: [item('powder_uranium'), item('powder_uranium'), item('nugget_ra226'), item('minecraft:gravel')],
};
let cent = 0;
for (const [mat, results] of Object.entries(CENT)) {
  fs.writeFileSync(MACH + '/centrifuge/raw_' + mat + '.json', JSON.stringify({
    type: 'hbm1201machine:centrifuge',
    input: { tag: 'forge:raw_materials/' + mat },
    results,
  }, null, 2) + '\n');
  cent++;
}

// --- crystallizer raw tag recipes (acid + raw -> crystal; CE values: 333 mB / 400 t) -----
let crystal = 0;
const CRYSTAL = [
  ...RAW.map(([mat, , , , acid]) => [mat, acid]),
  ['copper', 'peroxide'], ['gold', 'peroxide'], ['iron', 'peroxide'],
];
for (const [mat, acid] of CRYSTAL) {
  const out = R + 'crystal_' + mat;
  fs.writeFileSync(MACH + '/crystallizer/raw_' + mat + '.json', JSON.stringify({
    type: 'hbm1201machine:crystallizer',
    input: { tag: 'forge:raw_materials/' + mat },
    fluid: { id: acid, amount: 333 },
    result: { item: out, count: 1 },
    duration: 400,
    productivity: 0.05,
  }, null, 2) + '\n');
  crystal++;
}

// --- blast furnace raw-iron steel recipes (mirror existing ore recipes) ------------------
const BF = [
  ['coal', 'minecraft:coal', 2],
  ['coke', R + 'coke_coal', 3],
  ['flux', R + 'powder_flux', 3],
];
for (const [suffix, second, count] of BF) {
  fs.writeFileSync(MACH + '/blast_furnace/blast_steel_raw_' + suffix + '.json', JSON.stringify({
    type: 'hbm1201machine:blast_furnace',
    inputs: [{ tag: 'forge:raw_materials/iron' }, { item: second }],
    result: { item: R + 'ingot_steel', count },
  }, null, 2) + '\n');
}
console.log({ textures: copied, smeltBlast: smelt, centrifuge: cent, crystallizer: crystal, blastFurnace: BF.length });
