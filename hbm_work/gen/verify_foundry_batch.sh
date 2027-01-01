#!/usr/bin/env bash
# One-shot verification for the foundry refactor baseline (F0-F10b).
# Runs: git status, dev_status, gate, API/resource audits, then every foundry/regression smoke.
# Usage: bash hbm_work/gen/verify_foundry_batch.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
. hbm_work/gen/dev_env.sh 2>/dev/null || true

echo "================ git ================"
git log -1 --oneline
git status --short --branch | head -5

echo "================ dev_status ================"
bash hbm_work/gen/dev_status.sh 2>&1 | sed -n '1,12p'

echo "================ dev_gate ================"
bash hbm_work/gen/dev_gate.sh 2>&1 | tail -2

echo "================ api alignment ================"
node hbm_work/gen/audit_api_alignment.mjs --check 2>&1 | tail -1

echo "================ resource paths ================"
node hbm_work/gen/audit_resource_paths.mjs 2>&1 | tail -2

echo "================ smokes ================"
FAIL=0
run() {
  local script="$1"
  echo "----- $script"
  local out
  out="$(bash "hbm_work/gen/$script.sh" 2>&1 | tail -1)"
  echo "$out"
  if echo "$out" | grep -Eq '0 failure\(s\)|\[client-render\] PASS'; then
    :
  else
    echo "  !! $script reported a failure"
    FAIL=$((FAIL + 1))
  fi
}

for s in smoke_foundry_core smoke_foundry smoke_foundry_recipes smoke_foundry_golden \
         smoke_forcefield smoke_radar_api smoke_radar smoke_teleporter smoke_client_render; do
  run "$s"
done

echo "================ summary ================"
if [ "$FAIL" -eq 0 ]; then
  echo "ALL PASS"
else
  echo "$FAIL smoke(s) failed"
fi
exit "$FAIL"
