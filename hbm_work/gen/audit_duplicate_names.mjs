#!/usr/bin/env node
// audit_duplicate_names.mjs — list items/blocks that share a display name but have different ids.
//
// Why: the resource module ended up with legacy explicit items and material-generated items that
// both display "Iron Plate" / "铁板" (iron_plate vs plate_iron). Recipes that hardcode one id then
// silently reject the other. This audit finds all such pairs from the language files.
//
// Output: human-readable duplicates + hbm_work/audit/duplicate_names.tsv
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const ROOTS = [
  'hbm1.20.1_machine',
  'hbm1.20.1_core',
  'hbm1.20.1_addon_template',
];
const SKIP_DIRS = new Set(['build', 'run', '.gradle', 'logs']);

function langFiles(dir, out = []) {
  if (!fs.existsSync(dir)) return out;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      if (!SKIP_DIRS.has(entry.name)) langFiles(full, out);
    } else if (/[\\/]lang[\\/].+\.json$/.test(full)) {
      out.push(full);
    }
  }
  return out;
}

// lang -> kind|namespace -> display name -> [{id, file}]
const byLang = new Map();
for (const root of ROOTS) {
  for (const file of langFiles(path.join(ROOT, root))) {
    const lang = path.basename(file, '.json');
    let json;
    try {
      json = JSON.parse(fs.readFileSync(file, 'utf8'));
    } catch (error) {
      console.error(`skip ${file}: ${error.message}`);
      continue;
    }
    for (const [key, value] of Object.entries(json)) {
      const match = key.match(/^(item|block)\.([^.]+)\.(.+)$/);
      if (!match) continue;
      const [, kind, namespace, id] = match;
      // `item.ns.canister_full.empty` is a state variant of the same item, not a second item.
      if (id.includes('.')) continue;
      const group = `${kind}|${namespace}`;
      if (!byLang.has(lang)) byLang.set(lang, new Map());
      const groups = byLang.get(lang);
      if (!groups.has(group)) groups.set(group, new Map());
      const names = groups.get(group);
      if (!names.has(value)) names.set(value, []);
      names.get(value).push({ id, file: path.relative(ROOT, file) });
    }
  }
}

const report = [['lang', 'kind', 'namespace', 'display_name', 'ids']];
let total = 0;
for (const [lang, groups] of [...byLang.entries()].sort()) {
  for (const [group, names] of [...groups.entries()].sort()) {
    const dup = [...names.entries()].filter(([, entries]) => entries.length > 1);
    if (!dup.length) continue;
    console.log(`== ${lang} ${group}`);
    for (const [name, entries] of dup.sort((a, b) => a[0].localeCompare(b[0]))) {
      const ids = entries.map((e) => e.id);
      console.log(`   "${name}" -> ${ids.join(', ')}`);
      total++;
      report.push([lang, ...group.split('|'), name, ids.join(' ')]);
    }
  }
}

// Cross-namespace duplicates (same display name in different namespaces, same lang/kind).
for (const [lang, groups] of [...byLang.entries()].sort()) {
  const merged = new Map();
  for (const [group, names] of groups) {
    const [, namespace] = group.split('|');
    for (const [name, entries] of names) {
      if (!merged.has(name)) merged.set(name, new Map());
      const byNs = merged.get(name);
      if (!byNs.has(namespace)) byNs.set(namespace, []);
      byNs.get(namespace).push(...entries.map((e) => e.id));
    }
  }
  for (const [name, byNs] of merged) {
    if (byNs.size <= 1) continue;
    console.log(`== ${lang} cross-namespace "${name}"`);
    for (const [namespace, ids] of byNs) console.log(`   ${namespace}: ${ids.join(', ')}`);
    total++;
    report.push([lang, 'cross', '*', name,
      [...byNs.entries()].map(([ns, ids]) => `${ns}:${ids.join('+')}`).join(' ')]);
  }
}

const out = path.join(ROOT, 'hbm_work/audit/duplicate_names.tsv');
fs.mkdirSync(path.dirname(out), { recursive: true });
fs.writeFileSync(out, report.map((row) => row.join('\t')).join('\n') + '\n');
console.log(`\nduplicate name groups: ${total}`);
console.log(`report: ${path.relative(ROOT, out)}`);
// T5: dev_gate runs this with --fail so a new duplicate name blocks the gate.
if (process.argv.includes('--fail') && total > 0) {
  console.log(`[duplicate-audit] FAIL groups=${total}`);
  process.exit(1);
}
