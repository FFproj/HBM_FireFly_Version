// audit_fluid_ports.mjs — source-level audit of fluid ports, roles and multi-fluid handlers.
// Run: node hbm_work/gen/audit_fluid_ports.mjs
// Output: hbm_work/audit/fluid_ports.tsv + hbm_work/audit/fluid_ports_report.txt
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine');
// Behaviours live in the machine module and (since the module merge) in the nuclear content
// package; scan both so reactor/other nuclear machines are not reported as NO_BEHAVIOR.
const BEHAVIOR_DIRS = [
  path.join(MACH, 'common/machine/behavior'),
  path.join(MACH, '../hbm1201nuclear/common/machine'),
];
const PORTS_JAVA = path.join(MACH, 'common/init/MachinePorts.java');
const TYPES_JAVA = path.join(MACH, 'common/init/MachinePortTypes.java');
const COVERAGE = path.join(ROOT, 'hbm_work/audit/machine_coverage.tsv');
const OUT_TSV = path.join(ROOT, 'hbm_work/audit/fluid_ports.tsv');
const OUT_REPORT = path.join(ROOT, 'hbm_work/audit/fluid_ports_report.txt');

const read = (f) => fs.readFileSync(f, 'utf8');
const implemented = new Set();
for (const line of read(COVERAGE).split(/\r?\n/).slice(1)) {
  const c = line.split('\t');
  if (c[0] && c[2] === 'IMPLEMENTED') implemented.add(c[0]);
}

// --- ports ------------------------------------------------------------------------------------
const portCount = new Map();
for (const m of read(PORTS_JAVA).matchAll(/m\.put\("([^"]+)",\s*List\.of\(([\s\S]*?)\)\);/g)) {
  portCount.set(m[1], [...m[2].matchAll(/new BlockPos\(/g)].length);
}
const fluidPortCount = new Map();
for (const m of read(TYPES_JAVA).matchAll(/c_(\w+)\.put\(new BlockPos\([^)]*\),\s*MachinePortType\.(\w+)\);?/g)) {
  if (m[2] !== 'FLUID' && m[2] !== 'BOTH') continue;
  fluidPortCount.set(m[1], (fluidPortCount.get(m[1]) || 0) + 1);
}

