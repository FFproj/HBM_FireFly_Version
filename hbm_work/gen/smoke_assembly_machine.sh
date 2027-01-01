#!/usr/bin/env bash
# Assembly-machine smoke (加工批次 2b, 分析/229).
#   A: iron ingot -> plate_iron (auto recipe selection)
#   B: 3 ordered inputs -> circuit_basic
#   C: datapack test recipe with oxygen in / hydrogen out (tank I/O)
#   D: SPEED upgrade halves the plate operation
#   E: cable on a port cell charges the 25M buffer
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/assembly-$STAMP.log"
RCON_OUT="$LOG_DIR/assembly-$STAMP.rcon.txt"
UNIVERSE="$RUN/assembly-universe"
WORLD="$UNIVERSE/smoke"
RCON_PORT="${RCON_PORT:-25618}"
RCON_PASS="${RCON_PASS:-hbmassembly}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

# Static preflight: GUI sheet, descriptor and the pre-split groups must exist.
GUI_TEX="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_assembler.png"
DESC="$MACH/src/main/resources/assets/hbm1201machine/render/machines/machine_assembly_machine.json"
STATIC_OBJ="$MACH/src/main/resources/assets/hbm1201machine/models/machines/static/machine_assembly_machine.obj"
for f in "$GUI_TEX" "$DESC" "$STATIC_OBJ"; do
  if [ ! -f "$f" ]; then echo "  FAIL missing $f"; exit 1; fi
done
for g in ring ring2 armlower1 armupper1 head1 spike1 armlower2 armupper2 head2 spike2; do
  f="$MACH/src/main/resources/assets/hbm1201machine/models/machines/animated/machine_assembly_machine/$g.obj"
  if [ ! -f "$f" ]; then echo "  FAIL missing animated group $g"; exit 1; fi
done
echo "  PASS GUI texture, descriptor and 10 pre-split groups present"

# Test-only datapack: a fluid recipe that ships nowhere (the old fluid recipes output items
# that are not ported yet). Loaded only inside this smoke world.
mkdir -p "$WORLD/datapacks/assemblytest/data/hbm1201machine/recipes"
printf '{"pack":{"pack_format":15,"description":"assembly smoke test recipes"}}\n' \
  > "$WORLD/datapacks/assemblytest/pack.mcmeta"
cat > "$WORLD/datapacks/assemblytest/data/hbm1201machine/recipes/assembly_test_fluid.json" <<'JSON'
{
  "type": "hbm1201machine:assembly_machine",
  "inputs": [
    { "ingredient": { "item": "minecraft:diamond" }, "count": 1 }
  ],
  "fluid_input": { "fluid": "hbm1201resource:oxygen", "amount": 1000 },
  "fluid_output": { "fluid": "hbm1201resource:hydrogen", "amount": 500 },
  "result": { "item": "hbm1201resource:circuit_basic", "count": 1 },
  "duration": 400,
  "power": 100
}
JSON

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.assembly-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe assembly-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 24 24" >/dev/null

# A: plate recipe, auto-selected from the input slot.
rcon "setblock 0 -60 0 hbm1201machine:machine_assembly_machine[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 0 -60 0 {behavior:{inventory:{Size:17,Items:[{Slot:4b,id:"minecraft:iron_ingot",Count:1b}]}},energy:25000000}' >/dev/null

# B: three ordered inputs -> circuit_basic.
rcon "setblock 5 -60 0 hbm1201machine:machine_assembly_machine[facing=south]" >/dev/null
sleep 1
# Deliberately shuffled vs the recipe order: matching must be order-independent.
rcon 'data merge block 5 -60 0 {behavior:{inventory:{Size:17,Items:[{Slot:4b,id:"hbm1201resource:wire_copper",Count:8b},{Slot:5b,id:"hbm1201resource:ingot_rubber",Count:2b},{Slot:6b,id:"hbm1201resource:plate_iron",Count:4b}]}},energy:25000000}' >/dev/null

# C: fluid test recipe (oxygen 1,000 -> hydrogen 500).
rcon "setblock 10 -60 0 hbm1201machine:machine_assembly_machine[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 10 -60 0 {behavior:{inventory:{Size:17,Items:[{Slot:4b,id:"minecraft:diamond",Count:1b}]},in:{FluidName:"hbm1201resource:oxygen",Amount:1000},in_type:"hbm1201resource:oxygen"},energy:25000000}' | tail -2
sleep 1
c_seed=$(get "data get block 10 -60 0 behavior" | tee -a "$RCON_OUT")

