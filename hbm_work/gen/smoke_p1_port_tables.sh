#!/usr/bin/env bash
# P1 port-table smoke (分析/224): static assertions on the 10 machines that had no explicit
# port table before P1, plus the old-TE evidence for the machines that intentionally stay
# port-less. Fast (no game start); the in-game fluid path is covered by
# smoke_machine_intake_ports.sh and the overlay/render path by smoke_client_render.sh.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"

node - "$ROOT" <<'NODE'
const fs = require('node:fs');
const path = require('node:path');
const ROOT = process.argv[2];
const JAVA = path.join(ROOT,
  'hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine');
const OLD = path.join(ROOT,
  '_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java/com/hbm');
const read = (f) => (fs.existsSync(f) ? fs.readFileSync(f, 'utf8') : '');
const MACHINE_PORTS = read(path.join(JAVA, 'common/init/MachinePorts.java'));
const DIRECTIONS = read(path.join(JAVA, 'common/init/MachinePortDirections.java'));
const TYPES = read(path.join(JAVA, 'common/init/MachinePortTypes.java'));

let fail = 0;
const ok = (m) => console.log(`  PASS ${m}`);
const bad = (m) => { console.log(`  FAIL ${m}`); fail++; };

const entries = new Map();
for (const m of MACHINE_PORTS.matchAll(/m\.put\("([^"]+)",\s*List\.of\(([\s\S]*?)\)\);/g)) {
  entries.set(m[1], [...m[2].matchAll(/new BlockPos\((-?\d+), (-?\d+), (-?\d+)\)/g)]
    .map((c) => `${+c[1]},${+c[2]},${+c[3]}`));
}
const dirs = new Map();
for (const m of DIRECTIONS.matchAll(/raw\.put\("([^"]+)", "([^"]*)"\)/g)) {
  dirs.set(m[1], m[2]);
}
const types = new Map();
for (const m of TYPES.matchAll(/c_(\w+)\.put\(new BlockPos\((-?\d+), (-?\d+), (-?\d+)\),\s*MachinePortType\.(\w+)\)/g)) {
  types.set(`${m[1]}:${+m[2]},${+m[3]},${+m[4]}`, m[5]);
}

const HORIZONTAL = 'NORTH+SOUTH+WEST+EAST';
const batteries = ['machine_battery_potato', 'machine_battery', 'machine_lithium_battery',
  'machine_schrabidium_battery', 'machine_dineutronium_battery'];

// --- batteries: one master cell, four horizontal faces, ENERGY --------------------------------
for (const id of batteries) {
  const cells = entries.get(id) ?? [];
  if (cells.length === 1 && cells[0] === '0,0,0') ok(`${id}: single master port cell`);
  else bad(`${id}: expected exactly (0,0,0), got [${cells.join(';')}]`);

  const d = (dirs.get(id) ?? '').split(';').filter(Boolean);
  if (d.length === 1 && d[0] === `0,0,0=${HORIZONTAL}`) ok(`${id}: four horizontal faces`);
  else bad(`${id}: directions ${dirs.get(id) ?? '(none)'}`);

  const t = types.get(`${id}:0,0,0`);
  if (t === 'ENERGY') ok(`${id}: ENERGY port type`);
  else bad(`${id}: type ${t ?? '(missing)'}, expected ENERGY`);
}

// --- intake: one master cell, four horizontal faces, BOTH (untyped = BOTH), OUTPUT role ------
{
  const cells = entries.get('machine_intake') ?? [];
  if (cells.length === 1 && cells[0] === '0,0,0') ok('machine_intake: single master port cell');
  else bad(`machine_intake: expected exactly (0,0,0), got [${cells.join(';')}]`);
  const d = (dirs.get('machine_intake') ?? '').split(';').filter(Boolean);
  if (d.length === 1 && d[0] === `0,0,0=${HORIZONTAL}`) ok('machine_intake: four horizontal faces');
  else bad(`machine_intake: directions ${dirs.get('machine_intake') ?? '(none)'}`);
  if (!types.has('machine_intake:0,0,0')) ok('machine_intake: untyped cell defaults to BOTH');
  else bad(`machine_intake: unexpected type ${types.get('machine_intake:0,0,0')} (setupAllPorts = BOTH)`);
  const behavior = read(path.join(JAVA, 'common/machine/behavior/IntakeBehavior.java'));
  if (/FluidPortRole\.OUTPUT/.test(behavior) && /fluidPortRole\s*\(/.test(behavior)) {
    ok('machine_intake: behavior declares FluidPortRole.OUTPUT (old sender-only)');
  } else bad('machine_intake: IntakeBehavior does not declare FluidPortRole.OUTPUT');
  const oldTe = read(path.join(OLD, 'tileentity/machine/TileEntityMachineIntake.java'));
  if (/setupAllPorts\s*\(/.test(oldTe) && /IEnergyReceiverMK2/.test(oldTe)
    && /IFluidStandardSenderMK2/.test(oldTe)) {
    ok('machine_intake: old TE evidence setupAllPorts + power receiver + AIR sender');
  } else bad('machine_intake: old TE evidence changed (setupAllPorts/interfaces missing)');
}

// --- deliberately port-less machines ----------------------------------------------------------
const portless = {
  furnace_iron: ['tileentity/machine/TileEntityFurnaceIron.java', 'FurnaceIron'],
  furnace_steel: ['tileentity/machine/TileEntityFurnaceSteel.java', 'FurnaceSteel'],
  machine_press: ['tileentity/machine/TileEntityMachinePress.java', 'MachinePress'],
  solar_mirror: ['tileentity/machine/TileEntitySolarMirror.java', 'SolarMirror']
};
for (const [id, [rel, cls]] of Object.entries(portless)) {
  if (!entries.has(id)) ok(`${id}: no explicit port table (deliberate)`);
  else bad(`${id}: has a port table, but the old machine has no network port`);
  const src = read(path.join(OLD, rel));
  if (!/IEnergy(?:Receiver|Provider|Conductor)MK2|IFluid\w*MK2|setup(?:All|Power|Fluid)Ports\s*\(|getPorts\s*\(/.test(src)) {
    ok(`${id}: old ${cls} TE has no power/fluid port code`);
  } else bad(`${id}: old ${cls} TE does contain network port code`);
}

console.log(`[p1-port-tables] ${fail === 0 ? 'PASS' : `FAIL=${fail}`}`);
process.exit(fail === 0 ? 0 : 1);
NODE
