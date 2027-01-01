#!/usr/bin/env node
// Batch 1047: model fixes for supercomputer / bigasstank / soldering station / annihilator.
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

// ---------- supercomputer: Lights use the scan texture + conditional BER group ----------
{
  copy(path.join(COM, 'textures/models/machines/supercomputer_scan.png'),
    path.join(RES, 'textures/block/supercomputer_scan.png'));
  const objFile = path.join(RES, 'models/machines/supercomputer.obj');
  let obj = read(objFile);
  // Split the two groups across two materials: Lights -> scan, Computer -> hbm.
  obj = obj.replace(/(o Lights\r?\n)usemtl hbm\r?\n/, '$1usemtl scan\n');
  write(objFile, obj);
  write(path.join(RES, 'models/machines/supercomputer.mtl'),
    'newmtl hbm\nmap_Kd hbm1201machine:block/supercomputer\nnewmtl scan\nmap_Kd hbm1201machine:block/supercomputer_scan\n');
  writeJson(path.join(RES, 'render/machines/machine_supercomputer.json'), {
    schema_version: 1,
    machine: 'hbm1201machine:machine_supercomputer',
    backend: 'HYBRID',
    model: 'hbm1201machine:models/machines/supercomputer.obj',
    anchor: 'MASTER',
    materials: {
      hbm: { texture: 'hbm1201machine:block/supercomputer', render_type: 'cutout', cull: true },
      scan: { texture: 'hbm1201machine:block/supercomputer_scan', render_type: 'cutout', cull: true }
    },
    static_groups: ['Computer'],
    animated_groups: [
      { group: 'Lights', mode: 'conditional', visible_if: 'always' }
    ],
    passes: [
      { group: 'Lights', blend: 'cutout', lighting: 'fullbright', cull: false, emissive: true, order: 10, color_state: 'aux0' }
    ],
    item_model: 'hbm1201machine:models/item/machine_supercomputer.json',
    item_pose: { pose: 'static', groups: 'all' }
  });
  execFileSync(process.execPath, [path.join(ROOT, 'hbm_work/gen/gen_group_models.mjs'), 'machine_supercomputer'], { stdio: 'inherit' });
}

// ---------- bigasstank: old renderer yaw map ----------
{
  writeJson(path.join(RES, 'blockstates/machine_bigasstank.json'), {
    variants: {
      'facing=north': { model: 'hbm1201machine:block/machine_bigasstank', y: 90 },
      'facing=east': { model: 'hbm1201machine:block/machine_bigasstank', y: 180 },
      'facing=south': { model: 'hbm1201machine:block/machine_bigasstank', y: 270 },
      'facing=west': { model: 'hbm1201machine:block/machine_bigasstank', y: 0 }
    }
  });
}

// ---------- soldering station: bake BASE_YAW 90 + trailing offset into the world model ----------
{
  const rawFile = path.join(RES, 'models/machines/machine_soldering_station.obj');
  // Always rebuild from the pristine old asset so reruns stay idempotent.
  const original = 'usemtl hbm\n' + read(path.join(OLD, 'models/machines/soldering_station.obj'));
  write(path.join(RES, 'models/machines/machine_soldering_station_item.obj'), original);
  const lines = original.split(/\r?\n/).map((l) => {
    if (!l.startsWith('v ')) return l;
    const q = l.trim().split(/\s+/);
    const z = Number(q[3]) + 1.0;
    q[3] = (Math.abs(z) < 1e-9 ? 0 : +z.toFixed(6)).toString();
    return q.join(' ');
  });
  write(rawFile, lines.join('\n'));
  writeJson(path.join(RES, 'blockstates/machine_soldering_station.json'), {
    variants: {
      'facing=north': { model: 'hbm1201machine:block/machine_soldering_station', y: 270 },
      'facing=east': { model: 'hbm1201machine:block/machine_soldering_station', y: 0 },
      'facing=south': { model: 'hbm1201machine:block/machine_soldering_station', y: 90 },
      'facing=west': { model: 'hbm1201machine:block/machine_soldering_station', y: 180 }
    }
  });
  const itemFile = path.join(RES, 'models/item/machine_soldering_station.json');
  const item = JSON.parse(read(itemFile));
  item.model = 'hbm1201machine:models/machines/machine_soldering_station_item.obj';
  writeJson(itemFile, item);
}

// ---------- annihilator: old yaw map + spinning Roller group ----------
{
  writeJson(path.join(RES, 'blockstates/machine_annihilator.json'), {
    variants: {
      'facing=north': { model: 'hbm1201machine:block/machine_annihilator', y: 270 },
      'facing=east': { model: 'hbm1201machine:block/machine_annihilator', y: 0 },
      'facing=south': { model: 'hbm1201machine:block/machine_annihilator', y: 90 },
      'facing=west': { model: 'hbm1201machine:block/machine_annihilator', y: 180 }
    }
  });
  writeJson(path.join(RES, 'render/machines/machine_annihilator.json'), {
    schema_version: 1,
    machine: 'hbm1201machine:machine_annihilator',
    backend: 'HYBRID',
    model: 'hbm1201machine:models/machines/annihilator.obj',
    anchor: 'MASTER',
    materials: {
      hbm: { texture: 'hbm1201machine:block/annihilator', render_type: 'cutout', cull: true },
      belt: { texture: 'hbm1201machine:block/annihilator_belt', render_type: 'cutout', cull: true }
    },
    static_groups: ['Annihilator', 'Belt'],
    animated_groups: [
      { group: 'Roller', pivot: [0.5, 1.75, 0.5], axis: 'Z', mode: 'continuous', speed: -1.25 }
    ],
    item_model: 'hbm1201machine:models/item/machine_annihilator.json',
    item_pose: { pose: 'static', groups: 'all' }
  });
  execFileSync(process.execPath, [path.join(ROOT, 'hbm_work/gen/gen_group_models.mjs'), 'machine_annihilator'], { stdio: 'inherit' });
}

console.log('batch 1047 assets generated');
