#!/usr/bin/env node
// JEI coverage audit: every registered HBM recipe type must be fed into a JEI category
// (registration.addRecipes) and every recipe JSON using a custom type must resolve to a
// registered type. Vanilla types (minecraft:crafting_shaped/smelting/...) are handled by
// JEI itself and only counted. JEI category ids are independent of recipe type ids, so the
// mapping is read from the plugin's registerRecipes() calls, not by name comparison.
//
// Exit code: 0 = pass, 1 = a registered recipe type is not registered with JEI, or a recipe
// JSON references an unregistered custom type. Writes hbm_work/audit/jei_coverage.tsv.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACHINE = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine');
const SRC = path.join(MACHINE, 'src/main/java/org/ffp/hbm1201machine');
const DATA = path.join(MACHINE, 'src/main/resources/data');
const OUT_DIR = path.join(ROOT, 'hbm_work/audit');
const TSV = path.join(OUT_DIR, 'jei_coverage.tsv');

const read = (p) => fs.readFileSync(p, 'utf8');

// ---- registered recipe types: field name -> recipe type id ------------------------------
const typesSrc = read(path.join(SRC, 'common/init/ModRecipeTypes.java'));
const fieldToId = new Map();
for (const m of typesSrc.matchAll(/RegistryObject<RecipeType<[^>]+>>\s+(\w+)\s*=\s*RECIPE_TYPES\.register\(\s*"([a-z0-9_]+)"/g)) {
  fieldToId.set(m[1], m[2]);
}

// ---- JEI plugin: which recipe type each category recipe list is wired to ------------------
const pluginSrc = read(path.join(SRC, 'compat/jei/HbmJeiPlugin.java'));
const covered = new Map(); // recipe type id -> { categoryConst, categoryId }
const constToCategoryId = new Map(); // JEI constant -> category id
for (const m of pluginSrc.matchAll(/private static final RecipeType<[A-Za-z0-9_.]+>\s+([A-Z0-9_]+)\s*=\s*RecipeType\.create\(\s*Hbm1201machine\.MODID,\s*"([a-z0-9_]+)"/g)) {
  constToCategoryId.set(m[1], m[2]);
}
const arcSrc = read(path.join(SRC, 'compat/jei/ArcFurnaceCategory.java'));
for (const m of arcSrc.matchAll(/RecipeType\.create\(\s*Hbm1201machine\.MODID,\s*"([a-z0-9_]+)"/g)) {
  constToCategoryId.set('ArcFurnaceCategory.TYPE', m[1]);
}

const registerRecipesBlock = (pluginSrc.match(/registerRecipes\([\s\S]*?\n    }/) || [''])[0];
const constToTypeId = new Map(); // JEI constant -> recipe type id
for (const call of registerRecipesBlock.matchAll(/registration\.addRecipes\(([\s\S]*?)\);/g)) {
  const body = call[1];
  const field = (body.match(/ModRecipeTypes\.(\w+)\.get\(\)/) || [])[1];
  if (!field || !fieldToId.has(field)) continue;
  const constName = (body.match(/^\s*([A-Za-z0-9_.]+)\s*,/) || [])[1] || '';
  const id = fieldToId.get(field);
  constToTypeId.set(constName, id);
  covered.set(id, {
    categoryConst: constName,
    categoryId: constToCategoryId.get(constName) || '(unknown)',
  });
}

// ---- recipe transfer handlers: recipe type id -> menu class ------------------------------
const transferTypes = new Map();
const transferBlock = (pluginSrc.match(/registerRecipeTransferHandlers\([\s\S]*?\n    }/) || [''])[0];
for (const call of transferBlock.matchAll(/registration\.addRecipeTransferHandler\(([\s\S]*?)\);/g)) {
  const body = call[1];
  const menu = (body.match(/([A-Za-z0-9_]+Menu)\.class/) || [])[1];
  const constName = [...constToTypeId.keys()].find((c) =>
    new RegExp(`\\b${c.replace('.', '\\.')}\\b`).test(body));
  if (constName) transferTypes.set(constToTypeId.get(constName), menu || '?');
}

// ---- catalysts: category constants used inside registerRecipeCatalysts -------------------
const catalystBlock = (pluginSrc.match(/registerRecipeCatalysts\([\s\S]*?\n    }/) || [''])[0];

// ---- recipe JSON counts by type ----------------------------------------------------------
const counts = new Map(); // recipe type id -> count
const vanilla = new Map();
const firefly = new Map();
const unknown = []; // { file, type }

function walk(dir) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, entry.name);
    if (entry.isDirectory()) { walk(p); continue; }
    if (!entry.name.endsWith('.json')) continue;
    let type;
    try { type = JSON.parse(read(p)).type; } catch { unknown.push({ file: p, type: '<invalid json>' }); continue; }
    if (typeof type !== 'string') { unknown.push({ file: p, type: '<no type>' }); continue; }
    if (type.startsWith('minecraft:')) { vanilla.set(type, (vanilla.get(type) || 0) + 1); continue; }
    if (type.startsWith('fireflytechcore:')) { firefly.set(type, (firefly.get(type) || 0) + 1); continue; }
    if (!type.startsWith('hbm1201machine:')) { unknown.push({ file: p, type }); continue; }
    const id = type.slice('hbm1201machine:'.length);
    counts.set(id, (counts.get(id) || 0) + 1);
  }
}
for (const ns of fs.readdirSync(DATA)) {
  const r = path.join(DATA, ns, 'recipes');
  if (fs.existsSync(r)) walk(r);
}

