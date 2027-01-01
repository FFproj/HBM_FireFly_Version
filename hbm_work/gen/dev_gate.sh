#!/usr/bin/env bash
# Fast development gate: machine build + static audits; optional client render smoke.
# Usage: bash hbm_work/gen/dev_gate.sh [--client]
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
. "$ROOT/hbm_work/gen/dev_env.sh"
WITH_CLIENT=0
[ "${1:-}" = "--client" ] && WITH_CLIENT=1
FAIL=0

step() { echo; echo "===== $*"; }

step "machine compileJava processResources"
( cd "$ROOT/hbm1.20.1_machine/hbm1201machine" \
  && ./gradlew compileJava processResources --offline ) || FAIL=1

step "render audit"
RENDER_OUT="$(node "$ROOT/hbm_work/gen/audit_render.mjs" 2>&1)"
echo "$RENDER_OUT" | grep -E "^render audit|FAIL=" || true
echo "$RENDER_OUT" | grep -q 'FAIL=0' || { echo "  render audit FAIL"; FAIL=1; }

step "multiblock audit"
MB_OUT="$(node "$ROOT/hbm_work/gen/audit_multiblock.mjs" 2>&1)"
echo "$MB_OUT" | tail -1
echo "$MB_OUT" | grep -q 'FAIL=0' || { echo "  multiblock audit FAIL"; FAIL=1; }

# ResourceLocation paths must be lowercase (1.20.1 rejects uppercase). A bad path in a GUI
# texture constant broke the whole MachineGuiTextures class in CMD-287, so it is now fatal.
step "resource path audit"
RP_OUT="$(node "$ROOT/hbm_work/gen/audit_resource_paths.mjs" 2>&1)"
RP_RC=$?
echo "$RP_OUT" | grep -E '^resource paths|^FAIL ' || true
if [ "$RP_RC" -ne 0 ]; then
  echo "  resource path audit FAIL"; FAIL=1
fi

step "coverage"
node "$ROOT/hbm_work/gen/audit_machine_coverage.mjs" 2>&1 | tail -1

# JEI (soft dependency): every registered recipe type must be wired into a JEI category, and
# recipe JSON must only reference registered types — catches a new recipe type whose JEI
# category was forgotten. Report table: hbm_work/audit/jei_coverage.tsv.
step "jei coverage audit"
JEI_OUT="$(node "$ROOT/hbm_work/gen/audit_jei_coverage.mjs" 2>&1)"
JEI_RC=$?
echo "$JEI_OUT" | grep -E '^(registered types|jei-covered types|custom recipe json|vanilla json|core recipe json|recipe transfer|MISSING|unregistered|jei coverage)' || true
if [ "$JEI_RC" -ne 0 ]; then echo "  jei coverage audit FAIL"; FAIL=1; fi

# API alignment scoreboard (report-only): how much registered machine code uses the shared core
# API. Writes hbm_work/audit/api_alignment.tsv; run the script with --check to fail on regressions.
step "api alignment"
node "$ROOT/hbm_work/gen/audit_api_alignment.mjs" 2>&1 | sed -n '1,12p'

step "port config audit"
PORT_OUT="$(bash "$ROOT/hbm_work/gen/audit_port_config.sh" 2>&1)"
echo "$PORT_OUT" | tail -1
echo "$PORT_OUT" | grep -q 'FAIL=0' || { echo "  port config audit FAIL"; FAIL=1; }

# 分析/215 S6: every implemented machine with fluid ports declares its port roles
# (fluidPortRole + fluidTypesForPort); the script's DYNAMIC_ALLOWLIST covers the runtime-mode
# machines. Runs after "coverage" because it reads the freshly written machine_coverage.tsv.
# A false positive can be downgraded for one run with FLUID_AUDIT_MODE=warn.
step "fluid port audit"
FLUID_OUT="$(node "$ROOT/hbm_work/gen/audit_fluid_ports.mjs" 2>&1)"
FLUID_RC=$?
echo "$FLUID_OUT" | grep -E '^risk=' | tail -1 || true
if [ "$FLUID_RC" -ne 0 ]; then
  echo "$FLUID_OUT" | sed -n '/^风险机器/,$p' | head -20
  if [ "${FLUID_AUDIT_MODE:-fail}" = "warn" ]; then
    echo "  fluid port audit WARN (FLUID_AUDIT_MODE=warn; would FAIL)"
  else
    echo "  fluid port audit FAIL"; FAIL=1
  fi
