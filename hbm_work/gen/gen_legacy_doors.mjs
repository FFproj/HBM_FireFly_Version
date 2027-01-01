#!/usr/bin/env node
// Batch 1044: legacy DoorDecl doors/hatches assets.
//
//   node hbm_work/gen/gen_legacy_doors.mjs
//
// Old/community OBJ models are kept in their original centred frame; the BER applies the old
// renderer transforms (facing rotation + per-group animation). Every group is listed as an
// animated BER group so nothing is chunk-baked (the block model's static model is empty).
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine');
const RES = path.join(MACH, 'src/main/resources/assets/hbm1201machine');
const DATA = path.join(MACH, 'src/main/resources/data/hbm1201machine');
const OLD = path.join(ROOT, 'hbm_work/audit/jarclasses/assets/hbm');
const COM = path.join(ROOT, 'hbm_work/tmp/comunity/cls/hbm-all/assets/hbm');

const read = (f) => fs.readFileSync(f, 'utf8');
const write = (f, text) => { fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, text.endsWith('\n') ? text : text + '\n'); };
const writeJson = (f, o) => write(f, JSON.stringify(o, null, 2));
const copy = (a, b) => { fs.mkdirSync(path.dirname(b), { recursive: true }); fs.copyFileSync(a, b); };
const exists = (f) => fs.existsSync(f);

// id -> { obj, texture(s), material mapping }
const DOORS = [
  { id: 'fire_door', obj: path.join(OLD, 'models/pheodoors/fire_door.obj'), tex: { hbm: path.join(OLD, 'textures/models/pheodoors/fire_door.png') } },
  { id: 'secure_access_door', obj: path.join(OLD, 'models/pheodoors/secure_door.obj'), tex: { hbm: path.join(OLD, 'textures/models/pheodoors/secure_door.png') } },
  { id: 'sliding_seal_door', obj: path.join(OLD, 'models/pheodoors/seal_door.obj'), tex: { hbm: path.join(OLD, 'textures/models/pheodoors/seal_door.png') } },
  { id: 'sliding_blast_door', obj: path.join(OLD, 'models/pheodoors/blast_door.obj'), tex: { hbm: path.join(OLD, 'textures/models/pheodoors/blast_door.png') } },
  { id: 'qe_sliding_door', obj: path.join(OLD, 'models/pheodoors/sliding_door.obj'), tex: { hbm: path.join(OLD, 'textures/models/pheodoors/sliding_door.png') } },
  { id: 'round_airlock_door', obj: path.join(OLD, 'models/pheodoors/airlock_door.obj'), tex: { hbm: path.join(OLD, 'textures/models/pheodoors/airlock_door.png') } },
  { id: 'qe_containment', obj: path.join(OLD, 'models/pheodoors/containment_door.obj'), tex: { hbm: path.join(OLD, 'textures/models/pheodoors/containment_door.png') } },
  { id: 'large_vehicle_door', obj: path.join(OLD, 'models/pheodoors/vehicle_door.obj'), tex: { hbm: path.join(OLD, 'textures/models/pheodoors/vehicle_door.png') } },
  { id: 'water_door', obj: path.join(OLD, 'models/pheodoors/water_door.obj'), tex: { hbm: path.join(OLD, 'textures/models/pheodoors/water_door.png') } },
  { id: 'cargo_door', obj: path.join(COM, 'models/pheodoors/cargo_door.obj'), tex: { hbm: path.join(COM, 'textures/models/pheodoors/cargo_door.png') } },
  { id: 'vault_door', obj: path.join(OLD, 'models/pheodoors/vault_door.obj'), tex: {
      hbm: path.join(OLD, 'textures/models/pheodoors/vault/vault_door_3.png'),
      label: path.join(OLD, 'textures/models/pheodoors/vault/label_101.png')
    }, groupMaterial: (g) => (g === 'Label' ? 'label' : 'hbm') },
  { id: 'silo_hatch', obj: path.join(OLD, 'models/doors/silo_hatch.obj'), tex: { hbm: path.join(OLD, 'textures/models/doors/silo_hatch.png') } },
  { id: 'silo_hatch_large', obj: path.join(OLD, 'models/doors/silo_hatch_large.obj'), tex: { hbm: path.join(OLD, 'textures/models/doors/silo_hatch_large.png') } }
];

function rewriteObj(text, materialForGroup) {
  const out = [];
  let group = '';
  let material = null;
  for (const raw of text.split(/\r?\n/)) {
    const line = raw.trim();
    if (!line || line.startsWith('#')) continue;
    if (line.startsWith('mtllib ') || line.startsWith('usemtl ')) continue;
    if (line.startsWith('o ') || line.startsWith('g ')) {
      group = line.slice(2).trim();
      out.push(line);
      continue;
    }
    if (line.startsWith('f ')) {
      const mat = materialForGroup(group);
      if (mat !== material) {
        out.push(`usemtl ${mat}`);
        material = mat;
      }
      out.push(line);
      continue;
    }
    out.push(line);
  }
  return out.join('\n');
}

