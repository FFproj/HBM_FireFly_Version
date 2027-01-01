#!/usr/bin/env node
// Machine coverage snapshot: registry vs registered behaviours, menus, ports, slices, models.
// Run from project root: node hbm_work/gen/audit_machine_coverage.mjs
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine');
const JAVA = path.join(MACH, 'src/main/java/org/ffp/hbm1201machine');
const RES = path.join(MACH, 'src/main/resources/assets/hbm1201machine');
const OUT = path.join(ROOT, 'hbm_work/audit/machine_coverage.tsv');
const REPORT = path.join(ROOT, '分析/98_机械覆盖统计.md');

// Registered behaviours (CommonSetupEvents): unique machine ids, grouped for the report.
const IMPLEMENTED = {
  machine_zirnox: '核能/反应堆',
  machine_zirnox_destroyed: '核能/反应堆（熔毁残骸）',
  heater_electric: '加热器',
  heater_firebox: '加热器',
  heater_oven: '加热器',
  heater_oilburner: '加热器',
  heater_heatex: '加热器',
  machine_stirling: '斯特林/发电',
  machine_stirling_steel: '斯特林/发电',
  machine_stirling_creative: '斯特林/发电（创造）',
  machine_wood_burner: '发电',
  furnace_iron: '炉',
  furnace_steel: '炉',
  machine_arc_furnace: '炉',
  machine_press: '冲压',
  machine_epress: '冲压',
  pump_electric: '泵',
  pump_steam: '泵',
  machine_solar_boiler: '锅炉/蒸汽',
  solar_mirror: '锅炉/蒸汽',
  machine_chungus: '锅炉/蒸汽',
  machine_hephaestus: '锅炉/蒸汽',
  machine_intake: '压缩机',
  machine_turbofan: '发电',
  barrel_plastic: '桶/容器',
  barrel_corroded: '桶/容器',
  barrel_iron: '桶/容器',
  barrel_steel: '桶/容器',
  barrel_tcalloy: '桶/容器',
  barrel_antimatter: '桶/容器',
  machine_bat9000: '桶/容器',
  machine_orbus: '桶/容器',
  machine_fluidtank: '储罐',
  machine_compressor: '压缩机',
  machine_compressor_compact: '压缩机',
  machine_battery_potato: '电池',
  machine_battery: '电池',
  machine_lithium_battery: '电池',
  machine_schrabidium_battery: '电池',
  machine_dineutronium_battery: '电池',
  machine_vacuum_distill: '石油加工',
  machine_fraction_tower: '石油加工',
  machine_refinery: '石油加工',
  machine_catalytic_cracker: '石油加工',
  machine_catalytic_reformer: '石油加工',
  machine_coker: '石油加工',
  machine_electrolyser: '石油加工',
  machine_hydrotreater: '石油加工',
  machine_liquefactor: '石油加工',
  machine_solidifier: '石油加工',
  machine_mixer: '石油加工',
  machine_condenser: '石油加工',
  machine_condenser_powered: '石油加工',
  machine_chemical_plant: '石油加工',
  machine_chemical_factory: '石油加工',
  machine_steam_engine: '锅炉/蒸汽',
  machine_diesel: '发电',
  machine_combustion_engine: '发电',
  machine_large_turbine: '锅炉/蒸汽',
  machine_industrial_turbine: '锅炉/蒸汽',
  machine_turbine: '锅炉/蒸汽',
  machine_turbinegas: '发电',
  machine_boiler: '锅炉/蒸汽',
  machine_industrial_boiler: '锅炉/蒸汽',
  // Rail family: implemented as vanilla-rail blocks (no MachineBehavior), registered in
  // ModBlocks.RAILS instead of the machine map.
  rail_wood: '铁轨',
  rail_narrow: '铁轨',
  rail_highspeed: '铁轨',
  rail_booster: '铁轨'
};

function read(file) { return fs.readFileSync(file, 'utf8'); }

const registry = [];
for (const line of read(path.join(JAVA, 'common/init/MachineRegistry.java')).split(/\r?\n/)) {
  const m = line.match(/new MachineDef\("([^"]+)",\s*MachineRole\.(\w+)/);
  if (m) registry.push({ name: m[1], role: m[2] });
}

