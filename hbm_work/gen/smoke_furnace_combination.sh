#!/usr/bin/env bash
# Combination oven smoke (加工 2d batch, 分析/264).
#   A: heat + coal -> coke_coal + 100 mB coalcreosote in the output tank
#   B: coal without heat -> no progress, no output
#   C: menu probe (4 data slots: progress/heat/tank amount/fluid id)
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/furnace-combination-$STAMP.log"
RCON_OUT="$LOG_DIR/furnace-combination-$STAMP.rcon.txt"
UNIVERSE="$RUN/furnace-combination-universe"
RCON_PORT="${RCON_PORT:-25602}"
RCON_PASS="${RCON_PASS:-hbmcombo}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

GUI_TEX="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_furnace_combination.png"
if [ ! -f "$GUI_TEX" ]; then
  echo "  FAIL missing GUI texture: $GUI_TEX"
  exit 1
fi
echo "  PASS GUI texture present: processing/gui_furnace_combination.png"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.furnace-combo-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe furnace-combination-universe --world smoke" ) > "$LOG" 2>&1 &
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

# A: 100,000 TU + coal -> coke + creosote (20,000 TU at heat/100 per tick).
rcon "setblock 4 -60 4 hbm1201machine:furnace_combination[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{heat:100000,inventory:{Size:4,Items:[{Slot:0b,id:"minecraft:coal",Count:1b}]}}}' >/dev/null

# B: coal but no heat -> nothing.
rcon "setblock 24 -60 4 hbm1201machine:furnace_combination[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {behavior:{heat:0,inventory:{Size:4,Items:[{Slot:0b,id:"minecraft:coal",Count:1b}]}}}' >/dev/null

# C: coal briquette -> coke_coal + 150 mB coalcreosote (1050/1051 backfill).
rcon "setblock 44 -60 4 hbm1201machine:furnace_combination[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 44 -60 4 {behavior:{heat:100000,inventory:{Size:4,Items:[{Slot:0b,id:"hbm1201resource:briquette_coal",Count:1b}]}}}' >/dev/null

sleep 8
normal_be=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
menu_a=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")
cold_be=$(get "data get block 24 -60 4 behavior" | tee -a "$RCON_OUT")
briq_be=$(get "data get block 44 -60 4 behavior" | tee -a "$RCON_OUT")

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
if echo "$normal_be" | grep -qE 'id: "hbm1201resource:coke_coal".*Count: 1b'; then
  echo "  PASS coal baked into one coke_coal"
else
  echo "  FAIL item output: $(echo "$normal_be" | tail -2)"; FAIL=1
fi
if echo "$normal_be" | grep -q 'FluidName: "hbm1201resource:coalcreosote"' && echo "$normal_be" | grep -q 'Amount: 100'; then
  echo "  PASS output tank holds 100 mB coalcreosote"
else
  echo "  FAIL tank output: $(echo "$normal_be" | tail -3)"; FAIL=1
fi
if ! echo "$normal_be" | grep -q 'id: "minecraft:coal"'; then
  echo "  PASS input consumed"
else
  echo "  FAIL input not consumed: $(echo "$normal_be" | tail -2)"; FAIL=1
fi
menu_a_data=$(echo "$menu_a" | grep -oE 'data=4:[0-9,-]+' | head -1)
if echo "$menu_a" | grep -q 'custom menu FurnaceCombinationMenu' && [ -n "$menu_a_data" ]; then
  echo "  PASS combination menu uses MenuDataBuilder ($menu_a_data)"
else
  echo "  FAIL combination menu probe: $menu_a"; FAIL=1
fi
if echo "$cold_be" | grep -qE 'id: "minecraft:coal".*Count: 1b' && ! echo "$cold_be" | grep -q 'coke_coal'; then
  echo "  PASS no heat: nothing was processed"
else
  echo "  FAIL no-heat case processed: $(echo "$cold_be" | tail -2)"; FAIL=1
fi
if echo "$briq_be" | grep -qE 'id: "hbm1201resource:coke_coal".*Count: 1b' && echo "$briq_be" | grep -q 'Amount: 150' && ! echo "$briq_be" | grep -q 'briquette_coal'; then
  echo "  PASS coal briquette baked into coke_coal + 150 mB coalcreosote"
else
  echo "  FAIL briquette recipe: $(echo "$briq_be" | tail -3)"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[furnace-combination] PASS" || echo "[furnace-combination] FAIL"
exit "$FAIL"
