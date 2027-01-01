#!/usr/bin/env node
// Render descriptors for the storage tank family (分析/201):
//
//   barrels x6      HYBRID  static Connector+Barrel, animated Labels  (danger diamond)
//   machine_bat9000 HYBRID  static Circle,           animated Labels  (danger diamond)
//   machine_orbus   HYBRID  static Sphere.002,       animated Fluid   (coloured fill sphere)
//
// Also adds `machine`/`namespace` to the barrel block models so StaticMachineLoader reads the
// descriptor's group split (they were plain whole models before).
//
//   node hbm_work/gen/gen_storage_descriptors.mjs
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const RES = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine');
const NS = 'hbm1201machine';

const MACHINES = [
  { id: 'barrel_plastic', staticGroups: ['Connector', 'Barrel'], animated: ['Labels:labels'] },
  { id: 'barrel_corroded', staticGroups: ['Connector', 'Barrel'], animated: ['Labels:labels'] },
  { id: 'barrel_iron', staticGroups: ['Connector', 'Barrel'], animated: ['Labels:labels'] },
  { id: 'barrel_steel', staticGroups: ['Connector', 'Barrel'], animated: ['Labels:labels'] },
  { id: 'barrel_tcalloy', staticGroups: ['Connector', 'Barrel'], animated: ['Labels:labels'] },
  { id: 'barrel_antimatter', staticGroups: ['Connector', 'Barrel'], animated: ['Labels:labels'] },
  { id: 'machine_bat9000', staticGroups: ['Circle'], animated: ['Labels:labels', 'Fluid:level_box'] },
  { id: 'machine_orbus', staticGroups: ['Sphere.002'], animated: ['Fluid:sphere'] }
];

/** group:controller key -> controller id */
const CONTROLLER = {
  labels: 'hbm1201machine:fluid_hazard_labels',
  sphere: 'hbm1201machine:fluid_sphere',
  level_box: 'hbm1201machine:fluid_level_box'
};

const readJson = (file) => JSON.parse(fs.readFileSync(file, 'utf8'));
const writeJson = (file, value) => fs.writeFileSync(file, `${JSON.stringify(value, null, 2)}\n`);

for (const machine of MACHINES) {
  const blockModelFile = path.join(RES, 'models/block', `${machine.id}.json`);
  const blockModel = readJson(blockModelFile);
  blockModel.machine = machine.id;
  blockModel.namespace = NS;
  // Keep key order stable-ish: rewrite with machine/namespace right after the loader keys.
  const ordered = {};
  for (const [key, value] of Object.entries(blockModel)) {
    ordered[key] = value;
  }
  writeJson(blockModelFile, ordered);

  const descriptor = {
    schema_version: 1,
    machine: `${NS}:${machine.id}`,
    backend: 'HYBRID',
    model: `${NS}:models/machines/${machine.id}.obj`,
    anchor: 'MASTER',
    materials: {
      hbm: {
        texture: `${NS}:block/${machine.id}`,
        render_type: 'cutout',
        cull: true
      }
    },
    static_groups: machine.staticGroups,
    animated_groups: machine.animated.map((entry) => {
      const [group, key] = entry.split(':');
      if (!CONTROLLER[key]) throw new Error(`${machine.id}: unknown controller key ${key}`);
      return { group, mode: 'CUSTOM', controller: CONTROLLER[key] };
    })
  };
  const descriptorFile = path.join(RES, 'render/machines', `${machine.id}.json`);
  fs.mkdirSync(path.dirname(descriptorFile), { recursive: true });
  writeJson(descriptorFile, descriptor);
  console.log(`${machine.id}: static=[${machine.staticGroups.join(', ')}] animated=${machine.animated}`);
}
