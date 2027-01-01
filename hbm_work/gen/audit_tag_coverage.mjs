#!/usr/bin/env node
// audit_tag_coverage.mjs — tag coverage + recipe-input audit for duplicate item ids (分析/230 T0).
//
// Three checks:
//   1. tag-coverage   — every known duplicate-id group should be covered by the matching
//                       forge:/c: tag (e.g. copper_wire + wire_copper -> wires/copper).
//   2. recipe-tag     — every tag referenced by a recipe must exist and resolve to a
//                       non-empty value set (vanilla namespaces are treated as external).
//   3. recipe-input   — recipe *inputs* must not hardcode an id that belongs to a known
//                       duplicate group (outputs/results are ignored on purpose).
//
// Output: hbm_work/audit/tag_coverage.tsv  (rows + console summary at the end)
// Exit:   0 when no P0 issue, 1 otherwise (dev_gate runs this in WARN mode).
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { spawnSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const SKIP_DIRS = new Set(['build', 'run', '.gradle', 'logs', 'hbmold', '_old-hbm-src']);

// ---------------------------------------------------------------- duplicate groups
const WHITELIST_TSV = path.join(ROOT, 'hbm_work/ports/recipe_input_whitelist.tsv');
function loadWhitelist() {
  if (!fs.existsSync(WHITELIST_TSV)) return new Map();
  const map = new Map();
  for (const line of fs.readFileSync(WHITELIST_TSV, 'utf8').split(/\r?\n/)) {
    if (!line.trim() || line.trim().startsWith('#')) continue;
    const [id, file, reason] = line.split('\t');
    if (!id || !file || id.trim() === 'id') continue;
    map.set(`${id.trim()}|${file.trim().replace(/\\/g, '/')}`, (reason ?? '').trim());
  }
  return map;
}
const WHITELIST = loadWhitelist();

const DUP_TSV = path.join(ROOT, 'hbm_work/audit/duplicate_names.tsv');
if (!fs.existsSync(DUP_TSV)) {
  const r = spawnSync(process.execPath, [path.join(ROOT, 'hbm_work/gen/audit_duplicate_names.mjs')], {
    encoding: 'utf8',
  });
  if (r.status !== 0) {
    console.error(r.stderr || r.stdout || 'audit_duplicate_names.mjs failed');
    process.exit(2);
  }
}

function parseDuplicateGroups() {
  const lines = fs.readFileSync(DUP_TSV, 'utf8').trim().split('\n').slice(1);
  const groups = new Map();
  for (const line of lines) {
    if (!line.trim()) continue;
    const cols = line.split('\t');
    // lang, kind, namespace, display_name, ids
    const kind = cols[1];
    const namespace = cols[2];
    const display = cols[3];
    const raw = cols.slice(4).join('\t');
    // cross-namespace rows look like "ns:id+id ns:id"; normal rows are space separated ids.
    const ids = raw
      .split(/\s+/)
      .flatMap((part) => part.split('+'))
      .map((part) => part.slice(part.lastIndexOf(':') + 1))
      .filter((id) => id && !id.includes('.'));
    if (ids.length < 2) continue;
    const key = [...new Set(ids)].sort().join('|');
    if (groups.has(key)) continue;
    groups.set(key, { key, kind, namespace, display, ids: [...new Set(ids)].sort() });
  }
  return [...groups.values()];
}

// P0: the duplicate pairs analysis/230 flagged as actually breaking recipes.
const P0_IDS = new Set([
  'copper_wire', 'wire_copper',
  'dust_uranium', 'powder_uranium',
  'dust_thorium', 'powder_thorium',
]);
// P1: already covered by tags, but still produced twice.
const P1_IDS = new Set([
  'iron_plate', 'plate_iron',
  'steel_plate', 'plate_steel',
  'copper_plate', 'plate_copper',
  'steel_ingot', 'ingot_steel',
]);

function severityOf(ids) {
  if (ids.some((id) => P0_IDS.has(id))) return 'P0';
  if (ids.some((id) => P1_IDS.has(id))) return 'P1';
  return 'P2';
}

// Candidate (type, tag) for an item id, using the same shape prefixes as gen_resource_tags.
function tagCandidates(id) {
  const out = [];
  const add = (type, tag) => out.push({ type, tag });
  let m;
  if (id === 'copper_wire') add('items', 'wires/copper');
  else if ((m = id.match(/^wire_dense_(.+)$/))) add('items', `wires/dense_${m[1]}`);
  else if ((m = id.match(/^wire_(.+)$/))) add('items', `wires/${m[1]}`);
  else if ((m = id.match(/^dust_(.+)$/))) add('items', `dusts/${m[1]}`);
  else if ((m = id.match(/^powder_(.+)$/))) add('items', `dusts/${m[1]}`);
  else if ((m = id.match(/^ingot_(.+)$/))) add('items', `ingots/${m[1]}`);
  else if ((m = id.match(/^(.+)_ingot$/))) add('items', `ingots/${m[1]}`);
  else if ((m = id.match(/^plate_(.+)$/))) add('items', `plates/${m[1]}`);
  else if ((m = id.match(/^(.+)_plate$/))) add('items', `plates/${m[1]}`);
  else if ((m = id.match(/^gem_(.+)$/))) add('items', `gems/${m[1]}`);
  else if ((m = id.match(/^(.+)_gem$/))) add('items', `gems/${m[1]}`);
  else if ((m = id.match(/^nugget_(.+)$/))) add('items', `nuggets/${m[1]}`);
  else if ((m = id.match(/^block_(.+)$/))) add('items', `storage_blocks/${m[1]}`);
  else if ((m = id.match(/^ore_(.+)$/)) || (m = id.match(/^(.+)_ore$/))) {
    add('items', `ores/${m[1]}`);
    add('blocks', `ores/${m[1]}`);
  }
  return out;
}

// ---------------------------------------------------------------- module data dirs
function findDataDirs() {
  const dirs = [];
  for (const entry of fs.readdirSync(ROOT, { withFileTypes: true })) {
    if (!entry.isDirectory() || !entry.name.startsWith('hbm1.20.1_')) continue;
    const modRoot = path.join(ROOT, entry.name);
    for (const mod of fs.readdirSync(modRoot, { withFileTypes: true })) {
      if (!mod.isDirectory()) continue;
      const data = path.join(modRoot, mod.name, 'src/main/resources/data');
      if (fs.existsSync(data)) dirs.push(data);
    }
  }
  return dirs;
}

function walkJson(dir, out = []) {
  if (!fs.existsSync(dir)) return out;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      if (!SKIP_DIRS.has(entry.name)) walkJson(full, out);
    } else if (entry.name.endsWith('.json')) {
      out.push(full);
    }
  }
  return out;
}

