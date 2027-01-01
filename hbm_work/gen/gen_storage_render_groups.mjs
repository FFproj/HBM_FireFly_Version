#!/usr/bin/env node
// Adds the render-only groups used by the storage tank family (分析/201):
//
//   o Labels  - a 2 cm anchor quad buried inside the opaque body. The descriptor needs a real
//               group name to dispatch the CUSTOM controller (audit_render requires every listed
//               group to exist in the OBJ); the controller never renders it and draws the
//               danger diamonds itself.
//   o Fluid   - machine_orbus only: the old `sphere_uv.obj` (radius 1, origin) moved to the
//               machine centre, so FluidSphereController can scale/tint it like RenderOrbus.
//
//   node hbm_work/gen/gen_storage_render_groups.mjs [--force]
//
// Idempotent: groups that already exist are left alone unless --force replaces them.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const MODEL_DIR = path.join(RES, 'models/machines');
const SPHERE = 'C:/Users/Administrator/hbm_jar_x/assets/hbm/models/sphere_uv.obj';

// The old RenderOrbus drew no hazard diamond, so machine_orbus only gets the Fluid sphere.
const STORAGE = ['barrel_plastic', 'barrel_corroded', 'barrel_iron', 'barrel_steel',
  'barrel_tcalloy', 'barrel_antimatter', 'machine_bat9000', 'machine_orbus', 'machine_fluidtank'];
const NO_LABELS = new Set(['machine_orbus']);
/** Machines whose `Fluid` group is the sphere mesh (RenderOrbus) instead of a hidden anchor. */
const SPHERE_MODELS = new Set(['machine_orbus']);
/** Machines that need a `Fluid` group for the level box / sphere controller. */
const FLUID_GROUP = new Set(['machine_orbus', 'machine_bat9000']);
const ORBUS_SPHERE_CENTRE = [0.0, 2.5, 0.0];

const read = (file) => fs.readFileSync(file, 'utf8');
const round = (value) => Number(value.toFixed(6));

function groupNames(text) {
  return new Set([...text.matchAll(/^(?:o|g)\s+(.+?)\s*$/gm)].map((match) => match[1]));
}

/** Removes an existing `o <group>` block (faces until the next o/g) so --force can replace it. */
function dropGroup(text, group) {
  const lines = text.split(/\r?\n/);
  const kept = [];
  let inside = false;
  for (const line of lines) {
    const marker = /^(?:o|g)\s+(.+?)\s*$/.exec(line);
    if (marker) inside = marker[1] === group;
    if (!inside) kept.push(line);
  }
  return kept.join('\n');
}

function bodyCentre(text) {
  const min = [Infinity, Infinity, Infinity];
  const max = [-Infinity, -Infinity, -Infinity];
  for (const line of text.split(/\r?\n/)) {
    if (!line.startsWith('v ')) continue;
    const p = line.slice(2).trim().split(/\s+/).map(Number);
    for (let i = 0; i < 3; i++) {
      min[i] = Math.min(min[i], p[i]);
      max[i] = Math.max(max[i], p[i]);
    }
  }
  return min.map((value, i) => round((value + max[i]) / 2));
}

function anchorGroup(centre, vertBase, size = 0.02, group = 'Labels') {
  const [x, y, z] = centre;
  const h = size / 2;
  const lines = [`o ${group}`, 'usemtl hbm'];
  lines.push(`v ${round(x - h)} ${round(y - h)} ${round(z)}`);
  lines.push(`v ${round(x - h)} ${round(y + h)} ${round(z)}`);
  lines.push(`v ${round(x + h)} ${round(y + h)} ${round(z)}`);
  lines.push(`v ${round(x + h)} ${round(y - h)} ${round(z)}`);
  lines.push(`f ${vertBase + 1} ${vertBase + 2} ${vertBase + 3} ${vertBase + 4}`);
  return lines.join('\n');
}

