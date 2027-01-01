#!/usr/bin/env node
// Techne (ModelRenderer.addBox) -> OBJ generator for the radio batch (A1).
//
//   node hbm_work/gen/gen_techne_obj.mjs
//
// The old models are Techne/ModelRenderer boxes, not OBJ:
//   radiobox      com.hbm.render.model.ModelRadio        (32x32 texture)
//   broadcaster   com.hbm.render.model.ModelBroadcaster  (64x32 texture)
// RenderDecoBlock draws both with
//   glTranslate(x+0.5, y+1.5, z+0.5); glRotatef(180, 0, 0, 1);
// and the radiobox adds glTranslatef(0, 0, 1). ModelRenderer space has +Y down; the 180° Z flip
// turns that into world up. The emitted OBJ is in block space, so the blockstate y-rotation
// (south=0 / west=90 / north=180 / east=270) matches the old metadata rotations when the block
// is placed with FACING = the player's horizontal direction.
//
// UVs follow the standard ModelRenderer box layout (top|bottom row, then east|north|west|south)
// with the old `mirror = true` per-face U flip and flip_v semantics of the model JSON.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const OUT = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/models/machines');
const NS = 'hbm1201machine';

// Old renderer frame -> block frame. Both models are rotated 180° about Z (x and y negated);
// the radiobox additionally sits one block towards +Z (old RenderDecoBlock translate(0,0,1)).
const radioFrame = (x, y, z) => [0.5 - x / 16, 1.5 - y / 16, 1.5 + z / 16];
const broadcasterFrame = (x, y, z) => [0.5 - x / 16, 1.5 - y / 16, 0.5 + z / 16];

// min/size are model-space (Y down) AABBs; `leverPivot` is model-space (descriptor uses block).
const MODELS = [
  {
    name: 'radiobox',
    texture: [32, 32],
    textureId: 'block/radiobox_model',
    frame: radioFrame,
    boxes: [
      { group: 'Box', uv: [0, 0], min: [-4, 9, -12], size: [8, 14, 4] },
      { group: 'Plate', uv: [0, 18], min: [-3.5, 9.5, -12.5], size: [7, 13, 1] },
      { group: 'Lever', uv: [16, 18], min: [4, 15, -11], size: [2, 8, 2] }
    ],
    leverPivot: [4, 16, -10]
  },
  {
    name: 'broadcaster_pc',
    texture: [64, 32],
    textureId: 'block/broadcaster_model',
    frame: broadcasterFrame,
    boxes: [
      { group: 'Shape1', uv: [0, 0], min: [-7, 14, -4], size: [14, 10, 8] },
      { group: 'Shape2', uv: [4, 21], min: [-5, 11, -1], size: [2, 3, 2] },
      { group: 'Shape3', uv: [0, 18], min: [-4.5, 0, -0.5], size: [1, 11, 1] },
      { group: 'Shape4', uv: [4, 18], min: [2, 12, -0.5], size: [3, 2, 1] }
    ]
  }
];

const round = (value) => {
  const rounded = Math.round(value * 1e6) / 1e6;
  return Object.is(rounded, -0) ? '0' : String(rounded);
};
const sub = (a, b) => [a[0] - b[0], a[1] - b[1], a[2] - b[2]];
const dot = (a, b) => a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
const cross = (a, b) => [
  a[1] * b[2] - a[2] * b[1],
  a[2] * b[0] - a[0] * b[2],
  a[0] * b[1] - a[1] * b[0]
];

/**
 * One box -> six quads in model space.
 * Corner order is image order (TL, TR, BR, BL); the outward check may reverse it.
 */
