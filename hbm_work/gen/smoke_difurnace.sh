#!/usr/bin/env bash
# Blast furnace smoke (加工 2e batch, 分析/265).
#   A: iron ingot + coal -> steel ingot; extension above gives +3 progress/tick
#   B: no fuel -> no progress, inputs untouched
#   C: fuel item in slot 2 charges the internal 12,800 TU buffer
#   D: menu probe uses MenuDataBuilder (3 data slots)
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/difurnace-$STAMP.log"
RCON_OUT="$LOG_DIR/difurnace-$STAMP.rcon.txt"
UNIVERSE="$RUN/difurnace-universe"
RCON_PORT="${RCON_PORT:-25606}"
RCON_PASS="${RCON_PASS:-hbmblfurnace}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

GUI_TEX="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/gui_difurnace.png"
if [ ! -f "$GUI_TEX" ]; then
  echo "  FAIL missing GUI texture: $GUI_TEX"
  exit 1
fi
echo "  PASS GUI texture present: gui_difurnace.png"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.difurnace-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe difurnace-universe --world smoke" ) > "$LOG" 2>&1 &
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

# A: extension above -> 400 / 3 = 134 ticks; fuel pre-filled.
rcon "setblock 4 -60 4 hbm1201machine:machine_difurnace[facing=north]" >/dev/null
rcon "setblock 4 -59 4 hbm1201machine:machine_difurnace_extension" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{fuel:12800,inventory:{Size:4,Items:[{Slot:0b,id:"minecraft:iron_ingot",Count:1b},{Slot:1b,id:"minecraft:coal",Count:1b}]}}}' >/dev/null

# B: inputs but no fuel -> no progress.
rcon "setblock 24 -60 4 hbm1201machine:machine_difurnace[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {behavior:{fuel:0,inventory:{Size:4,Items:[{Slot:0b,id:"minecraft:iron_ingot",Count:1b},{Slot:1b,id:"minecraft:coal",Count:1b}]}}}' >/dev/null

# C: fuel item in slot 2 charges the buffer (no extension; progress only starts slowly).
rcon "setblock 44 -60 4 hbm1201machine:machine_difurnace[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 44 -60 4 {behavior:{fuel:0,inventory:{Size:4,Items:[{Slot:0b,id:"minecraft:iron_ingot",Count:1b},{Slot:1b,id:"minecraft:coal",Count:1b},{Slot:2b,id:"minecraft:lava_bucket",Count:1b}]}}}' >/dev/null

sleep 10
normal_be=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
menu_a=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")
no_fuel_be=$(get "data get block 24 -60 4 behavior" | tee -a "$RCON_OUT")
fuel_be=$(get "data get block 44 -60 4 behavior" | tee -a "$RCON_OUT")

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
if echo "$normal_be" | grep -qE 'id: "hbm1201resource:ingot_steel".*Count: 1b'; then
  echo "  PASS extension speed produced a steel ingot"
else
  echo "  FAIL blast furnace output: $(echo "$normal_be" | tail -2)"; FAIL=1
fi
if ! echo "$normal_be" | grep -q 'minecraft:iron_ingot'; then
  echo "  PASS inputs consumed"
else
  echo "  FAIL inputs left: $(echo "$normal_be" | tail -2)"; FAIL=1
fi
if echo "$no_fuel_be" | grep -qE 'id: "minecraft:iron_ingot".*Count: 1b' && ! echo "$no_fuel_be" | grep -q 'ingot_steel'; then
  echo "  PASS no fuel left the inputs untouched"
else
  echo "  FAIL no-fuel case processed: $(echo "$no_fuel_be" | tail -2)"; FAIL=1
fi
if echo "$fuel_be" | grep -qE 'fuel: 1[12][0-9]{3}' && echo "$fuel_be" | grep -q 'minecraft:bucket'; then
  echo "  PASS lava bucket charged the buffer and left an empty bucket"
else
  echo "  FAIL fuel intake: $(echo "$fuel_be" | tail -3)"; FAIL=1
fi
menu_a_data=$(echo "$menu_a" | grep -oE 'data=3:[0-9,-]+' | head -1)
if echo "$menu_a" | grep -q 'custom menu DifurnaceMenu' && [ -n "$menu_a_data" ]; then
  echo "  PASS blast furnace menu uses MenuDataBuilder ($menu_a_data)"
else
  echo "  FAIL blast furnace menu probe: $menu_a"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[difurnace] PASS" || echo "[difurnace] FAIL"
exit "$FAIL"