function groupsOf(objText) {
  const groups = [];
  const faces = new Map();
  let current = null;
  for (const line of objText.split(/\r?\n/)) {
    const m = line.match(/^(?:o|g)\s+(.+?)\s*$/);
    if (m) {
      current = m[1];
      if (!groups.includes(current)) groups.push(current);
      if (!faces.has(current)) faces.set(current, 0);
    } else if (line.startsWith('f ') && current !== null) {
      faces.set(current, (faces.get(current) ?? 0) + 1);
    }
  }
  return groups.filter((g) => (faces.get(g) ?? 0) > 0);
}

// Merge the four blast door parts into one multi-group OBJ.
function mergeBlastDoor() {
  const parts = [
    ['Base', 'blast_door_base.obj', 'base'],
    ['Block', 'blast_door_block.obj', 'block'],
    ['Tooth', 'blast_door_tooth.obj', 'tooth'],
    ['Slider', 'blast_door_slider.obj', 'slider']
  ];
  let vBase = 0, vtBase = 0, vnBase = 0;
  const out = ['# Merged from old blast_door_{base,block,tooth,slider}.obj'];
  const used = {};
  for (const [group, file, mat] of parts) {
    const text = read(path.join(COM, 'models/doors', file));
    const v = [], vt = [], vn = [], faces = [];
    for (const raw of text.split(/\r?\n/)) {
      const line = raw.trim();
      if (line.startsWith('v ')) v.push(line);
      else if (line.startsWith('vt ')) vt.push(line);
      else if (line.startsWith('vn ')) vn.push(line);
      else if (line.startsWith('f ')) faces.push(line);
    }
    used[group] = faces.length;
    out.push(`o ${group}`);
    for (const l of v) out.push(l);
    for (const l of vt) out.push(l);
    for (const l of vn) out.push(l);
    out.push(`usemtl ${mat}`);
    for (const l of faces) {
      const tokens = l.slice(2).trim().split(/\s+/).map((t) => {
        const [a, b, c] = t.split('/');
        return [
          a ? Number(a) + vBase : '',
          b ? Number(b) + vtBase : '',
          c ? Number(c) + vnBase : ''
        ].join('/');
      });
      out.push(`f ${tokens.join(' ')}`);
    }
    vBase += v.length; vtBase += vt.length; vnBase += vn.length;
  }
  return { text: out.join('\n'), groups: parts.map((p) => p[0]), materials: parts.map((p) => p[2]) };
}

for (const door of DOORS) {
  const id = door.id;
  const matFor = door.groupMaterial ?? (() => 'hbm');
  let text = rewriteObj(read(door.obj), matFor);
  const groups = groupsOf(text);
  write(path.join(RES, `models/machines/${id}.obj`), text);

  const materials = {};
  const matKeys = new Set(Object.values(door.tex).map((_, i) => Object.keys(door.tex)[i]));
  for (const key of matKeys) {
    const textureName = `legacy_${id}${key === 'hbm' ? '' : '_' + key}`;
    copy(door.tex[key], path.join(RES, `textures/block/${textureName}.png`));
    write(path.join(RES, `models/machines/${id}.mtl`), '');
    write(path.join(RES, `models/machines/${id}.mtl`),
      (fs.existsSync(path.join(RES, `models/machines/${id}.mtl`))
        ? '' : '') + '');
  }
  // Rewrite MTL cleanly with all materials.
  {
    const lines = [];
    for (const key of matKeys) {
      const textureName = `legacy_${id}${key === 'hbm' ? '' : '_' + key}`;
      lines.push(`newmtl ${key}`);
      lines.push(`map_Kd hbm1201machine:block/${textureName}`);
      materials[key] = {
        texture: `hbm1201machine:block/${textureName}`,
        render_type: 'cutout',
        cull: true
      };
    }
    write(path.join(RES, `models/machines/${id}.mtl`), lines.join('\n'));
  }
  writeDoorAssets(id, groups, materials, door);
}

// Special blast door.
{
  const id = 'blast_door';
  const merged = mergeBlastDoor();
  write(path.join(RES, `models/machines/${id}.obj`), merged.text);
  const textures = {
    base: path.join(OLD, 'textures/models/blast_door_base.png'),
    block: path.join(OLD, 'textures/models/blast_door_block.png'),
    tooth: path.join(OLD, 'textures/models/blast_door_tooth.png'),
    slider: path.join(OLD, 'textures/models/blast_door_slider.png')
  };
  const materials = {};
  const lines = [];
  for (const [key, src] of Object.entries(textures)) {
    if (!exists(src)) throw new Error('missing ' + src);
    copy(src, path.join(RES, `textures/block/legacy_${id}_${key}.png`));
    lines.push(`newmtl ${key}`, `map_Kd hbm1201machine:block/legacy_${id}_${key}`);
    materials[key] = { texture: `hbm1201machine:block/legacy_${id}_${key}`, render_type: 'cutout', cull: true };
  }
  write(path.join(RES, `models/machines/${id}.mtl`), lines.join('\n'));
  writeDoorAssets(id, merged.groups, materials, { id, special: 'blast' });
}

