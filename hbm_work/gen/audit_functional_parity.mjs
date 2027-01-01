#!/usr/bin/env node
// Functional-parity audit: compares each ported machine's interface surface
// (item slots, fluid tanks, GUI) against the old 1.0.27 tile entity.
//
// Inputs:
//   hbm_work/audit/render_policy.tsv     machine <-> old_te mapping
//   hbm_work/audit/machine_coverage.tsv  menu presence (port side)
//   _old-hbm-src/.../com/hbm/tileentity  old sources
//   .../machine/behavior/*.java          port behaviour sources
//
// Output: hbm_work/audit/functional_parity.tsv
import fs from "node:fs";
import path from "node:path";

const ROOT = process.cwd();
const POLICY = path.join(ROOT, "hbm_work/audit/render_policy.tsv");
const COVERAGE = path.join(ROOT, "hbm_work/audit/machine_coverage.tsv");
const OLD_ROOT = path.join(ROOT, "_old-hbm-src/Hbm-s-Nuclear-Tech-GIT-master/src/main/java/com/hbm");
const BEHAVIOR_DIR = path.join(
  ROOT,
  "hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior",
);
const OUT = path.join(ROOT, "hbm_work/audit/functional_parity.tsv");

function readTsv(file) {
  const lines = fs.readFileSync(file, "utf8").split(/\r?\n/).filter(Boolean);
  const head = lines[0].split("\t");
  return lines.slice(1).map((line) => {
    const cells = line.split("\t");
    const row = {};
    head.forEach((h, i) => (row[h] = cells[i] ?? ""));
    return row;
  });
}

function walk(dir, out = []) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, entry.name);
    if (entry.isDirectory()) walk(p, out);
    else if (entry.name.endsWith(".java")) out.push(p);
  }
  return out;
}

const oldFiles = walk(OLD_ROOT);
const oldByClass = new Map();
for (const f of oldFiles) {
  oldByClass.set(path.basename(f, ".java"), f);
}

const behaviorByMachine = new Map();
for (const f of fs.readdirSync(BEHAVIOR_DIR)) {
  if (!f.endsWith(".java")) continue;
  const src = fs.readFileSync(path.join(BEHAVIOR_DIR, f), "utf8");
  const m = src.match(/MACHINE\s*=\s*"([^"]+)"/);
  if (m) behaviorByMachine.set(m[1], path.join(BEHAVIOR_DIR, f));
}

const coverage = new Map(readTsv(COVERAGE).map((r) => [r.name, r]));
const policy = readTsv(POLICY);

function oldSlots(src) {
  const m = src.match(/super\(\s*(\d+)\s*\)/);
  return m ? Number(m[1]) : "";
}

function count(src, re) {
  return (src.match(re) ?? []).length;
}

function portSlots(src) {
  let m = src.match(/SLOT_COUNT\s*=\s*(\d+)/);
  if (m) return Number(m[1]);
  m = src.match(/new ItemStackHandler\(\s*(\d+)\s*\)/);
  if (m) return Number(m[1]);
  m = src.match(/new ItemStack\[\s*(\d+)\s*\]/);
  if (m) return Number(m[1]);
  return "";
}

const rows = [];
for (const p of policy) {
  const machine = p.machine;
  const oldTe = p.old_te;
  const fam = p.family;
  const cov = coverage.get(machine);
  const menu = cov ? cov.menu : "";
  const beh = behaviorByMachine.get(machine);
  if (!oldTe) continue;
  const oldPath = oldByClass.get(oldTe);
  if (!oldPath) {
    rows.push({
      machine, family: fam, old_te: oldTe,
      old_slots: "?", port_slots: beh ? portSlots(fs.readFileSync(beh, "utf8")) : "?",
      slots_gap: "?", old_tanks: "?", port_tanks: "?",
      tanks_gap: "?", old_gui: "?", port_menu: menu,
      gui_gap: "?", behavior: beh ? path.basename(beh) : "(none)", note: "old source missing",
    });
    continue;
  }
  const oldSrc = fs.readFileSync(oldPath, "utf8");
  const portSrc = beh ? fs.readFileSync(beh, "utf8") : "";
  const os = oldSlots(oldSrc);
  const ps = beh ? portSlots(portSrc) : "";
  const ot = count(oldSrc, /new FluidTank\(/g);
  const pt = beh ? count(portSrc, /new HbmFluidTank\(/g) : "";
  const gui = oldSrc.includes("provideGUI(") ? "yes" : "no";
  const row = {
    machine, family: fam, old_te: oldTe,
    old_slots: os === "" ? "?" : os,
    port_slots: ps === "" ? "?" : ps,
    slots_gap: os !== "" && ps !== "" && os !== ps ? `-${os - ps}` : "",
    old_tanks: ot,
    port_tanks: pt === "" ? "?" : pt,
    tanks_gap: pt !== "" && ot !== pt ? `-${ot - pt}` : "",
    old_gui: gui,
    port_menu: menu,
    gui_gap: gui === "yes" && menu === "0" ? "MISSING MENU" : "",
    behavior: beh ? path.basename(beh) : "(none)",
    note: "",
  };
  rows.push(row);
}

const head = [
  "machine", "family", "old_te", "old_slots", "port_slots", "slots_gap",
  "old_tanks", "port_tanks", "tanks_gap", "old_gui", "port_menu", "gui_gap",
  "behavior", "note",
];
const lines = [head.join("\t")];
for (const r of rows) lines.push(head.map((h) => r[h]).join("\t").replace(/\t+$/, ""));
fs.writeFileSync(OUT, lines.join("\n") + "\n");

const gaps = rows.filter((r) => r.slots_gap || r.tanks_gap || r.gui_gap || r.note);
console.log(`machines with old TE: ${rows.length}, gaps: ${gaps.length}`);
for (const g of gaps) {
  console.log(
    [
      g.machine,
      g.slots_gap && `slots ${g.old_slots}->${g.port_slots}`,
      g.tanks_gap && `tanks ${g.old_tanks}->${g.port_tanks}`,
      g.gui_gap,
      g.note,
    ].filter(Boolean).join(" | "),
  );
}
