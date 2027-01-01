#!/usr/bin/env node
// Batch 1045: second acceptance batch assets.
//   - crate_can old conservereate OBJ + 32x32 atlas
//   - pole_top old antenna_top OBJ + deco_pole_top 20x20
//   - pipe_anchor / exhaust_pipe_anchor old Anchor OBJ per facing
//   - steel_grate / steel_grate_wide heights 0..9 (old models, wide top)
//   - item_endpoint old pneumatic exporter/importer textures
//   - press_preheater animated texture .mcmeta
//   - machine_precass 3x3x3 assembly-machine model with precass texture
import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const OLD = path.join(ROOT, 'hbm_work/audit/jarclasses/assets/hbm');
const COM = path.join(ROOT, 'hbm_work/tmp/comunity/cls/hbm-all/assets/hbm');

const read = (f) => fs.readFileSync(f, 'utf8');
const write = (f, s) => { fs.mkdirSync(path.dirname(f), { recursive: true }); fs.writeFileSync(f, s.endsWith('\n') ? s : s + '\n'); };
const writeJson = (f, o) => write(f, JSON.stringify(o, null, 2));
const copy = (a, b) => { fs.mkdirSync(path.dirname(b), { recursive: true }); fs.copyFileSync(a, b); };
const exists = (f) => fs.existsSync(f);

// ---------- tiny OBJ helpers ----------
function parseObj(text) {
  const v = [], vt = [], vn = [], faces = [];
  let group = null;
  for (const raw of text.split(/\r?\n/)) {
    const line = raw.trim();
    if (!line || line.startsWith('#')) continue;
    if (line.startsWith('o ') || line.startsWith('g ')) group = line.slice(2).trim();
    else if (line.startsWith('v ')) v.push(line.slice(2).trim().split(/\s+/).map(Number));
    else if (line.startsWith('vt ')) vt.push(line.slice(2).trim());
    else if (line.startsWith('vn ')) vn.push(line.slice(2).trim());
    else if (line.startsWith('f ')) faces.push({ group, tokens: line.slice(2).trim().split(/\s+/) });
  }
  return { v, vt, vn, faces };
}
function emitObj(parsed, keepGroups, transform, outGroupName = null) {
  const keep = parsed.faces.filter(f => f.group !== null && (!keepGroups || keepGroups.has(f.group)));
  const usedV = new Set(), usedVT = new Set(), usedVN = new Set();
  for (const f of keep) for (const t of f.tokens) {
    const [a, b, c] = t.split('/');
    if (a) usedV.add(Number(a)); if (b) usedVT.add(Number(b)); if (c) usedVN.add(Number(c));
  }
  const sortNum = (s) => [...s].sort((a, b) => a - b);
  const vMap = new Map(sortNum(usedV).map((idx, i) => [idx, i + 1]));
  const vtMap = new Map(sortNum(usedVT).map((idx, i) => [idx, i + 1]));
  const vnMap = new Map(sortNum(usedVN).map((idx, i) => [idx, i + 1]));
  const out = ['# generated for batch 1045', 'mtllib placeholder.mtl'];
  let lastGroup = null;
  // vertices first (OBJ allows v/vt/vn anywhere, but keep canonical)
  for (const idx of sortNum(usedV)) {
    const p = transform ? transform(parsed.v[idx - 1].slice()) : parsed.v[idx - 1];
    out.push(`v ${p.map(n => (Math.abs(n) < 1e-9 ? 0 : +n.toFixed(6))).join(' ')}`);
  }
  for (const idx of sortNum(usedVT)) out.push(`vt ${parsed.vt[idx - 1]}`);
  for (const idx of sortNum(usedVN)) out.push(`vn ${parsed.vn[idx - 1]}`);
  out.push('usemtl hbm');
  for (const f of keep) {
    const g = outGroupName ?? f.group;
    if (g !== lastGroup) { out.push(`o ${g}`); lastGroup = g; }
    const toks = f.tokens.map(t => {
      const [a, b, c] = t.split('/');
      return [a ? vMap.get(Number(a)) : '', b ? vtMap.get(Number(b)) : '', c ? vnMap.get(Number(c)) : ''].join('/');
    });
    out.push(`f ${toks.join(' ')}`);
  }
  // remove placeholder mtllib line; write proper one
  return out.filter(l => l !== 'mtllib placeholder.mtl').join('\n') + '\n';
}
function writeObjMtl(base, obj, mtlTexture) {
  writeObjsafe(base + '.obj', obj);
  write(base + '.mtl', `newmtl hbm\nmap_Kd ${mtlTexture}\n`);
}
function writeObjsafe(f, text) { write(f, text); }