function boxFaces(box, texture) {
  const [x0, y0, z0] = box.min;
  const [w, h, d] = box.size;
  const x1 = x0 + w, y1 = y0 + h, z1 = z0 + d;
  const [u, v] = box.uv;
  const [tw, th] = texture;

  // Standard box layout: top|bottom row at u+d, then east|north|west|south.
  const rects = {
    north: [u + d, v + d, u + d + w, v + d + h],
    south: [u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h],
    east: [u, v + d, u + d, v + d + h],
    west: [u + d + w, v + d, u + 2 * d + w, v + d + h],
    up: [u + d, v, u + d + w, v + d],
    down: [u + d + w, v, u + d + 2 * w, v + d]
  };
  // Model-space corners (image TL, TR, BR, BL) and outward normal. See header for the axis
  // derivation: model +X = world west, model +Y = world down, model +Z = world south.
  const quads = {
    north: { corners: [[x0, y0, z0], [x1, y0, z0], [x1, y1, z0], [x0, y1, z0]], normal: [0, 0, -1] },
    south: { corners: [[x1, y0, z1], [x0, y0, z1], [x0, y1, z1], [x1, y1, z1]], normal: [0, 0, 1] },
    east: { corners: [[x0, y0, z1], [x0, y0, z0], [x0, y1, z0], [x0, y1, z1]], normal: [-1, 0, 0] },
    west: { corners: [[x1, y0, z0], [x1, y0, z1], [x1, y1, z1], [x1, y1, z0]], normal: [1, 0, 0] },
    up: { corners: [[x1, y0, z0], [x0, y0, z0], [x0, y0, z1], [x1, y0, z1]], normal: [0, -1, 0] },
    down: { corners: [[x1, y1, z0], [x0, y1, z0], [x0, y1, z1], [x1, y1, z1]], normal: [0, 1, 0] }
  };

  const faces = [];
  for (const key of Object.keys(quads)) {
    const [u0, v0, u1, v1] = rects[key];
    const corners = quads[key].corners.map((p) => [...p]);
    // mirror = true: U is flipped inside the face rect. v is emitted bottom-up (flip_v=true).
    const uv = [[u0, v0], [u1, v0], [u1, v1], [u0, v1]]
      .map(([upx, vpx]) => [(u1 - (upx - u0)) / tw, 1 - vpx / th]);
    // Reverse corners and their UVs together so the face points outwards.
    const pairs = corners.map((corner, index) => ({ corner, uv: uv[index] }));
    const winding = cross(sub(pairs[1].corner, pairs[0].corner),
      sub(pairs[2].corner, pairs[1].corner));
    if (dot(winding, quads[key].normal) < 0) pairs.reverse();
    faces.push({
      corners: pairs.map((pair) => pair.corner),
      uv: pairs.map((pair) => pair.uv),
      normal: quads[key].normal
    });
  }
  return faces;
}

for (const model of MODELS) {
  const lines = [`# generated by hbm_work/gen/gen_techne_obj.mjs`, `mtllib ${model.name}.mtl`];
  let vertexBase = 0, uvBase = 0, normalBase = 0, faces = 0;
  for (const box of model.boxes) {
    lines.push(`o ${box.group}`, 'usemtl hbm');
    const vLines = [], vtLines = [], vnLines = [], fLines = [];
    for (const face of boxFaces(box, model.texture)) {
      for (const corner of face.corners) {
        const p = model.frame(...corner);
        vLines.push(`v ${round(p[0])} ${round(p[1])} ${round(p[2])}`);
      }
      for (const [tu, tv] of face.uv) vtLines.push(`vt ${round(tu)} ${round(tv)}`);
      // Model -> block frame is a 180° Z rotation: (nx, ny, nz) -> (-nx, -ny, nz).
      const [nx, ny, nz] = face.normal;
      vnLines.push(`vn ${round(-nx)} ${round(-ny)} ${round(nz)}`);
      const v0 = vertexBase + vLines.length - 4;
      const t0 = uvBase + vtLines.length - 4;
      const n0 = normalBase + vnLines.length;
      fLines.push(`f ${v0 + 1}/${t0 + 1}/${n0} ${v0 + 2}/${t0 + 2}/${n0} ` +
        `${v0 + 3}/${t0 + 3}/${n0} ${v0 + 4}/${t0 + 4}/${n0}`);
    }
    vertexBase += vLines.length;
    uvBase += vtLines.length;
    normalBase += vnLines.length;
    faces += fLines.length;
    lines.push(...vLines, ...vtLines, ...vnLines, ...fLines);
  }
  fs.writeFileSync(path.join(OUT, `${model.name}.obj`), lines.join('\n') + '\n');
  fs.writeFileSync(path.join(OUT, `${model.name}.mtl`),
    `newmtl hbm\nmap_Kd ${NS}:${model.textureId}\n`);
  console.log(`${model.name}.obj: ${vertexBase} verts, ${uvBase} uvs, ${normalBase} normals, ${faces} faces`);
  if (model.leverPivot) {
    const p = model.frame(...model.leverPivot);
    console.log(`  lever pivot (block): [${round(p[0])}, ${round(p[1])}, ${round(p[2])}]`);
  }
}