# E: modern input grid — a hopper pushes an unrelated item (dirt) into the machine.
rcon "setblock 15 -60 0 hbm1201machine:machine_assembly_machine[facing=south]" >/dev/null
rcon "setblock 15 -57 0 minecraft:hopper[facing=down]" >/dev/null
rcon 'data merge block 15 -57 0 {Items:[{Slot:0b,id:"minecraft:dirt",Count:1b}]}' >/dev/null

# F: basic-circuit inputs but no energy -> status NO_ENERGY (4); then a creative battery
# must sustain the 20k FE/t recipe after the 1M/t discharge fix.
rcon "setblock 20 -60 0 hbm1201machine:machine_assembly_machine[facing=south]" >/dev/null
rcon 'data merge block 20 -60 0 {behavior:{inventory:{Size:17,Items:[{Slot:4b,id:"hbm1201resource:ingot_rubber",Count:2b},{Slot:5b,id:"hbm1201resource:iron_plate",Count:4b},{Slot:6b,id:"hbm1201resource:wire_copper",Count:8b}]}},energy:0}' >/dev/null

sleep 16
plate=$(get "data get block 0 -60 0 behavior.inventory" | tee -a "$RCON_OUT")
hopper=$(get "data get block 15 -60 0 behavior.inventory" | tee -a "$RCON_OUT")
circuit=$(get "data get block 5 -60 0 behavior.inventory" | tee -a "$RCON_OUT")
circuit_recipe=$(get "data get block 5 -60 0 behavior.recipe" | tee -a "$RCON_OUT")
fluid_mid=$(get "data get block 10 -60 0 behavior.in" | tee -a "$RCON_OUT")
fluid_mid_type=$(get "data get block 10 -60 0 behavior.in_type" | tee -a "$RCON_OUT")
fluid_recipe=$(get "data get block 10 -60 0 behavior.recipe" | tee -a "$RCON_OUT")
no_energy_status=$(get "data get block 20 -60 0 behavior.status" | tee -a "$RCON_OUT")

# D: SPEED III on machine A: 2x speed -> the next plate takes 30 ticks.
rcon 'data merge block 0 -60 0 {behavior:{inventory:{Size:17,Items:[{Slot:2b,id:"hbm1201resource:upgrade_speed_3",Count:1b},{Slot:4b,id:"minecraft:iron_ingot",Count:1b}]}}}' >/dev/null
sleep 4
plate_fast=$(get "data get block 0 -60 0 behavior.inventory" | tee -a "$RCON_OUT")

# F: add the creative battery (1M/t discharge) and wait past the 300-tick recipe.
rcon 'data merge block 20 -60 0 {behavior:{inventory:{Size:17,Items:[{Slot:0b,id:"hbm1201resource:battery_creative",Count:1b},{Slot:4b,id:"hbm1201resource:ingot_rubber",Count:2b},{Slot:5b,id:"hbm1201resource:iron_plate",Count:4b},{Slot:6b,id:"hbm1201resource:wire_copper",Count:8b}]}},energy:0}' >/dev/null
sleep 18
battery_circuit=$(get "data get block 20 -60 0 behavior.inventory" | tee -a "$RCON_OUT")

# C: fluid recipe is short (20 ticks); sample after the item tests.
sleep 4
fluid_inv=$(get "data get block 10 -60 0 behavior.inventory" | tee -a "$RCON_OUT")
fluid_out=$(get "data get block 10 -60 0 behavior.out" | tee -a "$RCON_OUT")
fluid_out_type=$(get "data get block 10 -60 0 behavior.out_type" | tee -a "$RCON_OUT")
fluid_in=$(get "data get block 10 -60 0 behavior.in" | tee -a "$RCON_OUT")

# E: drain machine C and charge it through a cable touching a west port cell.
rcon 'data merge block 10 -60 0 {energy:0}' >/dev/null
rcon "setblock 13 -60 0 hbm1201machine:machine_stirling_creative" >/dev/null
rcon "setblock 12 -60 0 hbm1201machine:cable" >/dev/null
sleep 6
cable_energy=$(get "data get block 10 -60 0 energy" | tee -a "$RCON_OUT")
MENU_PROBE="$(get "hbm gui probe 0 -60 0" | tee -a "$RCON_OUT")"
echo "$MENU_PROBE"

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Couldn.t parse ingredient' "$LOG"; then
  echo "  FAIL server/recipe exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Couldn.t parse ingredient' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
