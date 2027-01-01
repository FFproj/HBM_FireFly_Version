#!/usr/bin/env bash
# Client world smoke: copy a test save, quick-play it, let the world render for a few seconds,
# then check the log for BER/descriptor/item-render exceptions. The original save is not touched.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
SAVE_SRC="${SAVE_SRC:-New World (1)}"
SAVE_COPY="R4-Smoke"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/client-world-$STAMP.log"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"
rm -rf "$RUN/saves/$SAVE_COPY"
cp -r "$RUN/saves/$SAVE_SRC" "$RUN/saves/$SAVE_COPY"

( cd "$MACH" && ./gradlew runClient --offline --args="--quickPlaySingleplayer $SAVE_COPY" ) > "$LOG" 2>&1 &
PID=$!
e=0
while [ "$e" -lt 240 ]; do
  grep -q 'Loaded .* machine render descriptors' "$LOG" 2>/dev/null && break
  kill -0 "$PID" 2>/dev/null || { echo "client exited"; tail -30 "$LOG"; exit 1; }
  sleep 3; e=$((e+3))
done
# Give the world enough time to load chunks and render BEs/BERs.
sleep 35
kill "$PID" 2>/dev/null || true
taskkill //T //F //PID "$PID" >/dev/null 2>&1 || true
sleep 3
rm -rf "$RUN/saves/$SAVE_COPY"

FAIL=0
check() { local label="$1" pattern="$2"; if grep -E "$pattern" "$LOG" | grep -vq 'test_energy_block_item'; then echo "  FAIL $label"; grep -E "$pattern" "$LOG" | grep -v 'test_energy_block_item' | head -8; FAIL=1; else echo "  PASS $label"; fi; }
check "no crash" 'Crash report|Failed to start the minecraft server'
check "no render exception" 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException'
check "no descriptor error" 'Skipping render descriptor|Duplicate render descriptor|Failed to load static machine model'
check "no item render error" 'ItemRenderer|renderStatic'
grep -E 'Loaded [0-9]+ machine render descriptors|Using pre-split grouped model' "$LOG" | tail -15 || true
echo "log: $LOG"
[ "$FAIL" -eq 0 ] && echo "[client-world] PASS" || echo "[client-world] FAIL=$FAIL"
exit "$FAIL"
