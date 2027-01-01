#!/usr/bin/env node
// Generates the six foundry block models (shell OBJ + multi-material MTL), blockstates,
// block/item models and the render descriptors.
//
// The old 1.7.10 renderers (RenderFoundryBasin/Mold/Tank/Channel/Outlet) are simple block
// renderers: every quad is drawn with a *full-block projected* UV (RenderBlocks interpolates
// getInterpolatedU/V from the quad's render bounds), and each face picks a different icon
// (_top/_bottom/_side/_inner, plus _front/_filter/_lock). The textures are pre-composited for
// that projection (e.g. foundry_channel_top already contains the cross pattern). This generator
// reproduces the same quads and the same UV projection with one OBJ material per texture.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const ASSETS = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');

const INSET = 0.125;
const FLOOR_Y = 0.125;

// ---------------------------------------------------------------------------------------------
// OBJ writer

const NORMALS = {
  down: [0, -1, 0], up: [0, 1, 0], north: [0, 0, -1], south: [0, 0, 1],
  west: [-1, 0, 0], east: [1, 0, 0],
};

/** Corner order per face, always CCW seen from outside. */
function faceCorners(dir, x0, y0, z0, x1, y1, z1) {
  switch (dir) {
    case 'down': return [[x0, y0, z1], [x0, y0, z0], [x1, y0, z0], [x1, y0, z1]];
    case 'up': return [[x0, y1, z0], [x0, y1, z1], [x1, y1, z1], [x1, y1, z0]];
    case 'north': return [[x1, y0, z0], [x0, y0, z0], [x0, y1, z0], [x1, y1, z0]];
    case 'south': return [[x0, y0, z1], [x1, y0, z1], [x1, y1, z1], [x0, y1, z1]];
    case 'west': return [[x0, y0, z0], [x0, y0, z1], [x0, y1, z1], [x0, y1, z0]];
    case 'east': return [[x1, y0, z1], [x1, y0, z0], [x1, y1, z0], [x1, y1, z1]];
    default: throw new Error('bad face ' + dir);
  }
}

/**
 * Image-space UV for a block-space point on a face. This is the 1.7 RenderBlocks projection:
 * u/v are the in-plane block coordinates, v measured from the texture's top row. North/south/
 * west/east are arranged so the texture reads upright from outside (the old renderer's
 * getInterpolatedU(16 - z*16) style flip).
 */
function uvFor(dir, [x, y, z]) {
  switch (dir) {
    case 'up': return [x, z];
    case 'down': return [x, 1 - z];
    case 'north': return [1 - x, 1 - y];
    case 'south': return [x, 1 - y];
    case 'west': return [z, 1 - y];
    case 'east': return [1 - z, 1 - y];
    default: throw new Error('bad face ' + dir);
  }
}

class ObjBuilder {
  constructor(name) {
    this.name = name;
    this.vertices = [];
    this.uvs = [];
    this.normals = [];
    this.faces = [];
    this.groups = new Map(); // group -> { material, lines }
    this.vi = 1;
    this.ti = 1;
    this.ni = 1;
  }

  group(name) {
    if (!this.groups.has(name)) this.groups.set(name, []);
    return name;
  }

  /** One quad. `dir` controls winding + the projected UV; corners are derived from the box. */
  quad(group, material, dir, x0, y0, z0, x1, y1, z1) {
    this.group(group);
    const corners = faceCorners(dir, x0, y0, z0, x1, y1, z1);
    const n = NORMALS[dir];
    const nIndex = this.ni++;
    this.normals.push(n);
    const tokens = [];
    for (const corner of corners) {
      const [u, v] = uvFor(dir, corner);
      const vIndex = this.vi++;
      const tIndex = this.ti++;
      this.vertices.push(corner);
      // flip_v: true in the model JSON means OBJ v = 1 - image row.
      this.uvs.push([u, 1 - v]);
      tokens.push(`${vIndex}/${tIndex}/${nIndex}`);
    }
    this.groups.get(group).push({ material, line: 'f ' + tokens.join(' ') });
  }

  /** Convenience: all six faces of a box with one material. */
  box(group, material, x0, y0, z0, x1, y1, z1) {
    for (const dir of ['down', 'up', 'north', 'south', 'west', 'east']) {
      this.quad(group, material, dir, x0, y0, z0, x1, y1, z1);
    }
  }

