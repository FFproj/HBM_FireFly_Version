#!/usr/bin/env bash
# Client render smoke: start runClient, wait for the descriptor reload line, then check for
# descriptor/pre-split/model errors. A window will open; the script kills the client when done.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/client-render-$STAMP.log"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"

( cd "$MACH" && ./gradlew runClient --offline ${GRADLE_EXTRA_ARGS:-} ) > "$LOG" 2>&1 &
PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Loaded .* machine render descriptors' "$LOG" 2>/dev/null && break
  kill -0 "$PID" 2>/dev/null || { echo "client exited"; tail -30 "$LOG"; exit 1; }
  sleep 3; e=$((e+3))
done
sleep 6
kill "$PID" 2>/dev/null || true
taskkill //T //F //PID "$PID" >/dev/null 2>&1 || true
sleep 3

FAIL=0
check() { local label="$1" pattern="$2"; if grep -E "$pattern" "$LOG" | grep -vq 'test_energy_block_item'; then echo "  FAIL $label"; grep -E "$pattern" "$LOG" | grep -v 'test_energy_block_item' | head -5; FAIL=1; else echo "  PASS $label"; fi; }
check "no skipped descriptor" 'Skipping render descriptor|Failed to load static machine model|Invalid path'
check "no duplicate descriptor" 'Duplicate render descriptor'
check "no model bake failure" 'Unable to load model|Unable to bake model|Failed to bake|bake failed'
check "no missing textures" 'Missing textures in model'
check "no controller error" 'No controller|Unknown controller|ClassCastException'
if grep -q '\[hbm-screen\] MachineGuiTextures initialization failed' "$LOG"; then
  echo "  FAIL MachineGuiTextures initialization"
  grep -A5 'MachineGuiTextures initialization failed' "$LOG" | head -8
  FAIL=1
elif grep -q '\[hbm-screen\] MachineGuiTextures initialized' "$LOG"; then
  echo "  PASS MachineGuiTextures initialized (ResourceLocation paths valid)"
else
  echo "  FAIL MachineGuiTextures init marker missing"
  FAIL=1
fi
if grep -q '\[hbm-armor\] OBJ check OK' "$LOG"; then
  echo "  PASS armor OBJ check"
  grep -E '\[hbm-armor\]' "$LOG" | tail -1
elif grep -q '\[hbm-armor\] OBJ check FAIL' "$LOG"; then
  echo "  FAIL armor OBJ check"
  grep -E '\[hbm-armor\]' "$LOG" | head -3
  FAIL=1
else
  echo "  FAIL armor OBJ check marker missing"
  FAIL=1
fi
grep -E 'Loaded [0-9]+ machine render descriptors|Using pre-split grouped model' "$LOG" | tail -20 || true
echo "log: $LOG"
[ "$FAIL" -eq 0 ] && echo "[client-render] PASS" || echo "[client-render] FAIL=$FAIL"
exit "$FAIL"
