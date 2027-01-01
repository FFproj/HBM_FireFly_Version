#!/usr/bin/env bash
# Assembly factory smoke (加工 2e batch, 分析/265).
#   A: module 0 iron ingot -> plate_iron; 100 mB water/t -> LPS; 30 ticks (duration 60 / speed 2)
#   B: module 1 only -> output slot 31 (module isolation)
#   C: no water -> coolant gate stops the module
#   D: menu probe uses MenuDataBuilder (28 data slots)
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/assembly-factory-$STAMP.log"
RCON_OUT="$LOG_DIR/assembly-factory-$STAMP.rcon.txt"
UNIVERSE="$RUN/assembly-factory-universe"
RCON_PORT="${RCON_PORT:-25607}"
RCON_PASS="${RCON_PASS:-hbmfactory}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

GUI_TEX="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_assembly_factory.png"
if [ ! -f "$GUI_TEX" ]; then
  echo "  FAIL missing GUI texture: $GUI_TEX"
  exit 1
fi
echo "  PASS GUI texture present: processing/gui_assembly_factory.png"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.assembly-factory-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe assembly-factory-universe --world smoke" ) > "$LOG" 2>&1 &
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

# A: module 0 (input slot 5, output slot 17).
rcon "setblock 4 -60 4 hbm1201machine:machine_assembly_factory[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {energy:1000000,behavior:{inventory:{Size:60,Items:[{Slot:5b,id:"minecraft:iron_ingot",Count:1b}]},w:{FluidName:"minecraft:water",Amount:4000}}}' >/dev/null

# B: module 1 only (input slot 19, output slot 31).
rcon "setblock 24 -60 4 hbm1201machine:machine_assembly_factory[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {energy:1000000,behavior:{inventory:{Size:60,Items:[{Slot:19b,id:"minecraft:iron_ingot",Count:1b}]},w:{FluidName:"minecraft:water",Amount:4000}}}' >/dev/null

# C: module 2, no water (coolant gate).
rcon "setblock 44 -60 4 hbm1201machine:machine_assembly_factory[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 44 -60 4 {energy:1000000,behavior:{inventory:{Size:60,Items:[{Slot:33b,id:"minecraft:iron_ingot",Count:1b}]}}}' >/dev/null

sleep 8
module0_be=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
module1_be=$(get "data get block 24 -60 4 behavior" | tee -a "$RCON_OUT")
no_water_be=$(get "data get block 44 -60 4 behavior" | tee -a "$RCON_OUT")
menu_a=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")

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
if echo "$module0_be" | grep -qE 'Slot: 17, id: "hbm1201resource:plate_iron"'; then
  echo "  PASS module 0 produced a plate_iron"
else
  echo "  FAIL module 0 output: $(echo "$module0_be" | tail -4)"; FAIL=1
fi
if echo "$module0_be" | grep -q 's: {FluidName: "hbm1201resource:spentsteam", Amount: 3000}'; then
  echo "  PASS coolant loop produced spent steam"
else
  echo "  FAIL coolant output: $(echo "$module0_be" | tail -4)"; FAIL=1
fi
if echo "$module1_be" | grep -qE 'Slot: 31, id: "hbm1201resource:plate_iron"'; then
  echo "  PASS module 1 isolated output slot works"
else
  echo "  FAIL module 1 output: $(echo "$module1_be" | tail -4)"; FAIL=1
fi
if echo "$no_water_be" | grep -qE 'Slot: 33, id: "minecraft:iron_ingot", Count: 1b' && ! echo "$no_water_be" | grep -q 'plate_iron'; then
  echo "  PASS coolant gate stopped the dry module"
else
  echo "  FAIL dry module processed: $(echo "$no_water_be" | tail -4)"; FAIL=1
fi
menu_a_data=$(echo "$menu_a" | grep -oE 'data=28:[0-9,-]+' | head -1)
if echo "$menu_a" | grep -q 'custom menu AssemblyFactoryMenu' && [ -n "$menu_a_data" ]; then
  echo "  PASS assembly factory menu uses MenuDataBuilder ($menu_a_data)"
else
  echo "  FAIL assembly factory menu probe: $menu_a"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[assembly-factory] PASS" || echo "[assembly-factory] FAIL"
exit "$FAIL"
