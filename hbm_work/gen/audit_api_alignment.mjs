#!/usr/bin/env node
// API alignment scoreboard: how much of the registered machine code uses the shared core
// Machine API instead of hand-rolled equivalents.
// Run from project root: node hbm_work/gen/audit_api_alignment.mjs [--check]
//
// Report-only by default (exit 0). --check exits non-zero when a regression is detected:
// LegacyUpgradeItem references outside the resource module, or the machine module importing
// the removed status alias.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine');
const MACH_BEHAVIOR = path.join(MACH, 'common/machine/behavior');
const MACH_MENU = path.join(MACH, 'common/menu');
const ADDON = path.join(ROOT, 'hbm1.20.1_addon_template/hbmaddontemplate/src/main/java');
const CORE = path.join(ROOT, 'hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core');
const RENDER_DIR = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/render/machines');
const COVERAGE = path.join(ROOT, 'hbm_work/audit/machine_coverage.tsv');
const OUT = path.join(ROOT, 'hbm_work/audit/api_alignment.tsv');
const CHECK = process.argv.includes('--check');

function javaFiles(dir) {
  if (!fs.existsSync(dir)) return [];
  const out = [];
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) out.push(...javaFiles(full));
    else if (entry.name.endsWith('.java')) out.push(full);
  }
  return out;
}

const read = (f) => fs.readFileSync(f, 'utf8');
const machFiles = javaFiles(MACH);
const behaviorFiles = javaFiles(MACH_BEHAVIOR);
const menuFiles = javaFiles(MACH_MENU).filter((f) => f.endsWith('Menu.java'));
const addonFiles = javaFiles(ADDON);
const coreFiles = javaFiles(CORE);

const count = (files, re) => files.filter((f) => re.test(read(f))).length;
const rel = (f) => path.relative(ROOT, f).split(path.sep).join('/');

let registry = 0;
let implemented = 0;
let skeleton = 0;
if (fs.existsSync(COVERAGE)) {
  for (const line of read(COVERAGE).split(/\r?\n/).slice(1)) {
    const cols = line.split('\t');
    if (cols.length < 3 || !cols[0]) continue;
    registry++;
    if (cols[2] === 'IMPLEMENTED') implemented++;
    else if (cols[2] === 'SKELETON') skeleton++;
  }
}

// Descriptors that actually drive animation/custom controllers must have a behaviour state source.
const stateDescriptors = [];
if (fs.existsSync(RENDER_DIR)) {
  for (const entry of fs.readdirSync(RENDER_DIR)) {
    if (!entry.endsWith('.json')) continue;
    try {
      const desc = JSON.parse(read(path.join(RENDER_DIR, entry)));
      const groups = desc.animated_groups || [];
      const stateDriven = groups.length > 0
        || groups.some((g) => g.controller || g.mode === 'CUSTOM');
      if (!stateDriven) continue;
      const id = String(desc.machine || '').split(':').pop();
      if (id) stateDescriptors.push(id);
    } catch (ignored) {
      // Ignore malformed descriptors; audit_render reports them separately.
    }
  }
}
let stateDescriptorCovered = 0;
for (const id of stateDescriptors) {
  const files = behaviorFiles.filter((f) => read(f).includes(`"${id}"`));
  if (files.some((f) => /MachineRenderStateSource/.test(read(f)))) stateDescriptorCovered++;
}

const rows = [];
function row(axis, scope, value, total, note) {
  rows.push({ axis, scope, value, total, pct: total > 0 ? Math.round((1000 * value) / total) / 10 : 0, note });
}

row('registration.kit.first', 'first-party machines', count(machFiles, /MachineKit/), registry,
  'MachineKit registration files in hbm1201machine (expected 0; first-party uses MachineRegistry)');
row('registration.kit.addon', 'addon files', count(addonFiles, /MachineKit/), addonFiles.length,
  'addon files using MachineKit');
row('behavior.processing', 'behavior classes', count(behaviorFiles, /extends ProcessingMachineBehavior/),
  behaviorFiles.length, 'shared ProcessingMachineBehavior');
