#!/usr/bin/env bash
# Processing batch smoke (分析/225): microwave / autocrafter / arc welder.
#   microwave : potato -> baked_potato (vanilla smelting, FE)
#   autocrafter: oak_log template -> oak_planks output from the real 3x3 grid
#   arc welder : 2 steel plate + 2 dense copper wire -> motor (JSON recipe)
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/processing-batch-$STAMP.log"
RCON_OUT="$LOG_DIR/processing-batch-$STAMP.rcon.txt"
UNIVERSE="$RUN/processing-batch-universe"
RCON_PORT="${RCON_PORT:-25616}"
RCON_PASS="${RCON_PASS:-hbmprocessing}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.processing-batch-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe processing-batch-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 20 20" >/dev/null

# --- microwave -------------------------------------------------------------------------------
rcon "setblock 4 -60 4 hbm1201machine:machine_microwave[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{inventory:{Size:3,Items:[{Slot:0b,id:"minecraft:potato",Count:4b}]}},energy:50000}' >/dev/null

# --- autocrafter -----------------------------------------------------------------------------
rcon "setblock 8 -60 4 hbm1201machine:machine_autocrafter" >/dev/null
sleep 1
rcon 'data merge block 8 -60 4 {behavior:{inventory:{Size:21,Items:[{Slot:0b,id:"minecraft:oak_log",Count:1b},{Slot:10b,id:"minecraft:oak_log",Count:4b}]}},energy:10000}' >/dev/null

# --- arc welder ------------------------------------------------------------------------------
rcon "setblock 4 -60 10 hbm1201machine:machine_arc_welder[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 10 {behavior:{inventory:{Size:8,Items:[{Slot:0b,id:"hbm1201resource:plate_steel",Count:2b},{Slot:1b,id:"hbm1201resource:wire_dense_copper",Count:2b}]}},energy:1000000}' >/dev/null
# The 3x2x2 parts must exist and charge the master through a part cell (分析/226).
rcon "setblock 1 -60 10 hbm1201machine:machine_stirling_creative" >/dev/null
rcon "setblock 2 -60 10 hbm1201machine:cable" >/dev/null