// --- behaviors --------------------------------------------------------------------------------
const behaviorByClass = new Map();
for (const dir of BEHAVIOR_DIRS) {
  if (!fs.existsSync(dir)) continue;
  for (const file of fs.readdirSync(dir).filter((n) => n.endsWith('.java'))) {
  const src = read(path.join(dir, file));
  const cls = (src.match(/public\s+(?:final\s+)?class\s+(\w+)/) || [])[1];
  if (!cls) continue;
  const sup = (src.match(/class\s+\w+\s+extends\s+(\w+)/) || [])[1] || null;
  const ids = new Set();
  for (const m of src.matchAll(/"([a-z0-9_]+)"/g)) {
    if (implemented.has(m[1])) ids.add(m[1]);
  }
  const tankModes = [...src.matchAll(/new\s+HbmFluidTank\([\s\S]*?HbmFluidTank\.Mode\.(INPUT|OUTPUT|BOTH)/g)]
    .map((m) => m[1]);
  const tankFluids = [...src.matchAll(/new\s+HbmFluidTank\(\s*([^,]+),/g)]
    .map((m) => m[1].trim())
    .filter((v) => v.includes('fluid("') || v.includes('Fluids.') || v === 'null');
  const flags = {
    role: /fluidPortRole\s*\(/.test(src),
    portFluids: /fluidTypesForPort\s*\(/.test(src),
    portConfig: /new\s+FluidPortConfig\(\)/.test(src),
    sideMode: /fluidSideMode\s*\(/.test(src),
    handlerForPort: /fluidHandlerForPort\s*\(/.test(src),
    customHandler: /implements\s+[^{]*\b(IFluidHandler|HbmFluidStorage)\b/.test(src),
    multiFluid: /fluidTypes\s*\(/.test(src) && /List\.of\([^)]*,[^)]*\)/.test(src),
  };
  behaviorByClass.set(cls, { cls, file, sup, ids: [...ids], tankModes, tankFluids, flags });
  }
}

function merged(cls, seen = new Set()) {
  const b = behaviorByClass.get(cls);
  if (!b || seen.has(cls)) return null;
  seen.add(cls);
  const sup = b.sup ? merged(b.sup, seen) : null;
  return {
    ...b,
    flags: {
      role: b.flags.role || !!sup?.flags.role,
      portFluids: b.flags.portFluids || !!sup?.flags.portFluids,
      portConfig: b.flags.portConfig || !!sup?.flags.portConfig,
      sideMode: b.flags.sideMode || !!sup?.flags.sideMode,
      handlerForPort: b.flags.handlerForPort || !!sup?.flags.handlerForPort,
      customHandler: b.flags.customHandler || !!sup?.flags.customHandler,
      multiFluid: b.flags.multiFluid || !!sup?.flags.multiFluid
        || ([...new Set([...(b.tankModes||[]), ...(sup?.tankModes||[])])].includes('INPUT')
          && [...new Set([...(b.tankModes||[]), ...(sup?.tankModes||[])])].includes('OUTPUT')),
    },
    tankModes: [...new Set([...(b.tankModes || []), ...(sup?.tankModes || [])])],
    tankFluids: [...new Set([...(b.tankFluids || []), ...(sup?.tankFluids || [])])],
    ids: [...new Set([...(b.ids || []), ...(sup?.ids || [])])],
  };
}
const largeTurbine = merged('LargeTurbineBehavior');
if (largeTurbine) largeTurbine.ids.push('machine_turbine');
const behaviors = [...behaviorByClass.keys()].map((c) => merged(c)).filter(Boolean);
const lt = behaviors.find((b) => b.cls === 'LargeTurbineBehavior');
if (lt && !lt.ids.includes('machine_turbine')) lt.ids.push('machine_turbine');

const byMachine = new Map();
for (const b of behaviors) {
  for (const id of b.ids) {
    if (!byMachine.has(id)) byMachine.set(id, []);
    byMachine.get(id).push(b);
  }
}

// --- rows -------------------------------------------------------------------------------------
// 分析/215 S5 allowlist: machines whose port direction follows a runtime mode/tank state. Their
// roles are declared explicitly in the behaviours; the audit keeps DYNAMIC_EXCEPTION as an
// allowlisted remark instead of a failure.
const DYNAMIC_ALLOWLIST = new Set(['machine_bat9000', 'machine_orbus', 'machine_drain',
  'machine_turbofan']);
const isDynamic = (id) => id.startsWith('barrel_') || DYNAMIC_ALLOWLIST.has(id);

const rows = [['machine', 'status', 'ports', 'fluid_ports', 'behavior', 'tank_modes',
  'multi_fluid', 'role', 'port_fluids', 'port_config', 'custom_handler', 'risk'].join('\t')];
const risks = [];
const allowed = [];
for (const id of [...implemented].sort()) {
  const b = (byMachine.get(id) || [])[0];
  const ports = portCount.get(id) || 0;
  const declaredFluidPorts = fluidPortCount.get(id) || 0;
  const fports = declaredFluidPorts > 0 ? declaredFluidPorts
    : (b && b.tankModes.length > 0 ? ports : 0);
  const tankModes = b ? [...new Set(b.tankModes)].join(',') : '';
  const flags = b ? b.flags : { role: false, portFluids: false, portConfig: false,
    customHandler: false, multiFluid: false };
  const risk = [];
  const dynamic = isDynamic(id);
  if (fports > 0 && !flags.role && !flags.portConfig && !dynamic) risk.push('NO_ROLE');
  if (fports > 0 && flags.customHandler && !flags.role && !dynamic) risk.push('CUSTOM_NO_ROLE');
  if (fports > 0 && flags.multiFluid && !flags.portFluids) risk.push('MULTI_NO_PORT_FLUID');
  if (fports > 0 && flags.multiFluid && flags.portConfig && !flags.portFluids) {
    risk.push('PORT_CONFIG_NO_PORT_FLUID');
  }
  if (fports > 0 && !b) risk.push('NO_BEHAVIOR');
  const real = risk.slice();
  if (dynamic) {
    // Allowed only when nothing else is wrong with the machine.
    if (real.length === 0) allowed.push({ id, b: b?.cls ?? '' });
    else risk.push('DYNAMIC_EXCEPTION');
  }
  rows.push([id, 'IMPLEMENTED', ports, fports, b ? b.cls : '', tankModes,
    flags.multiFluid ? 'yes' : 'no', flags.role ? 'yes' : 'no',
    flags.portFluids ? 'yes' : 'no', flags.portConfig ? 'yes' : 'no',
    flags.customHandler ? 'yes' : 'no', real.join(',') || 'OK'].join('\t'));
  if (risk.length) risks.push({ id, risk, b: b?.cls ?? '' });
}
fs.writeFileSync(OUT_TSV, rows.join('\n') + '\n');

const lines = [];
lines.push('# 流体端口/角色审计（分析/214）');
lines.push(`已实现机器：${implemented.size}`);
lines.push(`带流体端口：${rows.slice(1).filter((r) => +(r.split('\t')[3] || 0) > 0).length}`);
lines.push(`有显式 fluidPortRole：${rows.slice(1).filter((r) => r.split('\t')[7] === 'yes').length}`);
lines.push(`有 per-port fluidTypesForPort：${rows.slice(1).filter((r) => r.split('\t')[8] === 'yes').length}`);
lines.push(`使用 FluidPortConfig：${rows.slice(1).filter((r) => r.split('\t')[9] === 'yes').length}`);
lines.push(`自定义复合 handler：${rows.slice(1).filter((r) => r.split('\t')[10] === 'yes').length}`);
lines.push('');
lines.push(`风险机器：${risks.length}`);
for (const r of risks) lines.push(`  ${r.id}\t${r.b}\t${r.risk.join(',')}`);
lines.push('');
lines.push(`允许例外（DYNAMIC_EXCEPTION，分析/215 S5 名单）：${allowed.length}`);
for (const a of allowed) lines.push(`  ${a.id}\t${a.b}`);
lines.push('');
lines.push('说明：');
lines.push('- NO_ROLE：没有 fluidPortRole 覆盖，网络按 handler 推导/回退探测。');
lines.push('- CUSTOM_NO_ROLE：自定义复合 handler 且无显式角色，可能被当成双向端点。');
lines.push('- MULTI_NO_PORT_FLUID：多流体机器未按端口拆分流体，两种流体图可能共享终端。');
lines.push('- PORT_CONFIG_NO_PORT_FLUID：有每面配置，但未按端口声明流体。');
lines.push('- DYNAMIC_EXCEPTION：桶/BAT9000/Orbus/排水机/涡轮喷气机按运行模式决定方向，');
lines.push('  已显式声明动态角色；仅在名单内且无其它问题时算“允许例外”。');
lines.push(`risk=${risks.length} allowed=${allowed.length}`);
fs.writeFileSync(OUT_REPORT, lines.join('\n') + '\n');
console.log(lines.join('\n'));
// FAIL semantics for the coming gate hookup (215 S6): any real risk fails.
process.exitCode = risks.length === 0 ? 0 : 1;
