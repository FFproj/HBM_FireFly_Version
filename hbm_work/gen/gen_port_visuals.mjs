#!/usr/bin/env node
// gen_port_visuals.mjs — project every explicit port face onto the machine's actual model
// surface and emit MachinePortVisuals.java (plan 192 P1-3, "最近可见面投影").
//
// For a port cell + direction the overlay normally draws its plate on the cell boundary. On
// round / inset models that boundary is not on the skin, so the plate either floats or buries.
// For each (machine, cell, direction) this script measures the outermost model triangle that
// overlaps the cell's cross-section and records the *inset* from the cell face to that surface
// (positive = surface inside the cell, negative = model overhang outside it). No surface keeps 0.
//
// Output: hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/client/render/
//         MachinePortVisuals.java
// Run: node hbm_work/gen/gen_port_visuals.mjs
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const MACH = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine');
const JAVA = path.join(MACH, 'src/main/java/org/ffp/hbm1201machine/common/init');
const ASSETS = path.join(MACH, 'src/main/resources/assets/hbm1201machine/models/machines');
const OUT = path.join(MACH,
  'src/main/java/org/ffp/hbm1201machine/client/render/MachinePortVisuals.java');
const EPS = 1e-4;

const read = (f) => (fs.existsSync(f) ? fs.readFileSync(f, 'utf8') : '');
const key = ([x, y, z]) => `${x},${y},${z}`;
const STEP = { DOWN: [0, -1, 0], UP: [0, 1, 0], NORTH: [0, 0, -1], SOUTH: [0, 0, 1], WEST: [-1, 0, 0], EAST: [1, 0, 0] };
const AXIS = { DOWN: 1, UP: 1, NORTH: 2, SOUTH: 2, WEST: 0, EAST: 0 };

const ports = new Map();
for (const m of read(path.join(JAVA, 'MachinePorts.java'))
  .matchAll(/m\.put\("([^"]+)",\s*List\.of\(([\s\S]*?)\)\);/g)) {
  ports.set(m[1], [...m[2].matchAll(/new BlockPos\((-?\d+),\s*(-?\d+),\s*(-?\d+)\)/g)]
    .map((c) => [+c[1], +c[2], +c[3]]));
}
const dirs = new Map();
for (const m of read(path.join(JAVA, 'MachinePortDirections.java'))
  .matchAll(/raw\.put\("([^"]+)",\s*"([^"]*)"\)/g)) {
  const map = new Map();
  for (const part of m[2].split(';').filter(Boolean)) {
    const [cell, list] = part.split('=');
    map.set(cell, (list ?? '').split('+').filter(Boolean));
  }
  dirs.set(m[1], map);
}

function tris(file) {
  const verts = [], out = [];
  for (const line of read(file).split(/\r?\n/)) {
    if (line.startsWith('v ')) verts.push(line.trim().split(/\s+/).slice(1).map(Number));
    else if (line.startsWith('f ')) {
      const idx = line.trim().split(/\s+/).slice(1).map((t) => parseInt(t.split('/')[0], 10));
      for (let i = 1; i < idx.length - 1; i++) {
        const a = verts[idx[0] - 1], b = verts[idx[i] - 1], c = verts[idx[i + 1] - 1];
        if (a && b && c) out.push([a, b, c]);
      }
    }
  }
  return out;
}

/**
 * The blockstate `facing=south` y-rotation maps the raw OBJ into the canonical SOUTH slice/port
 * frame. Most machines use y=0; bigasstank uses y=270 (old renderer yaw 90). Rotate the model
 * triangles the same way before measuring insets, otherwise its insets are measured in the wrong
 * frame and the analyzer plates float off the model.
 */
function southRotation(machine) {
  const file = path.join(MACH, 'src/main/resources/assets/hbm1201machine/blockstates',
    `${machine}.json`);
  if (!fs.existsSync(file)) return 0;
  try {
    const json = JSON.parse(read(file));
    const variant = json.variants ? json.variants['facing=south'] : null;
    const entry = Array.isArray(variant) ? variant[0] : variant;
    return entry && Number.isFinite(entry.y) ? (((Math.round(entry.y / 90) % 4) + 4) % 4) : 0;
  } catch {
    return 0;
  }
}

/** Rotate a point q quarter-turns clockwise around the block centre (matches ShapeRotations). */
function rotatePoint(p, q) {
  let [x, y, z] = p;
  for (let i = 0; i < q; i++) {
    const nx = 1 - z;
    const nz = x;
    x = nx;
    z = nz;
  }
  return [x, y, z];
}

