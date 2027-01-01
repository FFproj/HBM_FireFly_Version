#!/usr/bin/env node
// R0.7: render schema/policy audit. No Java or Gradle required.
// Run from project root: node hbm_work/gen/audit_render.mjs
//
// Checks:
//   1. render_policy.tsv covers MachineRegistry 135/135, status matches coverage;
//   2. backend/path/expected_ber/performance columns are internally consistent;
//   3. static/animated groups and materials exist in the current OBJ/MTL (warn while planning);
//   4. every assets/<ns>/render/machines/*.json descriptor satisfies schema v1 and references
//      existing groups/materials/models.
//
// Exit code 1 on FAIL. WARN is reported but does not fail R0.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MODULES = [
  'hbm1.20.1_core/hbm1201core',
  'hbm1.20.1_machine/hbm1201machine',
  'hbm1.20.1_machine/hbm1201machine',
  'hbm1.20.1_machine/hbm1201machine',
  'hbm1.20.1_addon_template/hbmaddontemplate'
];
const MACH_RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const POLICY = path.join(ROOT, 'hbm_work/audit/render_policy.tsv');
const REGISTRY = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachineRegistry.java');
const COVERAGE = path.join(ROOT, 'hbm_work/audit/machine_coverage.tsv');

const BACKENDS = new Set(['STATIC', 'BER', 'HYBRID', 'VANILLA_CUBE', 'CUSTOM']);
const PATHS = new Set(['SLICE', 'FOOTPRINT', 'SMALL', 'VANILLA_CUBE', 'NONE']);
const MODES = new Set(['CONTINUOUS', 'PROGRESS', 'DOOR', 'FLUID', 'CONDITIONAL', 'OSCILLATE',
  'OSCILLATE_ROT', 'LID', 'CUSTOM']);
const BLENDS = new Set(['OPAQUE', 'CUTOUT', 'TRANSLUCENT', 'ADDITIVE']);
const LIGHTING = new Set(['BLOCK', 'FULLBRIGHT', 'NONE']);
const ANCHORS = new Set(['MASTER', 'CELL', 'BLOCK']);

const failures = [];
const warnings = [];
const fail = (msg) => failures.push(msg);
const warn = (msg) => warnings.push(msg);
const read = (file) => fs.readFileSync(file, 'utf8');
const exists = (file) => fs.existsSync(file);

function parseTsv(file, columns) {
  const lines = read(file).split(/\r?\n/).filter(Boolean);
  const header = lines[0].split('\t');
  for (const column of columns) {
    if (!header.includes(column)) fail(`${path.relative(ROOT, file)} missing column ${column}`);
  }
  return lines.slice(1).map((line) => {
    const values = line.split('\t');
    const row = {};
    header.forEach((key, index) => { row[key] = values[index] ?? ''; });
    return row;
  });
}

function objGroups(file) {
  if (!exists(file)) return null;
  const groups = [];
  for (const line of read(file).split(/\r?\n/)) {
    const m = line.match(/^(?:o|g)\s+(.+?)\s*$/);
    if (m && !groups.includes(m[1])) groups.push(m[1]);
  }
  return groups;
}

function mtlMaterials(file) {
  if (!exists(file)) return null;
  return [...read(file).matchAll(/^newmtl\s+(\S+)/gm)].map((m) => m[1]);
}

/**
 * Forge's ObjModel drops every face whose material is null (`if (mat == null) return;` in
 * ModelMesh#addQuads), and a face only gets a material after a `usemtl` line. An OBJ with faces
 * but no usemtl bakes to nothing: the machine is invisible and nothing is logged.
 */
function objWithoutMaterial(file) {
  if (!file || !exists(file)) return false;
  const text = read(file);
  return /^f\s/m.test(text) && !/^usemtl\s/m.test(text);
}

/**
 * The static model baker requires a vt index for every face; `f v//vn` (no texture coordinate)
 * throws IndexOutOfBounds(-1) and the model bakes to nothing (radgen's old Light group).
 */