if echo "$plate" | grep -q 'hbm1201resource:plate_iron'; then
  echo "  PASS iron ingot assembled into plate_iron (auto recipe)"
else
  echo "  FAIL no plate_iron: $(echo "$plate" | tail -1)"; FAIL=1
fi
if echo "$circuit" | grep -q 'hbm1201resource:circuit_basic'; then
  echo "  PASS three shuffled inputs assembled into circuit_basic (order-independent)"
else
  echo "  FAIL no circuit_basic: $(echo "$circuit" | tail -1) [recipe: $(echo "$circuit_recipe" | tail -1)]"; FAIL=1
fi
if echo "$hopper" | grep -q 'minecraft:dirt'; then
  echo "  PASS unrelated item inserted into the input grid (no slot filter)"
else
  echo "  FAIL unrelated item rejected: $(echo "$hopper" | tail -1)"; FAIL=1
fi
if echo "$no_energy_status" | grep -qE 'behavior.status: 4$|: 4$'; then
  echo "  PASS empty buffer reports NO_ENERGY (status 4)"
else
  echo "  FAIL NO_ENERGY status: $(echo "$no_energy_status" | tail -1)"; FAIL=1
fi
if echo "$battery_circuit" | grep -q 'hbm1201resource:circuit_basic'; then
  echo "  PASS creative battery sustains the 20k FE/t basic-circuit recipe"
else
  echo "  FAIL battery could not run basic circuit: $(echo "$battery_circuit" | tail -1)"; FAIL=1
fi
if echo "$plate_fast" | grep -qE 'Slot: 16, id: "hbm1201resource:plate_iron", Count: [1-9]'; then
  echo "  PASS SPEED III finished the next plate (fast path)"
else
  echo "  FAIL SPEED III plate: $(echo "$plate_fast" | tail -1)"; FAIL=1
fi
if echo "$fluid_mid_type" | grep -q 'hbm1201resource:oxygen'; then
  echo "  PASS input tank was seeded with 1,000 mB oxygen"
else
  echo "  WARN input tank seed: $(echo "$fluid_mid_type" | tail -1) / after merge: $(echo "$c_seed" | tail -1)"
fi
if echo "$fluid_inv" | grep -q 'hbm1201resource:circuit_basic'; then
  echo "  PASS fluid recipe consumed the diamond and produced its item"
else
  echo "  FAIL fluid recipe item output: $(echo "$fluid_inv" | tail -1) [recipe: $(echo "$fluid_recipe" | tail -1), mid-tank: $(echo "$fluid_mid" | tail -1)]"; FAIL=1
fi
if echo "$fluid_out" | grep -qE 'Amount: 500' && echo "$fluid_out_type" | grep -q 'hbm1201resource:hydrogen'; then
  echo "  PASS fluid output tank holds 500 mB hydrogen"
else
  echo "  FAIL fluid output: $(echo "$fluid_out" | tail -1) / $(echo "$fluid_out_type" | tail -1)"; FAIL=1
fi
if echo "$fluid_in" | grep -qE 'Amount: 0|No such element|Found no elements matching behavior.in'; then
  echo "  PASS input tank consumed the 1,000 mB oxygen"
else
  echo "  WARN input tank: $(echo "$fluid_in" | tail -1)"
fi
if echo "$cable_energy" | grep -qE 'has the following block data: [1-9]'; then
  echo "  PASS cable on a port cell charged the assembly machine"
else
  echo "  FAIL cable did not charge it: $(echo "$cable_energy" | tail -1)"; FAIL=1
fi
a_data=$(echo "$MENU_PROBE" | grep -oE 'data=14:[0-9,-]+' | head -1)
a_vals="${a_data#*:}"
IFS=',' read -r e_lo e_hi _ duration _ _ _ _ recipe_count _ _ _ _ _ <<< "$a_vals"
a_energy=$(( ${e_lo:-0} + ${e_hi:-0} * 65536 ))
if echo "$MENU_PROBE" | grep -q 'custom menu AssemblyMachineMenu' && [ -n "$a_data" ] \
   && [ "$a_energy" -gt 0 ] && [ "${duration:-0}" -ge 1 ] && [ "${recipe_count:-0}" -gt 0 ]; then
  echo "  PASS assembly menu uses MenuDataBuilder (energy=$a_energy, duration=$duration, recipes=$recipe_count)"
else
  echo "  FAIL assembly menu probe: $(echo "$MENU_PROBE" | tail -1)"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[assembly] PASS" || echo "[assembly] FAIL"
exit "$FAIL"
