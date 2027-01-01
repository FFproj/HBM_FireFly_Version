#!/usr/bin/env bash
# Combinator funnel smoke (加工批次 2c, 分析/231).
#   A: 9 iron ingots -> iron block (3x3)
#   B: 4 oak planks -> crafting table (2x2)
#   C: mode 3x3-only ignores the 2x2 recipe
#   D: mode 2x2-only ignores the 3x3 recipe
#   E: output slot merges a second compressed stack
#   F: no server exceptions / recipe parse errors
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/funnel-$STAMP.log"
RCON_OUT="$LOG_DIR/funnel-$STAMP.rcon.txt"
UNIVERSE="$RUN/funnel-universe"
RCON_PORT="${RCON_PORT:-25620}"
RCON_PASS="${RCON_PASS:-hbmfunnel}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

# Static preflight: GUI sheet + behaviour/menu/screen registration.
GUI_TEX="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_funnel.png"
SRC="$MACH/src/main/java/org/ffp/hbm1201machine"
FAIL=0
for f in "$GUI_TEX" "$SRC/common/machine/behavior/FunnelBehavior.java" "$SRC/common/menu/FunnelMenu.java" "$SRC/client/screen/FunnelScreen.java"; do
  if [ -f "$f" ]; then echo "  PASS $(basename "$f") present"; else echo "  FAIL missing $f"; FAIL=1; fi
done
grep -q "FunnelBehavior.MACHINE" "$SRC/common/event/CommonSetupEvents.java" \
  && echo "  PASS behavior registered" || { echo "  FAIL behavior not registered"; FAIL=1; }
grep -q "ModMenus.FUNNEL" "$SRC/client/ClientSetupEvents.java" \
  && echo "  PASS screen registered" || { echo "  FAIL screen not registered"; FAIL=1; }

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.funnel-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe funnel-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 20 8" >/dev/null

# A: 9 iron ingots -> iron block.
rcon "setblock 0 -60 0 hbm1201machine:machine_funnel" >/dev/null
rcon 'data merge block 0 -60 0 {behavior:{inventory:{Size:18,Items:[{Slot:0b,id:"minecraft:iron_ingot",Count:9b}]}}}' >/dev/null

# B: 4 oak planks -> crafting table.
rcon "setblock 4 -60 0 hbm1201machine:machine_funnel" >/dev/null
rcon 'data merge block 4 -60 0 {behavior:{inventory:{Size:18,Items:[{Slot:0b,id:"minecraft:oak_planks",Count:4b}]}}}' >/dev/null

# C: 3x3-only mode must not use the 2x2 recipe.
rcon "setblock 8 -60 0 hbm1201machine:machine_funnel" >/dev/null
rcon 'data merge block 8 -60 0 {behavior:{mode:1,inventory:{Size:18,Items:[{Slot:0b,id:"minecraft:oak_planks",Count:4b}]}}}' >/dev/null

# D: 2x2-only mode must not use the 3x3 recipe (diamonds have no 2x2 recipe).
rcon "setblock 12 -60 0 hbm1201machine:machine_funnel" >/dev/null
rcon 'data merge block 12 -60 0 {behavior:{mode:2,inventory:{Size:18,Items:[{Slot:0b,id:"minecraft:diamond",Count:9b}]}}}' >/dev/null

# E: merge into an existing output stack.
rcon "setblock 16 -60 0 hbm1201machine:machine_funnel" >/dev/null
rcon 'data merge block 16 -60 0 {behavior:{inventory:{Size:18,Items:[{Slot:0b,id:"minecraft:iron_ingot",Count:9b},{Slot:9b,id:"minecraft:iron_block",Count:1b}]}}}' >/dev/null

sleep 4
a=$(get "data get block 0 -60 0 behavior.inventory" | tee -a "$RCON_OUT")
b=$(get "data get block 4 -60 0 behavior.inventory" | tee -a "$RCON_OUT")
c=$(get "data get block 8 -60 0 behavior.inventory" | tee -a "$RCON_OUT")
d=$(get "data get block 12 -60 0 behavior.inventory" | tee -a "$RCON_OUT")
e_inv=$(get "data get block 16 -60 0 behavior.inventory" | tee -a "$RCON_OUT")
e_mode=$(get "data get block 8 -60 0 behavior.mode" | tee -a "$RCON_OUT")
funnel_menu=$(get "hbm gui probe 8 -60 0" | tee -a "$RCON_OUT")

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Couldn.t parse ingredient' "$LOG"; then
  echo "  FAIL server/recipe exceptions"
  grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Couldn.t parse ingredient' "$LOG" | head -5
  FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
if echo "$a" | grep -q 'Slot: 9, id: "minecraft:iron_block", Count: 1b' && ! echo "$a" | grep -q 'Slot: 0,'; then
  echo "  PASS nine iron ingots compressed into iron_block"
else
  echo "  FAIL 3x3 compression: $(echo "$a" | tail -1)"; FAIL=1
fi
if echo "$b" | grep -q 'Slot: 9, id: "minecraft:crafting_table", Count: 1b'; then
  echo "  PASS four oak planks compressed into crafting_table"
else
  echo "  FAIL 2x2 compression: $(echo "$b" | tail -1)"; FAIL=1
fi
if echo "$c" | grep -qE 'Slot: 0, id: "minecraft:oak_planks", Count: 4b' && ! echo "$c" | grep -q 'crafting_table'; then
  echo "  PASS 3x3-only mode ignores the 2x2 recipe"
else
  echo "  FAIL 3x3-only mode: $(echo "$c" | tail -1) [mode: $(echo "$e_mode" | tail -1)]"; FAIL=1
fi
if echo "$d" | grep -qE 'Slot: 0, id: "minecraft:diamond", Count: 9b' && ! echo "$d" | grep -q 'diamond_block'; then
  echo "  PASS 2x2-only mode ignores the 3x3 recipe"
else
  echo "  FAIL 2x2-only mode: $(echo "$d" | tail -1)"; FAIL=1
fi
if echo "$e_inv" | grep -q 'Slot: 9, id: "minecraft:iron_block", Count: 2b'; then
  echo "  PASS compressed output merged into the existing stack"
else
  echo "  FAIL output merge: $(echo "$e_inv" | tail -1)"; FAIL=1
fi
funnel_data=$(echo "$funnel_menu" | grep -oE 'data=1:[0-9,-]+' | head -1)
funnel_mode="${funnel_data#*:}"
if echo "$funnel_menu" | grep -q 'custom menu FunnelMenu' && [ "$funnel_mode" = "1" ]; then
  echo "  PASS funnel menu uses MenuDataBuilder (mode=$funnel_mode)"
else
  echo "  FAIL funnel menu probe: $funnel_menu"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[funnel] PASS" || echo "[funnel] FAIL"
exit "$FAIL"
