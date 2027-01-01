#!/usr/bin/env node
// R0.3/R0.8: build the 135-machine render policy table.
// Run from project root: node hbm_work/gen/gen_render_policy.mjs
//
// Sources:
//   - MachineRegistry.java               (135 machine ids + roles)
//   - hbm_work/audit/machine_coverage.tsv (implemented/skeleton, family)
//   - assets blockstates/models/OBJ/MTL  (current path, groups, materials)
//   - SliceManifests.java / MachinePorts.java (part count, render cells, network nodes)
//   - _old-hbm-src + C:/Users/Administrator/hbm_work/gen/old_machines.tsv
//                                        (old block/tile-entity/renderer, cull, animation)
//
// Output: hbm_work/audit/render_policy.tsv + 分析/122_渲染策略表.md
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine');
const JAVA = path.join(MACH, 'src/main/java/org/ffp/hbm1201machine');
const RES = path.join(MACH, 'src/main/resources/assets/hbm1201machine');
const OLD = path.join(ROOT, '_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java/com/hbm');
const OLD_WORK = path.join('C:/Users/Administrator/hbm_work/gen');
const OUT = path.join(ROOT, 'hbm_work/audit/render_policy.tsv');
const REPORT = path.join(ROOT, '分析/122_渲染策略表.md');

const read = (file) => fs.existsSync(file) ? fs.readFileSync(file, 'utf8') : '';
const exists = (file) => fs.existsSync(file);
const stripNs = (id) => id && id.includes(':') ? id.slice(id.indexOf(':') + 1) : id;

// The old renderers split the press into separate body/head/item passes, which the renderPart
// heuristic cannot see. The port bakes them into Body + Head (分析/145).
const INFO_OVERRIDES = {
  machine_press: {
    cull: 'true', textures: 2, groups: ['Body', 'Head'], animated: 'yes',
    animatedGroups: ['Head'], staticGroups: ['Body'], stateKeys: ['progress'], passes: 0
  },
  machine_epress: {
    cull: 'true', textures: 2, groups: ['Body', 'Head'], animated: 'yes',
    animatedGroups: ['Head'], staticGroups: ['Body'], stateKeys: ['progress'], passes: 0
  },
  // The passive condenser shares RenderCondenser by class name only; the old 1x1 block has no
  // TESR and the port renders it as a vanilla cube. Do not schedule fan animation for it.
  machine_condenser: {
    cull: 'default', textures: 1, groups: [], animated: 'no',
    animatedGroups: [], staticGroups: [], stateKeys: [], passes: 0
  },
  // CMD-280: the excavator's Main body is chunk-baked; only the crushers/drill/shaft are BER.
  machine_excavator: {
    cull: 'true', textures: 1, groups: ['Main', 'Crusher1', 'Crusher2', 'Drillbit', 'Shaft'],
    animated: 'yes', animatedGroups: ['Crusher1', 'Crusher2', 'Drillbit', 'Shaft'],
    staticGroups: ['Main'], stateKeys: ['crusherRotation', 'drillRotation', 'drillExtension'],
    passes: 0
  }
};

// Explicit deviations from the legacy-renderer heuristic (kept stable across regenerations).
const BACKEND_OVERRIDES = {
  machine_condenser: 'VANILLA_CUBE',
  // Old RenderDecoBlock rotates the lever (20° off / 160° on) even though it is not a
  // "legacy animated" model; the port draws Box/Plate statically and the lever via BER.
  radiobox: 'HYBRID',
  // First pass renders the socket as a cube; the old item/beam renderer is deferred.
  machine_battery_socket: 'VANILLA_CUBE'
};
const STATIC_GROUP_OVERRIDES = { machine_condenser: '', radiobox: 'Box;Plate' };
const ANIMATED_GROUP_OVERRIDES = { machine_condenser: '', radiobox: 'Lever' };

// ---------------------------------------------------------------- registry
const registry = [];
for (const line of read(path.join(JAVA, 'common/init/MachineRegistry.java')).split(/\r?\n/)) {
  const m = line.match(/new MachineDef\("([^"]+)",\s*MachineRole\.(\w+)/);
  if (m) registry.push({ name: m[1], role: m[2] });
}