// ---------- quaternion rotate for anchor (Minecraft Axis.XP/ZP) ----------
function rotMat(axis, deg) {
  const a = deg * Math.PI / 360;
  const s = Math.sin(a), c = Math.cos(a);
  const x = axis === 'x' ? s : 0, y = axis === 'y' ? s : 0, z = axis === 'z' ? s : 0, w = c;
  return [
    [1 - 2 * (y * y + z * z), 2 * (x * y - w * z), 2 * (x * z + w * y)],
    [2 * (x * y + w * z), 1 - 2 * (x * x + z * z), 2 * (y * z - w * x)],
    [2 * (x * z - w * y), 2 * (y * z + w * x), 1 - 2 * (x * x + y * y)]
  ];
}
function mul(m, v) {
  return [
    m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
    m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
    m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2]
  ];
}

// ---------- 1. crate_can ----------
{
  const raw = parseObj(read(path.join(OLD, 'models/blocks/conservecrate.obj')));
  const world = emitObj(raw, null, p => [p[0] + 0.5, p[1], p[2] + 0.5], 'Cube.001');
  const base = path.join(RES, 'models/machines/crate_can');
  writeObjMtl(base, world, 'hbm1201machine:block/crate_can');
  copy(path.join(OLD, 'textures/blocks/crate_can.png'), path.join(RES, 'textures/block/crate_can.png'));
  writeJson(path.join(RES, 'models/block/crate_can.json'), {
    loader: 'fireflytechcore:static_machine', machine: 'crate_can', namespace: 'hbm1201machine',
    model: 'hbm1201machine:models/machines/crate_can.obj',
    mtl_override: 'hbm1201machine:models/machines/crate_can.mtl',
    automatic_culling: false, ambientocclusion: false, flip_v: true, emissive_ambient: false,
    textures: { particle: 'hbm1201machine:block/crate_can' }, render_type: 'cutout', mode: 'whole'
  });
  writeJson(path.join(RES, 'blockstates/crate_can.json'), { variants: { '': { model: 'hbm1201machine:block/crate_can' } } });
  const display = standardBlockDisplay(0.5);
  writeJson(path.join(RES, 'models/item/crate_can.json'), {
    loader: 'fireflytechcore:static_machine',
    model: 'hbm1201machine:models/machines/crate_can.obj',
    mtl_override: 'hbm1201machine:models/machines/crate_can.mtl',
    flip_v: true, emissive_ambient: false, automatic_culling: false,
    textures: { particle: 'hbm1201machine:block/crate_can' }, render_type: 'cutout', display
  });
}

// ---------- 2. pole_top (antenna_top) ----------
{
  const raw = parseObj(read(path.join(OLD, 'models/blocks/antenna_top.obj')));
  if (!exists(path.join(RES, 'textures/block/deco_pole_top.png'))) {
    copy(path.join(OLD, 'textures/blocks/deco_pole_top.png'), path.join(RES, 'textures/block/deco_pole_top.png'));
  }
  const world = emitObj(raw, null, p => [p[0] + 0.5, p[1], p[2] + 0.5], 'Anchor');
  const base = path.join(RES, 'models/machines/pole_top');
  writeObjMtl(base, world, 'hbm1201machine:block/deco_pole_top');
  writeJson(path.join(RES, 'models/block/pole_top.json'), {
    loader: 'fireflytechcore:static_machine', machine: 'pole_top', namespace: 'hbm1201machine',
    model: 'hbm1201machine:models/machines/pole_top.obj',
    mtl_override: 'hbm1201machine:models/machines/pole_top.mtl',
    automatic_culling: false, ambientocclusion: false, flip_v: true, emissive_ambient: false,
    textures: { particle: 'hbm1201machine:block/deco_pole_top' }, render_type: 'cutout', mode: 'whole'
  });
  const variants = {};
  for (const facing of ['east', 'south', 'west', 'north']) variants[`facing=${facing}`] = { model: 'hbm1201machine:block/pole_top' };
  writeJson(path.join(RES, 'blockstates/pole_top.json'), { variants });
  writeJson(path.join(RES, 'models/item/pole_top.json'), {
    loader: 'fireflytechcore:static_machine',
    model: 'hbm1201machine:models/machines/pole_top.obj',
    mtl_override: 'hbm1201machine:models/machines/pole_top.mtl',
    flip_v: true, emissive_ambient: false, automatic_culling: false,
    textures: { particle: 'hbm1201machine:block/deco_pole_top' }, render_type: 'cutout', display: standardBlockDisplay(0.55)
  });
}

