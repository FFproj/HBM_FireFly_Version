#!/usr/bin/env bash
# Ore slopper smoke (采矿批次 step 2, 分析/259).
#   A: 4 raw bedrock ore (light density 1.0) + water + SPEED III -> 4 bedrock_ore_base_light, water 0, slop 4000
#   B: no water -> no progress, input untouched
#   C: crystal density 1.0 -> bedrock_ore_base_crystal
#   D: SPEED III + EFFECT III -> floor(4 * 1.3) = 5 bedrock_ore_base_light from 4 operations
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/ore-slopper-$STAMP.log"
RCON_OUT="$LOG_DIR/ore-slopper-$STAMP.rcon.txt"
UNIVERSE="$RUN/ore-slopper-universe"
RCON_PORT="${RCON_PORT:-25595}"
RCON_PASS="${RCON_PASS:-hbmslopper}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

# Static preflight: the GUI sheet must sit at the path MachineGuiTextures.ORESLOPPER resolves.
GUI_TEX="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_ore_slopper.png"
if [ ! -f "$GUI_TEX" ]; then
  echo "  FAIL missing GUI texture: $GUI_TEX"
  exit 1
fi
echo "  PASS GUI texture present: processing/gui_ore_slopper.png"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.ore-slopper-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe ore-slopper-universe --world smoke" ) > "$LOG" 2>&1 &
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

# A: raw light ore -> bedrock_ore_base_light, water 4000 -> 3000, slop 0 -> 1000.
#    SPEED III: duration 600-450=150 ticks, 500 FE/t; the creative battery refills.
rcon "setblock 4 -60 4 hbm1201machine:machine_ore_slopper[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {energy:100000,behavior:{inventory:{Size:11,Items:[{Slot:0b,id:"hbm1201resource:battery_creative",Count:1b},{Slot:2b,id:"hbm1201resource:bedrock_ore_base",Count:4b,tag:{Density:{light:1.0,heavy:0.0,rare:0.0,actinide:0.0,nonmetal:0.0,crystal:0.0}}},{Slot:9b,id:"hbm1201resource:upgrade_speed_3",Count:1b}]},water:{FluidName:"minecraft:water",Amount:4000}}}' >/dev/null

# B: no water -> cannot start.
rcon "setblock 24 -60 4 hbm1201machine:machine_ore_slopper[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {energy:100000,behavior:{inventory:{Size:11,Items:[{Slot:0b,id:"hbm1201resource:battery_creative",Count:1b},{Slot:2b,id:"hbm1201resource:bedrock_ore_base",Count:4b,tag:{Density:{light:1.0,heavy:0.0,rare:0.0,actinide:0.0,nonmetal:0.0,crystal:0.0}}},{Slot:9b,id:"hbm1201resource:upgrade_speed_3",Count:1b}]}}}' >/dev/null

# C: crystal density 1.0 -> bedrock_ore_base_crystal.
rcon "setblock 44 -60 4 hbm1201machine:machine_ore_slopper[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 44 -60 4 {energy:100000,behavior:{inventory:{Size:11,Items:[{Slot:0b,id:"hbm1201resource:battery_creative",Count:1b},{Slot:2b,id:"hbm1201resource:bedrock_ore_base",Count:2b,tag:{Density:{light:0.0,heavy:0.0,rare:0.0,actinide:0.0,nonmetal:0.0,crystal:1.0}}},{Slot:9b,id:"hbm1201resource:upgrade_speed_3",Count:1b}]},water:{FluidName:"minecraft:water",Amount:4000}}}' >/dev/null

# D: SPEED III + EFFECT III -> 1.3 base ore per operation; five now, 0.2 pending.
rcon "setblock 64 -60 4 hbm1201machine:machine_ore_slopper[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 64 -60 4 {energy:100000,behavior:{inventory:{Size:11,Items:[{Slot:0b,id:"hbm1201resource:battery_creative",Count:1b},{Slot:2b,id:"hbm1201resource:bedrock_ore_base",Count:4b,tag:{Density:{light:1.0,heavy:0.0,rare:0.0,actinide:0.0,nonmetal:0.0,crystal:0.0}}},{Slot:9b,id:"hbm1201resource:upgrade_speed_3",Count:1b},{Slot:10b,id:"hbm1201resource:upgrade_effect_3",Count:1b}]},water:{FluidName:"minecraft:water",Amount:4000}}}' >/dev/null

