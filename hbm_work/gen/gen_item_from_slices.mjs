#!/usr/bin/env node
// R1.3: build a clipped item OBJ from the placed slice cells.
//
//   node hbm_work/gen/gen_item_from_slices.mjs [machine ...]
//
// The full machine OBJ still contains overhang cells that the slice manifest no longer places;
// using it as the item model makes the held/inventory model look larger than the placed one.
// This merges the per-cell slice OBJs (translated to master-local coordinates, vertices deduped)
// into one static item OBJ and points models/item/<machine>.json at it.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const MANIFESTS = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/SliceManifests.java');
const OUT_DIR = path.join(RES, 'models/machines/items');
const DEFAULT_MACHINES = ['machine_electrolyser', 'machine_fluidtank'];

const machines = process.argv.slice(2).length ? process.argv.slice(2) : DEFAULT_MACHINES;

const read = (file) => fs.existsSync(file) ? fs.readFileSync(file, 'utf8') : '';
const fixed = (value) => value.toFixed(6);

/** render.put("<machine>", List.of(new BlockPos(x,y,z), ...)); */
function renderCells(machine) {
  const src = read(MANIFESTS);
  const start = src.indexOf(`render.put("${machine}"`);
  if (start < 0) throw new Error(`no render manifest for ${machine}`);
  const end = src.indexOf('));', start);
  const body = src.slice(start, end < 0 ? src.length : end);
  const cells = [];
  for (const match of body.matchAll(/new BlockPos\(\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*\)/g)) {
    cells.push({ x: Number(match[1]), y: Number(match[2]), z: Number(match[3]) });
  }
  return cells;
}

function parseSlice(file) {
  const vertices = [];
  const uvs = [];
  const normals = [];
  const faces = [];
  let material = null;
  for (const raw of read(file).split(/\r?\n/)) {
    const line = raw.trim();
    if (!line || line.startsWith('#')) continue;
    const parts = line.split(/\s+/);
    switch (parts[0]) {
      case 'v':
        vertices.push([Number(parts[1]), Number(parts[2]), Number(parts[3])]);
        break;
      case 'vt':
        uvs.push([Number(parts[1]), Number(parts[2])]);
        break;
      case 'vn':
        normals.push([Number(parts[1]), Number(parts[2]), Number(parts[3])]);
        break;
      case 'usemtl':
        if (material !== parts[1]) {
          material = parts[1];
          faces.push({ material });
        }
        break;
      case 'f':
        faces.push({ face: parts.slice(1) });
        break;
      default:
        // mtllib/o/g/s are irrelevant; the item JSON supplies mtl_override.
        break;
    }
  }
  return { vertices, uvs, normals, faces };
}

function merge(machine) {
  const cells = renderCells(machine);
  const dir = path.join(RES, 'models/machines/slices', machine);

  const vertexMap = new Map();
  const uvMap = new Map();
  const normalMap = new Map();
  const vertices = [];
  const uvs = [];
  const normals = [];
  const faceLines = [];
  let files = 0;

  const intern = (map, list, key, values, format) => {
    let index = map.get(key);
    if (index === undefined) {
      list.push(format(values));
      index = list.length;
      map.set(key, index);
    }
    return index;
  };

  for (const cell of cells) {
    const file = path.join(dir, `${cell.x}_${cell.y}_${cell.z}.obj`);
    if (!fs.existsSync(file)) {
      console.warn(`  WARN missing slice ${path.relative(ROOT, file)}`);
      continue;
    }
    const slice = parseSlice(file);
    const vRemap = slice.vertices.map((v) => intern(vertexMap, vertices,
      `${fixed(v[0] + cell.x)},${fixed(v[1] + cell.y)},${fixed(v[2] + cell.z)}`, v,
      (values) => `v ${fixed(values[0] + cell.x)} ${fixed(values[1] + cell.y)} ${fixed(values[2] + cell.z)}`));
    const vtRemap = slice.uvs.map((vt) => intern(uvMap, uvs,
      `${fixed(vt[0])},${fixed(vt[1])}`, vt, (values) => `vt ${fixed(values[0])} ${fixed(values[1])}`));
    const vnRemap = slice.normals.map((vn) => intern(normalMap, normals,
      `${fixed(vn[0])},${fixed(vn[1])},${fixed(vn[2])}`, vn,
      (values) => `vn ${fixed(values[0])} ${fixed(values[1])} ${fixed(values[2])}`));

    for (const entry of slice.faces) {
      if (entry.material) {
        faceLines.push(`usemtl ${entry.material}`);
        continue;
      }
      const remapped = entry.face.map((token) => token.split('/').map((part, index) => {
        if (!part) return part;
        const local = Number(part) - 1;
        if (index === 0) return String(vRemap[local]);
        if (index === 1) return String(vtRemap[local]);
        return String(vnRemap[local]);
      }).join('/'));
      faceLines.push(`f ${remapped.join(' ')}`);
    }
    files++;
  }
  if (!files) throw new Error(`no slice files for ${machine}`);
  return {
    text: `${vertices.join('\n')}\n${uvs.join('\n')}\n${normals.join('\n')}\n${faceLines.join('\n')}\n`,
    files, vertices: vertices.length, faces: faceLines.filter((l) => l.startsWith('f ')).length
  };
}

function pointItemModel(machine, relativeObj) {
  const file = path.join(RES, 'models/item', `${machine}.json`);
  const json = JSON.parse(read(file));
  json.model = `hbm1201machine:${relativeObj}`;
  fs.writeFileSync(file, JSON.stringify(json, null, 2) + '\n');
}

fs.mkdirSync(OUT_DIR, { recursive: true });
for (const machine of machines) {
  const merged = merge(machine);
  const outFile = path.join(OUT_DIR, `${machine}.obj`);
  fs.writeFileSync(outFile, merged.text);
  pointItemModel(machine, `models/machines/items/${machine}.obj`);
  console.log(`${machine}: cells=${merged.files} verts=${merged.vertices} faces=${merged.faces}`);
  console.log(`  -> ${path.relative(ROOT, outFile)}`);
}