function objWithoutUv(file) {
  if (!file || !exists(file)) return false;
  return /^f\s.*\d\/\/\d/m.test(read(file));
}

/** Old renderers translated centred OBJs by (+0.5, 0, +0.5); static models must bake that in. */
function objOffCentre(file) {
  if (!file || !exists(file)) return false;
  let minX = Infinity;
  let minZ = Infinity;
  for (const line of read(file).split(/\r?\n/)) {
    if (!line.startsWith('v ')) continue;
    const parts = line.trim().split(/\s+/);
    minX = Math.min(minX, Number(parts[1]));
    minZ = Math.min(minZ, Number(parts[3]));
  }
  return Number.isFinite(minX) && (minX < -0.02 || minZ < -0.02);
}

function mtlDiffuseMaps(file) {
  if (!file || !exists(file)) return [];
  return [...read(file).matchAll(/^map_Kd\s+(\S+)/gm)].map((m) => m[1]);
}

function splitList(value) {
  return value && value !== 'ALL' ? value.split(';').filter(Boolean) : [];
}

// ------------------------------------------------------------ registry/policy
const registry = [];
for (const line of read(REGISTRY).split(/\r?\n/)) {
  const m = line.match(/new MachineDef\("([^"]+)"/);
  if (m) registry.push(m[1]);
}
const registrySet = new Set(registry);
const coverage = new Map();
for (const line of read(COVERAGE).split(/\r?\n/).slice(1)) {
  const [name, , status] = line.split('\t');
  if (name) coverage.set(name, status);
}

const columns = [
  'machine', 'status', 'current_path', 'backend', 'static_groups', 'animated_groups',
  'materials', 'part_count', 'render_groups', 'network_nodes', 'animation_passes',
  'expected_ber', 'owner', 'model'
];
const policy = parseTsv(POLICY, columns);
const seen = new Set();
for (const row of policy) {
  const name = row.machine;
  if (!registrySet.has(name)) fail(`policy has unknown machine ${name}`);
  if (seen.has(name)) fail(`policy duplicate machine ${name}`);
  seen.add(name);
  if (row.status !== coverage.get(name)) {
    fail(`policy status mismatch for ${name}: ${row.status} != ${coverage.get(name)}`);
  }
  if (!BACKENDS.has(row.backend)) fail(`policy invalid backend for ${name}: ${row.backend}`);
  if (!PATHS.has(row.current_path)) fail(`policy invalid current_path for ${name}: ${row.current_path}`);
  if (!row.owner) fail(`policy missing owner for ${name}`);

  for (const column of ['part_count', 'render_groups', 'network_nodes', 'animation_passes', 'expected_ber']) {
    if (!/^\d+$/.test(row[column])) fail(`policy ${name}.${column} is not a non-negative integer: ${row[column]}`);
  }
  const expectedBer = row.backend === 'BER' || row.backend === 'HYBRID' ? '1' : '0';
  if (row.expected_ber !== expectedBer) {
    fail(`policy ${name}.expected_ber=${row.expected_ber} inconsistent with backend ${row.backend}`);
  }

  const staticGroups = splitList(row.static_groups);
  const animatedGroups = splitList(row.animated_groups);
  if (row.backend === 'HYBRID') {
    if (!staticGroups.length) fail(`policy HYBRID ${name} has no static groups`);
    if (!animatedGroups.length) fail(`policy HYBRID ${name} has no animated groups`);
  }
  if (row.backend === 'STATIC' && animatedGroups.length) {
    fail(`policy STATIC ${name} has animated groups`);
  }
  if (row.backend === 'BER' && staticGroups.length) {
    warn(`policy BER ${name} lists static groups: ${row.static_groups}`);
  }
  if (row.animation_passes !== '' && Number(row.animation_passes) < animatedGroups.length) {
    warn(`policy ${name}.animation_passes=${row.animation_passes} < animated groups ${animatedGroups.length}`);
  }

  if (row.current_path === 'SLICE' || row.current_path === 'FOOTPRINT' || row.current_path === 'SMALL') {
    const obj = path.join(MACH_RES, 'models/machines', `${name}.obj`);
    const groups = objGroups(obj);
    const materials = mtlMaterials(path.join(MACH_RES, 'models/machines', `${name}.mtl`));
    if (groups) {
      for (const group of [...staticGroups, ...animatedGroups]) {
        if (!groups.includes(group)) warn(`policy ${name} group ${group} missing from ${name}.obj`);
      }
    }
    if (materials) {
      for (const material of splitList(row.materials)) {
        if (!materials.includes(material)) warn(`policy ${name} material ${material} missing from ${name}.mtl`);
      }
    }
  }
}
for (const name of registry) {
  if (!seen.has(name)) fail(`policy missing machine ${name}`);
}