  /** Hidden 2 mm anchor for descriptor groups that exist only as controller anchors. */
  anchor(group, material) {
    this.group(group);
    const nIndex = this.ni++;
    this.normals.push([0, 1, 0]);
    const pts = [[0.499, 0.0005, 0.499], [0.499, 0.0005, 0.501],
      [0.501, 0.0005, 0.501], [0.501, 0.0005, 0.499]];
    const tokens = [];
    for (const p of pts) {
      const vIndex = this.vi++;
      const tIndex = this.ti++;
      this.vertices.push(p);
      this.uvs.push([0, 0]);
      tokens.push(`${vIndex}/${tIndex}/${nIndex}`);
    }
    this.groups.get(group).push({ material, line: 'f ' + tokens.join(' ') });
  }

  write() {
    let out = `mtllib ${this.name}.mtl\n`;
    for (const p of this.vertices) {
      out += `v ${p[0].toFixed(4)} ${p[1].toFixed(4)} ${p[2].toFixed(4)}\n`;
    }
    for (const p of this.uvs) {
      out += `vt ${p[0].toFixed(4)} ${p[1].toFixed(4)}\n`;
    }
    for (const n of this.normals) out += `vn ${n[0].toFixed(0)} ${n[1].toFixed(0)} ${n[2].toFixed(0)}\n`;
    for (const [group, faces] of this.groups) {
      out += `o ${group}\n`;
      let material = null;
      for (const face of faces) {
        if (face.material !== material) {
          out += `usemtl ${face.material}\n`;
          material = face.material;
        }
        out += face.line + '\n';
      }
    }
    return out;
  }
}

// ---------------------------------------------------------------------------------------------
// Geometry

/** Hollow shell used by basin/mold/tank: full top + floor + inner walls + outer walls. */
function buildShell(name, height) {
  const b = new ObjBuilder(name);
  const mat = (suffix) => `${name}_${suffix}`;
  // Outer top (the texture itself has the transparent opening) and bottom.
  b.quad('Main', mat('top'), 'up', 0, height, 0, 1, height, 1);
  b.quad('Main', mat('bottom'), 'down', 0, 0, 0, 1, 0, 1);
  // Outer walls.
  b.quad('Main', mat('side'), 'north', 0, 0, 0, 1, height, 0);
  b.quad('Main', mat('side'), 'south', 0, 0, 1, 1, height, 1);
  b.quad('Main', mat('side'), 'west', 0, 0, 0, 0, height, 1);
  b.quad('Main', mat('side'), 'east', 1, 0, 0, 1, height, 1);
  // Inner floor (old renderFaceYPos at y-0.875 / y-0.375 with iconBottom).
  b.quad('Main', mat('bottom'), 'up', INSET, FLOOR_Y, INSET, 1 - INSET, FLOOR_Y, 1 - INSET);
  // Inner walls, facing into the cavity (opposite of the corresponding outer face).
  b.quad('Main', mat('inner'), 'south', INSET, 0, INSET, 1 - INSET, height, INSET);
  b.quad('Main', mat('inner'), 'north', INSET, 0, 1 - INSET, 1 - INSET, height, 1 - INSET);
  b.quad('Main', mat('inner'), 'east', INSET, 0, INSET, INSET, height, 1 - INSET);
  b.quad('Main', mat('inner'), 'west', 1 - INSET, 0, INSET, 1 - INSET, height, 1 - INSET);
  return b;
}

/**
 * Channel for one connection mask (1=N, 2=E, 4=S, 8=W), transcribed from the old
 * {@code RenderFoundryChannel}: a 0.125 bottom slab through the centre, a connected arm is a slab
 * plus two 0.5-high walls running to the block edge, an unconnected arm is a single 0.0625-thick
 * end lip at 0.625 with the side texture outside and the inner texture inside.
 */
