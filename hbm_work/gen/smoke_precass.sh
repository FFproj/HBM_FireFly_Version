#!/usr/bin/env bash
# Precision assembly smoke (加工 2e batch, 分析/265).
#   A: silicon + polymer plate + gold wire -> chip (position-specific inputs)
#   B: missing wire -> no output, inputs untouched
#   C: fluid recipe (chip_bismoid, 500 mB perfluoromethyl) -> chip_bismoid, tank emptied
#   D: menu probe uses MenuDataBuilder (10 data slots)
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/precass-$STAMP.log"
RCON_OUT="$LOG_DIR/precass-$STAMP.rcon.txt"
UNIVERSE="$RUN/precass-universe"
RCON_PORT="${RCON_PORT:-25605}"
RCON_PASS="${RCON_PASS:-hbmprecass}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

GUI_TEX="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_precass.png"
if [ ! -f "$GUI_TEX" ]; then
  echo "  FAIL missing GUI texture: $GUI_TEX"
  exit 1
fi
echo "  PASS GUI texture present: processing/gui_precass.png"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.precass-bak"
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
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe precass-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -16 -16 96 32" >/dev/null

# A: chip (100 ticks, 200 FE/t).
rcon "setblock 4 -60 4 hbm1201machine:machine_precass[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {energy:100000,behavior:{inventory:{Size:22,Items:[{Slot:4b,id:"hbm1201resource:circuit_silicon",Count:1b},{Slot:5b,id:"hbm1201resource:plate_polymer",Count:3b},{Slot:6b,id:"hbm1201resource:wire_gold",Count:4b}]}}}' >/dev/null

# B: same but no wire.
rcon "setblock 24 -60 4 hbm1201machine:machine_precass[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {energy:100000,behavior:{inventory:{Size:22,Items:[{Slot:4b,id:"hbm1201resource:circuit_silicon",Count:1b},{Slot:5b,id:"hbm1201resource:plate_polymer",Count:3b}]}}}' >/dev/null

# C: chip_bismoid (200 ticks, 1000 FE/t, 500 mB perfluoromethyl).
rcon "setblock 44 -60 4 hbm1201machine:machine_precass[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 44 -60 4 {energy:1000000,behavior:{inventory:{Size:22,Items:[{Slot:4b,id:"hbm1201resource:circuit_silicon",Count:4b},{Slot:5b,id:"hbm1201resource:plate_polymer",Count:8b},{Slot:6b,id:"hbm1201resource:nugget_bismuth",Count:2b},{Slot:7b,id:"hbm1201resource:wire_gold",Count:4b}]},t0:{FluidName:"hbm1201resource:perfluoromethyl",Amount:500}}}' >/dev/null

sleep 14
normal_inv=$(get "data get block 4 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
menu_a=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")
missing_inv=$(get "data get block 24 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
fluid_be=$(get "data get block 44 -60 4 behavior" | tee -a "$RCON_OUT")

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG"; then
  echo "  FAIL server/recipe exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
if echo "$normal_inv" | grep -qE 'id: "hbm1201resource:circuit_chip".*Count: 1b'; then
  echo "  PASS chip produced from silicon + polymer + gold wire"
else
  echo "  FAIL chip output: $(echo "$normal_inv" | tail -1)"; FAIL=1
fi
if ! echo "$normal_inv" | grep -qE 'circuit_silicon|plate_polymer|wire_gold'; then
  echo "  PASS inputs consumed"
else
  echo "  FAIL inputs left: $(echo "$normal_inv" | tail -1)"; FAIL=1
fi
if echo "$missing_inv" | grep -qE 'circuit_silicon.*Count: 1b' && ! echo "$missing_inv" | grep -q 'circuit_chip'; then
  echo "  PASS missing wire left the inputs untouched"
else
  echo "  FAIL missing wire still processed: $(echo "$missing_inv" | tail -1)"; FAIL=1
fi
if echo "$fluid_be" | grep -qE 'id: "hbm1201resource:circuit_chip_bismoid".*Count: 1b'; then
  echo "  PASS fluid recipe produced chip_bismoid"
else
  echo "  FAIL fluid recipe output: $(echo "$fluid_be" | tail -2)"; FAIL=1
fi
if ! echo "$fluid_be" | grep -q 'perfluoromethyl'; then
  echo "  PASS 500 mB perfluoromethyl consumed"
else
  echo "  FAIL fluid tank: $(echo "$fluid_be" | tail -2)"; FAIL=1
fi
menu_a_data=$(echo "$menu_a" | grep -oE 'data=10:[0-9,-]+' | head -1)
if echo "$menu_a" | grep -q 'custom menu PrecAssMenu' && [ -n "$menu_a_data" ]; then
  echo "  PASS precass menu uses MenuDataBuilder ($menu_a_data)"
else
  echo "  FAIL precass menu probe: $menu_a"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[precass] PASS" || echo "[precass] FAIL"
exit "$FAIL"