// Generated resources may live under src/main/resources or src/generated/resources (P5 datagen).
function assetRoots(module) {
  return [
    path.join(ROOT, module, 'src/main/resources/assets'),
    path.join(ROOT, module, 'src/generated/resources/assets')
  ].filter(exists);
}

// ------------------------------------------------------- static model loader
function blockModelFiles() {
  const files = [];
  for (const module of MODULES) {
    for (const assets of assetRoots(module)) {
      for (const namespace of fs.readdirSync(assets, { withFileTypes: true })) {
        if (!namespace.isDirectory()) continue;
        const dir = path.join(assets, namespace.name, 'models/block');
        if (!exists(dir)) continue;
        for (const file of fs.readdirSync(dir)) {
          if (file.endsWith('.json')) files.push(path.join(dir, file));
        }
      }
    }
  }
  return files;
}

function sliceDirExists(namespace, dir) {
  for (const module of MODULES) {
    for (const assets of assetRoots(module)) {
      const base = path.join(assets, namespace, dir);
      if (exists(base)) return true;
    }
  }
  return false;
}

let staticModelCount = 0;
for (const file of blockModelFiles()) {
  const label = path.relative(ROOT, file);
  let json;
  try {
    json = JSON.parse(read(file));
  } catch (e) {
    fail(`${label}: invalid JSON (${e.message})`);
    continue;
  }
  if (json.loader !== 'fireflytechcore:static_machine') continue;
  staticModelCount++;
  const mode = String(json.mode || 'auto').toLowerCase();
  if (!['whole', 'slice', 'auto'].includes(mode)) {
    fail(`${label}: invalid static_machine mode ${json.mode}`);
  }
  if (mode === 'whole' || (mode === 'auto' && !json.machine)) {
    if (!json.model) fail(`${label}: static_machine ${mode} requires model`);
    else if (!resolveResource(json.model, 'model')) warn(`${label}: model ${json.model} not found`);
  } else if (mode === 'auto' && json.machine && !json.model) {
    warn(`${label}: auto without model; slice path assumed (add model for whole fallback)`);
  }
  const needsSlice = mode === 'slice' || (mode === 'auto' && json.machine);
  if (needsSlice) {
    if (!json.machine) fail(`${label}: static_machine slice requires machine`);
    if (!json.namespace) warn(`${label}: missing namespace (deprecated default hbm1201machine)`);
    const namespace = json.namespace || 'hbm1201machine';
    const slices = json.slices || `models/machines/slices/${json.machine}`;
    if (json.machine && !sliceDirExists(namespace, slices)) {
      warn(`${label}: slice directory ${namespace}:${slices} not found`);
    }
  }
  if (json.mtl_override && !resolveResource(json.mtl_override, 'model')) {
    warn(`${label}: mtl_override ${json.mtl_override} not found`);
  }
}