function buildChannel(name, links) {
  const b = new ObjBuilder(name);
  const mat = (suffix) => `${name}_${suffix}`;
  const H = 0.5;
  const T = 0.125;
  // Centre: low top 0.375..0.625, the old renderer used the larger 0.3125 footprint for the
  // bottom face.
  b.quad('Main', mat('bottom'), 'up', 0.375, T, 0.375, 0.625, T, 0.625);
  b.quad('Main', mat('bottom'), 'down', 0.3125, 0, 0.3125, 0.6875, 0, 0.6875);

  const arm = (dir) => {
    if (!links[dir]) {
      // Old disconnected branch: one vertical lip at the centre edge.
      if (dir === 'east') {
        b.quad('Main', mat('top'), 'up', 0.625, 0, 0.3125, 0.6875, H, 0.6875);
        b.quad('Main', mat('inner'), 'west', 0.625, 0, 0.3125, 0.625, H, 0.6875);
        b.quad('Main', mat('side'), 'east', 0.6875, 0, 0.3125, 0.6875, H, 0.6875);
      } else if (dir === 'west') {
        b.quad('Main', mat('top'), 'up', 0.3125, 0, 0.3125, 0.375, H, 0.6875);
        b.quad('Main', mat('side'), 'west', 0.3125, 0, 0.3125, 0.3125, H, 0.6875);
        b.quad('Main', mat('inner'), 'east', 0.375, 0, 0.3125, 0.375, H, 0.6875);
      } else if (dir === 'south') {
        b.quad('Main', mat('top'), 'up', 0.3125, 0, 0.625, 0.6875, H, 0.6875);
        b.quad('Main', mat('inner'), 'north', 0.3125, 0, 0.625, 0.6875, H, 0.625);
        b.quad('Main', mat('side'), 'south', 0.3125, 0, 0.6875, 0.6875, H, 0.6875);
      } else {
        b.quad('Main', mat('top'), 'up', 0.3125, 0, 0.3125, 0.6875, H, 0.375);
        b.quad('Main', mat('side'), 'north', 0.3125, 0, 0.3125, 0.6875, H, 0.3125);
        b.quad('Main', mat('inner'), 'south', 0.3125, 0, 0.375, 0.6875, H, 0.375);
      }
      return;
    }

    const horizontal = (dir === 'east' || dir === 'west');
    const slab = horizontal
      ? (dir === 'east' ? [0.625, 0, 0.3125, 1, T, 0.6875] : [0, 0, 0.3125, 0.375, T, 0.6875])
      : (dir === 'south' ? [0.3125, 0, 0.625, 0.6875, T, 1] : [0.3125, 0, 0, 0.6875, T, 0.375]);
    b.quad('Main', mat('bottom'), 'up', ...slab);
    b.quad('Main', mat('bottom'), 'down', ...slab);

    const walls = horizontal
      ? (dir === 'east'
        ? [[0.625, 0, 0.3125, 1, H, 0.375], [0.625, 0, 0.625, 1, H, 0.6875]]
        : [[0, 0, 0.3125, 0.375, H, 0.375], [0, 0, 0.625, 0.375, H, 0.6875]])
      : (dir === 'south'
        ? [[0.3125, 0, 0.625, 0.375, H, 1], [0.625, 0, 0.625, 0.6875, H, 1]]
        : [[0.3125, 0, 0, 0.375, H, 0.375], [0.625, 0, 0, 0.6875, H, 0.375]]);

    // Wall 0 is the "low" side (min perpendicular coordinate), wall 1 the "high" side.
    for (let i = 0; i < walls.length; i++) {
      const w = walls[i];
      b.quad('Main', mat('top'), 'up', ...w);
      if (dir === 'east' || dir === 'west') {
        // Walls run along X, inner face along Z.
        b.quad('Main', i === 0 ? mat('side') : mat('inner'), 'north', ...w);
        b.quad('Main', i === 0 ? mat('inner') : mat('side'), 'south', ...w);
      } else {
        // Walls run along Z, inner face along X.
        b.quad('Main', i === 0 ? mat('side') : mat('inner'), 'west', ...w);
        b.quad('Main', i === 0 ? mat('inner') : mat('side'), 'east', ...w);
      }
    }
  };
  arm('north'); arm('south'); arm('west'); arm('east');
  return b;
}

const CHANNEL_DIRS = ['north', 'east', 'south', 'west'];
const CHANNEL_BITS = { north: 1, east: 2, south: 4, west: 8 };

function channelLinks(mask) {
  return {
    north: (mask & CHANNEL_BITS.north) !== 0,
    east: (mask & CHANNEL_BITS.east) !== 0,
    south: (mask & CHANNEL_BITS.south) !== 0,
    west: (mask & CHANNEL_BITS.west) !== 0,
  };
}

/**
 * Outlet/slagtap body: a 0.375-wide chute at the pour (+Z, front) edge, 0.5 high, with a lower
 * shelf (old RenderFoundryOutlet meta 2 frame). Filter/lock are thin plates just behind the
 * mostly-transparent front face, shown conditionally by the descriptor.
 */
