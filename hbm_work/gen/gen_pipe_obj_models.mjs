// Generate per-connection OBJ models for the legacy fluid duct and red cable from the
// 1.7 pipe_neo.obj / cable_neo.obj. The current JSON cube arms cannot use the original
// transparent tube UVs, so each of the 64 connection masks gets a filtered OBJ.
import fs from 'node:fs';
import path from 'node:path';

const ROOT = path.resolve(process.argv[2] ?? '.');
const SRC = path.join(ROOT, 'hbm_work/audit/jarclasses/assets/hbm/models/blocks');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const OUT_OBJ = path.join(RES, 'models/blocks');
const OUT_MODEL = path.join(RES, 'models/block');
const OUT_BS = path.join(RES, 'blockstates');
fs.mkdirSync(OUT_OBJ, { recursive: true });

const DIRS = ['north', 'east', 'south', 'west', 'up', 'down'];

function parseObj(text) {
  const lines = text.split(/\r?\n/);
  const head = [];
  const groups = new Map();
  let current = null;
  for (const line of lines) {
    const t = line.trim();
    if (t.startsWith('o ') || t.startsWith('g ')) {
      current = t.substring(2).trim();
      if (!groups.has(current)) groups.set(current, []);
      continue;
    }
    if (current === null) head.push(line);
    else groups.get(current).push(line);
  }
  return { head, groups };
}

// Shift OBJ vertices by +0.5 on every axis (the 1.7 models are centred on the origin).
function shiftVertices(text) {
  return text.split(/\r?\n/).map((line) => {
    const t = line.trim();
    if (!t.startsWith('v ')) return line;
    const p = t.split(/\s+/);
    return `v ${(Number(p[1]) + 0.5).toFixed(6)} ${(Number(p[2]) + 0.5).toFixed(6)} ${(Number(p[3]) + 0.5).toFixed(6)}`;
  }).join('\n');
}

function buildObj(parsed, selected) {
  // Faces keep the OBJ's global vertex indices, so every v/vt/vn line must stay present.
  const vertices = [];
  for (const line of parsed.head) {
    const t = line.trim();
    if (t.startsWith('v ') || t.startsWith('vt ') || t.startsWith('vn ')) vertices.push(line);
  }
  for (const lines of parsed.groups.values()) {
    for (const line of lines) {
      const t = line.trim();
      if (t.startsWith('v ') || t.startsWith('vt ') || t.startsWith('vn ')) vertices.push(line);
    }
  }
  const out = ['# generated from 1.7 pipe/cable OBJ', ...vertices, 'usemtl hbm'];
  for (const name of selected) {
    const lines = parsed.groups.get(name);
    if (!lines) throw new Error(`missing OBJ group ${name}`);
    out.push(`o ${name}`);
    for (const line of lines) {
      const t = line.trim();
      if (t.startsWith('f ')) out.push(line);
    }
  }
  return out.join('\n') + '\n';
}

function pipeParts(pX, nX, pY, nY, pZ, nZ) {
  const mask = (pX ? 32 : 0) | (nX ? 16 : 0) | (pY ? 8 : 0) | (nY ? 4 : 0) | (pZ ? 2 : 0) | (nZ ? 1 : 0);
  if (mask === 0) return ['pX', 'nX', 'pY', 'nY', 'pZ', 'nZ'];
  if (mask === 32 || mask === 16) return ['pX', 'nX'];
  if (mask === 8 || mask === 4) return ['pY', 'nY'];
  if (mask === 2 || mask === 1) return ['pZ', 'nZ'];
  const p = [];
  if (pX) p.push('pX');
  if (nX) p.push('nX');
  if (pY) p.push('pY');
  if (nY) p.push('nY');
  if (pZ) p.push('nZ'); // 1.7 mirror
  if (nZ) p.push('pZ');
  if (!pX && !pY && !pZ) p.push('ppn');
  if (!pX && !pY && !nZ) p.push('ppp');
  if (!nX && !pY && !pZ) p.push('npn');
  if (!nX && !pY && !nZ) p.push('npp');
  if (!pX && !nY && !pZ) p.push('pnn');
  if (!pX && !nY && !nZ) p.push('pnp');
  if (!nX && !nY && !pZ) p.push('nnn');
  if (!nX && !nY && !nZ) p.push('nnp');
  return p;
}

function cableParts(pX, nX, pY, nY, pZ, nZ) {
  if (pX && nX && !pY && !nY && !pZ && !nZ) return ['CX'];
  if (!pX && !nX && pY && nY && !pZ && !nZ) return ['CY'];
  if (!pX && !nX && !pY && !nY && pZ && nZ) return ['CZ'];
  const p = ['Core'];
  if (pX) p.push('posX');
  if (nX) p.push('negX');
  if (pY) p.push('posY');
  if (nY) p.push('negY');
  if (nZ) p.push('posZ'); // 1.7 mirror
  if (pZ) p.push('negZ');
  return p;
}

function modelJson(objName, texture) {
  return {
    loader: 'fireflytechcore:static_machine',
    namespace: 'hbm1201machine',
    model: `hbm1201machine:models/blocks/${objName}`,
    mtl_override: `hbm1201machine:models/blocks/${texture}.mtl`,
    automatic_culling: false,
    ambientocclusion: false,
    flip_v: true,
    emissive_ambient: false,
    textures: { particle: `hbm1201machine:block/${texture}` },
    render_type: 'cutout',
    mode: 'whole',
  };
}