// Forge ships tags for vanilla materials (forge:ingots/iron, forge:gems/diamond, ...). They are
// not in this repo, so index the dev-time Forge jar to avoid reporting them as broken.
function findForgeJar() {
  const gradleHomes = [process.env.GRADLE_USER_HOME, path.join(os.homedir(), '.gradle')].filter(Boolean);
  for (const home of gradleHomes) {
    const base = path.join(home, 'caches/forge_gradle/maven_downloader/net/minecraftforge/forge');
    if (!fs.existsSync(base)) continue;
    for (const version of fs.readdirSync(base).sort().reverse()) {
      for (const name of fs.readdirSync(path.join(base, version))) {
        if (/^forge-.*-universal\.jar$/.test(name)) return path.join(base, version, name);
      }
    }
  }
  return null;
}
const FORGE_JAR = findForgeJar();
const platformTagCache = new Map();
let forgeJarEntries = null;
function platformTagValues(ns, type, tag) {
  if (ns !== 'forge' || !FORGE_JAR) return null;
  const entry = `data/forge/tags/${type}/${tag}.json`;
  if (!forgeJarEntries) {
    const r = spawnSync('unzip', ['-Z1', FORGE_JAR], { encoding: 'utf8' });
    forgeJarEntries = new Set((r.stdout || '').split(/\r?\n/));
  }
  if (!forgeJarEntries.has(entry)) return null;
  if (!platformTagCache.has(entry)) {
    const r = spawnSync('unzip', ['-p', FORGE_JAR, entry], { encoding: 'utf8' });
    let values = [];
    try {
      const json = JSON.parse(r.stdout);
      values = (json.values ?? []).map((v) => (typeof v === 'string' ? v : v?.id)).filter(Boolean);
    } catch {
      /* unreadable platform tag: treat as existing-but-unknown */
    }
    platformTagCache.set(entry, values);
  }
  return platformTagCache.get(entry);
}