function buildOutlet(name, filterMaterial, lockMaterial) {
  const b = new ObjBuilder(name);
  const mat = (suffix) => `${name}_${suffix}`;
  const X0 = 0.3125, X1 = 0.6875, Z0 = 0.625, Z1 = 1.0, H = 0.5;
  // Top, lower shelf, bottom.
  b.quad('Main', mat('top'), 'up', X0, H, Z0, X1, H, Z1);
  b.quad('Main', mat('bottom'), 'up', X0, 0.125, Z0, X1, 0.125, Z1);
  b.quad('Main', mat('bottom'), 'down', X0, 0, Z0, X1, 0, Z1);
  // Outside walls and their inner faces.
  b.quad('Main', mat('side'), 'west', X0, 0, Z0, X0, H, Z1);
  b.quad('Main', mat('side'), 'east', X1, 0, Z0, X1, H, Z1);
  b.quad('Main', mat('inner'), 'east', X0, 0, Z0, X0, H, Z1);
  b.quad('Main', mat('inner'), 'west', X1, 0, Z0, X1, H, Z1);
  // Front (mouth) and back faces.
  b.quad('Main', mat('front'), 'south', X0, 0, Z1, X1, H, Z1);
  b.quad('Main', mat('front'), 'north', X0, 0, Z0, X1, H, Z0);

  // Old renderer: filter at z=0.96875, lock at z=0.9375, both two-sided.
  const plate = (group, material, z) => {
    b.quad(group, material, 'south', 0.375, 0.0625, z, 0.625, H, z);
    b.quad(group, material, 'north', 0.375, 0.0625, z, 0.625, H, z);
  };
  plate('Filter', filterMaterial, 0.96875);
  plate('Lock', lockMaterial, 0.9375);
  return b;
}

const FOUNDRY = {
  foundry_basin: { build: () => buildShell('foundry_basin', 1.0), molten: 'basin' },
  foundry_mold: { build: () => buildShell('foundry_mold', 0.5), molten: 'mold' },
  foundry_tank: { build: () => buildShell('foundry_tank', 1.0), molten: 'tank' },
  foundry_channel: { molten: 'channel' },
  foundry_outlet: {
    build: () => buildOutlet('foundry_outlet', 'foundry_outlet_filter', 'foundry_outlet_lock'),
    conditional: ['Filter', 'Lock'],
  },
  foundry_slagtap: {
    build: () => buildOutlet('foundry_slagtap', 'foundry_outlet_filter', 'foundry_outlet_lock'),
    conditional: ['Filter', 'Lock'],
  },
};

const FACINGS = { north: 180, east: 270, south: 0, west: 90 };
// Fallback display; `gen_item_display.mjs` recomputes it from the OBJ bounds.
const DISPLAY = {
  gui: { rotation: [30, 225, 0], translation: [0, 0, 0], scale: [0.85, 0.85, 0.85] },
  ground: { rotation: [30, 225, 0], translation: [0, 0, 0], scale: [0.85, 0.85, 0.85] },
  fixed: { rotation: [30, 225, 0], translation: [0, 0, 0], scale: [0.85, 0.85, 0.85] },
  thirdperson_righthand: { rotation: [30, 225, 0], translation: [0, 0, 0], scale: [0.85, 0.85, 0.85] },
  firstperson_righthand: { rotation: [30, 225, 0], translation: [0, 0, 0], scale: [0.85, 0.85, 0.85] },
};

function materialsFor(name) {
  if (name === 'foundry_outlet' || name === 'foundry_slagtap') {
    return [`${name}_top`, `${name}_bottom`, `${name}_side`, `${name}_inner`, `${name}_front`,
      'foundry_outlet_filter', 'foundry_outlet_lock'];
  }
  return [`${name}_top`, `${name}_bottom`, `${name}_side`, `${name}_inner`];
}

function writeMtl(name) {
  const mtlLines = [];
  for (const material of materialsFor(name)) {
    mtlLines.push(`newmtl ${material}`, `map_Kd hbm1201machine:block/${material}`, '');
  }
  mtlLines.pop();
  fs.writeFileSync(path.join(ASSETS, 'models/machines', name + '.mtl'),
    mtlLines.join('\n') + '\n');
}

function writeBlockModel(name, objName, jsonName) {
  const blockModel = {
    loader: 'fireflytechcore:static_machine',
    machine: name,
    namespace: 'hbm1201machine',
    model: `hbm1201machine:models/machines/${objName}.obj`,
    mtl_override: `hbm1201machine:models/machines/${name}.mtl`,
    flip_v: true,
    emissive_ambient: false,
    textures: { particle: `hbm1201machine:block/${name}` },
    ambientocclusion: false,
    render_type: 'cutout',
    mode: 'whole',
  };
  fs.writeFileSync(path.join(ASSETS, 'models/block', jsonName + '.json'),
    JSON.stringify(blockModel, null, 2) + '\n');
}

