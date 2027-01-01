#!/usr/bin/env node
// Batch 1043 (first manual acceptance fixes): data/asset side.
//
//   node hbm_work/gen/gen_acceptance_fix_assets.mjs
//
// Fixes/converts:
//  - exposure chamber OBJ: old raw OBJ (extension -Z) -> SOUTH block frame with the beam arm on
//    -X, matching the old getAllDimensions cells and the existing power ports;
//  - cyclotron item display scale halved (0.5 -> 0.25);
//  - spotlight world OBJs translated to block center (origin-centered item OBJs kept);
//  - barbed wire family: old OBJ + 32x32 model textures + MTL + block/item models + facing states;
//  - twelve anvil OBJs/MTLs/models/blockstates/item models;
//  - steel wall/corner/roof/beam JSON models and blockstates from the old renderer shapes;
//  - difurnace extension: community 32x32 texture + OBJ/MTL converted to block space.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH_RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const NUC_RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201nuclear');
const OLD_JAR = path.join(ROOT, 'hbm_work/audit/jarclasses/assets/hbm');
const COMMUNITY = path.join(ROOT, 'hbm_work/tmp/comunity/cls/hbm-all/assets/hbm');

const read = (f) => fs.readFileSync(f, 'utf8');
const write = (f, text) => {
  fs.mkdirSync(path.dirname(f), { recursive: true });
  fs.writeFileSync(f, text.endsWith('\n') ? text : text + '\n');
};
const writeJson = (f, obj) => write(f, JSON.stringify(obj, null, 2));
const copy = (from, to) => {
  fs.mkdirSync(path.dirname(to), { recursive: true });
  fs.copyFileSync(from, to);
};
const fmt = (n) => {
  const s = String(Math.round(n * 1e6) / 1e6);
  return s === '-0' ? '0' : s;
};

function transformObj(text, point, normal) {
  const out = [];
  for (const line of text.split(/\r?\n/)) {
    if (line.startsWith('v ')) {
      const [x, y, z] = line.slice(2).trim().split(/\s+/).map(Number);
      const [nx, ny, nz] = point(x, y, z);
      out.push(`v ${fmt(nx)} ${fmt(ny)} ${fmt(nz)}`);
    } else if (line.startsWith('vn ')) {
      const [x, y, z] = line.slice(3).trim().split(/\s+/).map(Number);
      const [nx, ny, nz] = normal ? normal(x, y, z) : [x, y, z];
      const len = Math.hypot(nx, ny, nz) || 1;
      out.push(`vn ${fmt(nx / len)} ${fmt(ny / len)} ${fmt(nz / len)}`);
    } else {
      out.push(line);
    }
  }
  return out.join('\n');
}

// 1. Exposure chamber: raw old OBJ (center at origin, arm -Z) -> old NORTH/SOUTH cell frame
//    (add 0.5 X/Z then rotate CCW 90 around block centre: (x,z) -> (z,1-x)).
{
  const src = read(path.join(OLD_JAR, 'models/machines/exposure_chamber.obj'));
  const transformed = transformObj(src,
    (x, y, z) => [z + 0.5, y, 0.5 - x],
    (x, y, z) => [z, y, -x]);
  const header = [
    '# Exposure chamber: old exposure_chamber.obj rotated into the SOUTH cell frame',
    '# (arm on -X, matching old getAllDimensions and the five power port cells).',
    'mtllib machine_exposure_chamber.mtl',
    'usemtl hbm'
  ].join('\n');
  write(path.join(MACH_RES, 'models/machines/machine_exposure_chamber.obj'), header + '\n' + transformed);
}

// 2. Cyclotron item model: the GUI/third-person model was twice the reference size.
{
  const itemModel = path.join(MACH_RES, 'models/item/machine_cyclotron.json');
  const json = JSON.parse(read(itemModel));
  for (const [key, display] of Object.entries(json.display ?? {})) {
    if (!Array.isArray(display.scale)) continue;
    display.scale = display.scale.map((v) => (key === 'ground' || key.startsWith('thirdperson') ? 0.2 : 0.25));
  }
  writeJson(itemModel, json);
}