const DATA_DIRS = findDataDirs();
const MOD_NAMESPACES = new Set();
for (const data of DATA_DIRS) {
  for (const entry of fs.readdirSync(data, { withFileTypes: true })) {
    if (entry.isDirectory()) MOD_NAMESPACES.add(entry.name);
  }
}
const VANILLA_NAMESPACES = new Set(['minecraft', 'neoforge', 'c', 'forge']);

// ---------------------------------------------------------------- tag index
// key: `${ns}:${type}:${tag}` -> {replace, values, files}
const tags = new Map();
function tagKey(ns, type, tag) {
  return `${ns}:${type}:${tag}`;
}
function mergeTag(ns, type, tag, json, file) {
  const key = tagKey(ns, type, tag);
  if (!tags.has(key)) tags.set(key, { ns, type, tag, replace: false, values: [], files: [] });
  const t = tags.get(key);
  const values = Array.isArray(json.values) ? json.values : [];
  if (json.replace) t.values = [];
  for (const v of values) {
    const s = typeof v === 'string' ? v : v?.id;
    if (s && !t.values.includes(s)) t.values.push(s);
  }
  t.files.push(path.relative(ROOT, file));
}
for (const data of DATA_DIRS) {
  for (const nsEntry of fs.readdirSync(data, { withFileTypes: true })) {
    if (!nsEntry.isDirectory()) continue;
    for (const typeEntry of fs.readdirSync(path.join(data, nsEntry.name), { withFileTypes: true })) {
      if (!typeEntry.isDirectory() || typeEntry.name !== 'tags') continue;
      const tagsRoot = path.join(data, nsEntry.name, 'tags');
      for (const type of fs.readdirSync(tagsRoot, { withFileTypes: true })) {
        if (!type.isDirectory()) continue;
        for (const file of walkJson(path.join(tagsRoot, type.name))) {
          let json;
          try {
            json = JSON.parse(fs.readFileSync(file, 'utf8'));
          } catch {
            continue;
          }
          const rel = path
            .relative(path.join(tagsRoot, type.name), file)
            .replace(/\\/g, '/')
            .replace(/\.json$/, '');
          mergeTag(nsEntry.name, type.name, rel, json, file);
        }
      }
    }
  }
}

const rows = [];
function addRow(section, severity, subject, status, detail, file = '-', jsonPath = '-') {
  rows.push([section, severity, subject, status, detail, file, jsonPath]);
}

// ---------------------------------------------------------------- check 1: coverage
const groups = parseDuplicateGroups();
let covered = 0;
let partial = 0;
let missing = 0;
const checkedTags = new Set();

