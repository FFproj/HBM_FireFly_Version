#!/usr/bin/env node
// R0.4: extract old Render* group/pivot/axis/state data for the implemented machines.
// Run from project root: node hbm_work/gen/extract_old_animation.mjs
//
// This is a source-level extraction, not a substitute for visual comparison: it records the
// transform expressions the old renderer used so R2/R3 can port pivots and curves without
// re-reading every Render* by hand.
//
// Input:  hbm_work/audit/render_policy.tsv (old_renderer per machine)
// Output: hbm_work/audit/old_animation_map.tsv + 分析/123_老版动画映射.md
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const OLD = path.join(ROOT, '_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java/com/hbm');
const POLICY = path.join(ROOT, 'hbm_work/audit/render_policy.tsv');
const OUT = path.join(ROOT, 'hbm_work/audit/old_animation_map.tsv');
const REPORT = path.join(ROOT, '分析/123_老版动画映射.md');

const read = (file) => fs.existsSync(file) ? fs.readFileSync(file, 'utf8') : '';
const exists = (file) => fs.existsSync(file);

function parseTsv(file) {
  const lines = read(file).split(/\r?\n/).filter(Boolean);
  const header = lines[0].split('\t');
  return lines.slice(1).map((line) => {
    const values = line.split('\t');
    const row = {};
    header.forEach((key, index) => { row[key] = values[index] ?? ''; });
    return row;
  });
}

function oldJavaIndex() {
  const map = new Map();
  (function walk(dir) {
    if (!exists(dir)) return;
    for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
      const file = path.join(dir, entry.name);
      if (entry.isDirectory()) walk(file);
      else if (entry.name.endsWith('.java')) {
        const cls = path.basename(file, '.java');
        if (!map.has(cls)) map.set(cls, file);
      }
    }
  })(OLD);
  return map;
}

const java = oldJavaIndex();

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

function renderBody(src) {
  const primary = declaredMethodBody(src, 'renderTileEntityAt');
  if (!primary) return src;
  return primary + calledHelpers(src, primary);
}

