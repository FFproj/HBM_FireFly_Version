#!/usr/bin/env node
// R1.4: migrate block models to the unified static_machine loader.
//
//   node hbm_work/gen/migrate_static_models.mjs
//   node hbm_work/gen/migrate_static_models.mjs --rollback
//
// forge:obj            -> fireflytechcore:static_machine, mode=whole
// hbm1201machine:slice -> fireflytechcore:static_machine, mode=slice, namespace=hbm1201machine
// fireflytechcore:slice    -> same
//
// Originals are copied to hbm_work/backup/r1/block_models_before_migration/ before the first
// change; --rollback restores them. Item models are not touched.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const BLOCK_DIR = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/block');
const BACKUP_DIR = path.join(ROOT, 'hbm_work/backup/r1/block_models_before_migration');
const ROLLBACK = process.argv.includes('--rollback');

const read = (file) => fs.readFileSync(file, 'utf8');

if (ROLLBACK) {
  if (!fs.existsSync(BACKUP_DIR)) {
    console.error(`No backup at ${path.relative(ROOT, BACKUP_DIR)}`);
    process.exit(1);
  }
  let restored = 0;
  for (const file of fs.readdirSync(BACKUP_DIR)) {
    if (!file.endsWith('.json')) continue;
    fs.copyFileSync(path.join(BACKUP_DIR, file), path.join(BLOCK_DIR, file));
    restored++;
  }
  console.log(`restored ${restored} block models from ${path.relative(ROOT, BACKUP_DIR)}`);
  process.exit(0);
}

fs.mkdirSync(BACKUP_DIR, { recursive: true });
let whole = 0;
let slice = 0;
let already = 0;
let untouched = 0;

for (const file of fs.readdirSync(BLOCK_DIR)) {
  if (!file.endsWith('.json')) continue;
  const full = path.join(BLOCK_DIR, file);
  let json;
  try {
    json = JSON.parse(read(full));
  } catch (e) {
    console.error(`skip invalid JSON ${file}: ${e.message}`);
    continue;
  }
  const loader = json.loader || '';
  let mode = null;
  if (loader === 'forge:obj') {
    mode = 'whole';
    whole++;
  } else if (loader === 'hbm1201machine:slice' || loader === 'fireflytechcore:slice') {
    mode = 'slice';
    slice++;
  } else if (loader === 'fireflytechcore:static_machine') {
    already++;
    continue;
  } else {
    untouched++;
    continue;
  }

  const backup = path.join(BACKUP_DIR, file);
  if (!fs.existsSync(backup)) fs.copyFileSync(full, backup);

  json.loader = 'fireflytechcore:static_machine';
  json.mode = mode;
  if (mode === 'slice' && !json.namespace) json.namespace = 'hbm1201machine';
  fs.writeFileSync(full, JSON.stringify(json, null, 2) + '\n');
}

console.log(`migrated whole=${whole} slice=${slice} already=${already} untouched=${untouched}`);
console.log(`backup: ${path.relative(ROOT, BACKUP_DIR)}`);
console.log('rollback: node hbm_work/gen/migrate_static_models.mjs --rollback');