// ---------- 3. pipe anchors (old Anchor mesh, per facing + texture) ----------
{
  const raw = parseObj(read(path.join(OLD, 'models/network/pipe_anchor.obj')));
  copy(path.join(OLD, 'textures/models/network/pipe_anchor.png'), path.join(RES, 'textures/block/pipe_anchor.png'));
  copy(path.join(COM, 'textures/models/network/pipe_anchor_exhaust.png'), path.join(RES, 'textures/block/pipe_anchor_exhaust.png'));
  // facing -> [rotX, rotZ] from old RenderPipeAnchor
  const rots = { up: [0, 0], down: [180, 0], north: [90, 180], south: [90, 0], west: [90, 90], east: [90, 270] };
  for (const [facing, [rx, rz]] of Object.entries(rots)) {
    const Rx = rotMat('x', rx);
    const Rz = rotMat('z', rz);
    const transform = (p) => {
      let q = [p[0], p[1] - 0.5, p[2]];
      q = mul(Rz, q);
      q = mul(Rx, q);
      return [q[0] + 0.5, q[1] + 0.5, q[2] + 0.5];
    };
    const world = emitObj(raw, new Set(['Anchor']), transform, 'Anchor');
    // sanity: print bounds for debugging
    const pts = world.split(/\r?\n/).filter(l => l.startsWith('v ')).map(l => l.slice(2).split(' ').map(Number));
    const mn = [0, 1, 2].map(i => Math.min(...pts.map(p => p[i])).toFixed(3));
    const mx = [0, 1, 2].map(i => Math.max(...pts.map(p => p[i])).toFixed(3));
    for (const [id, tex, texName] of [
      ['pipe_anchor', 'block/pipe_anchor', 'pipe_anchor'],
      ['exhaust_pipe_anchor', 'block/pipe_anchor_exhaust', 'exhaust_pipe_anchor']
    ]) {
      const base = path.join(RES, `models/machines/${texName}_${facing}`);
      writeObjMtl(base, world, `hbm1201machine:${tex}`);
      writeJson(path.join(RES, `models/block/${id}_${facing}.json`), {
        loader: 'fireflytechcore:static_machine', machine: `${id}_${facing}`, namespace: 'hbm1201machine',
        model: `hbm1201machine:models/machines/${texName}_${facing}.obj`,
        mtl_override: `hbm1201machine:models/machines/${texName}_${facing}.mtl`,
        automatic_culling: false, ambientocclusion: false, flip_v: true, emissive_ambient: false,
        textures: { particle: `hbm1201machine:${tex}` }, render_type: 'cutout', mode: 'whole'
      });
    }
    console.log(`anchor ${facing} bounds ${mn} .. ${mx}`);
  }
  for (const id of ['pipe_anchor', 'exhaust_pipe_anchor']) {
    const file = path.join(RES, `blockstates/${id.replace('exhaust_pipe_anchor', 'exhaust_pipe_anchor')}.json`);
    const parts = [];
    for (const facing of ['down', 'up', 'north', 'south', 'west', 'east']) {
      parts.push({ when: { facing }, apply: { model: `hbm1201machine:block/${id}_${facing}` } });
    }
    writeJson(path.join(RES, `blockstates/${id}.json`), { multipart: parts });
    const tex = id === 'pipe_anchor' ? 'block/pipe_anchor' : 'block/pipe_anchor_exhaust';
    writeJson(path.join(RES, `models/item/${id}.json`), {
      loader: 'fireflytechcore:static_machine',
      model: `hbm1201machine:models/machines/${id}_up.obj`,
      mtl_override: `hbm1201machine:models/machines/${id}_up.mtl`,
      flip_v: true, emissive_ambient: false, automatic_culling: false,
      textures: { particle: `hbm1201machine:${tex}` }, render_type: 'cutout', display: standardBlockDisplay(0.7)
    });
  }
}