// 3. Spotlight: translate the world OBJ by (0, +0.5, +0.5). The original item OBJ stays
//    origin-centred because its item display transform was authored for that frame.
for (const lamp of ['cage_lamp', 'flood_lamp', 'fluorescent_lamp']) {
  const src = path.join(MACH_RES, 'models/machines', `${lamp}.obj`);
  const text = transformObj(read(src), (x, y, z) => [x, y + 0.5, z + 0.5]);
  write(path.join(MACH_RES, 'models/machines', `${lamp}_world.obj`),
    '# World-space copy: origin translated to block wall face (0, 0.5, 0.5).\n' + text);
}
for (const id of ['spotlight_incandescent', 'spotlight_incandescent_off',
  'spotlight_fluoro', 'spotlight_fluoro_off', 'spotlight_halogen', 'spotlight_halogen_off']) {
  const modelFile = path.join(MACH_RES, 'models/block', `${id}.json`);
  const json = JSON.parse(read(modelFile));
  json.model = json.model.replace('.obj', '_world.obj');
  writeJson(modelFile, json);
}

// 4. Barbed wire family.
const BARBED = [
  ['barbed_wire', 'barbed_wire_model'],
  ['barbed_wire_fire', 'barbed_wire_fire_model'],
  ['barbed_wire_poison', 'barbed_wire_poison_model'],
  ['barbed_wire_acid', 'barbed_wire_acid_model'],
  ['barbed_wire_wither', 'barbed_wire_wither_model'],
  ['barbed_wire_ultradeath', 'barbed_wire_ultradeath_model']
];
{
  // Old OBJ is centred around block origin in X/Z and y 0..1 -> translate +0.5 X/Z.
  const raw = read(path.join(OLD_JAR, 'models/blocks/barbed_wire.obj'));
  const lines = raw.split(/\r?\n/);
  const out = ['# Barbed wire: old barbed_wire.obj translated +0.5 X/Z into block space.', 'usemtl hbm'];
  for (const line of lines) {
    if (line.startsWith('v ')) {
      const [x, y, z] = line.slice(2).trim().split(/\s+/).map(Number);
      out.push(`v ${fmt(x + 0.5)} ${fmt(y)} ${fmt(z + 0.5)}`);
    } else out.push(line);
  }
  write(path.join(MACH_RES, 'models/blocks/barbed_wire.obj'), out.join('\n'));

  const itemDisplay = {
    gui: { rotation: [20, 45, 0], translation: [0, -1, 0], scale: [0.5, 0.5, 0.5] },
    ground: { rotation: [20, 45, 0], translation: [0, -1, 0], scale: [0.4, 0.4, 0.4] },
    fixed: { rotation: [0, 45, 0], translation: [0, -1, 0], scale: [0.5, 0.5, 0.5] },
    thirdperson_righthand: { rotation: [75, 45, 0], translation: [0, -1, 0], scale: [0.4, 0.4, 0.4] },
    thirdperson_lefthand: { rotation: [75, 45, 0], translation: [0, -1, 0], scale: [0.4, 0.4, 0.4] },
    firstperson_righthand: { rotation: [0, 45, 0], translation: [0, -1, 0], scale: [0.5, 0.5, 0.5] },
    firstperson_lefthand: { rotation: [0, 45, 0], translation: [0, -1, 0], scale: [0.5, 0.5, 0.5] }
  };
  const states = {
    variants: {
      'facing=south': { model: '' },
      'facing=west': { model: '', y: 90 },
      'facing=north': { model: '', y: 180 },
      'facing=east': { model: '', y: 270 }
    }
  };
  for (const [id, tex] of BARBED) {
    copy(path.join(OLD_JAR, 'textures/blocks', `${tex}.png`),
      path.join(MACH_RES, 'textures/block', `${tex}.png`));
    write(path.join(MACH_RES, 'models/blocks', `${id}.mtl`),
      `newmtl hbm\nmap_Kd hbm1201machine:block/${tex}`);
    const blockModel = {
      loader: 'fireflytechcore:static_machine',
      namespace: 'hbm1201machine',
      model: 'hbm1201machine:models/blocks/barbed_wire.obj',
      mtl_override: `hbm1201machine:models/blocks/${id}.mtl`,
      automatic_culling: false,
      ambientocclusion: false,
      flip_v: true,
      emissive_ambient: false,
      textures: { particle: `hbm1201machine:block/${tex}` },
      render_type: 'cutout',
      mode: 'whole'
    };
    writeJson(path.join(MACH_RES, 'models/block', `${id}.json`), blockModel);
    writeJson(path.join(MACH_RES, 'models/item', `${id}.json`), { ...blockModel, display: itemDisplay });
    const st = JSON.parse(JSON.stringify(states));
    for (const v of Object.values(st.variants)) v.model = `hbm1201machine:block/${id}`;
    writeJson(path.join(MACH_RES, 'blockstates', `${id}.json`), st);
  }
}

