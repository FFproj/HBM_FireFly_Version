// audit_resource_paths.mjs — static check for ResourceLocation path validity.
//
// 1.20.1 ResourceLocation rejects uppercase and any character outside [a-z0-9/._-].
// This audit scans Java string literals passed to `new ResourceLocation(...)` and
// `texture("...")` (MachineGuiTextures) and fails on invalid namespace/path characters.
// It also verifies that every `texture("...")` target exists on disk.
//
// Exit non-zero on any violation. Run from the project root:
//   node hbm_work/gen/audit_resource_paths.mjs
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const OUT = path.join(ROOT, 'hbm_work/audit/resource_paths.tsv');
const MODULES = [
  'hbm1.20.1_core/hbm1201core',
  'hbm1.20.1_machine/hbm1201machine',
  'hbm1.20.1_machine/hbm1201machine',
  'hbm1.20.1_machine/hbm1201machine',
  'hbm1.20.1_addon_template/hbmaddontemplate'
];

const NAMESPACE = /^[a-z0-9_.-]+$/;
const PATH = /^[a-z0-9/._-]+$/;

const rows = [['file', 'line', 'literal', 'part', 'issue'].join('\t')];
let checked = 0;
let fails = 0;

function fail(file, line, literal, part, issue) {
  rows.push([path.relative(ROOT, file), line, literal, part, issue].join('\t'));
  console.error(`FAIL ${path.relative(ROOT, file)}:${line} ${part} "${literal}" (${issue})`);
  fails++;
}

function walk(dir, out) {
  if (!fs.existsSync(dir)) return;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) walk(full, out);
    else if (entry.name.endsWith('.java')) out.push(full);
  }
  return out;
}

function lineOf(source, index) {
  return source.slice(0, index).split('\n').length;
}

function checkLiteral(file, line, literal) {
  checked++;
  if (literal.length === 0) {
    fail(file, line, literal, 'empty', 'empty ResourceLocation');
    return;
  }
  const colon = literal.indexOf(':');
  if (colon >= 0) {
    const namespace = literal.slice(0, colon);
    const resourcePath = literal.slice(colon + 1);
    if (!NAMESPACE.test(namespace)) {
      fail(file, line, literal, 'namespace', 'invalid namespace characters');
    }
    if (!PATH.test(resourcePath)) {
      fail(file, line, literal, 'path', 'invalid path characters (lowercase only)');
    }
  } else if (!PATH.test(literal)) {
    fail(file, line, literal, 'path', 'invalid path characters (lowercase only)');
  }
}

/** Verifies that a `texture("...")` path exists under assets/<mod>/textures/gui/. */
function checkTextureExists(file, line, literal) {
  if (literal.includes(':')) return; // explicit namespace: not a MachineGuiTextures path
  // Resolve from the module root instead of guessing the package depth.
  const moduleRoot = MODULES
    .map((m) => path.join(ROOT, m))
    .find((root) => file.startsWith(root));
  if (!moduleRoot) return;
  const asset = path.join(moduleRoot, 'src/main/resources/assets/hbm1201machine/textures/gui',
    literal);
  if (!fs.existsSync(asset)) {
    fail(file, line, literal, 'texture', `missing texture file: ${path.relative(ROOT, asset)}`);
  }
}

const files = [];
for (const module of MODULES) {
  walk(path.join(ROOT, module, 'src/main/java'), files);
}

for (const file of files) {
  const source = fs.readFileSync(file, 'utf8');

  // new ResourceLocation(<args>) — inspect every quoted literal in the argument list.
  for (const call of source.matchAll(/new\s+ResourceLocation\s*\(([\s\S]*?)\)/g)) {
    const args = call[1];
    // Skip calls whose first argument is not a literal and has no literal at all.
    for (const lit of args.matchAll(/"((?:[^"\\]|\\.)*)"/g)) {
      checkLiteral(file, lineOf(source, call.index + lit.index), lit[1]);
    }
  }

  // MachineGuiTextures.texture("...") constants.
  for (const call of source.matchAll(/texture\s*\(\s*"((?:[^"\\]|\\.)*)"\s*\)/g)) {
    const line = lineOf(source, call.index);
    checkLiteral(file, line, call[1]);
    checkTextureExists(file, line, call[1]);
  }
}

fs.mkdirSync(path.dirname(OUT), { recursive: true });
fs.writeFileSync(OUT, `${rows.join('\n')}\n`);
console.log(`resource paths: checked=${checked} FAIL=${fails}`);
console.log(`report: ${path.relative(ROOT, OUT)}`);
process.exit(fails ? 1 : 0);
