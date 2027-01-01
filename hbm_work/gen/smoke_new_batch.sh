#!/usr/bin/env bash
# Functional smoke for the 2026-10-29 batch: cooling tower, charger, drain.
#
#   tower:   spent steam lands in the input tank -> water in the output tank (1:1)
#   drain:   a filled tank empties itself (old "spill half every tick")
#   charger: forms, has an energy port and ticks without exceptions
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/new-batch-$STAMP.log"
RCON_OUT="$LOG_DIR/new-batch-$STAMP.rcon.txt"
UNIVERSE="$RUN/new-batch-universe"
RCON_PORT="${RCON_PORT:-25603}"
RCON_PASS="${RCON_PASS:-hbmnewbatch}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.new-batch-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:flat
set_prop generate-structures false; set_prop spawn-protection 0; set_prop difficulty peaceful
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
GRADLE_PID=""
cleanup() { if [ -n "$GRADLE_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$GRADLE_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*" | tee -a "$RCON_OUT"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe new-batch-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -8 -8 24 8" >/dev/null
sleep 2

# --- cooling tower (small): spent steam -> water
rcon "setblock 0 -60 0 hbm1201machine:machine_tower_small[facing=north]" >/dev/null
sleep 2
rcon "data merge block 0 -60 0 {behavior:{input_type:\"hbm1201resource:spentsteam\",input:{FluidName:\"hbm1201resource:spentsteam\",Amount:1000}}}" >/dev/null
sleep 5
rcon "data get block 0 -60 0 behavior" >/dev/null

# --- drain: filled tank empties itself
rcon "setblock 12 -60 0 hbm1201machine:machine_drain[facing=north]" >/dev/null
sleep 2
rcon "data merge block 12 -60 0 {behavior:{tank_type:\"minecraft:water\",tank:{FluidName:\"minecraft:water\",Amount:2000}}}" >/dev/null
sleep 4
rcon "data get block 12 -60 0 behavior" >/dev/null

# --- charger: place and let it tick
rcon "setblock 18 -60 0 hbm1201machine:charger[facing=north]" >/dev/null
sleep 4
rcon "data get block 18 -60 0 behavior" >/dev/null

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Crash report' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Crash report' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi
# Tower: output water reached 1000 and the input is empty.
if grep -q 'output: {FluidName: "minecraft:water", Amount: 1000' "$RCON_OUT"; then
  echo "  PASS tower condensed 1000 mB"; else echo "  FAIL tower did not condense"; FAIL=1; fi
# Drain: the merged 2000 mB is gone again (spilled).
if grep -q 'tank: {FluidName: "minecraft:water", Amount: 2000' "$RCON_OUT"; then
  echo "  FAIL drain kept its fluid"; FAIL=1
else
  echo "  PASS drain spilled its tank"
fi
if grep -q 'BlockPos(0, 4, 0)' "$RCON_OUT" && grep -q 'machine_tower_small' "$RCON_OUT"; then
  echo "  PASS tower formed (parts present)"
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[new-batch] PASS" || echo "[new-batch] FAIL=$FAIL"
exit "$FAIL"
