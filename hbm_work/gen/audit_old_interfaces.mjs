// audit_old_interfaces.mjs — compare our machine interfaces with the old HBM definitions.
//
// Reference data:
//   - hbm_work/ports/old_port_dirs.tsv (old PortDef/getAllPorts cells + outward directions)
//   - old ISidedInventory overrides in _old-hbm-src (slot permissions; side argument ignored)
//
// Output:
//   - hbm_work/audit/old_interfaces.tsv
//   - 分析/76_老版接口位置对齐审计.md
//
// Run from the project root: node hbm_work/gen/audit_old_interfaces.mjs
import fs from 'node:fs';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const PORTS_JAVA = `${ROOT}/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachinePorts.java`;
const DIRS_JAVA = `${ROOT}/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachinePortDirections.java`;
const BEH = `${ROOT}/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior`;
const OUT_TSV = `${ROOT}/hbm_work/audit/old_interfaces.tsv`;
const REPORT = `${ROOT}/分析/76_老版接口位置对齐审计.md`;

const rows = [['check', 'machine', 'expected', 'actual', 'result'].join('\t')];
const add = (check, machine, expected, actual, ok) =>
  rows.push([check, machine, expected, actual, ok ? 'PASS' : 'FAIL'].join('\t'));

const portsJava = fs.readFileSync(PORTS_JAVA, 'utf8');
const dirsJava = fs.readFileSync(DIRS_JAVA, 'utf8');
const machineLine = (text, id) =>
  text.split(/\r?\n/).find(l => l.includes(`"${id}"`)) || '';

const portRows = new Map();
for (const line of fs.readFileSync(`${ROOT}/hbm_work/ports/old_port_dirs.tsv`, 'utf8').split(/\r?\n/).slice(1)) {
  const [id, cls, source, cells, dirs] = line.split('\t');
  if (!id) continue;
  portRows.set(id, { cls, source, cells: JSON.parse(cells || '[]'), dirs: JSON.parse(dirs || '{}') });
}

// Machines currently landed in code.
const machines = ['heater_firebox', 'pump_electric', 'machine_fluidtank',
  'machine_wood_burner', 'machine_arc_furnace', 'furnace_iron', 'furnace_steel'];

for (const id of machines) {
  const old = portRows.get(id);
  if (!old) { add('PORT-DATA', id, 'entry in old_port_dirs.tsv', 'missing', false); continue; }
  const portsLine = machineLine(portsJava, id);
  const dirsLine = machineLine(dirsJava, id);

  if (!old.cells.length) {
    const noPorts = portsLine === '';
    add('PORT-NONE', id, 'old had no network ports', noPorts ? 'no MachinePorts entry' : 'unexpected entry', noPorts);
    continue;
  }

  for (const [x, y, z] of old.cells) {
    const cell = `BlockPos(${x}, ${y}, ${z})`;
    add('PORT-CELL', id, `${x},${y},${z}`, portsLine.includes(cell) ? 'present' : 'missing',
      portsLine.includes(cell));
  }
  for (const [key, list] of Object.entries(old.dirs)) {
    const token = `${key}=`;
    const actual = dirsLine.includes(token) ? 'present' : 'missing';
    add('PORT-DIR', id, `${key}=${list.join('+')}`, actual, dirsLine.includes(token));
  }
}

// --- old ISidedInventory slot semantics (side argument ignored) -------------------------------
function bodyOf(file, signature) {
  const s = fs.readFileSync(`${BEH}/${file}`, 'utf8');
  const i = s.indexOf(signature);
  if (i < 0) return '';
  // End at the method's own closing brace (methods are indented by four spaces).
  const j = s.indexOf('\n    }', i);
  return j < 0 ? s.slice(i) : s.slice(i, j);
}
const sided = {
  'furnace_iron': {
    file: 'FurnaceIronBehavior.java', sig: 'private SidedItemHandler buildSided()',
    expects: ['insertAllSides(INPUT, FUEL_A, FUEL_B)', 'extractAllSides(OUTPUT)'],
    absent: ['UPGRADE'], ref: 'TileEntityFurnaceIron#getAccessibleSlotsFromSide [0,1,2,3]'
  },
  'furnace_steel': {
    file: 'FurnaceSteelBehavior.java', sig: 'private SidedItemHandler buildSided()',
    expects: ['insertAllSides(0, 1, 2)', 'extractAllSides(3, 4, 5)'], absent: [],
    ref: 'TileEntityFurnaceSteel#getAccessibleSlotsFromSide [0..5]'
  },
  'heater_firebox': {
    file: 'HeaterFireboxBehavior.java', sig: 'private SidedItemHandler buildSided()',
    expects: ['insertAllSides(0, 1)'], absent: ['extractAllSides'],
    ref: 'TileEntityFireboxBase#getAccessibleSlotsFromSide [0,1], canExtract=false'
  },
  'machine_wood_burner': {
    file: 'WoodBurnerBehavior.java', sig: 'private SidedItemHandler buildSided()',
    expects: ['insertAllSides(FUEL)', 'extractAllSides(ASH_OUT)'], absent: ['BATTERY'],
    ref: 'TileEntityMachineWoodBurner#getAccessibleSlotsFromSide [0,1]'
  },
  'machine_arc_furnace': {
    file: 'ArcFurnaceBehavior.java', sig: 'private SidedItemHandler buildSided()',
    expects: ['insertRange(side, INPUT_START', 'extractRange(side, OUTPUT_START'],
    absent: ['BATTERY', 'UPGRADE'],
    ref: 'TileEntityMachineArcFurnaceLarge#getAccessibleSlotsFromSide [0-2,5-29]'
  }
};
for (const [id, spec] of Object.entries(sided)) {
  const body = bodyOf(spec.file, spec.sig).replace(/\s+/g, ' ');
  for (const exp of spec.expects) {
    add('ITEM-SLOTS', id, exp, body.includes(exp) ? 'present' : 'missing', body.includes(exp));
  }
  for (const bad of spec.absent) {
    add('ITEM-NO-ACCESS', id, bad, body.includes(bad) ? 'exposed' : 'not exposed', !body.includes(bad));
  }
}