/** Re-indexes sphere_uv.obj into the target OBJ and translates it to the machine centre. */
function sphereGroup(targetText, centre) {
  const source = read(SPHERE);
  const vs = [];
  const vts = [];
  const vns = [];
  const faces = [];
  for (const line of source.split(/\r?\n/)) {
    const trimmed = line.trim();
    if (trimmed.startsWith('v ')) {
      const p = trimmed.slice(2).trim().split(/\s+/).map(Number);
      vs.push([p[0] + centre[0], p[1] + centre[1], p[2] + centre[2]]);
    } else if (trimmed.startsWith('vt ')) vts.push(trimmed.slice(3).trim());
    else if (trimmed.startsWith('vn ')) vns.push(trimmed.slice(3).trim());
    else if (trimmed.startsWith('f ')) faces.push(trimmed.slice(2).trim());
  }
  const vBase = countPrefix(targetText, 'v ');
  const vtBase = countPrefix(targetText, 'vt ');
  const vnBase = countPrefix(targetText, 'vn ');
  const lines = ['o Fluid', 'usemtl hbm'];
  for (const [x, y, z] of vs) lines.push(`v ${round(x)} ${round(y)} ${round(z)}`);
  for (const vt of vts) lines.push(`vt ${vt}`);
  for (const vn of vns) lines.push(`vn ${vn}`);
  for (const face of faces) {
    lines.push(`f ${face.split(/\s+/).map((token) => {
      const [v, vt, vn] = token.split('/');
      return [Number(v) + vBase, Number(vt) + vtBase, Number(vn) + vnBase].join('/');
    }).join(' ')}`);
  }
  return lines.join('\n');
}

function countPrefix(text, prefix) {
  return text.split(/\r?\n/).filter((line) => line.startsWith(prefix)).length;
}

/** Guards against stale face indices after a group rewrite (they bake to `v undefined`). */
function validate(text, machine) {
  const count = { v: countPrefix(text, 'v '), vt: countPrefix(text, 'vt '), vn: countPrefix(text, 'vn ') };
  for (const match of text.matchAll(/^f (.+)$/gm)) {
    for (const token of match[1].trim().split(/\s+/)) {
      const [v, vt, vn] = token.split('/').map(Number);
      if (v > count.v || (vt || 0) > count.vt || (vn || 0) > count.vn) {
        throw new Error(`${machine}: face ${token} out of range (v=${count.v} vt=${count.vt} vn=${count.vn})`);
      }
    }
  }
}

let changed = 0;
const force = process.argv.includes('--force');

for (const machine of STORAGE) {
  const file = path.join(MODEL_DIR, `${machine}.obj`);
  if (!fs.existsSync(file)) {
    console.warn(`skip ${machine}: no OBJ`);
    continue;
  }
  let text = read(file);
  const groups = groupNames(text);
  const wanted = [];
  const wantLabels = !NO_LABELS.has(machine);
  let dropped = false;
  if (!wantLabels && groups.has('Labels')) {
    text = dropGroup(text, 'Labels');
    dropped = true;
    console.log(`${machine}: dropped stale Labels anchor`);
  }
  if (wantLabels && (!groups.has('Labels') || force)) wanted.push('Labels');
  if (FLUID_GROUP.has(machine) && (!groups.has('Fluid') || force)) wanted.push('Fluid');
  if (!wanted.length) {
    if (dropped) fs.writeFileSync(file, text);
    else console.log(`${machine}: up to date`);
    continue;
  }
  for (const group of wanted) text = dropGroup(text, group);
  if (!text.endsWith('\n')) text += '\n';
  const centre = machine === 'machine_orbus' ? ORBUS_SPHERE_CENTRE : bodyCentre(text);
  if (wanted.includes('Labels')) {
    text += `\n${anchorGroup(centre, countPrefix(text, 'v '))}\n`;
  }
  if (wanted.includes('Fluid')) {
    text += SPHERE_MODELS.has(machine)
      ? `\n${sphereGroup(text, ORBUS_SPHERE_CENTRE)}\n`
      : `\n${anchorGroup(centre, countPrefix(text, 'v '), 0.02, 'Fluid')}\n`;
  }
  validate(text, machine);
  fs.writeFileSync(file, text);
  changed++;
  console.log(`${machine}: +[${wanted.join(', ')}] at ${centre.join(',')}`);
}
console.log(`updated ${changed} model(s)`);