// 5. Anvils (nuclear module): old/community OBJ models + old block-state facing + display item.
const ANVILS = ['iron', 'lead', 'steel', 'desh', 'ferrouranium', 'saturnite',
  'bismuth_bronze', 'arsenic_bronze', 'schrabidate', 'dnt', 'osmiridium', 'murky'];
{
  const itemDisplay = {
    gui: { rotation: [20, 45, 0], translation: [0, 2, 2], scale: [0.55, 0.55, 0.55] },
    ground: { rotation: [20, 45, 0], translation: [0, 2, 2], scale: [0.45, 0.45, 0.45] },
    fixed: { rotation: [0, 45, 0], translation: [0, 2, 2], scale: [0.55, 0.55, 0.55] },
    thirdperson_righthand: { rotation: [75, 45, 0], translation: [0, 2, 2], scale: [0.45, 0.45, 0.45] },
    thirdperson_lefthand: { rotation: [75, 45, 0], translation: [0, 2, 2], scale: [0.45, 0.45, 0.45] },
    firstperson_righthand: { rotation: [0, 45, 0], translation: [0, 2, 2], scale: [0.55, 0.55, 0.55] },
    firstperson_lefthand: { rotation: [0, 45, 0], translation: [0, 2, 2], scale: [0.55, 0.55, 0.55] }
  };
  for (const mat of ANVILS) {
    const id = `anvil_${mat}`;
    let obj = read(path.join(COMMUNITY, `models/anvils/${id}.obj`));
    obj = obj.replace(/^mtllib .*$/m, `mtllib ${id}.mtl`);
    write(path.join(NUC_RES, `models/anvils/${id}.obj`), obj);
    write(path.join(NUC_RES, `models/anvils/${id}.mtl`),
      `newmtl AnvilMTL\nmap_Kd hbm1201nuclear:block/${id}`);
    const blockModel = {
      loader: 'fireflytechcore:static_machine',
      namespace: 'hbm1201nuclear',
      model: `hbm1201nuclear:models/anvils/${id}.obj`,
      mtl_override: `hbm1201nuclear:models/anvils/${id}.mtl`,
      automatic_culling: false,
      ambientocclusion: false,
      flip_v: true,
      emissive_ambient: false,
      textures: { particle: `hbm1201nuclear:block/${id}` },
      render_type: 'cutout',
      mode: 'whole'
    };
    writeJson(path.join(NUC_RES, `models/block/${id}.json`), blockModel);
    writeJson(path.join(NUC_RES, `models/item/${id}.json`), { ...blockModel, display: itemDisplay });
    writeJson(path.join(NUC_RES, `blockstates/${id}.json`), {
      variants: {
        'facing=south': { model: `hbm1201nuclear:block/${id}` },
        'facing=west': { model: `hbm1201nuclear:block/${id}`, y: 90 },
        'facing=north': { model: `hbm1201nuclear:block/${id}`, y: 180 },
        'facing=east': { model: `hbm1201nuclear:block/${id}`, y: 270 }
      }
    });
  }
}

// 6. Steel wall / corner / roof / beam JSON models.
{
  const face = (texture) => ({ texture });
  const allFaces = (texture) => ({
    north: face(texture), south: face(texture), east: face(texture),
    west: face(texture), up: face(texture), down: face(texture)
  });
  // RenderBlocks-style face UV projection: UVs keep block-space pixel coordinates.
  const projectedFaces = (texture, from, to) => {
    const [x0, y0, z0] = from;
    const [x1, y1, z1] = to;
    const v0 = 16 - y1;
    const v1 = 16 - y0;
    return {
      north: { uv: [x0, v0, x1, v1], texture },
      south: { uv: [x0, v0, x1, v1], texture },
      west: { uv: [z0, v0, z1, v1], texture },
      east: { uv: [z0, v0, z1, v1], texture },
      up: { uv: [x0, z0, x1, z1], texture },
      down: { uv: [x0, 16 - z1, x1, 16 - z0], texture }
    };
  };
  const elementModel = (texture, boxes) => ({
    parent: 'minecraft:block/block',
    ambientocclusion: false,
    textures: { all: texture, particle: texture },
    elements: boxes.map(([from, to]) => ({
      from, to, faces: projectedFaces('#all', from, to)
    }))
  });

  writeJson(path.join(MACH_RES, 'models/block/steel_wall.json'),
    elementModel('hbm1201machine:block/steel_wall', [[[0, 0, 14], [16, 16, 16]]]));
  writeJson(path.join(MACH_RES, 'models/block/steel_corner.json'),
    elementModel('hbm1201machine:block/steel_wall', [
      [[4, 0, 14], [16, 16, 16]],
      [[0, 0, 12], [4, 16, 16]],
      [[0, 0, 0], [2, 16, 12]]
    ]));
  writeJson(path.join(MACH_RES, 'models/block/steel_roof.json'),
    elementModel('hbm1201machine:block/steel_roof', [[[0, 0, 0], [16, 1, 16]]]));
  // Old beam.obj UVs sample the 2px beam strip (u 0..2, v full height) and a 2x2 end cap.
  const beamModel = JSON.parse(read(path.join(COMMUNITY, 'models/block/steel_beam.json')));
  beamModel.textures = { all: 'hbm1201machine:block/steel_beam', particle: 'hbm1201machine:block/steel_beam' };
  writeJson(path.join(MACH_RES, 'models/block/steel_beam.json'), beamModel);

  for (const id of ['steel_wall', 'steel_corner']) {
    writeJson(path.join(MACH_RES, 'blockstates', `${id}.json`), {
      variants: {
        'facing=south': { model: `hbm1201machine:block/${id}` },
        'facing=west': { model: `hbm1201machine:block/${id}`, y: 90 },
        'facing=north': { model: `hbm1201machine:block/${id}`, y: 180 },
        'facing=east': { model: `hbm1201machine:block/${id}`, y: 270 }
      }
    });
  }
  for (const id of ['steel_roof', 'steel_beam']) {
    writeJson(path.join(MACH_RES, 'blockstates', `${id}.json`), {
      variants: { '': { model: `hbm1201machine:block/${id}` } }
    });
    writeJson(path.join(MACH_RES, 'models/item', `${id}.json`), { parent: `hbm1201machine:block/${id}` });
  }
  for (const id of ['steel_wall', 'steel_corner']) {
    writeJson(path.join(MACH_RES, 'models/item', `${id}.json`), { parent: `hbm1201machine:block/${id}` });
  }
}

