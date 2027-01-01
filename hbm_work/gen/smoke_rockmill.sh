#!/usr/bin/env bash
# P1b rock mill (分析/792).
#   A: cobblestone + 250 water -> one of gravel/quartz powder, 250 colloid, water consumed
#   B: cobblestone without water -> no process, input untouched
#   C: 2 sand + 2,500 colloid -> 4 clay balls (deterministic output)
#   D: menu exposes energy/progress/tank data slots
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/rockmill-$STAMP.log"
RCON_OUT="$LOG_DIR/rockmill-$STAMP.rcon.txt"
UNIVERSE="$RUN/rockmill-universe"
RCON_PORT="${RCON_PORT:-25664}"
RCON_PASS="${RCON_PASS:-hbmrockmill}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

GUI_TEX="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_rockmill.png"
if [ -f "$GUI_TEX" ]; then echo "  PASS GUI texture present: gui_rockmill.png"
else echo "  FAIL missing GUI texture: $GUI_TEX"; exit 1; fi
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.rockmill-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe rockmill-universe --world smoke" ) > "$LOG" 2>&1 &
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

# A: cobblestone + water + full buffer.
rcon "setblock 4 -60 4 hbm1201machine:machine_rockmill[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {energy:2500,behavior:{progress:0,inventory:{Size:8,Items:[{Slot:2b,id:"minecraft:cobblestone",Count:1b}]},input_tank_type:"minecraft:water",input_tank:{FluidName:"minecraft:water",Amount:250}}}' >/dev/null

# B: cobblestone without water.
rcon "setblock 24 -60 4 hbm1201machine:machine_rockmill[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {energy:2500,behavior:{progress:0,inventory:{Size:8,Items:[{Slot:2b,id:"minecraft:cobblestone",Count:1b}]}}}' >/dev/null

# C: clay recipe, 2 sand + 2,500 colloid -> 4 clay balls.
rcon "setblock 44 -60 4 hbm1201machine:machine_rockmill[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 44 -60 4 {energy:2500,behavior:{progress:0,inventory:{Size:8,Items:[{Slot:2b,id:"minecraft:sand",Count:2b}]},input_tank_type:"hbm1201resource:colloid",input_tank:{FluidName:"hbm1201resource:colloid",Amount:2500}}}' >/dev/null

# The old dynamic buffer is recipe.power*100 = 2,500 FE, only 100 ticks of running time;
# keep the clay recipe (200 ticks) fed the way an in-game power line would.
for _ in 1 2 3 4 5 6; do
  sleep 2
  rcon "data merge block 4 -60 4 {energy:2500}" >/dev/null
  rcon "data merge block 44 -60 4 {energy:2500}" >/dev/null
done
sleep 2
mill_a=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
mill_b=$(get "data get block 24 -60 4 behavior" | tee -a "$RCON_OUT")
mill_c=$(get "data get block 44 -60 4 behavior" | tee -a "$RCON_OUT")
menu_a=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")
mill_shell=$(get "execute if block 6 -60 4 hbm1201machine:machine_part_machine_rockmill" | tee -a "$RCON_OUT")
mill_formed=$(get "data get block 4 -60 4 formed" | tee -a "$RCON_OUT")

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
if echo "$mill_a" | grep -qE 'id: "(minecraft:gravel|hbm1201resource:powder_quartz)".*Count: 1b' \
  && ! echo "$mill_a" | grep -q 'minecraft:cobblestone'; then
  echo "  PASS cobble was crushed into a chance output"
else
  echo "  FAIL cobble output: $(echo "$mill_a" | tail -4)"; FAIL=1
fi
if echo "$mill_a" | grep -qE 'FluidName: "hbm1201resource:colloid", Amount: 250' \
  && ! echo "$mill_a" | grep -qE 'FluidName: "minecraft:water", Amount: 250'; then
  echo "  PASS water consumed and 250 mB colloid produced"
else
  echo "  FAIL colloid output: $(echo "$mill_a" | tail -8)"; FAIL=1
fi
if echo "$mill_b" | grep -qE 'id: "minecraft:cobblestone".*Count: 1b' \
  && ! echo "$mill_b" | grep -qE 'minecraft:gravel|hbm1201resource:powder_quartz'; then
  echo "  PASS no water left the input untouched"
else
  echo "  FAIL no-water case processed: $(echo "$mill_b" | tail -4)"; FAIL=1
fi
if echo "$mill_c" | grep -qE 'id: "minecraft:clay_ball".*Count: 4b' \
  && ! echo "$mill_c" | grep -q 'minecraft:sand'; then
  echo "  PASS clay recipe consumed sand and produced 4 clay balls"
else
  echo "  FAIL clay recipe: $(echo "$mill_c" | tail -5)"; FAIL=1
fi
menu_a_data=$(echo "$menu_a" | grep -oE 'data=11:[0-9,-]+' | head -1)
if echo "$menu_a" | grep -q 'custom menu RockMillMenu' && [ -n "$menu_a_data" ]; then
  echo "  PASS rock mill menu uses MenuDataBuilder ($menu_a_data)"
else
  echo "  FAIL rock mill menu probe: $menu_a"; FAIL=1
fi
if echo "$mill_shell" | grep -q 'Test passed' && echo "$mill_formed" | grep -qE 'data: 1b'; then
  echo "  PASS rock mill 5x3x5 shell placed and formed"
else
  echo "  FAIL rock mill shell: part=$(echo "$mill_shell" | tail -1) formed=$(echo "$mill_formed" | tail -1)"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[rockmill] PASS" || echo "[rockmill] FAIL"
exit "$FAIL"
