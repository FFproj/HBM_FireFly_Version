// extract_old_ports.mjs — extract the old HBM port cells for every machine.
//
// Old HBM machines define their network ports in two places:
//   1. block `getAllPorts(ForgeDirection)` -> int[][]{x,y,z,side}, authored in the SOUTH frame
//      (BlockDummyable.rotatePorts with facing=SOUTH is the identity);
//   2. tile entity `getPorts()` -> PortDef[] in WORLD coordinates, usually
//      `PortDef.make(xCoord + ..., yCoord + ..., zCoord + ..., dir)` or a `TilePortShapes.*`
//      helper whose offsets are relative to the core.
//
// This script canonicalises both into master-local cells (core at 0,0,0, SOUTH frame) and writes
// gen/ports/old_ports.tsv plus a summary. Machines with no resolvable ports fall back to the
// runtime "all shell cells" rule.
//
// Run: node extract_old_ports.mjs
import fs from 'node:fs';
import path from 'node:path';

const SRC = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案/_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java/com/hbm';
const GEN = 'C:/Users/Administrator/hbm_work/gen';
const OUT = path.join(GEN, 'ports');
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

// ---- parse TilePortShapes: shape -> [[dx,dy,dz], ...] (skip meta/rot-dependent shapes) --------
const shapes = new Map();
{
  const s = read(path.join(SRC, 'tileentity', 'TilePortShapes.java'));
  for (const m of s.matchAll(/public static PortDef\[\]\s+(\w+)\s*\(([^)]*)\)\s*\{([\s\S]*?)\n\t\}/g)) {
    const name = m[1], params = m[2], body = m[3];
    if (/\bmeta\b/.test(params) || /\brot\b|\bdir\b/.test(body)) continue; // asymmetric, skip
    const cells = [];
    for (const pm of body.matchAll(/PortDef\.make\(\s*([^,]+),\s*([^,]+),\s*([^,]+),/g)) {
      const nums = [pm[1], pm[2], pm[3]].map(e => evalExpr(e));
      if (nums.some(v => v === null)) { cells.length = 0; break; }
      cells.push(nums);
    }
    if (cells.length) shapes.set(name, cells);
  }
}

// Evaluate a simple coordinate expression with x=y=z=0. Returns null if it depends on rot/meta/dir.
function evalExpr(expr) {
  let e = expr.trim();
  // World anchors -> core at the origin.
  e = e.replace(/\b(xCoord|yCoord|zCoord)\b/g, '0');
  // Canonical SOUTH facing: dir.offsetX=0, dir.offsetY=0, dir.offsetZ=1.
  e = e.replace(/\bdir\.offsetX\b/g, '0').replace(/\bdir\.offsetY\b/g, '0').replace(/\bdir\.offsetZ\b/g, '1');
  // Standalone x/y/z parameters.
  e = e.replace(/\b(x|y|z)\b/g, '0');
  if (/[a-zA-Z_]/.test(e)) return null; // rot/meta/other variables -> unresolved
  if (!/^[-+*/() 0-9.]+$/.test(e)) return null;
  try {
    const v = Function(`"use strict";return (${e})`)();
    return Number.isFinite(v) ? Math.round(v) : null;
  } catch { return null; }
}