// 7. Difurnace extension: community 32x32 texture + old/community hopper OBJ in block space.
{
  copy(path.join(COMMUNITY, 'textures/blocks/difurnace_extension.png'),
    path.join(MACH_RES, 'textures/block/machine_difurnace_extension.png'));
  const raw = read(path.join(COMMUNITY, 'models/block/difurnace_extension.obj'));
  const body = transformObj(raw, (x, y, z) => [x + 0.5, y, z + 0.5]);
  const lines = body.split(/\r?\n/).map((l) =>
    l.startsWith('mtllib ') ? 'mtllib machine_difurnace_extension.mtl' : l);
  write(path.join(MACH_RES, 'models/machines/machine_difurnace_extension.obj'),
    '# Difurnace extension: community difurnace_extension.obj translated +0.5 X/Z into block space.\n'
      + lines.join('\n'));
  write(path.join(MACH_RES, 'models/machines/machine_difurnace_extension.mtl'),
    'newmtl Material\nmap_Kd hbm1201machine:block/machine_difurnace_extension');
  const blockModel = {
    loader: 'fireflytechcore:static_machine',
    namespace: 'hbm1201machine',
    model: 'hbm1201machine:models/machines/machine_difurnace_extension.obj',
    mtl_override: 'hbm1201machine:models/machines/machine_difurnace_extension.mtl',
    automatic_culling: false,
    ambientocclusion: false,
    flip_v: true,
    emissive_ambient: false,
    textures: { particle: 'hbm1201machine:block/machine_difurnace_extension' },
    render_type: 'cutout',
    mode: 'whole'
  };
  writeJson(path.join(MACH_RES, 'models/block/machine_difurnace_extension.json'), blockModel);
  const itemDisplay = {
    gui: { rotation: [20, 45, 0], translation: [0, -1, 0], scale: [0.5, 0.5, 0.5] },
    ground: { rotation: [20, 45, 0], translation: [0, -1, 0], scale: [0.4, 0.4, 0.4] },
    fixed: { rotation: [0, 45, 0], translation: [0, -1, 0], scale: [0.5, 0.5, 0.5] },
    thirdperson_righthand: { rotation: [75, 45, 0], translation: [0, -1, 0], scale: [0.4, 0.4, 0.4] },
    thirdperson_lefthand: { rotation: [75, 45, 0], translation: [0, -1, 0], scale: [0.4, 0.4, 0.4] },
    firstperson_righthand: { rotation: [0, 45, 0], translation: [0, -1, 0], scale: [0.5, 0.5, 0.5] },
    firstperson_lefthand: { rotation: [0, 45, 0], translation: [0, -1, 0], scale: [0.5, 0.5, 0.5] }
  };
  writeJson(path.join(MACH_RES, 'models/item/machine_difurnace_extension.json'),
    { ...blockModel, display: itemDisplay });
}

console.log('acceptance fix assets generated');
