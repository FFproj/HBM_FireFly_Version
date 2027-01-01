#!/usr/bin/env bash
# P1a RTG heat machines (分析/791).
#   A: RTG furnace, 3x polonium pellets (heat 150) -> iron ore smelts to an ingot
#   B: RTG furnace without pellets -> no progress, input untouched
#   C: RTG blast furnace, 6x polonium pellets (heat 300) -> iron + coal -> steel
#   D: RTG blast furnace at 5 heat (< 15) -> no progress
#   E: both menus expose their MenuDataBuilder slots
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/rtg-furnace-$STAMP.log"
RCON_OUT="$LOG_DIR/rtg-furnace-$STAMP.rcon.txt"
UNIVERSE="$RUN/rtg-furnace-universe"
RCON_PORT="${RCON_PORT:-25663}"
RCON_PASS="${RCON_PASS:-hbmrtgfurnace}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

GUI_TEX_A="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/gui_rtg_furnace.png"
GUI_TEX_B="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_rtg_difurnace.png"
FAIL=0
for tex in "$GUI_TEX_A" "$GUI_TEX_B"; do
  if [ -f "$tex" ]; then echo "  PASS GUI texture present: $(basename "$tex")"
  else echo "  FAIL missing GUI texture: $tex"; FAIL=1; fi
done
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.rtg-furnace-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe rtg-furnace-universe --world smoke" ) > "$LOG" 2>&1 &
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

# A: RTG furnace with three 50-heat pellets (150 heat -> one smelt every 7 ticks).
rcon "setblock 4 -60 4 hbm1201machine:machine_rtg_furnace[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{progress:0,inventory:{Size:5,Items:[{Slot:0b,id:"minecraft:iron_ore",Count:1b},{Slot:1b,id:"hbm1201machine:pellet_rtg_polonium",Count:1b},{Slot:2b,id:"hbm1201machine:pellet_rtg_polonium",Count:1b},{Slot:3b,id:"hbm1201machine:pellet_rtg_polonium",Count:1b}]}}}' >/dev/null

# B: same furnace without pellets.
rcon "setblock 24 -60 4 hbm1201machine:machine_rtg_furnace[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {behavior:{progress:0,inventory:{Size:5,Items:[{Slot:0b,id:"minecraft:iron_ore",Count:1b}]}}}' >/dev/null

# C: RTG blast furnace with six 50-heat pellets (300 speed, 1200/300 = 4 ticks).
rcon "setblock 44 -60 4 hbm1201machine:machine_difurnace_rtg[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 44 -60 4 {behavior:{progress:0,inventory:{Size:9,Items:[{Slot:0b,id:"minecraft:iron_ingot",Count:1b},{Slot:1b,id:"minecraft:coal",Count:1b},{Slot:3b,id:"hbm1201machine:pellet_rtg_polonium",Count:1b},{Slot:4b,id:"hbm1201machine:pellet_rtg_polonium",Count:1b},{Slot:5b,id:"hbm1201machine:pellet_rtg_polonium",Count:1b},{Slot:6b,id:"hbm1201machine:pellet_rtg_polonium",Count:1b},{Slot:7b,id:"hbm1201machine:pellet_rtg_polonium",Count:1b},{Slot:8b,id:"hbm1201machine:pellet_rtg_polonium",Count:1b}]}}}' >/dev/null

# D: RTG blast furnace below the 15-heat threshold (one 5-heat weak pellet).
rcon "setblock 64 -60 4 hbm1201machine:machine_difurnace_rtg[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 64 -60 4 {behavior:{progress:0,inventory:{Size:9,Items:[{Slot:0b,id:"minecraft:iron_ingot",Count:1b},{Slot:1b,id:"minecraft:coal",Count:1b},{Slot:3b,id:"hbm1201machine:pellet_rtg_weak",Count:1b}]}}}' >/dev/null

sleep 8
furnace_a=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
furnace_b=$(get "data get block 24 -60 4 behavior" | tee -a "$RCON_OUT")
difurnace_c=$(get "data get block 44 -60 4 behavior" | tee -a "$RCON_OUT")
difurnace_d=$(get "data get block 64 -60 4 behavior" | tee -a "$RCON_OUT")
menu_a=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")
menu_c=$(get "hbm gui probe 44 -60 4" | tee -a "$RCON_OUT")

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG"; then
  echo "  FAIL server/recipe exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
if echo "$furnace_a" | grep -qE 'id: "minecraft:iron_ingot".*Count: 1b' && ! echo "$furnace_a" | grep -q 'minecraft:iron_ore'; then
  echo "  PASS RTG furnace smelted iron ore"
else
  echo "  FAIL RTG furnace output: $(echo "$furnace_a" | tail -3)"; FAIL=1
fi
if echo "$furnace_b" | grep -qE 'id: "minecraft:iron_ore".*Count: 1b' && ! echo "$furnace_b" | grep -q 'minecraft:iron_ingot'; then
  echo "  PASS no pellets left the input untouched"
else
  echo "  FAIL no-pellet case processed: $(echo "$furnace_b" | tail -3)"; FAIL=1
fi
if echo "$difurnace_c" | grep -qE 'id: "hbm1201resource:ingot_steel".*Count: 1b' && ! echo "$difurnace_c" | grep -q 'minecraft:iron_ingot'; then
  echo "  PASS RTG blast furnace produced steel"
else
  echo "  FAIL RTG blast furnace output: $(echo "$difurnace_c" | tail -3)"; FAIL=1
fi
if echo "$difurnace_d" | grep -qE 'id: "minecraft:iron_ingot".*Count: 1b' && ! echo "$difurnace_d" | grep -q 'ingot_steel'; then
  echo "  PASS sub-15 heat left the inputs untouched"
else
  echo "  FAIL low-heat case processed: $(echo "$difurnace_d" | tail -3)"; FAIL=1
fi
menu_a_data=$(echo "$menu_a" | grep -oE 'data=3:[0-9,-]+' | head -1)
if echo "$menu_a" | grep -q 'custom menu RtgFurnaceMenu' && [ -n "$menu_a_data" ]; then
  echo "  PASS RTG furnace menu uses MenuDataBuilder ($menu_a_data)"
else
  echo "  FAIL RTG furnace menu probe: $menu_a"; FAIL=1
fi
menu_c_data=$(echo "$menu_c" | grep -oE 'data=3:[0-9,-]+' | head -1)
if echo "$menu_c" | grep -q 'custom menu RtgDifurnaceMenu' && [ -n "$menu_c_data" ]; then
  echo "  PASS RTG blast furnace menu uses MenuDataBuilder ($menu_c_data)"
else
  echo "  FAIL RTG blast furnace menu probe: $menu_c"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[rtg-furnaces] PASS" || echo "[rtg-furnaces] FAIL"
exit "$FAIL"