// ------------------------------------------------------------ item models
function itemModelFiles() {
  const files = [];
  for (const module of MODULES) {
    for (const assets of assetRoots(module)) {
      for (const namespace of fs.readdirSync(assets, { withFileTypes: true })) {
        if (!namespace.isDirectory()) continue;
        const dir = path.join(assets, namespace.name, 'models/item');
        if (!exists(dir)) continue;
        for (const file of fs.readdirSync(dir)) {
          if (file.endsWith('.json')) files.push(path.join(dir, file));
        }
      }
    }
  }
  return files;
}

for (const file of itemModelFiles()) {
  const label = path.relative(ROOT, file);
  let json;
  try {
    json = JSON.parse(read(file));
  } catch (e) {
    fail(`${label}: invalid JSON (${e.message})`);
    continue;
  }
  if (!json.model || !json.model.includes(':')) continue;
  if (json.model.startsWith('minecraft:')) continue;
  if (!resolveResource(json.model, 'model')) {
    warn(`${label}: item model ${json.model} not found`);
  } else if (json.model.endsWith('.obj')
      && objWithoutMaterial(resolveResource(json.model, 'model'))) {
    fail(`${label}: ${path.basename(json.model)} has faces but no usemtl (bakes to nothing)`);
  }
}

// -------------------------------------------------------------- descriptors
function descriptorFiles() {
  const files = [];
  for (const module of MODULES) {
    for (const assets of assetRoots(module)) {
      for (const namespace of fs.readdirSync(assets, { withFileTypes: true })) {
        if (!namespace.isDirectory()) continue;
        const dir = path.join(assets, namespace.name, 'render/machines');
        if (!exists(dir)) continue;
        for (const file of fs.readdirSync(dir)) {
          if (file.endsWith('.json')) files.push(path.join(dir, file));
        }
      }
    }
  }
  return files;
}

function resolveResource(id, kind) {
  if (!id || !id.includes(':')) return null;
  const [namespace, resource] = id.split(':');
  for (const module of MODULES) {
    for (const assets of assetRoots(module)) {
      const base = path.join(assets, namespace);
      if (!exists(base)) continue;
      const candidate = kind === 'model'
        ? path.join(base, resource)
        : path.join(base, 'textures', resource + '.png');
      if (exists(candidate)) return candidate;
      const withPng = kind === 'model' ? null : path.join(base, 'textures', resource + '.png.mcmeta');
      if (withPng && exists(withPng)) return withPng;
    }
  }
  return null;
}