for (const group of groups) {
  const severity = severityOf(group.ids);
  // group id -> candidates
  const expected = new Map(); // `${type}:${tag}` -> Set(ids)
  for (const id of group.ids) {
    for (const cand of tagCandidates(id)) {
      const key = `${cand.type}:${cand.tag}`;
      if (!expected.has(key)) expected.set(key, new Set());
      expected.get(key).add(id);
    }
  }
  if (!expected.size) {
    addRow('tag-coverage', severity, group.ids.join(','), 'no-tag-rule',
      `no material tag shape for "${group.display}" (${group.kind}|${group.namespace})`);
    continue;
  }
  for (const [key, ids] of expected) {
    const [type, tag] = key.split(':');
    checkedTags.add(key);
    const forge = tags.get(tagKey('forge', type, tag));
    const c = tags.get(tagKey('c', type, tag));
    const present = [...ids].filter((id) => forge?.values.includes(`hbm1201resource:${id}`));
    const missingIds = [...ids].filter((id) => !present.includes(id));
    let status;
    if (!forge && !c) status = 'missing-tag';
    else if (!forge) status = 'missing-forge-tag';
    else if (missingIds.length) status = 'partial';
    else status = 'covered';
    if (status === 'covered') covered++;
    else if (status === 'partial') partial++;
    else missing++;
    const cMissing = c ? [...ids].filter((id) => !c.values.includes(`hbm1201resource:${id}`)) : [...ids];
    addRow(
      'tag-coverage',
      status === 'covered' && !cMissing.length ? 'INFO' : severity,
      [...ids].sort().join(','),
      status,
      `forge:${tag}${cMissing.length ? `; c:${tag} missing ${cMissing.join(',')}` : ''}` +
        `${missingIds.length ? `; absent ${missingIds.join(',')}` : ''}`,
      forge?.files[0] ?? c?.files[0] ?? '-',
      `${type}:${tag}`,
    );
  }
}

// ---------------------------------------------------------------- check 1b: family coverage
// T4 resolved display-name duplicates with legacy markers, so duplicate_names.tsv no longer carries
// the families. Read item_families.tsv and verify the canonical and legacy ids still share their
// forge/c tag (this is what keeps old saves interchangeable with the new recipes).
const FAMILIES_TSV = path.join(ROOT, 'hbm_work/ports/item_families.tsv');
const families = [];
if (fs.existsSync(FAMILIES_TSV)) {
  for (const line of fs.readFileSync(FAMILIES_TSV, 'utf8').split(/\r?\n/)) {
    if (!line.trim() || line.trim().startsWith('#')) continue;
    const [family, canonical, legacy] = line.split('\t');
    if (!family || family.trim() === 'family') continue;
    families.push({ family: family.trim(), canonical: canonical.trim(), legacy: legacy.trim() });
  }
}
let familyCovered = 0;
let familyMissing = 0;
const familyTags = new Set();
for (const fam of families) {
  // The canonical id determines the family tag; the legacy id must be aliased into it
  // (tag_aliases.tsv) even when its own id would derive a different tag name.
  const canonicalCands = tagCandidates(fam.canonical);
  if (!canonicalCands.length) {
    addRow('family-coverage', 'INFO', fam.family, 'no-tag-rule',
      `${fam.canonical} has no tag shape (not tag-enforced)`, '-', '-');
    continue;
  }
  for (const { type, tag } of canonicalCands) {
    familyTags.add(`${type}:${tag}`);
    const ids = [fam.canonical, fam.legacy];
    for (const ns of ['forge', 'c']) {
      const found = tags.get(tagKey(ns, type, tag));
      const absent = ids.filter((id) => !found?.values.includes(`hbm1201resource:${id}`));
      if (absent.length) {
        familyMissing++;
        addRow('family-coverage', 'P1', fam.family, found ? 'partial' : 'missing-tag',
          `${ns}:${tag} absent ${absent.join(',')}`, found?.files[0] ?? '-', `${type}:${tag}`);
      } else {
        familyCovered++;
      }
    }
  }
}

