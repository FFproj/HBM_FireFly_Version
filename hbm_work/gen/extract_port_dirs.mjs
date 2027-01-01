// extract_port_dirs.mjs — extract port cells AND their outward directions from old HBM source.
//
// Output: hbm_work/ports/old_port_dirs.tsv
//   id, block_class, source, cells (JSON [[x,y,z],...]), dirs (JSON {"x,y,z":["NORTH",...]})
//
// Only directions that can be canonicalised into the SOUTH frame are emitted:
//   - block getAllPorts arrays: 4th int = ForgeDirection ordinal (DOWN/UP/NORTH/SOUTH/WEST/EAST)
//   - TE PortDef.make(..., Library.POS_X / ForgeDirection.X / dir / dir.getOpposite())
//   - fixed TilePortShapes helpers
// Expressions involving `rot`, `meta`, `getDir(...)` or VALID_DIRECTIONS are left direction-less
// (cell still emitted by the existing MachinePorts data).
//
// Run: node hbm_work/gen/extract_port_dirs.mjs
import fs from 'node:fs';
import path from 'node:path';

const SRC = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案/_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java/com/hbm';
const GEN = 'C:/Users/Administrator/hbm_work/gen'; // old_machines.tsv + machines_final.tsv live here
const OUT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案/hbm_work/ports';
fs.mkdirSync(OUT, { recursive: true });

const read = f => fs.readFileSync(f, 'utf8');
const walk = (d, o = []) => {
  for (const e of fs.readdirSync(d, { withFileTypes: true })) {
    const p = path.join(d, e.name);
    if (e.isDirectory()) walk(p, o); else if (e.name.endsWith('.java')) o.push(p);
  }
  return o;
};
const java = walk(SRC);

const DIR_ORDER = ['DOWN', 'UP', 'NORTH', 'SOUTH', 'WEST', 'EAST'];
const DIR_ALIASES = {
  'ForgeDirection.DOWN': 'DOWN', 'ForgeDirection.UP': 'UP',
  'ForgeDirection.NORTH': 'NORTH', 'ForgeDirection.SOUTH': 'SOUTH',
  'ForgeDirection.WEST': 'WEST', 'ForgeDirection.EAST': 'EAST',
  'Library.POS_X': 'EAST', 'Library.NEG_X': 'WEST',
  'Library.POS_Y': 'UP', 'Library.NEG_Y': 'DOWN',
  'Library.POS_Z': 'SOUTH', 'Library.NEG_Z': 'NORTH',
  // Canonical SOUTH frame: machine facing `dir` = SOUTH.
  'dir': 'SOUTH', 'dir.getOpposite()': 'NORTH'
};

function mapDir(expr) {
  const e = expr.trim();
  if (e === 'ForgeDirection.VALID_DIRECTIONS' || e.includes('VALID_DIRECTIONS')) return null;
  return DIR_ALIASES[e] || null;
}

function evalExpr(expr) {
  let e = expr.trim();
  e = e.replace(/\b(xCoord|yCoord|zCoord)\b/g, '0');
  e = e.replace(/\bdir\.offsetX\b/g, '0').replace(/\bdir\.offsetY\b/g, '0').replace(/\bdir\.offsetZ\b/g, '1');
  e = e.replace(/\b(x|y|z)\b/g, '0');
  if (/[a-zA-Z_]/.test(e)) return null;
  if (!/^[-+*/() 0-9.]+$/.test(e)) return null;
  try {
    const v = Function(`"use strict";return (${e})`)();
    return Number.isFinite(v) ? Math.round(v) : null;
  } catch { return null; }
}

function splitArgs(s) {
  const out = [];
  let depth = 0, start = 0;
  for (let i = 0; i < s.length; i++) {
    const ch = s[i];
    if (ch === '(') depth++;
    else if (ch === ')') depth--;
    else if (ch === ',' && depth === 0) { out.push(s.slice(start, i)); start = i + 1; }
  }
  out.push(s.slice(start));
  return out.map(x => x.trim()).filter(x => x.length);
}