sleep 14
microwave=$(get "data get block 4 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
autocrafter=$(get "data get block 8 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
welder=$(get "data get block 4 -60 10 behavior.inventory" | tee -a "$RCON_OUT")
welder_state=$(get "data get block 4 -60 10 behavior" | tee -a "$RCON_OUT")
microwave_menu=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")
autocrafter_menu=$(get "hbm gui probe 8 -60 4" | tee -a "$RCON_OUT")
welder_menu=$(get "hbm gui probe 4 -60 10" | tee -a "$RCON_OUT")

# Split-stack variant: 1+1 steel across two slots + 2 copper must also match the 2+2 recipe.
rcon 'data merge block 4 -60 10 {behavior:{inventory:{Size:8,Items:[{Slot:0b,id:"hbm1201resource:plate_steel",Count:1b},{Slot:1b,id:"hbm1201resource:plate_steel",Count:1b},{Slot:2b,id:"hbm1201resource:wire_dense_copper",Count:2b}]}},energy:1000000}' >/dev/null
sleep 8
welder_split=$(get "data get block 4 -60 10 behavior.inventory" | tee -a "$RCON_OUT")
welder_part=$(get "execute if block 3 -60 10 hbm1201machine:machine_part_machine_arc_welder" | tee -a "$RCON_OUT")

# Tag ingredient: the explicit steel_plate id must match forge:plates/steel.
rcon 'data merge block 4 -60 10 {behavior:{inventory:{Size:8,Items:[{Slot:0b,id:"hbm1201resource:steel_plate",Count:2b},{Slot:1b,id:"hbm1201resource:wire_dense_copper",Count:2b}]}},energy:1000000}' >/dev/null
sleep 8
welder_tag=$(get "data get block 4 -60 10 behavior.inventory" | tee -a "$RCON_OUT")
# Faithful old recipe: mingrade dense wire.
rcon 'data merge block 4 -60 10 {behavior:{inventory:{Size:8,Items:[{Slot:0b,id:"hbm1201resource:plate_steel",Count:2b},{Slot:1b,id:"hbm1201resource:wire_dense_mingrade",Count:2b}]}},energy:1000000}' >/dev/null
sleep 8
welder_mingrade=$(get "data get block 4 -60 10 behavior.inventory" | tee -a "$RCON_OUT")

# Diagnostic status codes: wrong item -> NO_RECIPE (2); empty -> IDLE (0); right items -> RUNNING (1).
rcon 'data merge block 4 -60 10 {behavior:{inventory:{Size:8,Items:[{Slot:0b,id:"minecraft:dirt",Count:2b}]}},energy:1000000}' >/dev/null
sleep 2
welder_status_wrong=$(get "data get block 4 -60 10 behavior.status" | tee -a "$RCON_OUT")
rcon 'data merge block 4 -60 10 {behavior:{inventory:{Size:8,Items:[]}}}' >/dev/null
sleep 2
welder_status_idle=$(get "data get block 4 -60 10 behavior.status" | tee -a "$RCON_OUT")
rcon 'data merge block 4 -60 10 {behavior:{inventory:{Size:8,Items:[{Slot:0b,id:"hbm1201resource:plate_steel",Count:2b},{Slot:1b,id:"hbm1201resource:wire_dense_copper",Count:2b}]}},energy:1000000}' >/dev/null
sleep 2
welder_status_ok=$(get "data get block 4 -60 10 behavior.status" | tee -a "$RCON_OUT")
welder_recipe_count=$(get "data get block 4 -60 10 behavior.loadedRecipes" | tee -a "$RCON_OUT")

# Drain the buffer, then sample again: only the part-side cable can charge it now.
rcon 'data merge block 4 -60 10 {energy:0,behavior:{inventory:{Size:8,Items:[]}}}' >/dev/null
sleep 6
welder_cable=$(get "data get block 4 -60 10 energy" | tee -a "$RCON_OUT")

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi
if echo "$microwave" | grep -q 'minecraft:baked_potato'; then
  echo "  PASS microwave smelted potato -> baked_potato"
else
  echo "  FAIL microwave produced no baked_potato: $(echo "$microwave" | tail -1)"; FAIL=1
fi
if echo "$autocrafter" | grep -q 'minecraft:oak_planks'; then
  echo "  PASS autocrafter produced oak_planks"
else
  echo "  FAIL autocrafter produced no planks: $(echo "$autocrafter" | tail -1)"; FAIL=1
fi
mw_data=$(echo "$microwave_menu" | grep -oE 'data=4:[0-9,-]+' | head -1)
mw_vals="${mw_data#*:}"
IFS=',' read -r mw_lo mw_hi _ _ <<< "$mw_vals"
mw_power=$(( ${mw_lo:-0} + ${mw_hi:-0} * 65536 ))
if echo "$microwave_menu" | grep -q 'custom menu MicrowaveMenu' && [ -n "$mw_data" ] \
    && [ "$mw_power" -gt 0 ]; then
  echo "  PASS microwave menu uses MenuDataBuilder (power=$mw_power)"
else
  echo "  FAIL microwave menu probe: $microwave_menu"; FAIL=1
fi
ac_data=$(echo "$autocrafter_menu" | grep -oE 'data=4:[0-9,-]+' | head -1)
ac_vals="${ac_data#*:}"
IFS=',' read -r ac_lo ac_hi ac_count _ <<< "$ac_vals"
ac_power=$(( ${ac_lo:-0} + ${ac_hi:-0} * 65536 ))
if echo "$autocrafter_menu" | grep -q 'custom menu AutocrafterMenu' && [ -n "$ac_data" ] \
    && [ "$ac_power" -gt 0 ] && [ "${ac_count:-0}" -gt 0 ]; then
  echo "  PASS autocrafter menu uses MenuDataBuilder (power=$ac_power, recipes=$ac_count)"
else
  echo "  FAIL autocrafter menu probe: $autocrafter_menu"; FAIL=1
fi
w_data=$(echo "$welder_menu" | grep -oE 'data=10:[0-9,-]+' | head -1)
w_vals="${w_data#*:}"
w_lo=$(echo "$w_vals" | cut -d',' -f1); w_hi=$(echo "$w_vals" | cut -d',' -f2)
w_recipes=$(echo "$w_vals" | cut -d',' -f10)
w_power=$(( ${w_lo:-0} + ${w_hi:-0} * 65536 ))
if echo "$welder_menu" | grep -q 'custom menu ArcWelderMenu' && [ -n "$w_data" ] \
    && [ "$w_power" -gt 0 ] && [ "${w_recipes:-0}" -gt 0 ]; then
  echo "  PASS arc-welder menu uses MenuDataBuilder (power=$w_power, recipes=$w_recipes)"
else
  echo "  FAIL arc-welder menu probe: $welder_menu"; FAIL=1
fi
if echo "$welder" | grep -q 'hbm1201resource:motor'; then
  echo "  PASS arc welder produced motor"
else
  echo "  FAIL arc welder produced no motor: $(echo "$welder" | tail -1)"; FAIL=1
fi
if echo "$welder_split" | grep -q 'hbm1201resource:motor'; then
  echo "  PASS arc welder accepts a split ingredient stack (1+1 steel)"
else
  echo "  FAIL arc welder rejected split steel: $(echo "$welder_split" | tail -1)"; FAIL=1
fi
if echo "$welder_part" | grep -q 'Test passed'; then
  echo "  PASS arc welder footprint parts exist (west lower cell)"
else
  echo "  FAIL arc welder part missing: $(echo "$welder_part" | tail -1)"; FAIL=1
fi
if echo "$welder_cable" | grep -qE 'has the following block data: [1-9]'; then
  echo "  PASS arc welder charges through a part-side cable"
else
  echo "  FAIL arc welder did not charge through the cable: $(echo "$welder_cable" | tail -1)"; FAIL=1
fi
if echo "$welder_tag" | grep -q 'hbm1201resource:motor'; then
  echo "  PASS welder tag matches the explicit steel_plate id"
else
  echo "  FAIL welder tag did not match steel_plate: $(echo "$welder_tag" | tail -1)"; FAIL=1
fi
if echo "$welder_mingrade" | grep -q 'hbm1201resource:motor'; then
  echo "  PASS welder mingrade-wire variant produced motor"
else
  echo "  FAIL welder mingrade variant: $(echo "$welder_mingrade" | tail -1)"; FAIL=1
fi
if echo "$welder_status_wrong" | grep -q '2$'; then
  echo "  PASS welder status: wrong item -> NO_RECIPE(2)"
else
  echo "  FAIL welder status for wrong item: $(echo "$welder_status_wrong" | tail -1)"; FAIL=1
fi
if echo "$welder_status_idle" | grep -q '0$'; then
  echo "  PASS welder status: empty -> IDLE(0)"
else
  echo "  FAIL welder status for empty inputs: $(echo "$welder_status_idle" | tail -1)"; FAIL=1
fi
if echo "$welder_status_ok" | grep -q '1$'; then
  echo "  PASS welder status: matching items -> RUNNING(1)"
else
  echo "  FAIL welder status for matching items: $(echo "$welder_status_ok" | tail -1)"; FAIL=1
fi
if echo "$welder_recipe_count" | grep -qE 'data: ([5-9]|[1-9][0-9]+)$'; then
  echo "  PASS welder recipes loaded (>=5)"
else
  echo "  FAIL welder recipe count: $(echo "$welder_recipe_count" | tail -1)"; FAIL=1
fi
if echo "$welder_state" | grep -qE 'processTime'; then
  echo "  PASS arc welder serialises its processing state"
else
  echo "  WARN arc welder state missing processTime"
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[processing-batch] PASS" || echo "[processing-batch] FAIL=$FAIL"
exit "$FAIL"