const literal = /^-?\d+(?:\.\d+)?[FfDd]?$/;
const anchor = /glTranslate[f d]?\(\s*x\s*\+\s*0\.5/;

function parseTransform(line) {
  const match = line.match(/gl(Rotate|Translate)[fd]?\((.+)\)/);
  if (!match || anchor.test(line)) return null;
  const kind = match[1];
  const args = match[2].split(',').map((arg) => arg.trim());
  return { kind, args };
}

function nonzeroAxis(args, offset) {
  const values = args.slice(offset, offset + 3).map((value) => Number(value.replace(/[FfDd]$/, '')));
  if (values.length !== 3) return null;
  if (values[0] !== 0) return 'X';
  if (values[1] !== 0) return 'Y';
  if (values[2] !== 0) return 'Z';
  return null;
}

const KNOWN_KEYS = [
  'lift', 'lid', 'door', 'angle', 'rot', 'spin', 'fan', 'progress', 'piston', 'ang',
  'liquids', 'electrodes', 'isProgressing', 'hasMaterial', 'fill', 'fluidType', 'wasOn',
  'hasCog', 'hasExploded', 'active', 'working', 'cath'
];

function stateKeys(expr) {
  const stripped = expr.replace(/\b\w+\./g, '');
  const keys = [];
  for (const match of stripped.matchAll(/\b([a-z][a-zA-Z0-9_]*)\b/g)) {
    const key = match[1];
    if (['gl', 'float', 'double', 'math', 'sin', 'cos', 'pi', 'd', 'f', 'interp',
      'getstackamount', 'getworldobj', 'gettotalworldtime', 'worldtime'].includes(key)) continue;
    if (key.length < 2) continue;
    if (!keys.includes(key)) keys.push(key);
  }
  const known = keys.find((key) => KNOWN_KEYS.some((knownKey) => key.toLowerCase() === knownKey.toLowerCase()));
  return known ? [known, ...keys.filter((key) => key !== known)] : keys;
}

function coefficient(expr) {
  const sign = /^\s*-/.test(expr) ? -1 : 1;
  const mult = expr.match(/(?:\*|x)\s*(-?\d+(?:\.\d+)?)/) || expr.match(/(-?\d+(?:\.\d+)?)\s*\*/);
  return sign * (mult ? Math.abs(Number(mult[1])) : 1);
}

function phase(expr) {
  const plus = expr.match(/\+\s*(-?\d+(?:\.\d+)?)\s*$/);
  return plus ? Number(plus[1]) : 0;
}

/** Balanced-paren condition text of an if/else-if on this line. */
function extractCondition(line) {
  const start = line.search(/\bif\s*\(/);
  if (start < 0) return null;
  const open = line.indexOf('(', start);
  let depth = 0;
  for (let i = open; i < line.length; i++) {
    if (line[i] === '(') depth++;
    else if (line[i] === ')') {
      depth--;
      if (depth === 0) return line.slice(open + 1, i).trim();
    }
  }
  return null;
}

/**
 * One context per line: transforms that apply plus the if/else condition that gates the line.
 * Branch transforms are scoped; a transform before an if is inherited by the branch, and the
 * parent context is restored at the closing brace.
 */
function buildLineContexts(lines) {
  const contexts = new Array(lines.length);
  const stack = [];
  const matrixStack = [];
  let current = { transforms: [], conditional: null };
  let lastIf = null;

  for (let i = 0; i < lines.length; i++) {
    const line = lines[i];
    const hasRenderPart = /renderPart\(/.test(line);
    const opensBrace = /\{\s*$/.test(line);
    const isElse = /^\s*\}\s*else\b/.test(line) || /^\s*else\b/.test(line);
    const ifExpr = /(?:^|\s)if\s*\(/.test(line) ? extractCondition(line) : null;
    const transform = parseTransform(line);

    if (isElse) {
      // The preceding '}' closed the if branch; restore the parent then enter the else branch.
      const parent = stack.length ? stack.pop() : current;
      const expr = ifExpr ? `!(${lastIf}) && (${ifExpr})` : `!(${lastIf})`;
      contexts[i] = { transforms: parent.transforms.slice(), conditional: expr };
      if (opensBrace) {
        stack.push(parent);
        current = { transforms: parent.transforms.slice(), conditional: expr };
        lastIf = expr;
      } else {
        current = parent;
      }
      continue;
    }

    if (ifExpr) {
      // A negated hasExploded branch is the normal model; its else is the exploded variant.
      const negatedNormal = /^!\s*(?:\w+\.)?hasExploded$/.test(ifExpr);
      const conditional = negatedNormal ? null : ifExpr;
      contexts[i] = { transforms: current.transforms.slice(), conditional };
      if (opensBrace) {
        stack.push(current);
        current = { transforms: current.transforms.slice(), conditional };
        lastIf = ifExpr;
      } else if (transform) {
        // Single-line conditional transform, e.g. if(progressing) glRotatef(...);
        // It applies to the following lines until the enclosing block closes.
        current = {
          transforms: [...current.transforms, {
            ...transform, line: line.trim(), conditional
          }],
          conditional: current.conditional
        };
      }
      continue;
    }

    contexts[i] = current;

    if (/^\s*\}/.test(line)) {
      current = stack.pop() || { transforms: [], conditional: null };
      continue;
    }
    if (/glPushMatrix\(\)/.test(line)) {
      matrixStack.push(current);
      continue;
    }
    if (/glPopMatrix\(\)/.test(line)) {
      current = matrixStack.pop() || current;
      continue;
    }

    if (transform) {
      current = {
        transforms: [...current.transforms, {
          ...transform, line: line.trim(), conditional: current.conditional
        }],
        conditional: current.conditional
      };
    }
  }
  return contexts;
}

function conditions(...values) {
  return [...new Set(values.filter(Boolean))].join(' && ');
}

function describeGroup(group, ctx) {
  const rotations = ctx.transforms.filter((t) => t.kind === 'Rotate');
  const translations = ctx.transforms.filter((t) => t.kind === 'Translate');
  const dynamicRotate = [...rotations].reverse().find((r) => !literal.test(r.args[0]));
  const dynamicTranslates = translations.filter((t) => t.args.some((arg) => !literal.test(arg)));
  // A group can have a primary lift plus a small oscillation (arc furnace lid); pick the
  // largest displacement so the descriptor records the main motion, not the sway.
  const dynamicTranslate = dynamicTranslates
    .map((t) => ({ t, magnitude: Math.abs(coefficient(t.args.find((arg) => !literal.test(arg)))) }))
    .sort((a, b) => b.magnitude - a.magnitude)[0]?.t;

  if (dynamicRotate) {
    const expr = dynamicRotate.args[0];
    const axis = nonzeroAxis(dynamicRotate.args, 1) || '';
    // The pivot is the nearest literal translate BEFORE the rotation; the translate after the
    // rotation is the inverse (-pivot) and must not be used.
    const rotateIndex = ctx.transforms.indexOf(dynamicRotate);
    const before = ctx.transforms.slice(0, rotateIndex)
      .filter((t) => t.kind === 'Translate' && t.args.every((arg) => literal.test(arg)));
    const pivot = before.length ? before[before.length - 1] : null;
    let key = stateKeys(expr)[0] || '';
    if (/getTotalWorldTime|getWorldTime|worldTime/i.test(expr)) key = 'time';
    let mode = 'CONTINUOUS';
    if (/Math\.(sin|cos)/.test(expr)) mode = 'CUSTOM';
    else if (/door|angle/i.test(key)) mode = 'DOOR';
    else if (/lift|lid|progress|piston/i.test(key)) mode = 'PROGRESS';
    return {
      kind: 'rotate', mode, axis,
      pivot: pivot ? pivot.args.map((a) => Number(a.replace(/[FfDd]$/, ''))).join(',') : '',
      speed: coefficient(expr), distance: '', phase: phase(expr),
      state_key: key, visible_if: conditions(ctx.conditional, dynamicRotate.conditional),
      transform: dynamicRotate.line
    };
  }

  if (dynamicTranslate) {
    const expr = dynamicTranslate.args.find((arg) => !literal.test(arg));
    const axisIndex = dynamicTranslate.args.indexOf(expr);
    const axis = ['X', 'Y', 'Z'][axisIndex] || '';
    const key = stateKeys(expr)[0] || '';
    let mode = 'CUSTOM';
    if (!/Math\.(sin|cos)/.test(expr) && /lift|lid|progress|piston|door/i.test(key)) mode = 'PROGRESS';
    return {
      kind: 'translate', mode, axis, pivot: '',
      speed: 1, distance: coefficient(expr), phase: phase(expr),
      state_key: key, visible_if: conditions(ctx.conditional, dynamicTranslate.conditional),
      transform: dynamicTranslate.line
    };
  }

  if (ctx.conditional) {
    return {
      kind: 'conditional', mode: 'CUSTOM', axis: '', pivot: '',
      speed: '', distance: '', phase: '',
      state_key: stateKeys(ctx.conditional).join(';'), visible_if: ctx.conditional,
      transform: ''
    };
  }

  return { kind: 'static', mode: '', axis: '', pivot: '', speed: '', distance: '', phase: '', state_key: '', visible_if: '', transform: '' };
}

const rows = [];
const policy = parseTsv(POLICY).filter((row) => row.status === 'IMPLEMENTED');
for (const machine of policy) {
  if (!machine.old_renderer) continue;
  const file = java.get(machine.old_renderer);
  if (!file) continue;
  const body = renderBody(read(file));
  const lines = body.split(/\r?\n/);
  const contexts = buildLineContexts(lines);
  const groups = [];
  for (let i = 0; i < lines.length; i++) {
    for (const match of lines[i].matchAll(/renderPart\("([^"]+)"\)/g)) {
      const group = match[1];
      if (groups.some((g) => g.group === group)) continue;
      groups.push({ group, ...describeGroup(group, contexts[i] || { transforms: [], conditional: null }) });
    }
  }
  if (!groups.length && /renderAll\(\)/.test(body)) {
    groups.push({ group: 'ALL', kind: 'static', mode: '', axis: '', pivot: '', speed: '', distance: '', phase: '', state_key: '', visible_if: '', transform: 'renderAll()' });
  }
  for (const group of groups) {
    rows.push({ machine: machine.machine, renderer: machine.old_renderer, ...group });
  }
}

const columns = ['machine', 'renderer', 'group', 'kind', 'mode', 'axis', 'pivot', 'speed', 'distance', 'phase', 'state_key', 'visible_if', 'transform'];
fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, [columns.join('\t'), ...rows.map((r) => columns.map((c) => String(r[c] ?? '').replace(/\t/g, ' ')).join('\t'))].join('\n') + '\n');

const implemented = new Set(policy.map((row) => row.machine));
const animatedRows = rows.filter((r) => r.kind === 'rotate' || r.kind === 'translate');
const conditionalRows = rows.filter((r) => r.kind === 'conditional');
const lines = [];
lines.push('# 123 老版动画映射（R0.4，自动提取）');
lines.push('');
lines.push('> 生成器：`hbm_work/gen/extract_old_animation.mjs`；数据：`hbm_work/audit/old_animation_map.tsv`。');
lines.push(`> 覆盖 ${implemented.size} 台已实现机器；组 ${rows.length} 个（运动 ${animatedRows.length} / 条件 ${conditionalRows.length}）。`);
lines.push('');
lines.push('## 1. 运动组');
lines.push('');
lines.push('| 机器 | renderer | 组 | 类型 | 模式 | 轴 | pivot | 速度 | 距离 | 相位 | 状态键 | 老变换 |');
lines.push('|---|---|---|---|---|---|---|---|---|---|---|---|');
for (const row of animatedRows) {
  lines.push(`| \`${row.machine}\` | ${row.renderer} | ${row.group} | ${row.kind} | ${row.mode} | ${row.axis} | ${row.pivot || '-'} | ${row.speed} | ${row.distance || '-'} | ${row.phase || '-'} | ${row.state_key || '-'} | \`${row.transform}\` |`);
}
lines.push('');
lines.push('## 2. 条件组');
lines.push('');
lines.push('| 机器 | renderer | 组 | 条件 |');
lines.push('|---|---|---|---|');
for (const row of conditionalRows) {
  lines.push(`| \`${row.machine}\` | ${row.renderer} | ${row.group} | \`${row.visible_if}\` |`);
}
lines.push('');
lines.push('## 3. 使用规则');
lines.push('');
lines.push('- `pivot` 是旧 renderer 在 master 局部坐标里的平移；R2/R3 直接用 descriptor 的 pivot 表达，');
lines.push('  不要再在渲染器里写 `glTranslate -> rotate -> glTranslate`；');
lines.push('- `speed`/`distance`/`phase` 是从老表达式粗提取的系数/增量，复杂曲线（sin、数组、条件）标记为 `CUSTOM`，');
lines.push('  由内容侧 `AnimationController` 实现；');
lines.push('- `visible_if` 对应 descriptor 的条件组；');
lines.push('- 进入 R2/R3 时必须做截图/视觉对照，自动提取不替代人工确认。');
fs.writeFileSync(REPORT, lines.join('\n') + '\n');

console.log(`TSV: ${OUT}`);
console.log(`Report: ${REPORT}`);
console.log(`machines=${implemented.size} groups=${rows.length} animated=${animatedRows.length} conditional=${conditionalRows.length}`);