const keyOf = c => `${c[0]},${c[1]},${c[2]}`;

function mergeEntry(map, cell, dirs) {
  const key = keyOf(cell);
  if (!map.has(key)) map.set(key, { cell, dirs: new Set() });
  for (const d of dirs) if (d) map.get(key).dirs.add(d);
}

function entriesOf(map) {
  return [...map.values()].map(e => ({ cell: e.cell, dirs: [...e.dirs] }));
}

/** Parse one PortDef.make(...) arg list into {cell, dirs}. */
function parsePortDef(args, evalCell) {
  if (args.length < 3) return null;
  const cell = [args[0], args[1], args[2]].map(evalCell);
  if (cell.some(v => v === null)) return null;
  const dirs = args.slice(3).map(mapDir).filter(Boolean);
  return { cell, dirs };
}

// ---- TilePortShapes: shape -> [{cell, dirs}] (skip meta/rot-dependent shapes) -----------------
const shapes = new Map();
{
  const s = read(path.join(SRC, 'tileentity', 'TilePortShapes.java'));
  for (const m of s.matchAll(/public static PortDef\[\]\s+(\w+)\s*\(([^)]*)\)\s*\{([\s\S]*?)\n\t\}/g)) {
    const name = m[1], params = m[2], body = m[3];
    if (/\bmeta\b/.test(params) || /\brot\b|\bdir\b/.test(body)) continue;
    const merged = new Map();
    let ok = true;
    for (const pm of body.matchAll(/PortDef\.make\(([^)]*)\)/g)) {
      const entry = parsePortDef(splitArgs(pm[1]), evalExpr);
      if (!entry) { ok = false; break; }
      mergeEntry(merged, entry.cell, entry.dirs);
    }
    if (ok && merged.size) shapes.set(name, entriesOf(merged));
  }
}

// ---- class -> getPorts / createNewTileEntity -------------------------------------------------
const classInfo = new Map();
for (const f of java) {
  const s = read(f);
  const cls = (s.match(/public\s+(?:abstract\s+)?class\s+(\w+)/) || [])[1];
  if (!cls) continue;
  const info = classInfo.get(cls) || { file: f, superClass: null, ports: null, tes: [] };
  const sup = s.match(/class\s+\w+\s+extends\s+([\w.]+)/);
  if (sup) info.superClass = sup[1].split('.').pop();

  const gm = s.match(/public\s+PortDef\[\]\s+getPorts\s*\(\s*\)\s*\{([\s\S]*?)\n\t\}/);
  if (gm) {
    const body = gm[1];
    const merged = new Map();
    let found = false;
    for (const sm of body.matchAll(/TilePortShapes\.(\w+)\s*\(/g)) {
      const shape = shapes.get(sm[1]);
      if (!shape) continue;
      found = true;
      for (const entry of shape) mergeEntry(merged, entry.cell, entry.dirs);
    }
    if (!found) {
      for (const pm of body.matchAll(/PortDef\.make\(([^)]*)\)/g)) {
        const entry = parsePortDef(splitArgs(pm[1]), evalExpr);
        if (!entry) continue;
        found = true;
        mergeEntry(merged, entry.cell, entry.dirs);
      }
    }
    info.ports = found ? entriesOf(merged) : [];
  }

  const cm = s.match(/createNewTileEntity\s*\([^)]*\)\s*\{([\s\S]{0,900}?)\n\t\}/);
  if (cm) info.tes = [...cm[1].matchAll(/new\s+(TileEntity\w+)\s*\(/g)].map(x => x[1]);
  classInfo.set(cls, info);
}

function resolvePorts(cls, depth = 0) {
  const info = classInfo.get(cls);
  if (!info || depth > 8) return null;
  if (info.ports && info.ports.length) return info.ports;
  if (info.superClass) return resolvePorts(info.superClass, depth + 1);
  return null;
}

