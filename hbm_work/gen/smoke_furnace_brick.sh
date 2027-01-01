#!/usr/bin/env bash
# Brick furnace smoke (加工 2d batch, 分析/264).
#   A: iron ore + coal -> iron ingot, input consumed, fuel still burning (no FE at all)
#   B: no fuel -> no progress, input untouched
#   C: menu probe uses MenuDataBuilder (4 data slots: progress/burn/maxBurn/smelting)
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/furnace-brick-$STAMP.log"
RCON_OUT="$LOG_DIR/furnace-brick-$STAMP.rcon.txt"
UNIVERSE="$RUN/furnace-brick-universe"
RCON_PORT="${RCON_PORT:-25601}"
RCON_PASS="${RCON_PASS:-hbmbrick}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

GUI_TEX="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_furnace_brick.png"
if [ ! -f "$GUI_TEX" ]; then
  echo "  FAIL missing GUI texture: $GUI_TEX"
  exit 1
fi
echo "  PASS GUI texture present: processing/gui_furnace_brick.png"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"
universe_lock=$(ls "$RUN" | grep -c "universe") || true

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.furnace-brick-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe furnace-brick-universe --world smoke" ) > "$LOG" 2>&1 &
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

# A: iron ore + 1 coal -> iron ingot (200 progress at 1/tick).
rcon "setblock 4 -60 4 hbm1201machine:machine_furnace_brick[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{inventory:{Size:4,Items:[{Slot:0b,id:"minecraft:iron_ore",Count:1b},{Slot:1b,id:"minecraft:coal",Count:3b}]}}}' >/dev/null

# B: input without fuel -> never starts.
rcon "setblock 24 -60 4 hbm1201machine:machine_furnace_brick[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {behavior:{inventory:{Size:4,Items:[{Slot:0b,id:"minecraft:iron_ore",Count:2b}]}}}' >/dev/null

sleep 14
normal_inv=$(get "data get block 4 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
menu_a=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")
no_fuel_inv=$(get "data get block 24 -60 4 behavior.inventory" | tee -a "$RCON_OUT")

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
if echo "$normal_inv" | grep -qE 'id: "minecraft:iron_ingot".*Count: 1b'; then
  echo "  PASS iron ore smelted into an iron ingot"
else
  echo "  FAIL smelting output: $(echo "$normal_inv" | tail -1)"; FAIL=1
fi
if ! echo "$normal_inv" | grep -q 'minecraft:iron_ore'; then
  echo "  PASS input consumed"
else
  echo "  FAIL input not consumed: $(echo "$normal_inv" | tail -1)"; FAIL=1
fi
if echo "$normal_inv" | grep -qE 'id: "minecraft:coal".*Count: (2b|1b)'; then
  echo "  PASS fuel was consumed"
else
  echo "  FAIL fuel untouched: $(echo "$normal_inv" | tail -1)"; FAIL=1
fi
menu_a_data=$(echo "$menu_a" | grep -oE 'data=4:[0-9,-]+' | head -1)
if echo "$menu_a" | grep -q 'custom menu FurnaceBrickMenu' && [ -n "$menu_a_data" ]; then
  echo "  PASS brick furnace menu uses MenuDataBuilder ($menu_a_data)"
else
  echo "  FAIL brick furnace menu probe: $menu_a"; FAIL=1
fi
if echo "$no_fuel_inv" | grep -qE 'Slot: 0, id: "minecraft:iron_ore".*Count: 2b' && ! echo "$no_fuel_inv" | grep -q 'iron_ingot'; then
  echo "  PASS missing fuel left the input untouched"
else
  echo "  FAIL missing fuel still processed: $(echo "$no_fuel_inv" | tail -1)"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[furnace-brick] PASS" || echo "[furnace-brick] FAIL"
exit "$FAIL"