function writeItemModel(name) {
  const itemModel = {
    loader: 'forge:obj',
    model: `hbm1201machine:models/machines/${name}.obj`,
    mtl_override: `hbm1201machine:models/machines/${name}.mtl`,
    flip_v: true,
    emissive_ambient: false,
    automatic_culling: false,
    textures: { particle: `hbm1201machine:block/${name}` },
    display: DISPLAY,
  };
  fs.writeFileSync(path.join(ASSETS, 'models/item', name + '.json'),
    JSON.stringify(itemModel, null, 2) + '\n');
}

function writeDescriptor(name, def) {
  const materials = {};
  for (const material of materialsFor(name)) {
    materials[material] = {
      texture: `hbm1201machine:block/${material}`,
      render_type: 'cutout',
      cull: false,
    };
  }
  const descriptor = {
    schema_version: 1,
    machine: `hbm1201machine:${name}`,
    backend: 'HYBRID',
    model: `hbm1201machine:models/machines/${name}.obj`,
    anchor: 'MASTER',
    materials,
    static_groups: ['Main'],
    animated_groups: def.molten
      ? [{
        group: 'Molten',
        mode: 'CUSTOM',
        controller: `hbm1201machine:foundry_molten_${def.molten}`,
      }]
      : [{
        group: 'Filter',
        mode: 'CONDITIONAL',
        visible_if: 'aux0==1',
      }, {
        group: 'Lock',
        mode: 'CONDITIONAL',
        visible_if: 'aux1==1',
      }],
    item_model: `hbm1201machine:models/item/${name}.json`,
    item_pose: { pose: 'static', groups: 'all' },
  };
  fs.writeFileSync(path.join(ASSETS, 'render/machines', name + '.json'),
    JSON.stringify(descriptor, null, 2) + '\n');
}

for (const [name, def] of Object.entries(FOUNDRY)) {
  writeMtl(name);

  if (name === 'foundry_channel') {
    // One model per connection mask (1=N, 2=E, 4=S, 8=W), authored in the canonical SOUTH
    // (local) frame. Mask 15 reuses the canonical `foundry_channel.obj` (also the item model);
    // the other 15 get their own OBJ/block model. Every model is combined with the four FACING
    // rotations by the blockstate, like all other machines.
    const variants = {};
    for (let mask = 0; mask < 16; mask++) {
      const links = channelLinks(mask);
      const builder = buildChannel('foundry_channel', links);
      builder.anchor('Molten', 'foundry_channel_top');
      const objName = mask === 15 ? 'foundry_channel' : `foundry_channel_${mask}`;
      fs.writeFileSync(path.join(ASSETS, 'models/machines', objName + '.obj'), builder.write());
      writeBlockModel('foundry_channel', objName, objName);
      const linksKey = CHANNEL_DIRS.map((dir) => `${dir}=${links[dir]}`).join(',');
      // The model is canonical SOUTH (local frame); FACING rotates it like every other machine.
      for (const [facing, y] of Object.entries(FACINGS)) {
        variants[`facing=${facing},${linksKey}`] = {
          model: `hbm1201machine:block/${objName}`,
          y,
        };
      }
    }
    fs.writeFileSync(path.join(ASSETS, 'blockstates', 'foundry_channel.json'),
      JSON.stringify({ variants }, null, 2) + '\n');
    writeItemModel('foundry_channel');
    writeDescriptor('foundry_channel', def);
    console.log('foundry_channel: 16 connection variants');
    continue;
  }

  const builder = def.build();
  if (def.molten) builder.anchor('Molten', `${name}_top`);
  fs.writeFileSync(path.join(ASSETS, 'models/machines', name + '.obj'), builder.write());
  writeBlockModel(name, name, name);

  const variants = {};
  for (const [facing, y] of Object.entries(FACINGS)) {
    variants['facing=' + facing] = { model: `hbm1201machine:block/${name}`, y };
  }
  fs.writeFileSync(path.join(ASSETS, 'blockstates', name + '.json'),
    JSON.stringify({ variants }, null, 2) + '\n');

  writeItemModel(name);
  writeDescriptor(name, def);
  console.log(`${name}: ${builder.vertices.length} vertices, materials=${materialsFor(name).length}`);
}