// ---- block getAllPorts (canonical SOUTH frame) -----------------------------------------------
const blockPorts = new Map();
for (const f of java.filter(p => p.includes(path.sep + 'blocks' + path.sep))) {
  const s = read(f);
  const cls = (s.match(/public\s+class\s+(\w+)/) || [])[1];
  if (!cls) continue;
  const gm = s.match(/getAllPorts\s*\([^)]*\)\s*\{([\s\S]*?)\n\t\}/);
  if (!gm) continue;
  const arr = gm[1].match(/new int\[\]\[\]\s*\{([\s\S]*?)\}\s*\)/);
  if (!arr) continue;
  const merged = new Map();
  for (const rm of arr[1].matchAll(/\{\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*\}/g)) {
    const cell = [+rm[1], +rm[2], +rm[3]];
    const dir = DIR_ORDER[+rm[4]] ? [DIR_ORDER[+rm[4]]] : [];
    mergeEntry(merged, cell, dir);
  }
  if (merged.size) blockPorts.set(cls, entriesOf(merged));
}

// ---- machine id -> block class ---------------------------------------------------------------
const idToClass = new Map();
for (const line of read(path.join(GEN, 'old_machines.tsv')).split(/\r?\n/).slice(1)) {
  if (!line.trim()) continue;
  const c = line.split('\t');
  if (!c[0] || !c[1]) continue;
  for (const id of c[0].split(',')) idToClass.set(id, c[1]);
}
{
  const s = read(path.join(SRC, 'blocks', 'ModBlocks.java'));
  for (const m of s.matchAll(/^\s*(?:public\s+static\s+(?:final\s+)?)?(?:Block\s+)?(\w+)\s*=\s*new\s+([A-Z]\w*)\s*\(/gm)) {
    if (!idToClass.has(m[1])) idToClass.set(m[1], m[2]);
  }
}

const machines = read(path.join(GEN, 'machines_final.tsv')).trim().split('\n').map(l => l.split('\t'));
const rows = [['id', 'block_class', 'source', 'cells', 'dirs'].join('\t')];
let resolved = 0, withDirs = 0, fallback = 0;

for (const [id] of machines) {
  const cls = idToClass.get(id);
  if (!cls) { rows.push([id, '', 'NO_CLASS', '', ''].join('\t')); fallback++; continue; }
  const info = classInfo.get(cls) || {};
  const tes = info.tes || [];
  let te = tes[0] || null;
  if (tes.length > 1) {
    const key = id.replace(/^machine_|^old_/g, '');
    te = tes.find(t => t.toLowerCase().includes(key.toLowerCase())) || tes[0];
  }
  const tePorts = te ? resolvePorts(te) : null;
  const bPorts = blockPorts.get(cls) || null;
  let entries = null, source = '';
  if (tePorts) { entries = tePorts; source = 'TE:' + te; }
  else if (bPorts) { entries = bPorts; source = 'BLOCK'; }

  if (entries && entries.length) {
    const cells = entries.map(e => e.cell);
    const dirs = {};
    let count = 0;
    for (const e of entries) {
      if (!e.dirs.length) continue;
      dirs[keyOf(e.cell)] = e.dirs;
      count++;
    }
    rows.push([id, cls, source, JSON.stringify(cells), JSON.stringify(dirs)].join('\t'));
    resolved++;
    if (count > 0) withDirs++;
  } else {
    rows.push([id, cls, 'NONE', '', ''].join('\t'));
    fallback++;
  }
}

fs.writeFileSync(path.join(OUT, 'old_port_dirs.tsv'), rows.join('\n') + '\n');
console.log(`machines=${machines.length} resolved=${resolved} withDirs=${withDirs} fallback=${fallback}`);
console.log(`wrote ${path.join(OUT, 'old_port_dirs.tsv')}`);