// ---- class -> getPorts / createNewTileEntity ------------------------------------------------
const classInfo = new Map();
for (const f of java) {
  const s = read(f);
  const cls = (s.match(/public\s+(?:abstract\s+)?class\s+(\w+)/) || [])[1];
  if (!cls) continue;
  const info = classInfo.get(cls) || { file: f, superClass: null, ports: null, tes: [] };
  const sup = s.match(/class\s+\w+\s+extends\s+([\w.]+)/);
  if (sup) info.superClass = sup[1].split('.').pop();
  // TE getPorts body
  const gm = s.match(/public\s+PortDef\[\]\s+getPorts\s*\(\s*\)\s*\{([\s\S]*?)\n\t\}/);
  if (gm) {
    const body = gm[1];
    const cells = [];
    // TilePortShapes.X(x, y, z) with a non-meta shape
    for (const sm of body.matchAll(/TilePortShapes\.(\w+)\s*\(/g)) {
      const shape = shapes.get(sm[1]);
      if (shape) for (const c of shape) cells.push(c);
    }
    // direct PortDef.make(...) calls
    if (!cells.length) {
      for (const pm of body.matchAll(/PortDef\.make\(\s*([^,]+),\s*([^,]+),\s*([^,]+),/g)) {
        const nums = [pm[1], pm[2], pm[3]].map(evalExpr);
        if (nums.every(v => v !== null)) cells.push(nums);
      }
    }
    if (cells.length) info.ports = dedupe(cells);
    else info.ports = []; // declared but unresolved -> fallback
  }
  // block createNewTileEntity
  const cm = s.match(/createNewTileEntity\s*\([^)]*\)\s*\{([\s\S]{0,900}?)\n\t\}/);
  if (cm) info.tes = [...cm[1].matchAll(/new\s+(TileEntity\w+)\s*\(/g)].map(x => x[1]);
  classInfo.set(cls, info);
}
function dedupe(cells) {
  const seen = new Set(), out = [];
  for (const c of cells) { const k = c.join(','); if (!seen.has(k)) { seen.add(k); out.push(c); } }
  return out;
}
function resolvePorts(cls, depth = 0) {
  const info = classInfo.get(cls);
  if (!info || depth > 8) return null;
  if (info.ports && info.ports.length) return info.ports;
  if (info.superClass) return resolvePorts(info.superClass, depth + 1);
  return null;
}

// ---- block getAllPorts (canonical SOUTH frame) ----------------------------------------------
const blockPorts = new Map();
for (const f of java.filter(p => p.includes(path.sep + 'blocks' + path.sep))) {
  const s = read(f);
  const cls = (s.match(/public\s+class\s+(\w+)/) || [])[1];
  if (!cls) continue;
  const gm = s.match(/getAllPorts\s*\([^)]*\)\s*\{([\s\S]*?)\n\t\}/);
  if (!gm) continue;
  const body = gm[1];
  const arr = body.match(/new int\[\]\[\]\s*\{([\s\S]*?)\}\s*\)/);
  if (!arr) continue;
  const cells = [];
  for (const rm of arr[1].matchAll(/\{\s*(-?\d+)\s*,\s*(-?\d+)\s*,\s*(-?\d+)\s*,/g)) {
    cells.push([+rm[1], +rm[2], +rm[3]]);
  }
  if (cells.length) blockPorts.set(cls, dedupe(cells));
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
const rows = [['id', 'block_class', 'source', 'ports'].join('\t')];
let resolved = 0, fallback = 0;
for (const [id] of machines) {
  const cls = idToClass.get(id);
  if (!cls) { rows.push([id, '', 'NO_CLASS', ''].join('\t')); fallback++; continue; }
  const info = classInfo.get(cls) || {};
  // TE ports: choose the most likely TE for this machine id.
  const tes = info.tes || [];
  let te = tes[0] || null;
  if (tes.length > 1) {
    const key = id.replace(/^machine_|^old_/g, '');
    te = tes.find(t => t.toLowerCase().includes(key.toLowerCase())) || tes[0];
  }
  const tePorts = te ? resolvePorts(te) : null;
  const bPorts = blockPorts.get(cls) || null;
  let cells = null, source = '';
  if (tePorts) { cells = tePorts; source = 'TE:' + te; }
  else if (bPorts) { cells = bPorts; source = 'BLOCK'; }
  if (cells && cells.length) {
    rows.push([id, cls, source, JSON.stringify(cells)].join('\t'));
    resolved++;
  } else {
    rows.push([id, cls, 'NONE', ''].join('\t'));
    fallback++;
  }
}
fs.writeFileSync(path.join(OUT, 'old_ports.tsv'), rows.join('\n') + '\n');
const summary = [`machines: ${machines.length}`, `resolved ports: ${resolved}`, `fallback (all shell): ${fallback}`,
  '\nshapes parsed: ' + [...shapes.keys()].join(', ')];
fs.writeFileSync(path.join(OUT, 'old_ports_summary.txt'), summary.join('\n') + '\n');
console.log(summary.join('\n'));