/**
 * Machines whose behaviour opens a menu, derived from the sources instead of a hand-kept list:
 * read every behaviour's machine-id constants and whether it (or a superclass) implements
 * hasMenu() { return true; }, then follow the MachineBehaviors.register(...) calls in
 * CommonSetupEvents, including the `for (String id : SomeBehavior.IDS)` loops.
 */
const MENU_MACHINES = (() => {
  const behaviorDir = path.join(JAVA, 'common/machine/behavior');
  const constants = new Map();
  const idLists = new Map();
  const hasMenu = new Set();
  const superclass = new Map();
  for (const file of fs.readdirSync(behaviorDir).filter((f) => f.endsWith('.java'))) {
    const cls = file.replace(/\.java$/, '');
    const text = read(path.join(behaviorDir, file));
    const ids = {};
    for (const m of text.matchAll(/static final String (\w+) = "([a-z0-9_]+)"/g)) ids[m[1]] = m[2];
    constants.set(cls, ids);
    // Array/map id constants used by the register loops (MACHINES, CAPACITIES, ...).
    const lists = {};
    for (const m of text.matchAll(/static final [\w<>, .]+ (\w+) = (?:java\.util\.)?(?:Map|List)\.of\(([\s\S]*?)\);/g)) {
      lists[m[1]] = [...m[2].matchAll(/"([a-z0-9_]+)"/g)].map((x) => x[1]);
    }
    idLists.set(cls, lists);
    const at = text.indexOf('hasMenu');
    if (at >= 0 && text.slice(at, at + 200).includes('return true')) hasMenu.add(cls);
    const ext = /class\s+\w+[^{]*?extends\s+(\w+)/.exec(text);
    if (ext) superclass.set(cls, ext[1]);
  }

  const menuOf = (cls) => {
    let current = cls;
    for (let depth = 0; current && depth < 10; depth++) {
      if (hasMenu.has(current)) return true;
      current = superclass.get(current);
    }
    return false;
  };

  const result = new Set();
  const setup = read(path.join(JAVA, 'common/event/CommonSetupEvents.java'));
  for (const m of setup.matchAll(/MachineBehaviors\.register\(\s*(\w+)\.(\w+)/g)) {
    if (!menuOf(m[1])) continue;
    const id = constants.get(m[1])?.[m[2]];
    if (id) result.add(id);
  }
  // Literal ids: MachineBehaviors.register("machine_x", () -> new SomeBehavior(...))
  for (const m of setup.matchAll(/MachineBehaviors\.register\(\s*"([a-z0-9_]+)"([\s\S]{0,120}?)\);/g)) {
    const cls = /new\s+(\w+Behavior)/.exec(m[2])?.[1];
    if (cls && menuOf(cls)) result.add(m[1]);
  }
  // Loops: for (String id : SomeBehavior.IDS) { MachineBehaviors.register(id, ...SomeBehavior...); }
  for (const m of setup.matchAll(/for \(String id : (\w+)\.(\w+)/g)) {
    if (!menuOf(m[1])) continue;
    for (const id of idLists.get(m[1])?.[m[2]] ?? []) result.add(id);
  }
  return result;
})();

const ports = new Set();
for (const line of read(path.join(JAVA, 'common/init/MachinePorts.java')).split(/\r?\n/)) {
  const m = line.match(/m\.put\("([^"]+)"/);
  if (m) ports.add(m[1]);
}

const slices = new Set();
for (const line of read(path.join(JAVA, 'common/init/SliceManifests.java')).split(/\r?\n/)) {
  const m = line.match(/cells\.put\("([^"]+)"/);
  if (m) slices.add(m[1]);
}

const hasObj = (name) => fs.existsSync(path.join(RES, 'models/machines', `${name}.obj`)) ||
  fs.existsSync(path.join(RES, 'models/block', `${name}.json`));

function category(name) {
  if (IMPLEMENTED[name]) return IMPLEMENTED[name];
  if (name.startsWith('foundry_')) return '铸造';
  if (name.startsWith('barrel_')) return '桶/容器';
  if (name.startsWith('capacitor_')) return '电容/储能';
  if (name.startsWith('rail_')) return '铁轨';
  if (name.startsWith('soyuz_')) return '太空';
  if (name.startsWith('chimney_') || name === 'fraction_spacer') return '装饰/结构';
  if (/refinery|hydrotreater|catalytic|coker|pyrooven|liquefactor|solidifier|chemical|mixer|electrolyser|crucible|sawmill|shredder|difurnace|funnel|intake|microwave|assembly|autocrafter|arc_welder|conveyor_press|condenser/.test(name)) return '石油/化工/加工';
  if (/boiler|turbine|generator|engine|combustion|solar|steam|chungus|hephaestus|fensu|bat9000|orbus|diesel|turbofan/.test(name)) return '发电/锅炉/涡轮';
  if (/excavator|mining_laser|ore_slopper|pumpjack|fracking|well|drain|flare|ashpit|precass/.test(name)) return '采矿/资源';
  if (/charger|field_disturber|forcefield|radar|satlinker|broadcaster|radiorec|radiobox|teleanchor|struct|fan|detector/.test(name)) return '电力/网络/雷达';
  return '其他';
}

/**
 * Behaviour registrations, derived the same way as MENU_MACHINES: a machine counts as implemented
 * when CommonSetupEvents registers a behaviour for it (constant, literal id or id-list loop).
 */
const REGISTERED = (() => {
  const behaviorDir = path.join(JAVA, 'common/machine/behavior');
  const constants = new Map();
  const idLists = new Map();
  for (const file of fs.readdirSync(behaviorDir).filter((f) => f.endsWith('.java'))) {
    const cls = file.replace(/\.java$/, '');
    const text = read(path.join(behaviorDir, file));
    const ids = {};
    for (const m of text.matchAll(/static final String (\w+) = "([a-z0-9_]+)"/g)) ids[m[1]] = m[2];
    constants.set(cls, ids);
    const lists = {};
    for (const m of text.matchAll(/static final [\w<>, .]+ (\w+) = (?:java\.util\.)?(?:Map|List)\.of\(([\s\S]*?)\);/g)) {
      lists[m[1]] = [...m[2].matchAll(/"([a-z0-9_]+)"/g)].map((x) => x[1]);
    }
    idLists.set(cls, lists);
  }
  const result = new Set();
  const setup = read(path.join(JAVA, 'common/event/CommonSetupEvents.java'));
  for (const m of setup.matchAll(/MachineBehaviors\.register\(\s*(\w+)\.(\w+)/g)) {
    const id = constants.get(m[1])?.[m[2]];
    if (id) result.add(id);
  }
  for (const m of setup.matchAll(/MachineBehaviors\.register\(\s*"([a-z0-9_]+)"/g)) result.add(m[1]);
  for (const m of setup.matchAll(/for \(String id : (\w+)\.(\w+)/g)) {
    for (const id of idLists.get(m[1])?.[m[2]] ?? []) result.add(id);
  }
  return result;
})();

const rows = [];
for (const { name, role } of registry) {
  rows.push({
    name, role,
    implemented: REGISTERED.has(name) || !!IMPLEMENTED[name],
    family: IMPLEMENTED[name] || category(name),
    menu: MENU_MACHINES.has(name),
    ports: ports.has(name),
    slices: slices.has(name),
    model: hasObj(name)
  });
}

const implemented = rows.filter(r => r.implemented);
const skeleton = rows.filter(r => !r.implemented);
const byFamily = new Map();
for (const r of implemented) {
  if (!byFamily.has(r.family)) byFamily.set(r.family, []);
  byFamily.get(r.family).push(r);
}
const byCategory = new Map();
for (const r of skeleton) {
  if (!byCategory.has(r.family)) byCategory.set(r.family, []);
  byCategory.get(r.family).push(r);
}

fs.mkdirSync(path.dirname(OUT), { recursive: true });
const tsv = ['name\trole\tstatus\tfamily\tmenu\tports\tslices\tmodel'];
for (const r of rows) {
  tsv.push([r.name, r.role, r.implemented ? 'IMPLEMENTED' : 'SKELETON', r.family,
    r.menu ? 1 : 0, r.ports ? 1 : 0, r.slices ? 1 : 0, r.model ? 1 : 0].join('\t'));
}
fs.writeFileSync(OUT, tsv.join('\n') + '\n');

const lines = [];
lines.push('# 98 机械覆盖统计（自动生成）');
lines.push('');
lines.push('> `hbm_work/gen/audit_machine_coverage.mjs`；数据源 `hbm_work/audit/machine_coverage.tsv`。');
lines.push(`> 生成时间：${new Date().toISOString().slice(0, 10)}。`);
lines.push('');
lines.push('## 1. 总数');
lines.push('');
lines.push(`- 注册机器：**${rows.length}**`);
lines.push(`- 已注册 Behavior：**${implemented.length}**（${(implemented.length / rows.length * 100).toFixed(1)}%）`);
lines.push(`- 未实现骨架：**${skeleton.length}**（${(skeleton.length / rows.length * 100).toFixed(1)}%）`);
lines.push(`- 有 Menu：**${rows.filter(r => r.menu).length}**；有显式端口：**${rows.filter(r => r.ports).length}**；有切片：**${rows.filter(r => r.slices).length}**`);
lines.push('');
lines.push('## 2. 已实现机器（Behavior 已注册）');
lines.push('');
lines.push('| 家族 | 机器 |');
lines.push('|---|---|');
for (const [family, list] of [...byFamily.entries()].sort((a, b) => b[1].length - a[1].length)) {
  lines.push(`| ${family} | ${list.map(r => '`' + r.name + '`').join('、')} |`);
}
lines.push('');
lines.push('## 3. 未实现骨架（按类别）');
lines.push('');
for (const [family, list] of [...byCategory.entries()].sort((a, b) => b[1].length - a[1].length)) {
  lines.push(`### ${family}（${list.length}）`);
  lines.push('');
  lines.push(list.map(r => '`' + r.name + '`').join('、'));
  lines.push('');
}
lines.push('## 4. 已实现机器的覆盖面缺口');
lines.push('');
const noMenu = implemented.filter(r => !r.menu).map(r => r.name);
const noPorts = implemented.filter(r => !r.ports).map(r => r.name);
const noSlice = implemented.filter(r => !r.slices).map(r => r.name);
lines.push(`- 无 Menu：${noMenu.map(n => '`' + n + '`').join('、') || '无'}`);
lines.push(`- 无显式端口：${noPorts.map(n => '`' + n + '`').join('、') || '无'}（分析仪回退/端口配置需要覆盖）`);
lines.push(`- 无切片：${noSlice.map(n => '`' + n + '`').join('、') || '无'}`);
lines.push('');
lines.push('## 5. 缺口摘要');
lines.push('');
lines.push('- **内容机器**：石油/化工/铸造/发电/采矿/装配/大型发电/反应堆相关几乎全是骨架；已实现的是加热器、炉、冲压、电池、压缩机、真空蒸馏、分馏塔、泵、储罐、斯特林、木燃气机。');
lines.push('- **功能细节**：已实现机器仍缺动画、音效、粒子/污染、JEI、部分 GUI 控件、ROR、升级槽、输出容器、端口 I/O 配置（真空塔除外）。');
lines.push(`- **端口/分析仪**：${rows.length} 台中只有 ${rows.filter(r => r.ports).length} 台有显式端口；其余无条目机器以纯燃料/热能机器为主（\`furnace_iron/steel\`、\`machine_press\`、\`solar_mirror\`），这类机器本来就没有网络口，属预期（分析/224）。`);
lines.push('- **依赖链**：热油/HOTOIL 热锅炉、氢气、基岩矿处理、铸造/molten 材料等前置未做。');
lines.push('');
lines.push('## 6. 建议优先');
lines.push('');
lines.push('1. 端口覆盖/分析仪回退（P0，无需世界测试）');
lines.push('2. 通用端口 I/O 配置（P1）');
lines.push('3. 化工基础（chemical_plant/factory、mixer、liquefactor、solidifier、condenser）');
lines.push('4. 化工/装配/铸造等家族按旧版内容分批');
lines.push('5. 发电/锅炉/涡轮、采矿/资源、大型反应堆按依赖顺序');
lines.push('');

// Only rewrite the report when its content (apart from the generation date) changed; otherwise
// every dev gate would dirty the tracked report with a new date line.
const report = lines.join('\n');
const previous = fs.existsSync(REPORT) ? fs.readFileSync(REPORT, 'utf8') : '';
const withoutDate = (text) => text.replace(/^> 生成时间：.*$/m, '> 生成时间：<date>');
if (withoutDate(previous) !== withoutDate(report)) {
  fs.writeFileSync(REPORT, report);
}
console.log(`TSV: ${OUT}`);
console.log(`Report: ${REPORT}`);
console.log(`registry=${rows.length} implemented=${implemented.length} skeleton=${skeleton.length}`);
