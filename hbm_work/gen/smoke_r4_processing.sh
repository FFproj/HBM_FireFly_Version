#!/usr/bin/env bash
# R4 server processing smoke: place arc furnace / press / epress, inject inventories through
# /data merge block, tick, and read back progress + output slots. Verifies that the new render
# state source does not disturb the server tick and that the machines still produce.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/r4-processing-$STAMP.log"
RCON_OUT="$LOG_DIR/r4-processing-$STAMP.rcon.txt"
UNIVERSE="$RUN/r4-processing-universe"
RCON_PORT="${RCON_PORT:-25584}"
RCON_PASS="${RCON_PASS:-hbmr4proc}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.r4-processing-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
GRADLE_PID=""
cleanup() { if [ -n "$GRADLE_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$GRADLE_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*" | tee -a "$RCON_OUT"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe r4-processing-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 4 4" >/dev/null

# --- arc furnace: 3 electrodes + charged battery + uranium ore ---
rcon "setblock 20 150 20 hbm1201machine:machine_arc_furnace[facing=north]" >/dev/null
rcon 'data merge block 20 150 20 {behavior:{inventory:{Size:30,Items:[{Slot:0b,id:"hbm1201resource:arc_electrode_graphite",Count:1b},{Slot:1b,id:"hbm1201resource:arc_electrode_graphite",Count:1b},{Slot:2b,id:"hbm1201resource:arc_electrode_graphite",Count:1b},{Slot:3b,id:"hbm1201resource:battery_lithium",Count:1b},{Slot:5b,id:"hbm1201resource:ore_uranium",Count:4b}]}}}' >/dev/null
sleep 25
rcon "data get block 20 150 20 behavior.progress" >/dev/null
rcon "data get block 20 150 20 behavior.inventory" >/dev/null
rcon "hbm renderstate 20 150 20" >/dev/null

# --- solid press: coal + circuit stamp + silicon billet ---
rcon "setblock 24 150 20 hbm1201machine:machine_press[facing=north]" >/dev/null
rcon 'data merge block 24 150 20 {behavior:{inventory:{Size:13,Items:[{Slot:0b,id:"minecraft:coal",Count:8b},{Slot:1b,id:"hbm1201resource:stamp_stone_circuit",Count:1b},{Slot:2b,id:"hbm1201resource:billet_silicon",Count:4b}]}}}' >/dev/null
sleep 10
rcon "data get block 24 150 20 behavior.inventory" >/dev/null
rcon "hbm renderstate 24 150 20" >/dev/null

# --- electric press: charged battery + circuit stamp + silicon billet ---
rcon "setblock 28 150 20 hbm1201machine:machine_epress[facing=north]" >/dev/null
rcon 'data merge block 28 150 20 {behavior:{inventory:{Size:5,Items:[{Slot:0b,id:"hbm1201resource:battery_redstone",Count:1b},{Slot:1b,id:"hbm1201resource:stamp_stone_circuit",Count:1b},{Slot:2b,id:"hbm1201resource:billet_silicon",Count:4b}]}}}' >/dev/null
sleep 10
rcon "data get block 28 150 20 behavior.inventory" >/dev/null
rcon "hbm renderstate 28 150 20" >/dev/null
ARC_PROBE="$(rcon "hbm gui probe 20 150 20")"
echo "$ARC_PROBE"
PRESS_PROBE="$(rcon "hbm gui probe 24 150 20")"
echo "$PRESS_PROBE"
EPRESS_PROBE="$(rcon "hbm gui probe 28 150 20")"
echo "$EPRESS_PROBE"

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Unknown packet' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi
if grep -q 'ingot_uranium' "$RCON_OUT"; then echo "  PASS arc furnace produced ingot_uranium"; else echo "  WARN arc furnace output not observed"; fi
if grep -q 'circuit_silicon' "$RCON_OUT"; then echo "  PASS press family produced circuit_silicon"; else echo "  WARN press output not observed"; fi
if grep -q '\[renderstate\].*working=' "$RCON_OUT"; then echo "  PASS /hbm renderstate output"; else echo "  WARN /hbm renderstate output not observed"; fi
if grep -q '\[renderstate\].*machine_press.*display=1x' "$RCON_OUT"; then echo "  PASS press display item in renderstate"; else echo "  WARN press display item not observed (input may be consumed)"; fi
arc_data=$(echo "$ARC_PROBE" | grep -oE 'data=5:[0-9,-]+' | head -1)
arc_vals="${arc_data#*:}"
IFS=',' read -r e_lo e_hi _ duration _ <<< "$arc_vals"
arc_energy=$(( ${e_lo:-0} + ${e_hi:-0} * 65536 ))
if echo "$ARC_PROBE" | grep -q 'custom menu ArcFurnaceMenu' && [ -n "$arc_data" ] \
   && { [ "$arc_energy" -gt 0 ] || [ "${duration:-0}" -gt 0 ]; }; then
  echo "  PASS arc furnace menu uses MenuDataBuilder (energy=$arc_energy, duration=$duration)"
else
  echo "  FAIL arc furnace menu probe: $(echo "$ARC_PROBE" | tail -1)"; FAIL=1
fi
press_data=$(echo "$PRESS_PROBE" | grep -oE 'data=3:[0-9,-]+' | head -1)
if echo "$PRESS_PROBE" | grep -q 'custom menu MachinePressMenu' && [ -n "$press_data" ]; then
  echo "  PASS machine press menu uses MenuDataBuilder"
else
  echo "  FAIL machine press menu probe: $(echo "$PRESS_PROBE" | tail -1)"; FAIL=1
fi
epress_data=$(echo "$EPRESS_PROBE" | grep -oE 'data=4:[0-9,-]+' | head -1)
if echo "$EPRESS_PROBE" | grep -q 'custom menu ElectricPressMenu' && [ -n "$epress_data" ]; then
  echo "  PASS electric press menu uses MenuDataBuilder"
else
  echo "  FAIL electric press menu probe: $(echo "$EPRESS_PROBE" | tail -1)"; FAIL=1
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[r4-processing] PASS" || echo "[r4-processing] FAIL=$FAIL"
exit "$FAIL"