row('behavior.contract', 'behavior classes',
  count(behaviorFiles, /implements[^{]*MachineBehavior|MachineBehavior\s*,|extends\s+ProcessingMachineBehavior/),
  behaviorFiles.length, 'implement MachineBehavior (directly, via interface list, or ProcessingMachineBehavior)');
row('status.core', 'behavior classes', count(behaviorFiles, /org\.ffp\.hbm1201core\.api\.machine\.StatusLineProvider/),
  behaviorFiles.length, 'text status provider from core');
row('status.structured', 'behavior classes',
  count(behaviorFiles, /MachineStatusLine\s+statusLine\s*\(|extends\s+ProcessingMachineBehavior/),
  behaviorFiles.length, 'structured statusLine() override (direct or via ProcessingMachineBehavior)');
row('status.semantic', 'machine module files', count(machFiles, /\bMachineStatus\b/), machFiles.length,
  'semantic MachineStatus enum usage');
row('upgrade.core', 'behavior+menu files', count([...behaviorFiles, ...menuFiles], /MachineUpgrades|api\.machine\.UpgradeItem/),
  behaviorFiles.length + menuFiles.length, 'core upgrade API (MachineUpgrades / UpgradeItem)');
row('upgrade.scanner', 'behavior classes', count(behaviorFiles, /MachineUpgrades\.(level|scan)\s*\(/),
  behaviorFiles.length, 'level aggregation through MachineUpgrades (not hand-rolled loops)');
row('upgrade.legacy', 'machine module files', count(machFiles, /LegacyUpgradeItem/), machFiles.length,
  'direct resource-module LegacyUpgradeItem references (target 0)');
row('menu.contract', 'menu classes', count(menuFiles, /extends BaseMenu/), menuFiles.length, 'BaseMenu');
row('menu.quickMove', 'menu classes', count(menuFiles, /quickMoveStack/), menuFiles.length, 'shift-click override');
row('menu.dataBuilder', 'menu classes', count(menuFiles, /MenuDataBuilder/), menuFiles.length,
  'MenuDataBuilder (declarative data slots)');
row('gui.declarative.first', 'machine module files', count(machFiles, /MachineGuiSpec/), machFiles.length,
  'declarative MachineGuiSpec');
row('gui.declarative.addon', 'addon files', count(addonFiles, /MachineGuiSpec/), addonFiles.length, 'addon adoption');
row('helper.autoOutput', 'behavior classes', count(behaviorFiles, /MachineAutoOutput/), behaviorFiles.length,
  'shared auto-output helper');
row('helper.itemInteractions', 'behavior classes', count(behaviorFiles, /MachineItemInteractions/),
  behaviorFiles.length, 'shared item/tank/energy interaction helper');
row('render.stateSource', 'behavior classes', count(behaviorFiles, /MachineRenderStateSource/),
  behaviorFiles.length, 'animation state source');
row('render.stateSource.descriptors', 'state-driven descriptors', stateDescriptorCovered,
  stateDescriptors.length, 'animated/controller descriptors whose behaviour has a state source');
row('render.codeSpec', 'machine module files', count(machFiles, /MachineRenderSpec/), machFiles.length,
  'code-authored render descriptor (first-party target is JSON today)');
row('datagen.machine', 'machine+addon files', count([...machFiles, ...addonFiles], /MachineDataProvider/),
  machFiles.length + addonFiles.length, 'MachineDataProvider adoption');
row('datagen.recipe', 'machine+addon files', count([...machFiles, ...addonFiles], /MachineRecipeProvider/),
  machFiles.length + addonFiles.length, 'MachineRecipeProvider adoption');

const header = ['axis', 'scope', 'value', 'total', 'pct', 'note'];
const tsv = [header.join('\t'), ...rows.map((r) => [r.axis, r.scope, r.value, r.total, r.pct, r.note].join('\t'))];
fs.writeFileSync(OUT, tsv.join('\n') + '\n');

const byAxis = new Map(rows.map((r) => [r.axis, r]));
const fmt = (axis) => {
  const r = byAxis.get(axis);
  return `${r.value}/${r.total}`;
};
console.log(`[api-align] registry=${registry} implemented=${implemented} skeleton=${skeleton}`);
console.log(`[api-align] kit: first-party=${fmt('registration.kit.first')} addon=${fmt('registration.kit.addon')}`);
console.log(`[api-align] behavior: classes=${behaviorFiles.length} MachineBehavior=${fmt('behavior.contract')} `
  + `Processing=${fmt('behavior.processing')}`);
console.log(`[api-align] status: coreText=${fmt('status.core')} structured=${fmt('status.structured')} `
  + `semantic=${fmt('status.semantic')}`);
console.log(`[api-align] upgrade: core=${fmt('upgrade.core')} scanner=${fmt('upgrade.scanner')} `
  + `legacy=${fmt('upgrade.legacy')}`);
console.log(`[api-align] menu: classes=${menuFiles.length} BaseMenu=${fmt('menu.contract')} `
  + `quickMove=${fmt('menu.quickMove')} MenuDataBuilder=${fmt('menu.dataBuilder')}`);
console.log(`[api-align] gui: first-party=${fmt('gui.declarative.first')} addon=${fmt('gui.declarative.addon')}`);
console.log(`[api-align] render: stateSource=${fmt('render.stateSource')} codeSpec=${fmt('render.codeSpec')}`);
console.log(`[api-align] helpers: autoOutput=${fmt('helper.autoOutput')} itemInteractions=${fmt('helper.itemInteractions')}`);
console.log(`[api-align] datagen: machine=${fmt('datagen.machine')} recipe=${fmt('datagen.recipe')}`);
console.log(`[api-align] report: ${rel(OUT)}`);

if (CHECK) {
  const legacy = rows.find((r) => r.axis === 'upgrade.legacy');
  const alias = count(machFiles, /common\.machine\.status\.StatusLineProvider/);
  let fail = 0;
  if (legacy.value > 0) {
    console.log(`  FAIL  ${legacy.value} machine-module files still reference LegacyUpgradeItem`);
    fail++;
  }
  if (alias > 0) {
    console.log(`  FAIL  ${alias} machine-module files still import the removed status alias`);
    fail++;
  }
  if (fail > 0) {
    console.log(`[api-align] FAIL=${fail}`);
    process.exit(1);
  }
  console.log('[api-align] CHECK PASS');
}
