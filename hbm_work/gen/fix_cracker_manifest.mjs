// Regenerate the catalytic cracker CELLS/SOLID from the authoritative cell set
// (hbm_work/ports/cracker_cells.tsv, extracted from a placed machine's part offsets).
// The master model is a full OBJ in the main-box frame (x -2..3, z -3..3); slice OBJ files use a
// different frame, so they must not be used to filter cells.
// Run from project root: node hbm_work/gen/fix_cracker_manifest.mjs
import fs from 'node:fs';

const ROOT = 'C:/Users/Administrator/Desktop/HBM-1.20.1重置方案';
const FILE = ROOT + '/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/' +
  'common/init/SliceManifests.java';
const TSV = ROOT + '/hbm_work/ports/cracker_cells.tsv';
const MACHINE = 'machine_catalytic_cracker';

const cells = fs.readFileSync(TSV, 'utf8').split(/\r?\n/).slice(1)
  .filter(Boolean)
  .map(line => line.split('\t').map(Number))
  .filter(c => c.length === 3);
if (cells.length === 0) throw new Error('empty cell set');

let source = fs.readFileSync(FILE, 'utf8');
for (const kind of ['cells', 'solid']) {
  const marker = `${kind}.put("${MACHINE}", List.of(`;
  const start = source.indexOf(marker);
  if (start < 0) throw new Error('missing ' + kind);
  const end = source.indexOf('));', start);
  const body = cells
    .map(([x, y, z]) => `            new BlockPos(${x}, ${y}, ${z})`)
    .join(',\n');
  source = source.slice(0, start) + `${marker}\n${body}\n        ` + source.slice(end);
  console.log(`${kind}: ${cells.length} cells`);
}
fs.writeFileSync(FILE, source);