function connectionKey(mask) {
  // Property order matches the mask: north/east/south/west/up/down,
  // with pX=east, nX=west, pY=up, nY=down, pZ=south, nZ=north.
  const pX = (mask & 32) !== 0, nX = (mask & 16) !== 0;
  const pY = (mask & 8) !== 0, nY = (mask & 4) !== 0;
  const pZ = (mask & 2) !== 0, nZ = (mask & 1) !== 0;
  return {
    values: { pX, nX, pY, nY, pZ, nZ },
    key: [`north=${nZ}`, `east=${pX}`, `south=${pZ}`, `west=${nX}`, `up=${pY}`, `down=${nY}`].join(','),
  };
}

function generateCable() {
  const texture = 'cable_neo';
  const parsed = parseObj(shiftVertices(fs.readFileSync(path.join(SRC, 'cable_neo.obj'), 'utf8')));
  fs.writeFileSync(path.join(OUT_OBJ, `${texture}.mtl`),
    `newmtl hbm\nmap_Kd hbm1201machine:block/${texture}\n`);
  const variants = {};
  for (let mask = 0; mask < 64; mask++) {
    const { values, key } = connectionKey(mask);
    const selected = cableParts(values.pX, values.nX, values.pY, values.nY, values.pZ, values.nZ);
    const objName = `${texture}_${mask}.obj`;
    fs.writeFileSync(path.join(OUT_OBJ, objName), buildObj(parsed, selected));
    fs.writeFileSync(path.join(OUT_MODEL, `cable_${mask}.json`),
      JSON.stringify(modelJson(objName, texture), null, 2) + '\n');
    variants[key] = { model: `hbm1201machine:block/cable_${mask}` };
  }
  const blockstate = JSON.stringify({ variants }, null, 2) + '\n';
  fs.writeFileSync(path.join(OUT_BS, 'cable.json'), blockstate);
  for (const tier of ['cable_mv', 'cable_hv', 'cable_ev']) {
    fs.writeFileSync(path.join(OUT_BS, `${tier}.json`), blockstate);
  }
  console.log('cable: 64 models from cable_neo.obj');
}

function generateCableSkin(id, texture) {
  const parsed = parseObj(shiftVertices(fs.readFileSync(path.join(SRC, 'cable_neo.obj'), 'utf8')));
  fs.writeFileSync(path.join(OUT_OBJ, `${texture}.mtl`),
    `newmtl hbm\nmap_Kd hbm1201machine:block/${texture}\n`);
  const variants = {};
  for (let mask = 0; mask < 64; mask++) {
    const { values, key } = connectionKey(mask);
    const selected = cableParts(values.pX, values.nX, values.pY, values.nY, values.pZ, values.nZ);
    const objName = `cable_neo_${mask}.obj`; // shared with the normal cable
    fs.writeFileSync(path.join(OUT_OBJ, objName), buildObj(parsed, selected));
    fs.writeFileSync(path.join(OUT_MODEL, `${id}_${mask}.json`),
      JSON.stringify(modelJson(objName, texture), null, 2) + '\n');
    variants[key] = { model: `hbm1201machine:block/${id}_${mask}` };
  }
  fs.writeFileSync(path.join(OUT_BS, `${id}.json`),
    JSON.stringify({ variants }, null, 2) + '\n');
  console.log(`${id}: 64 models from cable_neo.obj (${texture})`);
}

function generateFluidPipe() {
  const parsed = parseObj(shiftVertices(fs.readFileSync(path.join(SRC, 'pipe_neo.obj'), 'utf8')));
  // Old fluid duct had three cosmetic skins; all share the same 64-mask OBJ geometry.
  const skins = [
    { texture: 'pipe_neo', suffix: '', skin: 0 },
    { texture: 'pipe_silver', suffix: 'silver', skin: 1 },
    { texture: 'pipe_colored', suffix: 'colored', skin: 2 },
  ];
  for (const skin of skins) {
    fs.writeFileSync(path.join(OUT_OBJ, `${skin.texture}.mtl`),
      `newmtl hbm\nmap_Kd hbm1201machine:block/${skin.texture}\n`);
  }
  const variants = {};
  for (let mask = 0; mask < 64; mask++) {
    const { values, key } = connectionKey(mask);
    const selected = pipeParts(values.pX, values.nX, values.pY, values.nY, values.pZ, values.nZ);
    const objName = `pipe_neo_${mask}.obj`; // shared by all three skins
    fs.writeFileSync(path.join(OUT_OBJ, objName), buildObj(parsed, selected));
    for (const skin of skins) {
      const modelName = skin.suffix
        ? `fluid_pipe_${skin.suffix}_${mask}` : `fluid_pipe_${mask}`;
      fs.writeFileSync(path.join(OUT_MODEL, `${modelName}.json`),
        JSON.stringify(modelJson(objName, skin.texture), null, 2) + '\n');
      variants[`skin=${skin.skin},${key}`] = { model: `hbm1201machine:block/${modelName}` };
    }
  }
  fs.writeFileSync(path.join(OUT_BS, 'fluid_pipe.json'),
    JSON.stringify({ variants }, null, 2) + '\n');
  console.log('fluid_pipe: 192 models from pipe_neo.obj (3 skins × 64 masks)');
}

generateFluidPipe();
generateCable();
generateCableSkin('red_cable_classic', 'red_cable_classic');