// ---------------------------------------------------------------- check 2 + 3: recipes
// Only ids that share a tag with another id in the same name group are "tag-compatible"
// duplicates. A name collision alone (e.g. legacy `fluorite` vs generated `powder_fluorite`, or
// `plate_alloy` vs `plate_mixed`, which map to different tags) is a T4 family question, not a
// reason to force a recipe input through a tag that may not even contain it.
const duplicateIds = new Set();
for (const group of groups) {
  const byId = new Map();
  for (const id of group.ids) {
    byId.set(id, new Set(tagCandidates(id).map((c) => `${c.type}:${c.tag}`)));
  }
  for (const [id, candidates] of byId) {
    for (const other of group.ids) {
      if (other === id) continue;
      if ([...byId.get(other)].some((c) => candidates.has(c))) {
        duplicateIds.add(id);
        break;
      }
    }
  }
}

const OUTPUT_KEY = /^(item_outputs?|fluid_outputs?|result|results|output|outputs|byproduct|byproducts)\d*$/i;
// `solid` is an input for the mixer but an output for the refinery (solid byproduct every N ops).
const isOutputKey = (type, key) =>
  OUTPUT_KEY.test(key) || (type === 'hbm1201machine:refinery' && key === 'solid');
function collectTagRefs(node, jsonPath, refs) {
  if (Array.isArray(node)) {
    node.forEach((v, i) => collectTagRefs(v, `${jsonPath}[${i}]`, refs));
    return;
  }
  if (!node || typeof node !== 'object') return;
  for (const [k, v] of Object.entries(node)) {
    const p = jsonPath ? `${jsonPath}.${k}` : k;
    if (k === 'tag' && typeof v === 'string') refs.push({ tag: v, jsonPath: p });
    collectTagRefs(v, p, refs);
  }
}

function collectHardcoded(node, jsonPath, inOutput, out, type) {
  if (Array.isArray(node)) {
    node.forEach((v, i) => collectHardcoded(v, `${jsonPath}[${i}]`, inOutput, out, type));
    return;
  }
  if (!node || typeof node !== 'object') {
    if (!inOutput && typeof node === 'string' && node.startsWith('hbm1201resource:')) {
      const id = node.slice('hbm1201resource:'.length);
      if (duplicateIds.has(id)) out.push({ id, jsonPath });
    }
    return;
  }
  for (const [k, v] of Object.entries(node)) {
    const p = jsonPath ? `${jsonPath}.${k}` : k;
    collectHardcoded(v, p, inOutput || isOutputKey(type, k), out, type);
  }
}

const tagRefSet = new Map(); // tag -> [{file, jsonPath}]
const unresolved = [];
const emptyTags = [];
const external = new Set();
const platformTags = new Set();
const hardcoded = [];

for (const data of DATA_DIRS) {
  for (const nsEntry of fs.readdirSync(data, { withFileTypes: true })) {
    if (!nsEntry.isDirectory()) continue;
    const recipesDir = path.join(data, nsEntry.name, 'recipes');
    for (const file of walkJson(recipesDir)) {
      let json;
      try {
        json = JSON.parse(fs.readFileSync(file, 'utf8'));
      } catch (error) {
        addRow('recipe-parse', 'P1', path.relative(ROOT, file), 'invalid-json', error.message);
        continue;
      }
      const rel = path.relative(ROOT, file);
      const refs = [];
      collectTagRefs(json, '', refs);
      for (const ref of refs) {
        if (!tagRefSet.has(ref.tag)) tagRefSet.set(ref.tag, []);
        tagRefSet.get(ref.tag).push({ file: rel, jsonPath: ref.jsonPath });
        const ns = ref.tag.includes(':') ? ref.tag.slice(0, ref.tag.indexOf(':')) : 'minecraft';
        if (ns === 'minecraft') continue;
        if (!MOD_NAMESPACES.has(ns)) {
          external.add(ref.tag);
          continue;
        }
        const tagPath = ref.tag.slice(ns.length + 1);
        const hit =
          tags.get(tagKey(ns, 'items', tagPath)) ??
          tags.get(tagKey(ns, 'blocks', tagPath)) ??
          tags.get(tagKey(ns, 'fluids', tagPath));
        if (!hit) {
          const platform =
            platformTagValues(ns, 'items', tagPath) ?? platformTagValues(ns, 'blocks', tagPath);
          if (platform) {
            platformTags.add(ref.tag);
          } else {
            unresolved.push({ tag: ref.tag, file: rel, jsonPath: ref.jsonPath });
          }
        } else if (!hit.values.length) {
          emptyTags.push({ tag: ref.tag, file: rel, jsonPath: ref.jsonPath });
        }
      }
      const hits = [];
      collectHardcoded(json, '', false, hits, json.type);
      for (const hit of hits) hardcoded.push({ ...hit, file: rel });
    }
  }
}

