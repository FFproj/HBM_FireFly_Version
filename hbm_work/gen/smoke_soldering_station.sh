#!/usr/bin/env bash
# Soldering station smoke (加工 2d batch, 分析/264).
#   A: analog circuit (vacuum tube x3 + capacitor x2 + PCB x4 + fine lead wire x4) -> circuit_analog
#   B: missing solder wire -> no progress, inputs untouched
#   C: SPEED III + POWER III -> duration 150, consumption 350 (old formulas)
#   D: fluid recipe (capacitor board, 250 mB peroxide) -> circuit_capacitor_board, tank 0
#   E: menu probe uses MenuDataBuilder (10 data slots)
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/soldering-station-$STAMP.log"
RCON_OUT="$LOG_DIR/soldering-station-$STAMP.rcon.txt"
UNIVERSE="$RUN/soldering-station-universe"
RCON_PORT="${RCON_PORT:-25603}"
RCON_PASS="${RCON_PASS:-hbmsolder}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

GUI_TEX="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_soldering_station.png"
if [ ! -f "$GUI_TEX" ]; then
  echo "  FAIL missing GUI texture: $GUI_TEX"
  exit 1
fi
echo "  PASS GUI texture present: processing/gui_soldering_station.png"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.soldering-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe soldering-station-universe --world smoke" ) > "$LOG" 2>&1 &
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

# A: analog circuit, 100 ticks / 100 FE/t.
rcon "setblock 4 -60 4 hbm1201machine:machine_soldering_station[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {energy:100000,behavior:{inventory:{Size:11,Items:[{Slot:0b,id:"hbm1201resource:circuit_vacuum_tube",Count:3b},{Slot:1b,id:"hbm1201resource:circuit_capacitor",Count:2b},{Slot:3b,id:"hbm1201resource:circuit_pcb",Count:4b},{Slot:5b,id:"hbm1201resource:wire_lead",Count:4b}]}}}' >/dev/null

# B: same but no solder wire -> cannot start.
rcon "setblock 24 -60 4 hbm1201machine:machine_soldering_station[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {energy:100000,behavior:{inventory:{Size:11,Items:[{Slot:0b,id:"hbm1201resource:circuit_vacuum_tube",Count:3b},{Slot:1b,id:"hbm1201resource:circuit_capacitor",Count:2b},{Slot:3b,id:"hbm1201resource:circuit_pcb",Count:4b}]}}}' >/dev/null

# C: doubled inputs + SPEED III + POWER III -> duration 150, consumption 350.
rcon "setblock 44 -60 4 hbm1201machine:machine_soldering_station[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 44 -60 4 {energy:100000,behavior:{inventory:{Size:11,Items:[{Slot:0b,id:"hbm1201resource:circuit_vacuum_tube",Count:6b},{Slot:1b,id:"hbm1201resource:circuit_capacitor",Count:4b},{Slot:3b,id:"hbm1201resource:circuit_pcb",Count:8b},{Slot:5b,id:"hbm1201resource:wire_lead",Count:8b},{Slot:9b,id:"hbm1201resource:upgrade_speed_3",Count:1b},{Slot:10b,id:"hbm1201resource:upgrade_power_3",Count:1b}]}}}' >/dev/null

# D: capacitor board, 200 ticks / 300 FE/t, 250 mB peroxide.
rcon "setblock 64 -60 4 hbm1201machine:machine_soldering_station[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 64 -60 4 {energy:100000,behavior:{inventory:{Size:11,Items:[{Slot:0b,id:"hbm1201resource:circuit_capacitor_tantalium",Count:3b},{Slot:3b,id:"hbm1201resource:circuit_pcb",Count:1b},{Slot:5b,id:"hbm1201resource:wire_lead",Count:3b}]},t:{FluidName:"hbm1201resource:peroxide",Amount:250}}}' >/dev/null

sleep 14
normal_inv=$(get "data get block 4 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
no_solder_inv=$(get "data get block 24 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
menu_a=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")
menu_c=$(get "hbm gui probe 44 -60 4" | tee -a "$RCON_OUT")
fluid_be=$(get "data get block 64 -60 4 behavior" | tee -a "$RCON_OUT")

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
if echo "$normal_inv" | grep -qE 'id: "hbm1201resource:circuit_analog".*Count: 1b'; then
  echo "  PASS analog circuit produced"
else
  echo "  FAIL analog output: $(echo "$normal_inv" | tail -1)"; FAIL=1
fi
if ! echo "$normal_inv" | grep -qE 'circuit_vacuum_tube|circuit_capacitor"|circuit_pcb|wire_lead'; then
  echo "  PASS all six ingredients consumed"
else
  echo "  FAIL ingredients left: $(echo "$normal_inv" | tail -1)"; FAIL=1
fi
if echo "$no_solder_inv" | grep -qE 'circuit_vacuum_tube.*Count: 3b' && ! echo "$no_solder_inv" | grep -q 'circuit_analog'; then
  echo "  PASS missing solder wire left the inputs untouched"
else
  echo "  FAIL missing solder still processed: $(echo "$no_solder_inv" | tail -1)"; FAIL=1
fi
menu_c_data=$(echo "$menu_c" | grep -oE 'data=10:[0-9,-]+' | head -1)
menu_c_vals="${menu_c_data#*:}"
IFS=',' read -r _ _ _ duration consumption _ _ _ _ _ <<< "$menu_c_vals"
if [ "${duration:-0}" -eq 150 ] && [ "${consumption:-0}" -eq 350 ]; then
  echo "  PASS SPEED III + POWER III formula (duration=$duration, consumption=$consumption)"
else
  echo "  FAIL upgrade formula: duration=${duration:-?} consumption=${consumption:-?} ($menu_c)"; FAIL=1
fi
if echo "$fluid_be" | grep -qE 'id: "hbm1201resource:circuit_capacitor_board".*Count: 1b'; then
  echo "  PASS fluid recipe produced a capacitor board"
else
  echo "  FAIL fluid recipe output: $(echo "$fluid_be" | tail -2)"; FAIL=1
fi
if echo "$fluid_be" | grep -q 'Amount: 0' || ! echo "$fluid_be" | grep -q 'peroxide'; then
  echo "  PASS 250 mB peroxide consumed"
else
  echo "  FAIL peroxide tank: $(echo "$fluid_be" | tail -2)"; FAIL=1
fi
menu_a_data=$(echo "$menu_a" | grep -oE 'data=10:[0-9,-]+' | head -1)
if echo "$menu_a" | grep -q 'custom menu SolderingStationMenu' && [ -n "$menu_a_data" ]; then
  echo "  PASS soldering menu uses MenuDataBuilder ($menu_a_data)"
else
  echo "  FAIL soldering menu probe: $menu_a"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[soldering-station] PASS" || echo "[soldering-station] FAIL"
exit "$FAIL"
