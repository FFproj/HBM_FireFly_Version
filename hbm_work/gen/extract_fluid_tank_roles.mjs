// extract_fluid_tank_roles.mjs — extract the old HBM input/output tank roles (分析/209 P0).
//
// Old HBM declares direction on the tile entity, not on the port:
//   IFluidStandardReceiverMK2#getReceivingTanks() -> INPUT tanks
//   IFluidStandardSenderMK2#getSendingTanks()     -> OUTPUT tanks
//   IFluidStandardTransceiverMK2                  -> both
// This script walks com/hbm/tileentity/**, resolves the interfaces through the superclass chain,
// parses the two methods' return expressions and maps each tile entity back to our machine ids
// (old registry id -> block class -> createNewTileEntity -> tile entity).
//
// Output:
//   hbm_work/gen/old_fluid_tank_roles.tsv          machine / role / tanks / source / note
//   hbm_work/gen/old_fluid_tank_roles_report.txt   coverage report
//
// Run from the project root: node hbm_work/gen/extract_fluid_tank_roles.mjs
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const OLD_SRC = path.join(ROOT, '_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java');
const HBM_SRC = path.join(OLD_SRC, 'com/hbm');
// old_machines.tsv / machines_final.tsv are the legacy tables used by the other extractors.
const OLD_WORK = 'C:/Users/Administrator/hbm_work/gen';
const OUT_TSV = path.join(ROOT, 'hbm_work/gen/old_fluid_tank_roles.tsv');
const OUT_REPORT = path.join(ROOT, 'hbm_work/gen/old_fluid_tank_roles_report.txt');
const COVERAGE = path.join(ROOT, 'hbm_work/audit/machine_coverage.tsv');

const read = (f) => fs.readFileSync(f, 'utf8');
const walk = (d, out = []) => {
  for (const e of fs.readdirSync(d, { withFileTypes: true })) {
    const p = path.join(d, e.name);
    if (e.isDirectory()) walk(p, out);
    else if (e.name.endsWith('.java')) out.push(p);
  }
  return out;
};

const ROLE_FILES = [
  'IFluidStandardReceiverMK2.java',
  'IFluidStandardSenderMK2.java',
  'IFluidStandardTransceiverMK2.java',
];
const ROLE_NAMES = new Set(ROLE_FILES.map((f) => f.replace(/\.java$/, '')));

// ---- class index ----------------------------------------------------------------------------
/** Strip // and block comments, preserving string literals well enough for our patterns. */
function stripComments(src) {
  let out = '';
  let i = 0;
  while (i < src.length) {
    const c = src[i];
    if (c === '"' || c === "'") {
      const q = c;
      out += c;
      i++;
      while (i < src.length) {
        out += src[i];
        if (src[i] === '\\') { out += src[i + 1] ?? ''; i += 2; continue; }
        if (src[i] === q) { i++; break; }
        i++;
      }
      continue;
    }
    if (c === '/' && src[i + 1] === '/') {
      while (i < src.length && src[i] !== '\n') i++;
      continue;
    }
    if (c === '/' && src[i + 1] === '*') {
      i += 2;
      while (i < src.length && !(src[i] === '*' && src[i + 1] === '/')) i++;
      i += 2;
      continue;
    }
    out += c;
    i++;
  }
  return out;
}

/** Body of `name(...) { ... }` declared in `src`, or null. */
function methodBody(src, name) {
  const re = new RegExp(`\\b${name}\\s*\\([^)]*\\)\\s*\\{`, 'g');
  const m = re.exec(src);
  if (!m) return null;
  const open = src.indexOf('{', m.index + m[0].length - 1);
  let depth = 0;
  for (let i = open; i < src.length; i++) {
    const c = src[i];
    if (c === '{') depth++;
    else if (c === '}') {
      depth--;
      if (depth === 0) return src.slice(open + 1, i);
    }
  }
  return null;
}