// ---- report ------------------------------------------------------------------------------
const rows = [];
let fail = 0;
const allTypes = [...new Set([...fieldToId.values(), ...counts.keys(), ...covered.keys()])].sort();
for (const id of allTypes) {
  const n = counts.get(id) || 0;
  const registeredType = [...fieldToId.values()].includes(id);
  const cover = covered.get(id);
  const jei = Boolean(cover);
  const catalyst = jei && new RegExp(`\\b${cover.categoryConst.replace('.', '\\.')}\\b`).test(catalystBlock);
  rows.push([id, String(n), registeredType ? 'yes' : 'NO', jei ? (cover.categoryId || 'yes') : 'NO',
    catalyst ? 'yes' : 'no', transferTypes.get(id) || '-']);
  if (registeredType && !jei) fail = 1; // registered type not shown in JEI
  if (!registeredType && n > 0) fail = 1; // JSON references an unregistered type
}

fs.mkdirSync(OUT_DIR, { recursive: true });
fs.writeFileSync(TSV, ['type\trecipes\tregistered\tjei_category\tcatalyst\ttransfer',
  ...rows.map((r) => r.join('\t'))].join('\n') + '\n');

const missing = rows.filter((r) => r[2] === 'yes' && r[3] === 'NO').map((r) => r[0]);
const unregistered = rows.filter((r) => r[2] === 'NO').map((r) => `${r[0]}(${r[1]} json)`);
const noCatalyst = rows.filter((r) => r[3] !== 'NO' && r[4] === 'no').map((r) => r[0]);
const transfer = rows.filter((r) => r[5] !== '-').map((r) => `${r[0]}(${r[5]})`);

console.log(`registered types:   ${fieldToId.size}`);
console.log(`jei-covered types:  ${covered.size}`);
console.log(`custom recipe json: ${[...counts.values()].reduce((a, b) => a + b, 0)}`);
console.log(`vanilla json:       ${[...vanilla.values()].reduce((a, b) => a + b, 0)} (${[...vanilla.keys()].sort().join(', ')})`);
if (firefly.size) console.log(`core recipe json:   ${[...firefly.values()].reduce((a, b) => a + b, 0)} (${[...firefly.keys()].sort().join(', ')})`);
if (missing.length) console.log(`MISSING jei category: ${missing.join(', ')}`);
if (unregistered.length) console.log(`unregistered types in json: ${unregistered.join(', ')}`);
if (noCatalyst.length) console.log(`category without catalyst (info only): ${noCatalyst.join(', ')}`);
if (transfer.length) console.log(`recipe transfer:     ${transfer.join(', ')}`);
if (unknown.length) for (const u of unknown.slice(0, 10)) console.log(`  bad recipe: ${path.relative(ROOT, u.file)} [${u.type}]`);
console.log(`jei coverage audit ${fail === 0 ? 'PASS' : 'FAIL'} (audit/jei_coverage.tsv)`);
process.exit(fail);