const descriptors = descriptorFiles();
const parsedDescriptors = [];
for (const file of descriptors) {
  const label = path.relative(ROOT, file);
  let json;
  try {
    json = JSON.parse(read(file));
  } catch (e) {
    fail(`${label}: invalid JSON (${e.message})`);
    continue;
  }
  parsedDescriptors.push({ label, json });
  const schema = json.schema_version;
  if (schema !== 1) fail(`${label}: schema_version ${schema} != 1`);
  if (!json.machine || !/^[a-z0-9_.-]+:[a-z0-9_./-]+$/.test(json.machine)) {
    fail(`${label}: missing/invalid machine id`);
  }
  if (!BACKENDS.has(json.backend)) fail(`${label}: invalid backend ${json.backend}`);
  const backend = json.backend;
  if (!['VANILLA_CUBE', 'CUSTOM'].includes(backend) && !json.model) {
    fail(`${label}: model required for backend ${backend}`);
  }
  if (backend === 'CUSTOM' && !json.renderer) fail(`${label}: renderer required for CUSTOM`);
  if (backend !== 'VANILLA_CUBE' && (!json.materials || !Object.keys(json.materials).length)) {
    fail(`${label}: at least one material required`);
  }
  if (json.anchor && !ANCHORS.has(json.anchor)) fail(`${label}: invalid anchor ${json.anchor}`);
  if (json.anchor !== 'CELL' && json.anchor_cell) fail(`${label}: anchor_cell only valid for CELL`);
  if (json.anchor === 'CELL' && !json.anchor_cell) fail(`${label}: anchor_cell required for CELL`);
  const itemPose = json.item_pose;
  if (itemPose != null) {
    const pose = typeof itemPose === 'string' ? itemPose : itemPose.pose;
    if (pose != null && !['static', 'inventory', 'none'].includes(pose)) {
      fail(`${label}: invalid item_pose ${pose}`);
    }
  }
  if (json.display_item != null) {
    const display = json.display_item;
    if (typeof display !== 'object') fail(`${label}: display_item must be an object`);
    for (const key of ['translation', 'rotation']) {
      if (display[key] != null
          && (!Array.isArray(display[key]) || display[key].length !== 3)) {
        fail(`${label}: display_item.${key} must be [x,y,z]`);
      }
    }
    if (display.scale != null && !(display.scale > 0)) {
      fail(`${label}: display_item.scale must be > 0`);
    }
  }

  const staticGroups = Array.isArray(json.static_groups) ? json.static_groups : [];
  const animatedGroups = Array.isArray(json.animated_groups) ? json.animated_groups : [];
  const groups = new Set();
  for (const group of staticGroups) {
    if (!group || typeof group !== 'string') fail(`${label}: invalid static group`);
    else if (groups.has(group)) fail(`${label}: duplicate group ${group}`);
    else groups.add(group);
  }
  const animatedNames = new Set();
  for (const group of animatedGroups) {
    if (!group || typeof group !== 'object' || !group.group) {
      fail(`${label}: invalid animated group`);
      continue;
    }
    if (groups.has(group.group)) fail(`${label}: duplicate group ${group.group}`);
    else groups.add(group.group);
    animatedNames.add(group.group);
    const mode = String(group.mode || '').toUpperCase();
    if (!MODES.has(mode)) fail(`${label}: ${group.group} invalid mode ${group.mode}`);
    if (['CONTINUOUS', 'PROGRESS', 'DOOR', 'OSCILLATE', 'OSCILLATE_ROT', 'LID'].includes(mode)
        && !group.axis) {
      fail(`${label}: ${group.group} missing axis`);
    }
    if (['PROGRESS', 'DOOR'].includes(mode) && !group.state && !group.state_key) {
      fail(`${label}: ${group.group} missing state key`);
    }
    if (mode === 'CONDITIONAL' && !group.visible_if) {
      fail(`${label}: ${group.group} missing visible_if`);
    }
    if (mode === 'CUSTOM' && !group.controller) fail(`${label}: ${group.group} missing controller`);
  }
  for (const group of animatedGroups) {
    if (group.parent && !animatedNames.has(group.parent)) {
      fail(`${label}: ${group.group} unknown parent ${group.parent}`);
    }
  }
  for (const pass of (json.passes || [])) {
    if (!pass.group || !groups.has(pass.group)) fail(`${label}: pass targets unknown group ${pass.group}`);
    if (pass.blend && !BLENDS.has(String(pass.blend).toUpperCase())) {
      fail(`${label}: invalid blend ${pass.blend}`);
    }
    if (pass.lighting && !LIGHTING.has(String(pass.lighting).toUpperCase())) {
      fail(`${label}: invalid lighting ${pass.lighting}`);
    }
  }
  if (backend === 'STATIC' && animatedGroups.length) fail(`${label}: STATIC with animated groups`);
  if (backend === 'STATIC' && (json.passes || []).length) fail(`${label}: STATIC with passes`);
  if (backend === 'BER' && staticGroups.length) fail(`${label}: BER with static groups`);
  if (backend === 'HYBRID' && (!staticGroups.length || !animatedGroups.length)) {
    fail(`${label}: HYBRID requires static and animated groups`);
  }

  const modelFile = json.model ? resolveResource(json.model, 'model') : null;
  if (json.model && !modelFile) warn(`${label}: model ${json.model} not found in any module`);
  const objFile = modelFile && modelFile.endsWith('.obj')
    ? modelFile : (json.model && json.model.endsWith('.obj')
      ? resolveResource(json.model, 'model') : null);
  if (objFile) {
    const existing = objGroups(objFile);
    for (const group of groups) {
      if (!existing.includes(group)) fail(`${label}: group ${group} missing from ${path.basename(objFile)}`);
    }
    if (objWithoutMaterial(objFile)) {
      fail(`${label}: ${path.basename(objFile)} has faces but no usemtl (bakes to nothing)`);
    }
    if (objWithoutUv(objFile)) {
      fail(`${label}: ${path.basename(objFile)} has faces without vt (v//vn bakes to nothing)`);
    }
  }
  for (const material of Object.values(json.materials || {})) {
    if (!material.texture) fail(`${label}: material without texture`);
    // Vanilla textures are resolved from the vanilla atlas, not the mod's asset tree.
    else if (!String(material.texture).startsWith('minecraft:')
        && !resolveResource(material.texture, 'texture')) {
      warn(`${label}: material texture ${material.texture} not found`);
    }
  }
}