// --- shell-cell item access (old dummy inventory proxy) --------------------------------------
{
  const part = fs.readFileSync(`${ROOT}/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/capability/PartCapabilityProvider.java`, 'utf8');
  const generic = fs.readFileSync(`${ROOT}/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core/common/blockentity/MachinePartBlockEntity.java`, 'utf8');
  const proxy = fs.readFileSync(`${ROOT}/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachineProxyInventory.java`, 'utf8');
  add('SHELL-ITEM-SLICED', '*', 'item gate uses MachineProxyInventory', part.includes('MachineProxyInventory.onAllCells') ? 'gated' : 'ungated', part.includes('MachineProxyInventory.onAllCells'));
  add('SHELL-ITEM-GENERIC', '*', 'item capability on generic parts', generic.includes('ForgeCapabilities.ITEM_HANDLER') ? 'delegated' : 'missing', generic.includes('ForgeCapabilities.ITEM_HANDLER'));
  for (const id of ['furnace_iron', 'furnace_steel', 'heater_firebox', 'machine_wood_burner']) {
    add('PROXY-ALL-CELLS', id, 'inventory proxy on all dummy cells', proxy.includes(`"${id}"`) ? 'listed' : 'missing', proxy.includes(`"${id}"`));
  }
  for (const id of ['machine_arc_furnace', 'machine_fluidtank', 'pump_electric']) {
    add('PROXY-PORT-ONLY', id, 'inventory proxy only on port cells', proxy.includes(`"${id}"`) ? 'wrongly listed' : 'not listed', !proxy.includes(`"${id}"`));
  }
}

// --- build / smoke evidence ------------------------------------------------------------------
const LOG = `${ROOT}/hbm_work/logs/n0`;
for (const log of ['interface2-core-compile.log', 'interface2-core-publish.log',
  'interface2-machine-compile.log', 'interface2-machine-publish.log',
  'interface2-nuclear-compile.log', 'interface2-client-smoke.log']) {
  const p = `${LOG}/${log}`;
  add('LOG', log, 'BUILD SUCCESSFUL', fs.existsSync(p) && fs.readFileSync(p, 'utf8').includes('BUILD SUCCESSFUL') ? 'BUILD SUCCESSFUL' : 'missing', fs.existsSync(p) && fs.readFileSync(p, 'utf8').includes('BUILD SUCCESSFUL'));
}
{
  const p = `${LOG}/interface2-server-smoke.log`;
  const ok = fs.existsSync(p) && fs.readFileSync(p, 'utf8').includes('Done (');
  add('LOG', 'interface2-server-smoke.log', 'Done (startup)', ok ? 'Done' : 'missing', ok);
  const cp = `${LOG}/interface2-client-smoke.log`;
  const text = fs.existsSync(cp) ? fs.readFileSync(cp, 'utf8') : '';
  const missing = (text.match(/missing texture|unable to load model.*hbm1201resource/gi) || []).length;
  add('ASSETS', 'interface2-client-smoke.log', 'resource_missing=0', `resource_missing=${missing}`, missing === 0);
}

fs.mkdirSync(`${ROOT}/hbm_work/audit`, { recursive: true });
fs.writeFileSync(OUT_TSV, rows.join('\n') + '\n');

const failures = rows.slice(1).filter(r => r.endsWith('\tFAIL')).length;
const report = [];
report.push('# 76 老版接口位置对齐审计（自动生成）');
report.push('');
report.push('> `hbm_work/gen/audit_old_interfaces.mjs`；数据源 `hbm_work/audit/old_interfaces.tsv`。');
report.push('> 参考：`_old-hbm-src` 的 `PortDef`/`getAllPorts` 与 `ISidedInventory#getAccessibleSlotsFromSide`。');
report.push('');
report.push('| 检查 | 机器 | 期望 | 实际 | 结果 |');
report.push('|---|---|---|---|---|');
for (const r of rows.slice(1)) {
  const [check, machine, expected, actual, result] = r.split('\t');
  report.push(`| ${check} | ${machine} | ${expected} | ${actual} | ${result} |`);
}
report.push('');
report.push(`失败项：**${failures}**。`);
fs.writeFileSync(REPORT, report.join('\n') + '\n');

console.log(`TSV: ${OUT_TSV}`);
console.log(`Report: ${REPORT}`);
console.log(`FAIL=${failures}`);
process.exit(failures === 0 ? 0 : 1);
