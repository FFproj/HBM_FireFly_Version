#!/usr/bin/env node
// gen_zh_material_names.mjs — T3 display-name cleanup (分析/230 §3 T3).
//
// gen_resource_materials.mjs writes "CarbonWire" / "IronDust" / "Gold块" into zh_cn.json because it
// builds names from the English material name. This script rewrites those generated entries with a
// Chinese material dictionary (taken from the old HBM zh_CN.lang) plus the old shape vocabulary.
// Only lang JSON is touched: no ids, models, recipes or registrations.
//
// Also applies the three T3 name-collision fixes:
//   - machine crusher 粉碎机 -> 破碎机 (machine_shredder keeps 粉碎机)
//   - Tantalum Capacitor battery vs circuit component
//   - dust 灰尘 vs powder_ash_misc 灰烬
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES_LANG = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource/lang';
const MACHINE_LANG = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/lang';

// 分析/230 T3: material names follow the old HBM zh_CN.lang; generic isotopes use the simple
// material name (钍, 镎, 钋, 锝, 镭, 锕) to match the already-translated legacy items.
const MAT_ZH = {
  carbon: '碳', coal: '煤', lignite: '褐煤', diamond: '钻石', graphite: '石墨',
  iron: '铁', gold: '金', redstone: '红石',
  bauxite: '铝土矿', cryolite: '冰晶石', ilmenite: '钛铁矿',
  uranium: '铀', u233: '铀-233', u235: '铀-235', u238: '铀-238', thorium: '钍',
  plutonium: '钚', rgp: '反应堆级钚', pu238: '钚-238', pu239: '钚-239', pu240: '钚-240', pu241: '钚-241',
  rga: '反应堆级镅', am241: '镅-241', am242: '镅-242',
  neptunium: '镎', polonium: '钋', technetium: '锝', radium: '镭', actinium: '锕',
  co60: '钴-60', au198: '金-198', pb209: '铅-209',
  schrabidium: 'Sa326', solinium: 'Sa327', schrabidate: 'Sa酸铁', schraranium: '低丰度Sa326',
  ghiorsium: 'Gh-336',
  titanium: '钛', copper: '铜', tungsten: '钨', aluminium: '铝', lead: '铅', bismuth: '铋',
  tantalium: '钽', neodymium: '钕', niobium: '铌', beryllium: '铍', emerald: '绿宝石',
  cobalt: '钴', boron: '硼', borax: '硼砂', lanthanium: '镧', zirconium: '锆',
  sodium: '钠', sodalite: '方钠石', strontium: '锶', calcium: '钙', lithium: '锂',
  sulfur: '硫', kno: 'Kno', fluorite: '氟石', phosphorus: '磷',
  chlorocalcite: '氯方解石', molysite: '氯化铁', cinnabar: '朱砂', cadmium: '镉',
  silicon: '硅', asbestos: '石棉', osmiridium: '铱锇合金',
  steel: '钢', mingrade: '紫铜', alloy: '合金', dura: '高速钢', desh: 'Desh', star: '星辉',
  ferro: '铀铁合金', tcalloy: '锝钢', cdalloy: '镉钢', bbronze: '铋青铜', abronze: '砷青铜',
  bscco: 'BSCCO超导体', magtung: '磁化钨', cmb: 'CMB钢', dnt: 'DNT', flux: '助熔剂',
  slag: '炉渣', weaponsteel: '武器级钢', saturn: '土星', rareearth: '稀土', rubber: '橡胶',
};

// Old HBM shape vocabulary (分析/230 T3). `%s` is the material name.
const SHAPE_ZH = {
  fragment: '%s碎片',
  powder: '%s粉',
  dust_tiny: '一小撮%s粉',
  nugget: '%s粒',
  wire: '%s线',
  wire_dense: '致密%s线',
  bolt: '%s螺栓',
  billet: '%s坯料',
  ingot: '%s锭',
  gem: '%s晶体',
  crystal: '%s晶体',
  plate: '%s板',
  plate_cast: '铸造%s板',
  plate_welded: '焊接%s板',
  shell: '%s外壳',
  pipe: '%s管道',
  block: '%s块',
};

// Longest prefix first: plate_cast_x must not be parsed as plate_ + cast_x.
const PREFIXES = Object.keys(SHAPE_ZH).sort((a, b) => b.length - a.length);

function translateKey(key, prefix) {
  const head = prefix === 'block' ? `block.hbm1201resource.block_` : `item.hbm1201resource.`;
  if (!key.startsWith(head)) return null;
  const rest = key.slice(head.length);
  if (prefix === 'block') {
    const mat = MAT_ZH[rest];
    return mat ? `${mat}块` : null;
  }
  for (const shape of PREFIXES) {
    if (!rest.startsWith(shape + '_')) continue;
    const mat = rest.slice(shape.length + 1);
    const matZh = MAT_ZH[mat];
    if (!matZh) return null;
    return SHAPE_ZH[shape].replace('%s', matZh);
  }
  return null;
}

const changes = [];
function applyLang(file, overrides) {
  const json = JSON.parse(fs.readFileSync(file, 'utf8'));
  let translated = 0;
  for (const key of Object.keys(json)) {
    const value = translateKey(key, 'block') ?? translateKey(key, 'item');
    if (value === null) continue;
    if (json[key] !== value) {
      changes.push([path.relative(ROOT, file), key, json[key], value]);
      json[key] = value;
      translated++;
    }
  }
  for (const [key, value] of Object.entries(overrides)) {
    if (!(key in json) || json[key] === value) continue;
    changes.push([path.relative(ROOT, file), key, json[key], value]);
    json[key] = value;
  }
  fs.writeFileSync(file, JSON.stringify(json, null, 2) + '\n');
  return translated;
}

let translated = applyLang(RES_LANG + '/zh_cn.json', {
  'item.hbm1201resource.dust': '灰尘',
  'item.hbm1201resource.powder_ash_misc': '灰烬',
  'item.hbm1201resource.capacitor_tantalum': '钽电容组',
  // Legacy material items that are not part of MaterialData shapes.
  'item.hbm1201resource.ingot_tungsten_carbide': '碳化钨锭',
  'item.hbm1201resource.ingot_tetraneutronium': '四中子素锭',
  'item.hbm1201resource.nugget_tetraneutronium': '四中子素粒',
  // T4: "Mixed Plate" is a distinct item, not the material `alloy` plate. Only the Chinese
  // names collided (both 合金板); English was already distinct.
  'item.hbm1201resource.plate_mixed': '混合板',
});
translated += applyLang(MACHINE_LANG + '/zh_cn.json', {
  'block.hbm1201machine.crusher': '破碎机',
});

// English side of the tantalum pair: the battery item and the circuit component were both
// "Tantalum Capacitor". The circuit item keeps the old name; the battery becomes a pack.
{
  const file = RES_LANG + '/en_us.json';
  const json = JSON.parse(fs.readFileSync(file, 'utf8'));
  const key = 'item.hbm1201resource.capacitor_tantalum';
  if (json[key] !== 'Tantalum Capacitor Pack') {
    changes.push([path.relative(ROOT, file), key, json[key], 'Tantalum Capacitor Pack']);
    json[key] = 'Tantalum Capacitor Pack';
    fs.writeFileSync(file, JSON.stringify(json, null, 2) + '\n');
  }
}

for (const [file, key, from, to] of changes) {
  console.log(`${file}\t${key}\t${from} -> ${to}`);
}
console.log(`material names translated: ${translated}`);
console.log(`total value changes: ${changes.length}`);