// Old centred OBJ + modern static loader: the +0.5 translation has to be in the vertex data.
for (const name of ['machine_uf6_tank.obj', 'machine_puf6_tank.obj']) {
  const file = path.join(MACH_RES, 'models/machines', name);
  if (objOffCentre(file)) {
    fail(`${name}: model is still centred on the origin; bake the old +0.5 x/z translation`);
  }
}

// Storage drum: the OBJ UVs come from the 160x132 drum_gray atlas. Binding the 16x16 GUI
// thumbnail made most UV islands sample transparent pixels (half a drum).
const drumMtl = path.join(MACH_RES, 'models/machines/machine_storage_drum.mtl');
for (const texture of mtlDiffuseMaps(drumMtl)) {
  if (!resolveResource(texture, 'texture')) {
    fail(`machine_storage_drum.mtl: diffuse map ${texture} not found`);
  }
  if (!texture.endsWith('drum_gray')) {
    fail(`machine_storage_drum.mtl: expected the drum_gray UV atlas, got ${texture}`);
  }
}

// R2.3: grouped descriptors should have pre-split assets; missing ones fall back to runtime
// full-OBJ filtering, which is allowed but should be visible in the audit.
for (const { label, json } of parsedDescriptors) {
  if (!json.machine || !['HYBRID', 'BER'].includes(json.backend)) continue;
  const [namespace, machinePath] = json.machine.split(':');
  const staticGroups = json.static_groups || [];
  const animatedGroups = (json.animated_groups || []).map((group) => group.group).filter(Boolean);
  const missing = [];
  if (staticGroups.length && !resolveResource(
    `${namespace}:models/machines/static/${machinePath}.obj`, 'model')) {
    missing.push('static');
  }
  for (const group of animatedGroups) {
    const safe = String(group).toLowerCase().replace(/[^a-z0-9_.-]/g, '_');
    if (!resolveResource(
      `${namespace}:models/machines/animated/${machinePath}/${safe}.obj`, 'model')) {
      missing.push(group);
    }
  }
  if (missing.length) {
    warn(`${label}: pre-split missing (${missing.join(', ')}); runtime split fallback`);
  }
}

// ------------------------------------------------------------------- report
const lines = [];
lines.push(`render audit: policy=${policy.length} static_models=${staticModelCount} descriptors=${descriptors.length}`);
lines.push(`FAIL=${failures.length} WARN=${warnings.length}`);
for (const item of failures) lines.push(`FAIL ${item}`);
for (const item of warnings) lines.push(`WARN ${item}`);
const report = lines.join('\n') + '\n';
fs.writeFileSync(path.join(ROOT, 'hbm_work/audit/render_audit.txt'), report);
process.stdout.write(report);
process.exit(failures.length ? 1 : 0);
