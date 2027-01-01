#!/usr/bin/env bash
# Client smoke for the declarative kit GUI (分析/241 P3): start the addon client, wait for the
# render descriptor reload (which also means FMLClientSetup ran and the kit screen registered),
# then check for screen/model/setup errors. A window opens; the script kills it when done.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
ADDON="$ROOT/hbm1.20.1_addon_template/hbmaddontemplate"
LOG_DIR="$ROOT/hbm_work/logs/p3"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/kit-gui-client-$STAMP.log"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"

( cd "$ADDON" && ./gradlew runClient --offline ) > "$LOG" 2>&1 &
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
check "no model bake failure" 'Unable to load model|Failed to bake|bake failed'
check "no controller error" 'No controller|Unknown controller|ClassCastException'
check "no screen/setup crash" 'Failed to register.*screen|Exception in thread "Render thread"|Failure while registering'
grep -E 'Registered [0-9]+ programmatic render descriptors' "$LOG" | grep -q 'total 1' \
  && echo "  PASS  programmatic descriptor registered" \
  || { echo "  FAIL  programmatic descriptor registered"; FAIL=1; }
grep -E 'Grouped static model .*runtime split|Using pre-split grouped model' "$LOG" \
  | grep -q 'animated=\[Rotor\]' \
  && echo "  PASS  code descriptor drove the static split" \
  || { echo "  FAIL  code descriptor drove the static split"; FAIL=1; }
grep -q 'Registered MachineBerRenderer for hbmaddontemplate kit block entities' "$LOG" \
  && echo "  PASS  kit BER registered" \
  || { echo "  FAIL  kit BER registered"; FAIL=1; }
grep -E 'Cannot read descriptor groups|Failed to load static machine model' "$LOG" | head -3
grep -E 'Loaded [0-9]+ machine render descriptors|Using pre-split grouped model|Grouped static model' "$LOG" | tail -10 || true
echo "log: $LOG"
[ "$FAIL" -eq 0 ] && echo "[kit-gui-client] PASS" || echo "[kit-gui-client] FAIL=$FAIL"
exit "$FAIL"
