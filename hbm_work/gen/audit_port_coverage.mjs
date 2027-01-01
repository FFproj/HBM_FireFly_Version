#!/usr/bin/env node
// Port-overlay coverage: classifies every MachineDef by what the analyzer will show.
// Run from project root: node hbm_work/gen/audit_port_coverage.mjs
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine');
const JAVA = path.join(MACH, 'src/main/java/org/ffp/hbm1201machine');
const OUT = path.join(ROOT, 'hbm_work/audit/port_coverage.tsv');
const REPORT = path.join(ROOT, '分析/99_分析仪端口覆盖.md');

const IMPLEMENTED = new Set([
  'heater_electric', 'heater_firebox', 'heater_oven', 'heater_oilburner', 'heater_heatex',
  'machine_stirling', 'machine_stirling_steel', 'machine_stirling_creative',
  'machine_wood_burner', 'furnace_iron', 'furnace_steel', 'machine_arc_furnace',
  'machine_press', 'machine_epress', 'pump_electric', 'machine_fluidtank',
  'machine_compressor', 'machine_compressor_compact',
  'machine_battery_potato', 'machine_battery', 'machine_lithium_battery',
  'machine_schrabidium_battery', 'machine_dineutronium_battery',
  'machine_vacuum_distill', 'machine_fraction_tower', 'machine_refinery',
  'machine_boiler', 'machine_industrial_boiler'
]);

// Implemented behaviours that expose an IFluidHandler (fluidTypes non-empty).
const FLUID = new Set([
  'heater_oilburner', 'heater_heatex', 'machine_fluidtank', 'pump_electric',
  'machine_compressor', 'machine_compressor_compact',
  'machine_vacuum_distill', 'machine_fraction_tower', 'machine_refinery',
  'machine_boiler', 'machine_industrial_boiler'
]);

function read(file) { return fs.readFileSync(file, 'utf8'); }

const registry = [];
for (const line of read(path.join(JAVA, 'common/init/MachineRegistry.java')).split(/\r?\n/)) {
  const m = line.match(/new MachineDef\("([^"]+)",\s*MachineRole\.(\w+)/);
  if (m) registry.push({ name: m[1], role: m[2] });
}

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

function classify(name, role) {
  if (ports.has(name)) return 'explicit';
  const implemented = IMPLEMENTED.has(name);
  if (FLUID.has(name)) return 'fluid-fallback';
  if (role !== 'PASSIVE') return implemented ? 'energy-fallback' : 'energy-fallback-skeleton';
  if (implemented) return 'none-item-heat';
  return 'none-skeleton';
}

const rows = registry.map(({ name, role }) => ({
  name, role,
  implemented: IMPLEMENTED.has(name),
  explicit: ports.has(name),
  slices: slices.has(name),
  fluid: FLUID.has(name),
  kind: classify(name, role)
}));

fs.mkdirSync(path.dirname(OUT), { recursive: true });
const tsv = ['name\trole\timplemented\texplicit_ports\tslices\tfluid_behavior\tanalyzer_kind'];
for (const r of rows) {
  tsv.push([r.name, r.role, r.implemented ? 1 : 0, r.explicit ? 1 : 0,
    r.slices ? 1 : 0, r.fluid ? 1 : 0, r.kind].join('\t'));
}
fs.writeFileSync(OUT, tsv.join('\n') + '\n');

const groups = new Map();
for (const r of rows) {
  if (!groups.has(r.kind)) groups.set(r.kind, []);
  groups.get(r.kind).push(r);
}
const order = ['explicit', 'fluid-fallback', 'energy-fallback', 'energy-fallback-skeleton',
  'none-item-heat', 'none-skeleton'];
const title = {
  'explicit': '显式端口（金色框 + 方向箭头）',
  'fluid-fallback': '流体回退（蓝色 master/外壳）',
  'energy-fallback': '电力回退（绿色 master/外壳）',
  'energy-fallback-skeleton': '电力回退·骨架（绿色 master）',
  'none-item-heat': '无网络端口·物品/热（灰色 master）',
  'none-skeleton': '无网络端口·骨架/装饰（灰色 master）'
};

const lines = [];
lines.push('# 99 分析仪端口覆盖（自动生成）');
lines.push('');
lines.push('> `hbm_work/gen/audit_port_coverage.mjs`；数据源 `hbm_work/audit/port_coverage.tsv`。');
lines.push('> 对应 `PortOverlayRenderer` 四类回退。');
lines.push('');
lines.push('## 1. 统计');
lines.push('');
lines.push('| 类别 | 数量 |');
lines.push('|---|---:|');
for (const kind of order) lines.push(`| ${title[kind]} | ${(groups.get(kind) || []).length} |`);
lines.push(`| 合计 | ${rows.length} |`);
lines.push('');
lines.push('## 2. 分类明细');
lines.push('');
for (const kind of order) {
  const list = groups.get(kind) || [];
  lines.push(`### ${title[kind]}（${list.length}）`);
  lines.push('');
  lines.push(list.map(r => '`' + r.name + '`').join('、') || '无');
  lines.push('');
}
lines.push('## 3. 说明');
lines.push('');
lines.push('- `explicit`：`MachinePorts` 有条目；金色框，方向来自 `MachinePortDirections`。');
lines.push('- `fluid-fallback`：有流体行为但无显式端口；蓝色 master/外壳格，master 六面箭头。');
lines.push('- `energy-fallback`：电力角色但无显式端口；绿色 master/外壳格。');
lines.push('- `none-item-heat`：纯物品/热机器（铁炉/钢炉/冲压）；灰色 master，HUD 提示无网络端口。');
lines.push('- `none-skeleton`：未实现且 PASSIVE 的骨架/装饰；灰色 master。');
lines.push('- 视觉验收仍需用户手持分析仪进世界看；本轮只保证代码/覆盖分类。');
lines.push('');

fs.writeFileSync(REPORT, lines.join('\n'));
console.log(`TSV: ${OUT}`);
console.log(`Report: ${REPORT}`);
for (const kind of order) console.log(`${kind}: ${(groups.get(kind) || []).length}`);