const coverage = new Map();
for (const line of read(path.join(ROOT, 'hbm_work/audit/machine_coverage.tsv')).split(/\r?\n/).slice(1)) {
  const [name, role, status, family] = line.split('\t');
  if (name) coverage.set(name, { role, status, family });
}

// ------------------------------------------------------ current assets/path
function blockstateModel(name) {
  const file = path.join(RES, 'blockstates', `${name}.json`);
  if (!exists(file)) return null;
  try {
    const json = JSON.parse(read(file));
    const variants = json.variants ? Object.values(json.variants) : [];
    const first = variants.find((v) => v && v.model);
    if (first) return stripNs(first.model);
    if (json.multipart) {
      const part = json.multipart.find((p) => p.apply && p.apply.model);
      if (part) return stripNs(part.apply.model);
    }
  } catch (e) {
    return null;
  }
  return null;
}

function loadModel(name) {
  let modelName = blockstateModel(name) || name;
  if (modelName.startsWith('block/')) modelName = modelName.slice('block/'.length);
  const file = path.join(RES, 'models/block', `${modelName}.json`);
  if (!exists(file)) return { modelName, json: null };
  try {
    return { modelName, json: JSON.parse(read(file)) };
  } catch (e) {
    return { modelName, json: null };
  }
}

function mapCounts(javaFile, mapName) {
  const counts = new Map();
  const src = read(javaFile);
  const re = new RegExp(`${mapName}\\.put\\("([^"]+)"`, 'g');
  let m;
  while ((m = re.exec(src))) {
    const end = src.indexOf('));', m.index);
    const body = src.slice(m.index, end < 0 ? src.length : end);
    counts.set(m[1], (body.match(/new BlockPos\(/g) || []).length);
  }
  return counts;
}

const cellCounts = mapCounts(path.join(JAVA, 'common/init/SliceManifests.java'), 'cells');
const renderCounts = mapCounts(path.join(JAVA, 'common/init/SliceManifests.java'), 'render');
const portCounts = mapCounts(path.join(JAVA, 'common/init/MachinePorts.java'), 'm');

function objGroups(name) {
  const file = path.join(RES, 'models/machines', `${name}.obj`);
  if (!exists(file)) return [];
  const groups = [];
  for (const line of read(file).split(/\r?\n/)) {
    const m = line.match(/^(?:o|g)\s+(.+?)\s*$/);
    if (m && !groups.includes(m[1])) groups.push(m[1]);
  }
  return groups;
}

function mtlMaterials(name) {
  const file = path.join(RES, 'models/machines', `${name}.mtl`);
  if (!exists(file)) return [];
  return [...read(file).matchAll(/^newmtl\s+(\S+)/gm)].map((m) => m[1]);
}

function currentPath(name, model) {
  if (!model.json) return 'NONE';
  const loader = model.json.loader || '';
  const mode = String(model.json.mode || '').toLowerCase();
  if (loader.endsWith(':slice')) return 'SLICE';
  if (loader === 'fireflytechcore:static_machine' || loader === 'hbm1201machine:static_machine') {
    if (mode === 'slice') return 'SLICE';
    // whole/auto both bake a single OBJ; whether it has shell cells is the footprint flag.
    return cellCounts.has(name) ? 'FOOTPRINT' : 'SMALL';
  }
  if (loader === 'forge:obj' || loader.endsWith(':grouped_obj')) {
    return cellCounts.has(name) ? 'FOOTPRINT' : 'SMALL';
  }
  if (model.json.parent) return 'VANILLA_CUBE';
  return 'SMALL';
}

// ---------------------------------------------------------- old source index
const oldJava = [];
(function walk(dir) {
  if (!exists(dir)) return;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const file = path.join(dir, entry.name);
    if (entry.isDirectory()) walk(file);
    else if (entry.name.endsWith('.java')) oldJava.push(file);
  }
})(OLD);
const oldByClass = new Map();
for (const file of oldJava) {
  const cls = path.basename(file, '.java');
  if (!oldByClass.has(cls)) oldByClass.set(cls, file);
}

const oldClassByRegistry = new Map();
for (const line of read(path.join(OLD_WORK, 'old_machines.tsv')).split(/\r?\n/).slice(1)) {
  const [registryId, cls] = line.split('\t');
  if (registryId && cls) oldClassByRegistry.set(registryId, cls);
}

