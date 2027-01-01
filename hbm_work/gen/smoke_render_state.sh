#!/usr/bin/env bash
# R2 render-state server smoke: place a compressor + firebox, tick, ensure the semantic-state
# sampling/packet path does not throw or load client classes on the dedicated server.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/render-state-$STAMP.log"
UNIVERSE="$RUN/render-state-universe"
RCON_PORT="${RCON_PORT:-25582}"
RCON_PASS="${RCON_PASS:-hbmrenderstate}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.render-state-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
GRADLE_PID=""
cleanup() { if [ -n "$GRADLE_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$GRADLE_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe render-state-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 3 3" >/dev/null
rcon "setblock 20 150 20 hbm1201machine:machine_compressor[facing=north]" >/dev/null
rcon "setblock 22 150 20 hbm1201machine:heater_firebox[facing=north]" >/dev/null
# The compressor is a sliced 4x5 multiblock; a chest at z+1 lands on a shell cell and
# dismantles the master, so keep the neighbour well outside the footprint.
rcon "setblock 20 150 26 minecraft:chest" >/dev/null || true
sleep 1
# Production probe: petroleum at compression 0 -> same fluid at output pressure 1.
rcon 'data merge block 20 150 20 {energy:1000000,behavior:{inputTank_type:"hbm1201resource:petroleum",inputTank:{FluidName:"hbm1201resource:petroleum",Amount:2000},compression:0,inventory:{Size:4,Items:[{Slot:1b,id:"hbm1201resource:battery_lithium",Count:1b}]}}}' >/dev/null
sleep 5
COMP_PROBE="$(rcon "hbm gui probe 20 150 20")"
echo "$COMP_PROBE"
COMP_OUT="$(rcon "data get block 20 150 20 behavior.outputTank")"
COMP_TYPE="$(rcon "data get block 20 150 20 behavior.outputTank_type")"
COMP_PRESSURE="$(rcon "data get block 20 150 20 behavior.outputTank_p")"
echo "$COMP_OUT"; echo "$COMP_TYPE"; echo "$COMP_PRESSURE"
rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Unknown packet' "$LOG"; then
  echo "  FAIL no server render-state exceptions"; FAIL=1
else
  echo "  PASS no server render-state exceptions"
fi
if grep -q 'Done (' "$LOG"; then echo "  PASS server started"; else echo "  FAIL server start"; FAIL=1; fi
comp_data=$(echo "$COMP_PROBE" | grep -oE 'data=14:[0-9,-]+' | head -1)
if echo "$COMP_PROBE" | grep -q 'custom menu CompressorMenu' && [ -n "$comp_data" ]; then
  echo "  PASS compressor menu uses MenuDataBuilder"
else
  echo "  FAIL compressor menu probe: $(echo "$COMP_PROBE" | tail -1)"; FAIL=1
fi
if echo "$COMP_OUT" | grep -q 'hbm1201resource:petroleum' \
    && ! echo "$COMP_OUT" | grep -q 'Amount: 0'; then
  echo "  PASS compressor produced petroleum in the output tank"
else
  echo "  FAIL compressor output: $(echo "$COMP_OUT" | tail -1)"; FAIL=1
fi
if echo "$COMP_TYPE" | grep -q 'hbm1201resource:petroleum' \
    && echo "$COMP_PRESSURE" | grep -qE 'data: 1s$'; then
  echo "  PASS compressor output is typed at pressure 1"
else
  echo "  FAIL compressor output type/pressure: $(echo "$COMP_TYPE" | tail -1) / $(echo "$COMP_PRESSURE" | tail -1)"; FAIL=1
fi
echo "log: $LOG"
[ "$FAIL" -eq 0 ] && echo "[render-state] PASS" || echo "[render-state] FAIL=$FAIL"
exit "$FAIL"