// Transition seal (Collada converted OBJ + sampled node matrices).
{
  const id = 'transition_seal';
  const objSrc = path.join(COM, 'models/doors/seal.obj');
  const text = rewriteObj(read(objSrc), () => 'hbm');
  const groups = groupsOf(text);
  write(path.join(RES, `models/machines/${id}.obj`), text);
  copy(path.join(COM, 'textures/models/doors/transition_seal.png'),
    path.join(RES, 'textures/block/legacy_transition_seal.png'));
  const materials = { hbm: { texture: 'hbm1201machine:block/legacy_transition_seal', render_type: 'cutout', cull: true } };
  write(path.join(RES, `models/machines/${id}.mtl`), 'newmtl hbm\nmap_Kd hbm1201machine:block/legacy_transition_seal');
  writeDoorAssets(id, groups, materials, { id, special: 'seal' });

  // Compact animation matrices: all model groups, 577 frames, rounded to 5 decimals.
  const anim = JSON.parse(read(path.join(COM, 'models/doors/seal_animation.json')));
  const nodeMatrix = {};
  for (const node of anim.nodes) nodeMatrix[node.name] = node.matrix;
  const out = { frames: anim.frames, length: anim.length, groups: {} };
  for (const group of groups) {
    const frames = anim.transforms[group];
    if (frames) {
      // transforms arrays are row-major matrices; store them column-major for JOML set(float[]).
      out.groups[group] = frames.map((m) => {
        const cm = new Array(16);
        for (let r = 0; r < 4; r++) {
          for (let c = 0; c < 4; c++) cm[c * 4 + r] = m[r * 4 + c];
        }
        return cm.map((v) => Math.round(v * 1e5) / 1e5);
      });
    } else if (nodeMatrix[group]) {
      // nodes matrices are already column-major (bind pose).
      const m = nodeMatrix[group].map((v) => Math.round(v * 1e5) / 1e5);
      out.groups[group] = Array.from({ length: anim.frames }, () => m);
    } else {
      const m = [1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1];
      out.groups[group] = Array.from({ length: anim.frames }, () => m);
    }
  }
  write(path.join(RES, 'models/doors/seal_anim.json'), JSON.stringify(out));
}

function writeDoorAssets(id, groups, materials, decl) {
  const modelRl = `hbm1201machine:models/machines/${id}.obj`;
  const descriptor = {
    schema_version: 1,
    machine: `hbm1201machine:${id}`,
    backend: 'BER',
    model: modelRl,
    anchor: 'MASTER',
    materials,
    static_groups: [],
    animated_groups: groups.map((g) => ({
      group: g, axis: 'Y', mode: 'PROGRESS', state: 'progress', distance: 0
    })),
    item_pose: 'static'
  };
  writeJson(path.join(RES, `render/machines/${id}.json`), descriptor);

  const particle = Object.values(materials)[0].texture;
  writeJson(path.join(RES, `models/block/${id}.json`), {
    loader: 'fireflytechcore:static_machine',
    machine: id,
    namespace: 'hbm1201machine',
    model: modelRl,
    mtl_override: `hbm1201machine:models/machines/${id}.mtl`,
    automatic_culling: false,
    ambientocclusion: false,
    flip_v: true,
    emissive_ambient: false,
    textures: { particle },
    render_type: 'cutout',
    mode: 'whole'
  });

  const variants = {};
  for (const facing of ['east', 'south', 'west', 'north']) {
    for (const open of ['false', 'true']) {
      variants[`facing=${facing},open=${open}`] = { model: `hbm1201machine:block/${id}` };
    }
  }
  writeJson(path.join(RES, `blockstates/${id}.json`), { variants });

  writeJson(path.join(DATA, `loot_tables/blocks/${id}.json`), {
    type: 'minecraft:block',
    pools: [{
      rolls: 1,
      bonus_rolls: 0,
      entries: [{ type: 'minecraft:item', name: `hbm1201machine:${id}` }],
      conditions: [{ condition: 'minecraft:survives_explosion' }]
    }]
  });
}

// Part block assets.
writeJson(path.join(RES, 'models/block/legacy_door_part.json'), {
  textures: { particle: 'hbm1201machine:block/block_steel' }
});
{
  const variants = {};
  for (const facing of ['east', 'south', 'west', 'north']) {
    for (const open of ['false', 'true']) {
      variants[`facing=${facing},open=${open}`] = { model: 'hbm1201machine:block/legacy_door_part' };
    }
  }
  writeJson(path.join(RES, 'blockstates/legacy_door_part.json'), { variants });
}

console.log('legacy door assets generated');