const classes = new Map(); // name -> { file, superClass, interfaces:Set, methods:{}, body }
for (const f of walk(HBM_SRC)) {
  const src = stripComments(read(f));
  const decl = /(?:^|\n)\s*(?:public\s+)?(?:abstract\s+|final\s+)?class\s+(\w+)(?:\s*<[^>{}]*>)?/.exec(src);
  if (!decl) continue;
  const name = decl[1];
  // The clause terminates at the first '{' of the class body.
  const head = src.slice(decl.index, src.indexOf('{', decl.index) + 1);
  const sup = /\bextends\s+([\w.]+)/.exec(head);
  const impl = /\bimplements\s+([^{]+)/.exec(head);
  const interfaces = new Set();
  if (impl) {
    for (const part of impl[1].split(',')) {
      const n = part.trim().replace(/<.*$/, '').split('.').pop();
      if (n) interfaces.add(n);
    }
  }
  const info = classes.get(name) || { file: f, superClass: null, interfaces: new Set(), methods: {} };
  info.file = f;
  if (sup) info.superClass = sup[1].split('.').pop();
  for (const n of interfaces) info.interfaces.add(n);
  for (const method of ['getReceivingTanks', 'getSendingTanks']) {
    const body = methodBody(src, method);
    if (body !== null && !info.methods[method]) info.methods[method] = body;
  }
  classes.set(name, info);
}

/** Role interfaces implemented by a class, following the superclass chain. */
function rolesOf(name, depth = 0) {
  const info = classes.get(name);
  if (!info || depth > 12) return { input: false, output: false };
  let input = false, output = false;
  for (const i of info.interfaces) {
    if (i === 'IFluidStandardReceiverMK2') input = true;
    if (i === 'IFluidStandardSenderMK2') output = true;
    if (i === 'IFluidStandardTransceiverMK2') { input = true; output = true; }
  }
  if (!input && !output && info.superClass) {
    const sup = rolesOf(info.superClass, depth + 1);
    input = sup.input;
    output = sup.output;
  }
  return { input, output };
}

/** First class in the chain that declares the method; used to inherit implementations. */
function methodSource(name, method, depth = 0) {
  const info = classes.get(name);
  if (!info || depth > 12) return null;
  if (info.methods[method]) return { owner: name, body: info.methods[method] };
  if (info.superClass) return methodSource(info.superClass, method, depth + 1);
  return null;
}

// ---- return-expression classification --------------------------------------------------------
function classifyReturn(body) {
  const returns = [...body.matchAll(/\breturn\b([^;]*);/g)].map((m) => m[1].trim());
  if (!returns.length) return { kind: 'no_return', tokens: [], note: 'no return statement' };

  const notes = [];
  if (returns.length > 1) notes.push(`multi_return(${returns.length})`);
  const results = returns.map(classifyExpr);
  // A method whose branches disagree is only "static" when every branch is identical.
  if (results.length > 1) {
    const keys = new Set(results.map((r) => r.kind + '|' + r.tokens.join(',')));
    if (keys.size > 1) {
      return { kind: 'dynamic_branch', tokens: [], note: notes.concat('branches: ' + results.map((r) => r.kind).join('/')).join('; ') };
    }
  }
  const first = results[0];
  return { kind: first.kind, tokens: first.tokens, note: notes.concat(first.note).filter(Boolean).join('; ') };
}

function classifyExpr(expr) {
  const e = expr.replace(/\s+/g, ' ').trim();
  // new FluidTank[] { tanks[0], tank }
  const arr = /^new\s+FluidTank\s*\[\s*\]\s*\{([\s\S]*)\}$/.exec(e);
  if (arr) {
    const inner = arr[1].trim();
    if (!inner) return { kind: 'empty', tokens: [], note: 'new FluidTank[]{}' };
    const parts = [];
    let depth = 0, start = 0;
    for (let i = 0; i < inner.length; i++) {
      const c = inner[i];
      if (c === '(' || c === '[' || c === '{') depth++;
      else if (c === ')' || c === ']' || c === '}') depth--;
      else if (c === ',' && depth === 0) { parts.push(inner.slice(start, i).trim()); start = i + 1; }
    }
    parts.push(inner.slice(start).trim());
    const tokens = [];
    let unknown = 0;
    for (const p of parts) {
      let m = /^([A-Za-z_]\w*)\s*\[\s*(\d+)\s*\]$/.exec(p);
      if (m) { tokens.push(`${m[1]}[${m[2]}]`); continue; }
      m = /^([A-Za-z_]\w*)$/.exec(p);
      if (m) { tokens.push(m[1]); continue; }
      unknown++;
      tokens.push('?' + p.slice(0, 24));
    }
    const kind = unknown ? 'dynamic_element' : 'static';
    return { kind, tokens, note: unknown ? `${unknown} unresolved element(s)` : '' };
  }
  // new FluidTank[0] / new FluidTank[n]
  if (/^new\s+FluidTank\s*\[\s*(\d+)\s*\]$/.test(e)) {
    const n = Number(/\[(\d+)\]$/.exec(e)[1]);
    return { kind: n === 0 ? 'empty' : 'dynamic_alloc', tokens: [], note: e };
  }
  // bare field: `return tanks;` -> whole array (dynamic), `return tank;` -> single field
  const bare = /^([A-Za-z_]\w*)$/.exec(e);
  if (bare) {
    return { kind: 'dynamic_field', tokens: [bare[1]], note: 'returns field `' + bare[1] + '` (not a literal array)' };
  }
  if (/^get(All)?Tanks\s*\(/.test(e)) return { kind: 'dynamic_call', tokens: [], note: 'delegates to ' + e.slice(0, 40) };
  return { kind: 'dynamic_expr', tokens: [], note: 'expr: ' + e.slice(0, 60) };
}

// ---- block class -> tile entity --------------------------------------------------------------
const blockToTes = new Map();
for (const [name, info] of classes) {
  const body = methodBody(stripComments(read(info.file)), 'createNewTileEntity');
  if (body === null) continue;
  const tes = [...body.matchAll(/new\s+(TileEntity\w+)\s*\(/g)].map((m) => m[1]);
  if (tes.length) blockToTes.set(name, [...new Set(tes)].sort());
}

// ---- machine id -> block class ---------------------------------------------------------------
const idToClass = new Map();
const addId = (id, cls) => {
  if (!id || !cls) return;
  const prev = idToClass.get(id);
  if (!prev) idToClass.set(id, cls);
  else if (!prev.split(',').includes(cls)) idToClass.set(id, prev + ',' + cls);
};
if (fs.existsSync(path.join(OLD_WORK, 'old_machines.tsv'))) {
  for (const line of read(path.join(OLD_WORK, 'old_machines.tsv')).split(/\r?\n/).slice(1)) {
    const cols = line.split('\t');
    if (!cols[0] || !cols[1]) continue;
    for (const id of cols[0].split(',')) addId(id, cols[1]);
  }
} else {
  console.warn('WARN old_machines.tsv not found at ' + OLD_WORK);
}
{
  const mods = path.join(HBM_SRC, 'blocks/ModBlocks.java');
  if (fs.existsSync(mods)) {
    const s = stripComments(read(mods));
    for (const m of s.matchAll(/^\s*(?:public\s+static\s+)?(?:final\s+)?(?:Block\s+)?(\w+)\s*=\s*new\s+([A-Z]\w*)\s*\(/gm)) {
      addId(m[1], m[2]);
    }
  }
}

/** Manual additions where the block is not a plain ModBlocks field (metadata families). */
const MANUAL_ID_TO_CLASS = {
  barrel_plastic: 'BlockFluidBarrel',
  barrel_corroded: 'BlockFluidBarrel',
  barrel_steel: 'BlockFluidBarrel',
  barrel_tcalloy: 'BlockFluidBarrel',
  barrel_antimatter: 'BlockFluidBarrel',
  barrel_iron: 'BlockFluidBarrel',
};
for (const [id, cls] of Object.entries(MANUAL_ID_TO_CLASS)) addId(id, cls);

function tesForMachine(id) {
  const cls = idToClass.get(id);
  if (!cls) return { blockClass: null, tes: [], via: 'NO_CLASS' };
  for (const candidate of cls.split(',')) {
    const tes = blockToTes.get(candidate);
    if (tes && tes.length) return { blockClass: candidate, tes, via: 'BLOCK' };
  }
  // Fallback: name similarity (machine_foo -> class whose name contains foo).
  const key = id.replace(/^(machine_|old_)/, '').toLowerCase().replace(/_/g, '');
  const hits = [...classes.entries()]
    .filter(([n, i]) => /^TileEntity/.test(n) && n.toLowerCase().replace(/_/g, '').includes(key)
      && Object.keys(i.methods).length > 0)
    .map(([n]) => n);
  if (hits.length) return { blockClass: cls, tes: hits.sort(), via: 'NAME' };
  return { blockClass: cls, tes: [], via: 'NO_TE' };
}

// ---- build rows -----------------------------------------------------------------------------
const rows = [['machine', 'role', 'tanks', 'source', 'note'].join('\t')];
const uncovered = [];
const machineStats = new Map(); // machine -> { input, output, tes, via }

const machineIds = [];
if (fs.existsSync(path.join(OLD_WORK, 'machines_final.tsv'))) {
  for (const line of read(path.join(OLD_WORK, 'machines_final.tsv')).trim().split(/\r?\n/)) {
    const id = line.split('\t')[0];
    if (id && !/^(id|machine|registry_id)$/.test(id)) machineIds.push(id); // this table has no header
  }
}
const implemented = new Set();
if (fs.existsSync(COVERAGE)) {
  for (const line of read(COVERAGE).split(/\r?\n/).slice(1)) {
    const c = line.split('\t');
    if (c[0] && c[2] === 'IMPLEMENTED') implemented.add(c[0]);
  }
}

for (const id of machineIds) {
  const { blockClass, tes, via } = tesForMachine(id);
  const stat = { input: [], output: [], tes, via };
  for (const te of tes) {
    const roles = rolesOf(te);
    for (const [role, wanted, method] of [['INPUT', roles.input, 'getReceivingTanks'], ['OUTPUT', roles.output, 'getSendingTanks']]) {
      if (!wanted) continue;
      const src = methodSource(te, method);
      if (!src) {
        stat[role.toLowerCase()].push({ tanks: '', source: `${te}.${method}`, note: 'declared but no body in chain' });
        continue;
      }
      const c = classifyReturn(src.body);
      stat[role.toLowerCase()].push({
        tanks: c.tokens.join(','),
        source: `${src.owner}.${method}`,
        note: [c.kind, c.note].filter(Boolean).join('; '),
      });
    }
  }
  machineStats.set(id, stat);
  for (const role of ['INPUT', 'OUTPUT']) {
    for (const entry of stat[role.toLowerCase()]) {
      rows.push([id, role, entry.tanks, entry.source, `${via}; ${entry.note}`].join('\t'));
    }
    if (!stat[role.toLowerCase()].length && implemented.has(id)) {
      // Only report implemented machines; skeletons are expected to have no role data yet.
      uncovered.push(`${id}\t${role}\t${via === 'NO_CLASS' ? 'no old class' : `TE=${tes.join(',') || '-'}`}`);
    }
  }
}

fs.writeFileSync(OUT_TSV, rows.join('\n') + '\n');

// ---- our implemented fluid machines (behaviour scan) ---------------------------------------
const BEHAVIOR_DIR = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior');
// Behaviours that do not declare MACHINE/MACHINES (family constructed from a map/constructor arg).
const MANUAL_BEHAVIOR_IDS = {
  'BarrelBehavior.java': ['barrel_plastic', 'barrel_corroded', 'barrel_steel', 'barrel_tcalloy',
    'barrel_antimatter', 'barrel_iron'],
  'HeatBoilerBehavior.java': ['machine_boiler', 'machine_industrial_boiler'],
};
const behaviorFluidIds = new Set();
if (fs.existsSync(BEHAVIOR_DIR)) {
  for (const f of fs.readdirSync(BEHAVIOR_DIR).filter((n) => n.endsWith('.java'))) {
    const src = read(path.join(BEHAVIOR_DIR, f));
    if (!/HbmFluidTank|fluidHandler/.test(src)) continue;
    const manual = MANUAL_BEHAVIOR_IDS[f];
    if (manual) { for (const id of manual) behaviorFluidIds.add(id); continue; }
    let found = 0;
    for (const m of src.matchAll(/\b\w*MACHINE\w*\s*=\s*"([a-z0-9_]+)"/g)) { behaviorFluidIds.add(m[1]); found++; }
    for (const m of src.matchAll(/\b\w*MACHINE\w*\s*=\s*List\.of\(([^)]*)\)/g)) {
      for (const q of m[1].matchAll(/"([a-z0-9_]+)"/g)) { behaviorFluidIds.add(q[1]); found++; }
    }
    if (!found) console.warn(`WARN no MACHINE id in fluid behaviour ${f}`);
  }
}

// ---- coverage report ------------------------------------------------------------------------
const roleClassCount = [...classes.keys()].filter((n) => {
  const r = rolesOf(n);
  return r.input || r.output;
}).length;
const rowKind = (line) => {
  const note = line.split('\t')[4] || '';
  const parts = note.split('; ').map((s) => s.trim());
  return parts.find((p) => p === 'static' || p === 'empty' || p === 'no_return' || p.startsWith('dynamic_')) || '?';
};
const roleRows = rows.slice(1);
const staticRows = roleRows.filter((l) => ['static', 'empty'].includes(rowKind(l)));
const dynamicRows = roleRows.filter((l) => rowKind(l).startsWith('dynamic_'));

const implementedFluid = [...behaviorFluidIds].filter((id) => implemented.has(id)).sort();
const implementedFluidWithRoles = implementedFluid.filter((id) => {
  const s = machineStats.get(id);
  return s && (s.input.length || s.output.length);
});
const implementedFluidStatic = implementedFluidWithRoles.filter((id) => {
  const s = machineStats.get(id);
  return [...s.input, ...s.output].some((e) => /^static(;|$)/.test(e.note) || /; static(;|$)/.test(e.note));
});
const implementedFluidNoRoles = implementedFluid.filter((id) => {
  const s = machineStats.get(id);
  return !s || (!s.input.length && !s.output.length);
});
const implementedFluidSet = new Set(implementedFluid);
const uncoveredFluid = uncovered.filter((u) => implementedFluidSet.has(u.split('\t')[0]));

const lines = [];
lines.push('# 老 HBM 流体罐角色提取报告（分析/209 P0）');
lines.push(`生成时间：${new Date().toISOString()}`);
lines.push('');
lines.push(`旧 TE 类（含角色接口）：${roleClassCount}`);
lines.push(`角色行（machine×role）：${roleRows.length}`);
lines.push(`  静态可解析：${staticRows.length}`);
lines.push(`  动态/需人工：${dynamicRows.length}`);
lines.push(`  其他：${roleRows.length - staticRows.length - dynamicRows.length}`);
lines.push('');
lines.push(`已实现机器（coverage）：${implemented.size}`);
lines.push(`已实现流体机器（behavior 扫描）：${implementedFluid.length}`);
lines.push(`  其中有旧角色数据：${implementedFluidWithRoles.length}`);
lines.push(`  其中含静态罐索引：${implementedFluidStatic.length}`);
lines.push(`  无旧角色数据（需手工表/新机器）：${implementedFluidNoRoles.length}`);
if (implementedFluidNoRoles.length) {
  for (const id of implementedFluidNoRoles) lines.push(`    ${id}\t${machineStats.get(id)?.via ?? 'NO_MAPPING'}`);
}
const coverage = implementedFluid.length
  ? (100 * implementedFluidWithRoles.length / implementedFluid.length).toFixed(1) : '0.0';
lines.push(`角色数据覆盖率：${implementedFluidWithRoles.length}/${implementedFluid.length} = ${coverage}%`);
lines.push('');
lines.push(`已实现机器缺某个角色（不代表错误，单方向机器正常）：${uncoveredFluid.length}`);
for (const u of uncoveredFluid) lines.push('  ' + u);
lines.push('');
lines.push('动态项（进入 P2 手工表）：');
for (const l of dynamicRows) {
  const c = l.split('\t');
  lines.push(`  ${c[0]}\t${c[1]}\t${c[3]}\t${c[4]}`);
}
lines.push('');
lines.push('数据文件：hbm_work/gen/old_fluid_tank_roles.tsv');
lines.push('动态项说明：dynamic_field=返回数组字段；dynamic_expr=表达式；dynamic_branch=分支不一致；dynamic_element=数组元素不可解析。');
fs.writeFileSync(OUT_REPORT, lines.join('\n') + '\n');

console.log(lines.join('\n'));