# Wait until the bedrock ore input is consumed (A: 4 ops, D: 4 ops), polling instead of
# guessing a wall-clock delay. `data get` reads behavior.inventory via save/load.
wait_input_gone() {
  local x="$1" z="$2" timeout="${3:-90}" waited=0
  while [ "$waited" -lt "$timeout" ]; do
    if ! get "data get block $x -60 $z behavior.inventory" | grep -q 'id: "hbm1201resource:bedrock_ore_base"'; then
      return 0
    fi
    sleep 3; waited=$((waited+3))
  done
  return 1
}
wait_input_gone 4 4 90 || echo "  WARN case A input still present after 90s"
wait_input_gone 64 4 90 || echo "  WARN case D input still present after 90s"
sleep 1

normal_inv=$(get "data get block 4 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
menu_a=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")
no_water_inv=$(get "data get block 24 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
crystal_inv=$(get "data get block 44 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
effect_inv=$(get "data get block 64 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
menu_d=$(get "hbm gui probe 64 -60 4" | tee -a "$RCON_OUT")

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
if echo "$normal_inv" | grep -qE 'id: "hbm1201resource:bedrock_ore_base_light".*Count: 4b'; then
  echo "  PASS light ore produced four bedrock_ore_base_light (4 operations)"
else
  echo "  FAIL light ore output: $(echo "$normal_inv" | tail -1)"; FAIL=1
fi
if ! echo "$normal_inv" | grep -q 'id: "hbm1201resource:bedrock_ore_base"'; then
  echo "  PASS all four bedrock ore consumed"
else
  echo "  FAIL input not consumed: $(echo "$normal_inv" | tail -1)"; FAIL=1
fi
menu_a_data=$(echo "$menu_a" | grep -oE 'data=13:[0-9,-]+' | head -1)
if echo "$menu_a" | grep -q 'custom menu OreSlopperMenu' && [ -n "$menu_a_data" ]; then
  echo "  PASS ore slopper menu uses MenuDataBuilder ($menu_a_data)"
else
  echo "  FAIL ore slopper menu probe: $menu_a"; FAIL=1
fi
menu_a_vals="${menu_a_data#*:}"
water_a=$(echo "$menu_a_vals" | cut -d, -f3)
slop_a=$(echo "$menu_a_vals" | cut -d, -f5)
if [ "${water_a:-1}" -eq 0 ] && [ "${slop_a:-0}" -eq 4000 ]; then
  echo "  PASS 4 operations: water 0 / slop 4000 (menu)"
else
  echo "  FAIL tank totals: water=${water_a:-?} slop=${slop_a:-?}"; FAIL=1
fi
if echo "$no_water_inv" | grep -qE 'Slot: 2, id: "hbm1201resource:bedrock_ore_base".*Count: 4b' && ! echo "$no_water_inv" | grep -q 'bedrock_ore_base_light'; then
  echo "  PASS missing water left the input untouched"
else
  echo "  FAIL missing water still processed: $(echo "$no_water_inv" | tail -1)"; FAIL=1
fi
if echo "$crystal_inv" | grep -qE 'id: "hbm1201resource:bedrock_ore_base_crystal".*Count: 2b'; then
  echo "  PASS crystal ore produced two bedrock_ore_base_crystal"
else
  echo "  FAIL crystal ore output: $(echo "$crystal_inv" | tail -1)"; FAIL=1
fi
if echo "$effect_inv" | grep -qE 'id: "hbm1201resource:bedrock_ore_base_light".*Count: 5b'; then
  echo "  PASS EFFECT III: 4 operations yielded 5 base ores (floor(4*1.3))"
else
  echo "  FAIL EFFECT III output: $(echo "$effect_inv" | tail -1)"; FAIL=1
fi
menu_d_data=$(echo "$menu_d" | grep -oE 'data=13:[0-9,-]+' | head -1)
menu_d_vals="${menu_d_data#*:}"
IFS=',' read -r _ _ _ _ _ _ _ _ duration usage _ <<< "$menu_d_vals"
if [ "${duration:-0}" -eq 150 ] && [ "${usage:-0}" -eq 1100 ]; then
  echo "  PASS upgrade formula (duration=$duration, usage=$usage FE/t)"
else
  echo "  FAIL upgrade formula: duration=${duration:-?} usage=${usage:-?}"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[ore-slopper] PASS" || echo "[ore-slopper] FAIL"
exit "$FAIL"