for (const u of unresolved) {
  addRow('recipe-tag', 'P1', u.tag, 'unresolved-tag', 'referenced by recipe but no tag file in repo', u.file, u.jsonPath);
}
for (const e of emptyTags) {
  addRow('recipe-tag', 'P1', e.tag, 'empty-tag', 'tag file exists but resolves to zero values', e.file, e.jsonPath);
}
const whitelisted = [];
const blocking = [];
for (const h of hardcoded) {
  const reason = WHITELIST.get(`${h.id}|${h.file.replace(/\\/g, '/')}`);
  if (reason !== undefined) {
    whitelisted.push(h);
    addRow('recipe-input', 'INFO', h.id, 'whitelisted', reason || 'whitelisted duplicate id', h.file, h.jsonPath);
  } else {
    blocking.push(h);
    addRow('recipe-input', severityOf([h.id]), h.id, 'hardcoded', 'recipe input names a known duplicate id', h.file, h.jsonPath);
  }
}

// ---------------------------------------------------------------- output
const outFile = path.join(ROOT, 'hbm_work/audit/tag_coverage.tsv');
fs.mkdirSync(path.dirname(outFile), { recursive: true });
const header = ['section', 'severity', 'subject', 'status', 'detail', 'file', 'path'];
fs.writeFileSync(outFile, [header, ...rows].map((r) => r.join('\t')).join('\n') + '\n');

const blockingP0 = blocking.filter((h) => P0_IDS.has(h.id)).length;
const coverageP0 = rows.filter(
  (r) => r[0] === 'tag-coverage' && r[1] === 'P0' && r[3] !== 'covered',
);
const p0Issues = coverageP0.length + blockingP0;
const hardcodedFiles = new Set(hardcoded.map((h) => h.file));

console.log(`tag coverage: groups=${groups.length} tags=${checkedTags.size} covered=${covered} partial=${partial} missing=${missing}`);
console.log(`family coverage: families=${families.length} tags=${familyTags.size} covered=${familyCovered} missing=${familyMissing}`);
console.log(`recipe tags: referenced=${tagRefSet.size} unresolved=${unresolved.length} empty=${emptyTags.length} platform=${platformTags.size} external=${external.size}`);
console.log(`hardcoded inputs: ${hardcoded.length} occurrences in ${hardcodedFiles.size} files (whitelisted=${whitelisted.length}, blocking=${blocking.length})`);
if (unresolved.length) console.log(`  unresolved: ${[...new Set(unresolved.map((u) => u.tag))].join(', ')}`);
if (external.size) console.log(`  external (vanilla/unknown ns, not checked): ${[...external].join(', ')}`);
console.log(`P0 issues: ${p0Issues}${p0Issues ? ' (expected before T1)' : ''}`);
console.log(`blocking hardcoded inputs: ${blocking.length}${blocking.length ? ' (T2 target: 0)' : ''}`);
console.log(`report: ${path.relative(ROOT, outFile)}`);
process.exit(p0Issues || blocking.length || familyMissing ? 1 : 0);