// ---------- 4. grates: heights 0..9 ----------
{
  const mk = (kind, wide) => {
    const endTex = wide ? 'hbm1201machine:block/grate_wide_top' : 'hbm1201machine:block/grate_top';
    const sideTex = 'hbm1201machine:block/grate_side';
    const variants = {};
    for (let h = 0; h <= 9; h++) {
      const fromY = h === 9 ? -2 : h * 2;
      const model = {
        parent: 'minecraft:block/block',
        render_type: 'minecraft:cutout',
        ambientocclusion: false,
        textures: { particle: endTex, end: endTex, side: sideTex },
        elements: [{
          from: [0, fromY, 0], to: [16, fromY + 2, 16],
          faces: {
            down: { texture: '#end', cullface: 'down' },
            up: { texture: '#end' },
            north: { texture: '#side' },
            south: { texture: '#side' },
            west: { texture: '#side' },
            east: { texture: '#side' }
          }
        }]
      };
      // height 8 box is above the block; drop cullface on down (renderer otherwise culls against air)
      if (h === 8) delete model.elements[0].faces.down.cullface;
      const modelName = kind === 'wide' ? `steel_grate_wide_${h}` : `steel_grate_${h}`;
      writeJson(path.join(RES, `models/block/${modelName}.json`), model);
      variants[`height=${h}`] = { model: `hbm1201machine:block/${modelName}` };
    }
    const blockId = kind === 'wide' ? 'steel_grate_wide' : 'steel_grate';
    writeJson(path.join(RES, `blockstates/${blockId}.json`), { variants });
    writeJson(path.join(RES, `models/item/${blockId}.json`), { parent: `hbm1201machine:block/${kind === 'wide' ? 'steel_grate_wide_0' : 'steel_grate_0'}` });
  };
  mk('grate', false);
  mk('wide', true);
}

// ---------- 5. item_endpoint old pneumatic exporter/importer textures ----------
{
  copy(path.join(COM, 'textures/blocks/pneumatic_storage_exporter.png'), path.join(RES, 'textures/block/item_endpoint_extract.png'));
  copy(path.join(COM, 'textures/blocks/pneumatic_storage_importer.png'), path.join(RES, 'textures/block/item_endpoint_insert.png'));
  // old models are cube_all; keep current JSONs but point to the copied textures (already do).
}

// ---------- 6. press_preheater animation ----------
{
  copy(path.join(OLD, 'textures/blocks/press_preheater.png'), path.join(RES, 'textures/block/press_preheater.png'));
  copy(path.join(OLD, 'textures/blocks/press_preheater.png.mcmeta'), path.join(RES, 'textures/block/press_preheater.png.mcmeta'));
  writeJson(path.join(RES, 'models/block/press_preheater.json'), {
    parent: 'minecraft:block/cube_all', textures: { all: 'hbm1201machine:block/press_preheater' }
  });
  writeJson(path.join(RES, 'blockstates/press_preheater.json'), { variants: { '': { model: 'hbm1201machine:block/press_preheater' } } });
  writeJson(path.join(RES, 'models/item/press_preheater.json'), { parent: 'hbm1201machine:block/press_preheater' });
}

