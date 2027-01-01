#!/usr/bin/env node
// audit_fluid_topology.mjs — guards the 分析/536 fluid reset invariants.
//
// Fails when a first-party file reintroduces the removed per-fluid API, when the pipe/master/
// part/pump stop registering through the single topology, or when the shared connectivity and
// per-face rule layers drift apart.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const CORE = path.join(ROOT, 'hbm1.20.1_core/hbm1201core/src/main/java');
const MACHINE = path.join(ROOT, 'hbm1.20.1_machine/hbm1201machine/src/main/java');
const J = (base, rel) => path.join(base, rel);
const read = (file) => fs.existsSync(file) ? fs.readFileSync(file, 'utf8') : '';

let checks = 0;
let fails = 0;
const check = (ok, message) => {
  checks++;
  if (!ok) {
    console.error(`FAIL ${message}`);
    fails++;
  }
};

const FLUID_NET = J(CORE, 'com/fireflytech/core/common/network/nodes/FluidNet.java');
const NODE_GRAPH = J(CORE, 'com/fireflytech/core/common/network/nodes/NodeGraph.java');
const FACE_CONFIG = J(CORE, 'com/fireflytech/core/api/machine/MachineFaceConfig.java');
const ABSTRACT_BE = J(CORE, 'com/fireflytech/core/common/machine/AbstractMachineBlockEntity.java');
const PIPE_BLOCK = J(MACHINE,
  'org/ffp/hbm1201machine/common/block/FluidPipeBlock.java');
const PIPE_CONNECTIVITY = J(MACHINE,
  'org/ffp/hbm1201machine/common/block/FluidPipeConnectivity.java');
const PIPE_BE = J(MACHINE,
  'org/ffp/hbm1201machine/common/blockentity/FluidPipeBlockEntity.java');
const PART_BE = J(MACHINE,
  'org/ffp/hbm1201machine/common/blockentity/SlicedMachinePartBlockEntity.java');
const PUMP_BE = J(MACHINE,
  'org/ffp/hbm1201machine/common/blockentity/FlowControlPumpBlockEntity.java');

// --- removed per-fluid FluidNet API -----------------------------------------------------------
const fluidNet = read(FLUID_NET);
check(fluidNet.includes('fluidTopology'), 'FluidNet uses the topology registry');
check(!/\bFluid\s+fluid\b/.test(fluidNet), 'FluidNet no longer takes a Fluid parameter');

// --- no first-party legacy per-fluid graph keys ------------------------------------------------
const LEGACY_ALLOWED = new Set([
  'NetworkKey.java', 'NetworkRegistry.java', 'FluidNet.java', 'FluidNetwork.java',
  'CommandEvents.java'
]);
const walk = (dir) => {
  const out = [];
  if (!fs.existsSync(dir)) return out;
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) out.push(...walk(full));
    else if (entry.name.endsWith('.java')) out.push(full);
  }
  return out;
};
const javaFiles = [...walk(CORE), ...walk(MACHINE)];
const legacyUses = javaFiles.filter((file) => {
  if (LEGACY_ALLOWED.has(path.basename(file))) return false;
  const text = read(file);
  return /NetworkKey\.fluid\s*\(/.test(text) || /NodeKind\.FLUID\b(?!_)/.test(text);
});
check(legacyUses.length === 0,
  `no first-party legacy FLUID graphs (${legacyUses.map((f) => path.basename(f)).join(', ')})`);

// --- one registration per topology endpoint ----------------------------------------------------
for (const [name, file] of [
  ['pipe', PIPE_BE], ['master', ABSTRACT_BE], ['part', PART_BE], ['pump', PUMP_BE]
]) {
  const text = read(file);
  check(text.includes('FluidNet.register('), `${name} registers a topology node`);
  check(!text.includes('FluidIds.sourceFluids()'), `${name} does not enumerate source fluids`);
}

// --- shared connectivity + side toggle ---------------------------------------------------------
check(read(PIPE_BLOCK).includes('FluidPipeConnectivity.canConnect'),
  'pipe blockstate uses the shared connectivity predicate');
check(read(PIPE_BE).includes('FluidPipeConnectivity.canConnect'),
  'pipe topology registration uses the shared connectivity predicate');
check(read(PIPE_BE).includes('setSideOpen') && read(PIPE_BE).includes('ClosedSides'),
  'pipe persists its per-face toggle');
check(read(NODE_GRAPH).includes('curNode.blocks(dir)')
  && read(NODE_GRAPH).includes('neighbour.blocks(dir.getOpposite())'),
  'NodeGraph honours blocked pipe sides');

// --- per-face rules ----------------------------------------------------------------------------
check(read(FACE_CONFIG).includes('FluidRule')
  && read(FACE_CONFIG).includes('"fluidFaceRules"'),
  'MachineFaceConfig stores per-face fluid rules');
check(read(ABSTRACT_BE).includes('applyFaceFluidRules'),
  'the machine capability path applies face rules');

console.log(`fluid topology audit: checks=${checks} FAIL=${fails}`);
process.exit(fails === 0 ? 0 : 1);