// TE -> renderer from ClientProxy bindings.
const rendererByTe = new Map();
for (const line of read(path.join(OLD, 'main/ClientProxy.java')).split(/\r?\n/)) {
  const m = line.match(/bindTileEntitySpecialRenderer\((\w+)\.class,\s*new\s+(\w+)\(/);
  if (m) rendererByTe.set(m[1], m[2]);
}

function blockClass(name) {
  return oldClassByRegistry.get(name) || findBlockClass(name);
}

function findBlockClass(name) {
  const re = new RegExp(`new\\s+(\\w+)\\([^;]*?\\.setBlockName\\("${name.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')}"\\)`);
  for (const file of [path.join(OLD, 'blocks/ModBlocks.java')]) {
    const m = read(file).match(re);
    if (m) return m[1];
  }
  return null;
}

function teClassForBlock(cls) {
  const file = oldByClass.get(cls);
  if (!file) return null;
  const src = read(file);
  const start = src.indexOf('createNewTileEntity');
  if (start < 0) return null;
  const end = src.indexOf('\n\t}', start) < 0 ? src.length : src.indexOf('\n\t}', start);
  const body = src.slice(start, end);
  for (const m of body.matchAll(/new\s+(TileEntity\w+)\s*\(/g)) {
    if (!/Proxy/.test(m[1])) return m[1];
  }
  return null;
}

function rendererForMachine(name) {
  const cls = blockClass(name);
  if (cls) {
    const te = teClassForBlock(cls);
    if (te && rendererByTe.has(te)) return { oldClass: cls, teClass: te, renderer: rendererByTe.get(te) };
    // Fallback: renderer that names this block in getItemFromBlock/getItemsForRenderer.
    for (const file of oldJava) {
      if (!path.basename(path.dirname(file)).match(/render|tileentity/)) continue;
      if (!path.basename(file).startsWith('Render')) continue;
      const src = read(file);
      if (src.includes(`ModBlocks.${name}`)) {
        return { oldClass: cls, teClass: te || '', renderer: path.basename(file, '.java') };
      }
    }
    return { oldClass: cls, teClass: te || '', renderer: '' };
  }
  return { oldClass: '', teClass: '', renderer: '' };
}

function rendererInfo(renderer) {
  const info = { cull: 'true', textures: 0, groups: [], animated: 'no', animatedGroups: [], staticGroups: [], stateKeys: [], passes: 0, note: '' };
  if (!renderer) return info;
  const file = oldByClass.get(renderer);
  if (!file) { info.note = 'renderer source missing'; return info; }
  const src = read(file);
  const method = declaredMethodBody(src, 'renderTileEntityAt');
  const body = method ? method + calledHelpers(src, method) : src;
  const enablesCull = /glEnable\(GL11\.GL_CULL_FACE\)/.test(body);
  const disablesCull = /glDisable\(GL11\.GL_CULL_FACE\)/.test(body);
  if (enablesCull && disablesCull) info.cull = 'mixed';
  else if (disablesCull) info.cull = 'false';
  else if (enablesCull) info.cull = 'true';
  else info.cull = 'default';

  // Textures are often bound in a helper (renderCommon) outside renderTileEntityAt.
  info.textures = (src.match(/bindTexture\(/g) || []).length;
  const allGroups = [];
  for (const m of body.matchAll(/renderPart\("([^"]+)"\)/g)) if (!allGroups.includes(m[1])) allGroups.push(m[1]);
  info.groups = allGroups;
  if (body.includes('renderAll()')) info.groups.push('ALL');

  // Walk statements: a renderPart is dynamic when a variable-driven transform or a state
  // condition has been seen earlier in the method.
  let dynamic = false;
  let conditional = false;
  let negatedConditional = false;
  const stateCondition = /\b(wasOn|active|working|hasCog|hasExploded|isOn|doorAngle|progress|lid|fill|connected|redstone|opened|hasMaterial|liquids|electrodes|isProgressing|contents)\b/;
  const anchorTranslation = /glTranslate[f d]?\(\s*x\s*\+\s*0\.5/;
  const literalNumber = /^-?\d+(?:\.\d+)?[FfDd]?$/;
  const staticGroups = [];
  const animatedGroups = [];
  for (const line of body.split(/\r?\n/)) {
    // The leading master anchor translation (x + 0.5, y, z + 0.5) is not animation; fixed
    // orientation rotations use literal angles. Any non-literal transform argument is state-driven.
    const transform = line.match(/gl(?:Rotate|Translate)[fd]?\((.*)\)/);
    if (transform && !anchorTranslation.test(line)) {
      const args = transform[1].split(',');
      if (args.some((arg) => !literalNumber.test(arg.trim()))) dynamic = true;
    }
    // Only state-driven branches are conditional groups. A negated branch is usually the normal
    // ("not exploded") variant; its else branch is the conditional one. Fixed metadata/rotation
    // branches are still static geometry.
    if (/^\s*\}\s*else\b/.test(line) && negatedConditional) {
      conditional = true;
      negatedConditional = false;
    } else if (/^\s*if\s*\(\s*!/.test(line) && stateCondition.test(line)) {
      negatedConditional = true;
    } else if (/^\s*if\s*\(/.test(line) && stateCondition.test(line)) {
      conditional = true;
    }
    for (const m of line.matchAll(/renderPart\("([^"]+)"\)/g)) {
      const group = m[1];
      if ((dynamic || conditional) && !staticGroups.includes(group)) {
        if (!animatedGroups.includes(group)) animatedGroups.push(group);
      } else if (!staticGroups.includes(group)) {
        staticGroups.push(group);
      }
    }
  }
  // A group first seen static can later be inside a condition (Firebox InnerBurning); if it is
  // also animated, keep it in animated only.
  info.staticGroups = staticGroups.filter((g) => !animatedGroups.includes(g));
  info.animatedGroups = animatedGroups;
  info.animated = (animatedGroups.length > 0 || /interp|partialTicks/.test(body)) ? 'yes' : 'no';

  for (const m of body.matchAll(/(?:prev|last)([A-Z]\w*)\b/g)) {
    const key = m[1].charAt(0).toLowerCase() + m[1].slice(1);
    if (!info.stateKeys.includes(key)) info.stateKeys.push(key);
  }
  for (const m of body.matchAll(/\b(hasCog|wasOn|isOn|active|working|hasExploded|doorAngle|fill|fluidType)\b/g)) {
    if (!info.stateKeys.includes(m[1])) info.stateKeys.push(m[1]);
  }
  if (/getTankType\(\)|fluidType|tank\.getFluid/.test(body) && !info.stateKeys.includes('fluidType')) {
    info.stateKeys.push('fluidType');
  }
  if (/glDisable\(GL11\.GL_LIGHTING\)/.test(body)) info.passes++;
  if (/GL_BLEND/.test(body)) info.passes++;
  if (info.cull === 'false') info.passes++;
  return info;
}

function methodBody(src, name) {
  const start = src.indexOf(name);
  if (start < 0) return null;
  const brace = src.indexOf('{', start);
  if (brace < 0) return null;
  let depth = 0;
  for (let i = brace; i < src.length; i++) {
    if (src[i] === '{') depth++;
    else if (src[i] === '}') {
      depth--;
      if (depth === 0) return src.slice(brace, i + 1);
    }
  }
  return src.slice(brace);
}

/** Find a class-level declaration (not a call site) and return its body. */
function declaredMethodBody(src, name) {
  const decl = new RegExp(`\\b(?:private|protected|public)\\s+(?:static\\s+)?[\\w.<>\\[\\]]+\\s+${name}\\s*\\(`);
  const match = decl.exec(src);
  if (!match) return null;
  const brace = src.indexOf('{', match.index + match[0].length);
  if (brace < 0) return null;
  let depth = 0;
  for (let i = brace; i < src.length; i++) {
    if (src[i] === '{') depth++;
    else if (src[i] === '}') {
      depth--;
      if (depth === 0) return src.slice(brace, i + 1);
    }
  }
  return src.slice(brace);
}

/** Bodies of same-file helper methods called from the render entry point (e.g. renderCommon). */
function calledHelpers(src, body) {
  let helpers = '';
  const seen = new Set();
  for (const match of body.matchAll(/\b([a-zA-Z_]\w*)\s*\(/g)) {
    const name = match[1];
    if (name === 'renderTileEntityAt' || seen.has(name)) continue;
    const helper = declaredMethodBody(src, name);
    if (helper) {
      seen.add(name);
      helpers += '\n' + helper;
    }
  }
  return helpers;
}

// ------------------------------------------------------------- policy rows
const rows = [];
const review = [];
for (const { name, role } of registry) {
  const cov = coverage.get(name) || {};
  const model = loadModel(name);
  const pathKind = currentPath(name, model);
  const groups = objGroups(name);
  const materials = mtlMaterials(name);
  const old = rendererForMachine(name);
  const info = { ...rendererInfo(old.renderer), ...(INFO_OVERRIDES[name] || {}) };
  const cells = cellCounts.get(name) || 0;
  const renderCells = renderCounts.get(name) || 0;
  const ports = portCounts.get(name) || 0;
  const item = path.join(RES, 'models/item', `${name}.json`);
  const itemKind = !exists(item) ? 'none' : (JSON.parse(read(item)).loader ? 'obj' : 'cube');

  let backend;
  if (BACKEND_OVERRIDES[name]) backend = BACKEND_OVERRIDES[name];
  else if (info.animated === 'yes' && info.staticGroups.length > 0) backend = 'HYBRID';
  else if (info.animated === 'yes') backend = 'BER';
  else if (pathKind === 'VANILLA_CUBE') backend = 'VANILLA_CUBE';
  else backend = 'STATIC';

  // Effective animation groups: an explicit override wins over the legacy-renderer heuristic,
  // so static groups / pass budget stay consistent with the descriptor.
  const effectiveAnimated = name in ANIMATED_GROUP_OVERRIDES
    ? ANIMATED_GROUP_OVERRIDES[name].split(';').filter(Boolean)
    : info.animatedGroups;
  const animatedGroups = effectiveAnimated.join(';');
  const remainingGroups = groups.filter((g) => !effectiveAnimated.includes(g));
  const staticGroups = name in STATIC_GROUP_OVERRIDES
    ? STATIC_GROUP_OVERRIDES[name]
    : (info.staticGroups.length ? info.staticGroups.join(';')
      : (remainingGroups.length ? remainingGroups.join(';') : (groups.length === 1 ? groups[0] : '')));
  const passes = effectiveAnimated.length + info.passes;
  const notes = [];
  if (!old.oldClass) notes.push('no old block class');
  if (old.oldClass && !old.teClass) notes.push('no old TE');
  if (old.teClass && !old.renderer) notes.push('no old renderer');
  if (!model.json) notes.push('no block model');
  const currentGroupSet = new Set(groups);
  const missingGroups = [...info.staticGroups, ...info.animatedGroups]
    .filter((g) => groups.length > 0 && !currentGroupSet.has(g));
  if (missingGroups.length) notes.push('groups missing in current OBJ: ' + [...new Set(missingGroups)].join(';'));
  if (info.animated === 'yes' && info.animatedGroups.length === 0 && info.groups.length > 0) notes.push('anim groups need review');
  if (cov.status === 'SKELETON') notes.push('skeleton');
  if ((backend === 'HYBRID' || backend === 'BER') && pathKind === 'VANILLA_CUBE') {
    notes.push('animated vanilla cube needs a BER model');
  }
  if ((backend === 'BER' || backend === 'HYBRID') && pathKind === 'NONE') notes.push('needs a ported OBJ');

  rows.push({
    machine: name,
    role,
    status: cov.status || 'UNKNOWN',
    family: cov.family || '',
    current_path: pathKind,
    model: model.modelName,
    loader: (model.json && model.json.loader) || (model.json && model.json.parent) || '',
    cells,
    render_cells: renderCells,
    old_class: old.oldClass,
    old_te: old.teClass,
    old_renderer: old.renderer,
    old_textures: info.textures,
    old_cull: info.cull,
    old_animated: info.animated,
    state_keys: info.stateKeys.join(';'),
    backend,
    static_groups: staticGroups,
    animated_groups: animatedGroups,
    materials: materials.join(';'),
    item_model: itemKind,
    part_count: cells,
    render_groups: groups.length,
    network_nodes: ports,
    animation_passes: passes,
    expected_ber: backend === 'BER' || backend === 'HYBRID' ? 1 : 0,
    owner: 'hbm1201machine',
    notes: notes.join('; ')
  });

  if (notes.includes('anim groups need review') || (info.animated === 'yes' && info.animatedGroups.length === 0)) {
    review.push(name);
  }
}

const columns = [
  'machine', 'role', 'status', 'family', 'current_path', 'model', 'loader', 'cells', 'render_cells',
  'old_class', 'old_te', 'old_renderer', 'old_textures', 'old_cull', 'old_animated', 'state_keys',
  'backend', 'static_groups', 'animated_groups', 'materials', 'item_model', 'part_count',
  'render_groups', 'network_nodes', 'animation_passes', 'expected_ber', 'owner', 'notes'
];
fs.mkdirSync(path.dirname(OUT), { recursive: true });
// Trim each row: empty trailing columns used to leave tabs at EOL, which the commit hook flags.
const tsv = [columns.join('\t'), ...rows.map((r) =>
  columns.map((c) => String(r[c] ?? '').replace(/\t/g, ' ')).join('\t').replace(/[ \t]+$/, ''))];
fs.writeFileSync(OUT, tsv.join('\n') + '\n');

// ------------------------------------------------------------------ report
const count = (key) => rows.reduce((m, r) => (m[r[key]] = (m[r[key]] || 0) + 1, m), {});
const byBackend = count('backend');
const byPath = count('current_path');
const animated = rows.filter((r) => r.old_animated === 'yes');
const implemented = rows.filter((r) => r.status === 'IMPLEMENTED');
const lines = [];
lines.push('# 122 渲染策略表（R0.3 / R0.8，自动生成）');
lines.push('');
lines.push('> 生成器：`hbm_work/gen/gen_render_policy.mjs`；数据：`hbm_work/audit/render_policy.tsv`。');
lines.push(`> 生成时间：${new Date().toLocaleDateString('sv-SE')}。重新生成即可覆盖。`);
lines.push('');
lines.push('## 1. 汇总');
lines.push('');
lines.push(`- 机器：**${rows.length}**（已实现 ${implemented.length} / 骨架 ${rows.length - implemented.length}）`);
lines.push(`- 当前路径：${Object.entries(byPath).map(([k, v]) => `${k}=${v}`).join('，')}`);
lines.push(`- 拟用 backend：${Object.entries(byBackend).map(([k, v]) => `${k}=${v}`).join('，')}`);
lines.push(`- 老版有动画：**${animated.length}**；需要人工复核动画组：**${review.length}**`);
lines.push('');
lines.push(`## 2. 已实现 ${implemented.length} 台`);
lines.push('');
lines.push('| 机器 | 当前路径 | 老 renderer | cull | 动画 | backend | 动画组 | 备注 |');
lines.push('|---|---|---|---|---|---|---|---|');
for (const r of implemented) {
  lines.push(`| \`${r.machine}\` | ${r.current_path} | ${r.old_renderer || '-'} | ${r.old_cull} | ${r.old_animated} | ${r.backend} | ${r.animated_groups || '-'} | ${r.notes || ''} |`);
}
lines.push('');
lines.push('## 3. 需要人工复核的动画分组');
lines.push('');
lines.push(review.length ? review.map((n) => '`' + n + '`').join('、') : '无');
lines.push('');
lines.push('## 4. 老 renderer 未解析');
lines.push('');
const noRenderer = rows.filter((r) => r.old_class && !r.old_renderer);
lines.push(noRenderer.length ? noRenderer.map((r) => `\`${r.machine}\`（${r.old_class}）`).join('、') : '无');
lines.push('');
lines.push('## 5. 使用规则');
lines.push('');
lines.push('- `backend` 是 R0 的**建议值**，最终以每台机器的 descriptor 为准；');
lines.push('- `animated_groups`/`static_groups` 由老 renderer 的 `renderPart` + 变换/条件启发式提取，');
lines.push('  进入 R2/R3 时必须逐台对照老源码确认 pivot/轴/状态键；');
lines.push('- `part_count`/`render_groups`/`network_nodes`/`animation_passes`/`expected_ber` 是性能预算列，');
lines.push('  R2 试点与压测按这些列设门禁；');
lines.push('- 审计：`node hbm_work/gen/audit_render.mjs`。');
fs.writeFileSync(REPORT, lines.join('\n') + '\n');

console.log(`TSV: ${OUT}`);
console.log(`Report: ${REPORT}`);
console.log(`machines=${rows.length} implemented=${implemented.length} animated=${animated.length} review=${review.length}`);
console.log(`backend: ${JSON.stringify(byBackend)}`);