fi

step "fluid topology audit"
TOPOLOGY_OUT="$(node "$ROOT/hbm_work/gen/audit_fluid_topology.mjs" 2>&1)"
TOPOLOGY_RC=$?
echo "$TOPOLOGY_OUT" | tail -1
if [ "$TOPOLOGY_RC" -ne 0 ]; then
  echo "$TOPOLOGY_OUT" | grep '^FAIL ' | head -10
  echo "  fluid topology audit FAIL"; FAIL=1
fi

step "port type audit"
TYPE_OUT="$(node "$ROOT/hbm_work/gen/audit_port_types.mjs" 2>&1)"
echo "$TYPE_OUT" | grep -E '^port types|FAIL=' || true
echo "$TYPE_OUT" | grep -q 'FAIL=0' || { echo "  port type audit FAIL"; FAIL=1; }

step "port position audit"
POS_OUT="$(node "$ROOT/hbm_work/gen/audit_port_positions.mjs" 2>&1)"
echo "$POS_OUT" | grep -E '^issues=' || true
echo "$POS_OUT" | grep -q 'issues=0' || { echo "  port position audit FAIL"; FAIL=1; }

# Invariant (分析/195 §3): a port must be the outermost machine cell along its direction,
# i.e. P+d must never be one of the machine's own cells.
step "port attach audit"
ATTACH_OUT="$(node "$ROOT/hbm_work/gen/audit_port_attach.mjs" 2>&1)" || true
echo "$ATTACH_OUT" | grep -E '^port attach audit' || true
echo "$ATTACH_OUT" | grep -q 'FAIL=0' || { echo "  port attach audit FAIL"; echo "$ATTACH_OUT" | head -10; FAIL=1; }

# 分析/230 T5: tag-system invariants are now part of the gate.
#   - generated tags must match disk (--check: missing/changed/stale);
#   - no duplicate display names;
#   - recipe tag references resolve, family tags contain both ids, no blocking hardcoded input.
step "tag generator drift check"
DRIFT_OUT="$(node "$ROOT/hbm_work/gen/gen_resource_tags.mjs" --check 2>&1)"
DRIFT_RC=$?
echo "$DRIFT_OUT" | tail -3
if [ "$DRIFT_RC" -ne 0 ]; then
  echo "  tag generator drift FAIL (run gen_resource_tags.mjs and review the diff)"; FAIL=1
fi

step "duplicate name audit"
DUP_OUT="$(node "$ROOT/hbm_work/gen/audit_duplicate_names.mjs" --fail 2>&1)"
DUP_RC=$?
echo "$DUP_OUT" | grep -E '^duplicate name groups|^\[duplicate-audit\]' || true
if [ "$DUP_RC" -ne 0 ]; then echo "  duplicate name audit FAIL"; FAIL=1; fi

step "tag coverage audit"
TAG_OUT="$(node "$ROOT/hbm_work/gen/audit_tag_coverage.mjs" 2>&1)"
TAG_RC=$?
echo "$TAG_OUT" | grep -E '^(tag coverage|family coverage|recipe tags|hardcoded inputs|P0 issues|blocking hardcoded)' || true
if [ "$TAG_RC" -ne 0 ]; then
  grep -vE '	(covered|whitelisted|no-tag-rule)	' "$ROOT/hbm_work/audit/tag_coverage.tsv" | sed -n '2,11p' || true
  echo "  tag coverage audit FAIL"; FAIL=1
fi

if [ "$WITH_CLIENT" -eq 1 ]; then
  step "client render smoke"
  bash "$ROOT/hbm_work/gen/smoke_client_render.sh" || FAIL=1
fi

echo
[ "$FAIL" -eq 0 ] && echo "[dev-gate] PASS" || echo "[dev-gate] FAIL=$FAIL"
exit "$FAIL"
