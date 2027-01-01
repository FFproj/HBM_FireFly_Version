#!/usr/bin/env node
// mark_legacy_items.mjs — T4 family unification, display only (分析/230 §3 T4).
//
// Reads hbm_work/ports/item_families.tsv and appends " (Legacy)" / "（遗留）" to the non-canonical
// id's display name in both en_us/zh_cn. No id is deleted, migrated or re-registered; the tag
// aliases in tag_aliases.tsv keep both ids interchangeable for recipes.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const LANG = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201resource/lang';
const FAMILIES = ROOT + '/hbm_work/ports/item_families.tsv';
const NS = 'hbm1201resource';
const SUFFIX = { en_us: ' (Legacy)', zh_cn: '（遗留）' };

const families = [];
for (const line of fs.readFileSync(FAMILIES, 'utf8').split(/\r?\n/)) {
  if (!line.trim() || line.trim().startsWith('#')) continue;
  const [family, canonical, legacy] = line.split('\t');
  if (!family || family.trim() === 'family') continue;
  families.push({ family: family.trim(), canonical: canonical.trim(), legacy: legacy.trim() });
}

let changes = 0;
for (const langName of ['en_us', 'zh_cn']) {
  const file = `${LANG}/${langName}.json`;
  const json = JSON.parse(fs.readFileSync(file, 'utf8'));
  const suffix = SUFFIX[langName];
  for (const family of families) {
    const keys = [`item.${NS}.${family.legacy}`, `block.${NS}.${family.legacy}`].filter((k) => k in json);
    if (!keys.length) {
      console.error(`missing lang key for legacy id ${family.legacy} (${langName})`);
      process.exitCode = 1;
      continue;
    }
    for (const key of keys) {
      const base = json[key].replace(/\s*\(Legacy\)$/, '').replace(/（遗留）$/, '');
      const value = base + suffix;
      if (json[key] === value) continue;
      console.log(`${langName}\t${key}\t${json[key]} -> ${value}`);
      json[key] = value;
      changes++;
    }
  }
  fs.writeFileSync(file, JSON.stringify(json, null, 2) + '\n');
}
console.log(`families: ${families.length}, value changes: ${changes}`);