/**
 * Outermost surface along `dir` overlapping the cell cross-section, as an inset from the cell
 * face (0..1 in cell units). Returns null when no triangle qualifies.
 */
function faceInset(triangles, cell, dir) {
  const axis = AXIS[dir];
  const step = STEP[dir][axis];
  const face = step > 0 ? cell[axis] + 1 : cell[axis];
  const lo = [0, 1, 2].filter((i) => i !== axis);
  let best = null;
  for (const tri of triangles) {
    const vals = tri.map((p) => p[axis]);
    const crossOk = [0, 1].every((k) => {
      const a = lo[k];
      const loB = Math.min(...tri.map((p) => p[a])), hiB = Math.max(...tri.map((p) => p[a]));
      return hiB > cell[a] + EPS && loB < cell[a] + 1 - EPS;
    });
    if (!crossOk) continue;
    const plane = step > 0 ? Math.max(...vals) : Math.min(...vals);
    // 0 at the face; positive = model surface inside the cell, negative = outside (overhang).
    const inset = step > 0 ? face - plane : plane - face;
    if (best === null || inset < best) best = inset;
  }
  return best;
}

const entries = [];
for (const [machine, cells] of [...ports.entries()].sort()) {
  const q = southRotation(machine);
  const triangles = tris(path.join(ASSETS, `${machine}.obj`))
    .map((tri) => q === 0 ? tri : tri.map((p) => rotatePoint(p, q)));
  if (!triangles.length) continue;
  const list = dirs.get(machine) ?? new Map();
  for (const cell of cells) {
    for (const dir of list.get(key(cell)) ?? []) {
      const inset = faceInset(triangles, cell, dir);
      if (inset === null) continue;
      const rounded = Math.round(inset * 1000) / 1000;
      if (Math.abs(rounded) <= 0.01) continue; // already on the cell face
      entries.push([machine, key(cell), dir, rounded]);
    }
  }
}

const lines = [];
lines.push('package org.ffp.hbm1201machine.client.render;');
lines.push('');
lines.push('import net.minecraft.core.BlockPos;');
lines.push('import net.minecraft.core.Direction;');
lines.push('');
lines.push('import java.util.HashMap;');
lines.push('import java.util.Map;');
lines.push('');
lines.push('/**');
lines.push(' * Generated by {@code hbm_work/gen/gen_port_visuals.mjs} — do not edit by hand.');
lines.push(' *');
lines.push(' * <p>Per (machine, port cell, direction): signed distance from the cell face to the model surface');
lines.push(' * of that machine, in blocks (0 = the face already sits on the skin). The analyzer draws a');
lines.push(' * inset models that face is not on the skin, so the marker floats or buries. The overlay');
lines.push(' * shifts it inward by this amount instead. Only non-trivial insets are listed; everything');
lines.push(' * else falls back to the cell face. Negative values are model overhangs outside the cell.');
lines.push(' */');
lines.push('public final class MachinePortVisuals {');
lines.push('');
lines.push('    private static final Map<String, Float> INSETS = build();');
lines.push('');
lines.push('    private MachinePortVisuals() {}');
lines.push('');
lines.push('    /** Inset from the cell face toward the cell centre, or 0 when the face is already on the skin. */');
lines.push('    public static float inset(String machine, BlockPos cell, Direction direction) {');
lines.push('        Float v = INSETS.get(machine + \'|\' + cell.getX() + \',\' + cell.getY() + \',\' + cell.getZ()');
lines.push('            + \'|\' + direction.getName());');
lines.push('        return v == null ? 0.0F : v;');
lines.push('    }');
lines.push('');
lines.push('    private static Map<String, Float> build() {');
lines.push('        Map<String, Float> m = new HashMap<>();');
let current = null;
for (const [machine, cell, dir, inset] of entries) {
  if (machine !== current) {
    lines.push(`        // ${machine}`);
    current = machine;
  }
  lines.push(`        m.put("${machine}|${cell}|${dir.toLowerCase()}", ${inset.toFixed(3)}F);`);
}
lines.push('        return Map.copyOf(m);');
lines.push('    }');
lines.push('}');
lines.push('');

fs.writeFileSync(OUT, lines.join('\n'));
console.log(`wrote MachinePortVisuals.java (${entries.length} insets over ` +
  `${new Set(entries.map((e) => e[0])).size} machines)`);