// ---------- 7. machine_precass: assembly-machine mesh with precass texture ----------
{
  copy(path.join(OLD, 'textures/models/machines/precass.png'), path.join(RES, 'textures/block/machine_precass.png'));
  const srcObj = path.join(RES, 'models/machines/machine_assembly_machine.obj');
  const dstObj = path.join(RES, 'models/machines/machine_precass.obj');
  copy(srcObj, dstObj);
  write(path.join(RES, 'models/machines/machine_precass.mtl'), 'newmtl hbm\nmap_Kd hbm1201machine:block/machine_precass\n');
  const baseDesc = JSON.parse(read(path.join(RES, 'render/machines/machine_assembly_machine.json')));
  baseDesc.machine = 'hbm1201machine:machine_precass';
  baseDesc.model = 'hbm1201machine:models/machines/machine_precass.obj';
  baseDesc.materials.hbm.texture = 'hbm1201machine:block/machine_precass';
  baseDesc.item_model = 'hbm1201machine:models/item/machine_precass.json';
  writeJson(path.join(RES, 'render/machines/machine_precass.json'), baseDesc);
  writeJson(path.join(RES, 'models/block/machine_precass.json'), {
    loader: 'fireflytechcore:static_machine', model: 'hbm1201machine:models/machines/machine_precass.obj',
    mtl_override: 'hbm1201machine:models/machines/machine_precass.mtl',
    automatic_culling: false, ambientocclusion: false, flip_v: true, emissive_ambient: false,
    textures: { particle: 'hbm1201machine:block/machine_precass' }, render_type: 'cutout', mode: 'whole',
    machine: 'machine_precass', namespace: 'hbm1201machine'
  });
  writeJson(path.join(RES, 'blockstates/machine_precass.json'), {
    variants: {
      'facing=north': { model: 'hbm1201machine:block/machine_precass', y: 180 },
      'facing=east': { model: 'hbm1201machine:block/machine_precass', y: 270 },
      'facing=south': { model: 'hbm1201machine:block/machine_precass', y: 0 },
      'facing=west': { model: 'hbm1201machine:block/machine_precass', y: 90 }
    }
  });
  const asmItem = JSON.parse(read(path.join(RES, 'models/item/machine_assembly_machine.json')));
  asmItem.model = 'hbm1201machine:models/machines/machine_precass.obj';
  asmItem.mtl_override = 'hbm1201machine:models/machines/machine_precass.mtl';
  asmItem.textures.particle = 'hbm1201machine:block/machine_precass';
  writeJson(path.join(RES, 'models/item/machine_precass.json'), asmItem);
  // part block state/model/item for the 3x3x3 slice cells
  copy(path.join(RES, 'models/block/machine_part_machine_assembly_machine.json'),
    path.join(RES, 'models/block/machine_part_machine_precass.json'));
  const partModel = JSON.parse(read(path.join(RES, 'models/block/machine_part_machine_precass.json')));
  partModel.textures = { particle: 'hbm1201machine:block/machine_precass' };
  writeJson(path.join(RES, 'models/block/machine_part_machine_precass.json'), partModel);
  const partStates = JSON.parse(read(path.join(RES, 'blockstates/machine_part_machine_assembly_machine.json')));
  for (const v of Object.values(partStates.variants)) v.model = 'hbm1201machine:block/machine_part_machine_precass';
  writeJson(path.join(RES, 'blockstates/machine_part_machine_precass.json'), partStates);
  writeJson(path.join(RES, 'models/item/machine_part_machine_precass.json'), {
    parent: 'minecraft:block/cube_all', textures: { all: 'hbm1201machine:block/machine_precass' }
  });
  writeJson(path.join(RES, 'loot_tables/blocks/machine_part_machine_precass.json'), {
    type: 'minecraft:block', pools: [{ rolls: 1, bonus_rolls: 0,
      entries: [{ type: 'minecraft:item', name: 'hbm1201machine:machine_part_machine_precass' }],
      conditions: [{ condition: 'minecraft:survives_explosion' }] }]
  });
  // pre-split static + animated group OBJs (uses descriptor + OBJ written above)
  execFileSync(process.execPath, [path.join(ROOT, 'hbm_work/gen/gen_group_models.mjs'), 'machine_precass'],
    { stdio: 'inherit' });
}

function standardBlockDisplay(scale) {
  const entry = { rotation: [30, 225, 0], translation: [0, 0, 0], scale: [scale, scale, scale] };
  return {
    gui: entry, ground: entry, fixed: { rotation: [0, 225, 0], translation: [0, 0, 0], scale: [scale, scale, scale] },
    thirdperson_righthand: entry, thirdperson_lefthand: entry,
    firstperson_righthand: { rotation: [0, 225, 0], translation: [0, 0, 0], scale: [scale, scale, scale] },
    firstperson_lefthand: { rotation: [0, 225, 0], translation: [0, 0, 0], scale: [scale, scale, scale] }
  };
}

console.log('batch 1045 assets generated');
