#!/usr/bin/env node
// R2.3: pre-split grouped machine OBJs into static + per-animated-group assets.
//
//   node hbm_work/gen/gen_group_models.mjs [machine ...]
//
// Outputs:
//   models/machines/static/<machine>.obj
//   models/machines/animated/<machine>/<group>.obj
//
// Vertices/UVs/normals are re-indexed to only those used by the selected faces, so each group
// file is small and the runtime no longer parses/filters the whole model.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const DEFAULT_MACHINES = ['machine_compressor', 'heater_firebox'];
const machines = process.argv.slice(2).length ? process.argv.slice(2) : DEFAULT_MACHINES;

const read = (file) => fs.existsSync(file) ? fs.readFileSync(file, 'utf8') : '';
// Minecraft resource paths are lowercase [a-z0-9_./-]; group names keep their original case in
// the descriptor, only the generated file name is normalized.
const safeName = (name) => name.toLowerCase().replace(/[^a-z0-9_.-]/g, '_');

function parseObj(text) {
  const vertices = [];
  const uvs = [];
  const normals = [];
  const faces = [];
  let group = null;
  let material = null;
  for (const raw of text.split(/\r?\n/)) {
    const line = raw.trim();
    if (!line || line.startsWith('#')) continue;
    if (line.startsWith('o ') || line.startsWith('g ')) {
      group = line.slice(2).trim();
    } else if (line.startsWith('v ')) {
      vertices.push(line.slice(2));
    } else if (line.startsWith('vt ')) {
      uvs.push(line.slice(3));
    } else if (line.startsWith('vn ')) {
      normals.push(line.slice(3));
    } else if (line.startsWith('usemtl ')) {
      material = line.slice(7).trim();
    } else if (line.startsWith('f ')) {
      faces.push({ group, material, tokens: line.slice(2).trim().split(/\s+/) });
    }
  }
  return { vertices, uvs, normals, faces };
}

/** Keep only the selected groups; re-index v/vt/vn and preserve usemtl changes. */
function filterObj(parsed, groups) {
  const selected = parsed.faces.filter((face) => face.group !== null && groups.has(face.group));
  const usedV = new Set();
  const usedVT = new Set();
  const usedVN = new Set();
  for (const face of selected) {
    for (const token of face.tokens) {
      const [v, vt, vn] = token.split('/');
      if (v) usedV.add(Number(v));
      if (vt) usedVT.add(Number(vt));
      if (vn) usedVN.add(Number(vn));
    }
  }
  const vMap = new Map([...usedV].sort((a, b) => a - b).map((index, i) => [index, i + 1]));
  const vtMap = new Map([...usedVT].sort((a, b) => a - b).map((index, i) => [index, i + 1]));
  const vnMap = new Map([...usedVN].sort((a, b) => a - b).map((index, i) => [index, i + 1]));

  const out = [];
  for (const [index, mapped] of [...vMap].sort((a, b) => a[1] - b[1])) {
    out.push(`v ${parsed.vertices[index - 1]}`);
  }
  for (const [index, mapped] of [...vtMap].sort((a, b) => a[1] - b[1])) {
    out.push(`vt ${parsed.uvs[index - 1]}`);
  }
  for (const [index, mapped] of [...vnMap].sort((a, b) => a[1] - b[1])) {
    out.push(`vn ${parsed.normals[index - 1]}`);
  }
  let lastMaterial = null;
  for (const face of selected) {
    if (face.material !== null && face.material !== lastMaterial) {
      out.push(`usemtl ${face.material}`);
      lastMaterial = face.material;
    }
    const remapped = face.tokens.map((token) => {
      const [v, vt, vn] = token.split('/');
      return [
        v ? vMap.get(Number(v)) : '',
        vt ? vtMap.get(Number(vt)) : '',
        vn ? vnMap.get(Number(vn)) : ''
      ].join('/');
    });
    out.push(`f ${remapped.join(' ')}`);
  }
  return out.join('\n') + '\n';
}

let staticFiles = 0;
let groupFiles = 0;
for (const machine of machines) {
  const descriptorFile = path.join(RES, 'render/machines', `${machine}.json`);
  if (!fs.existsSync(descriptorFile)) {
    console.error(`skip ${machine}: missing descriptor`);
    continue;
  }
  const descriptor = JSON.parse(read(descriptorFile));
  const modelPath = typeof descriptor.model === 'string'
    ? descriptor.model.replace(/^[^:]+:/, '') : `models/machines/${machine}.obj`;
  const objFile = path.join(RES, modelPath);
  if (!fs.existsSync(objFile)) {
    console.error(`skip ${machine}: missing OBJ ${modelPath}`);
    continue;
  }
  const staticGroups = Array.isArray(descriptor.static_groups) ? descriptor.static_groups : [];
  const animatedGroups = Array.isArray(descriptor.animated_groups)
    ? descriptor.animated_groups.map((group) => group.group).filter(Boolean) : [];
  const parsed = parseObj(read(objFile));
  const objGroups = new Set(parsed.faces.map((face) => face.group).filter(Boolean));
  for (const group of [...staticGroups, ...animatedGroups]) {
    if (!objGroups.has(group)) console.warn(`  WARN ${machine}: group '${group}' missing from OBJ`);
  }

  if (staticGroups.length) {
    const outFile = path.join(RES, 'models/machines/static', `${machine}.obj`);
    fs.mkdirSync(path.dirname(outFile), { recursive: true });
    fs.writeFileSync(outFile, filterObj(parsed, new Set(staticGroups)));
    staticFiles++;
    console.log(`${machine}: static [${staticGroups.join(', ')}] -> ${path.relative(ROOT, outFile)}`);
  }
  for (const group of animatedGroups) {
    const outFile = path.join(RES, 'models/machines/animated', machine, `${safeName(group)}.obj`);
    fs.mkdirSync(path.dirname(outFile), { recursive: true });
    fs.writeFileSync(outFile, filterObj(parsed, new Set([group])));
    groupFiles++;
    console.log(`${machine}: group '${group}' -> ${path.relative(ROOT, outFile)}`);
  }
}
console.log(`static files=${staticFiles} group files=${groupFiles}`);
