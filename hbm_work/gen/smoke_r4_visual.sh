#!/usr/bin/env bash
# Visual check for one R4 machine: build a flat world, place it with inventory, quick-play a
# client copy, and take an F2 screenshot.
#   bash hbm_work/gen/smoke_r4_visual.sh press|epress|arc
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
TYPE="${1:-press}"
STAMP="$(date +%Y%m%d-%H%M%S)"
SERVER_LOG="$LOG_DIR/r4-visual-$TYPE-$STAMP.server.log"
CLIENT_LOG="$LOG_DIR/r4-visual-$TYPE-$STAMP.client.log"
SHOT_OUT="$LOG_DIR/r4-visual-$TYPE-$STAMP.png"
RCON_PORT="${RCON_PORT:-25586}"
RCON_PASS="${RCON_PASS:-hbmr4visual}"
UNIVERSE="r4-visual-universe"
SAVE="R4-Visual"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE" "$RUN/saves/$SAVE"

case "$TYPE" in
  press)  BLOCK="machine_press";        POS="0 -60 4"; SPAWN="0 -60 0"
          INV='{behavior:{inventory:{Size:13,Items:[{Slot:0b,id:"minecraft:coal",Count:8b},{Slot:1b,id:"hbm1201resource:stamp_stone_circuit",Count:1b},{Slot:2b,id:"hbm1201resource:billet_silicon",Count:4b}]}}}' ;;
  epress) BLOCK="machine_epress";       POS="0 -60 4"; SPAWN="0 -60 0"
          INV='{behavior:{inventory:{Size:5,Items:[{Slot:0b,id:"hbm1201resource:battery_redstone",Count:1b},{Slot:1b,id:"hbm1201resource:stamp_stone_circuit",Count:1b},{Slot:2b,id:"hbm1201resource:billet_silicon",Count:4b}]}}}' ;;
  arc)    BLOCK="machine_arc_furnace";  POS="0 -59 8"; SPAWN="0 -60 0"
          INV='{behavior:{inventory:{Size:30,Items:[{Slot:0b,id:"hbm1201resource:arc_electrode_graphite",Count:1b},{Slot:1b,id:"hbm1201resource:arc_electrode_graphite",Count:1b},{Slot:2b,id:"hbm1201resource:arc_electrode_graphite",Count:1b},{Slot:3b,id:"hbm1201resource:battery_lithium",Count:1b},{Slot:5b,id:"hbm1201resource:ore_uranium",Count:8b}]}}}' ;;
  liquefactor) BLOCK="machine_liquefactor"; POS="0 -60 4"; SPAWN="0 -60 0"
          INV='{behavior:{inventory:{Size:4,Items:[{Slot:0b,id:"minecraft:coal",Count:8b},{Slot:1b,id:"hbm1201resource:battery_lithium",Count:1b}]}}}' ;;
  solidifier) BLOCK="machine_solidifier"; POS="0 -60 4"; SPAWN="0 -60 0"
          INV='{behavior:{tank_type:"minecraft:water",tank:{FluidName:"minecraft:water",Amount:1000},inventory:{Size:5,Items:[{Slot:1b,id:"hbm1201resource:battery_lithium",Count:1b}]}}}' ;;
  *) echo "usage: $0 press|epress|arc|liquefactor|solidifier"; exit 2 ;;
esac

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.r4-visual-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:flat
set_prop generate-structures false; set_prop spawn-protection 0; set_prop difficulty peaceful
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
SERVER_PID=""
cleanup() { if [ -n "$SERVER_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$SERVER_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe $UNIVERSE --world smoke" ) > "$SERVER_LOG" 2>&1 &
SERVER_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$SERVER_LOG" 2>/dev/null && break
  kill -0 "$SERVER_PID" 2>/dev/null || { echo "server exited"; tail -20 "$SERVER_LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$SERVER_LOG"; exit 1; }
sleep 3
rcon "forceload add -2 -2 2 2" >/dev/null
rcon "setblock $POS hbm1201machine:$BLOCK[facing=north]" >/dev/null
rcon "data merge block $POS $INV" >/dev/null
rcon "setworldspawn $SPAWN" >/dev/null
sleep 6
rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$SERVER_PID" 2>/dev/null || true
wait "$SERVER_PID" 2>/dev/null || true
SERVER_PID=""
cp -r "$RUN/$UNIVERSE/smoke" "$RUN/saves/$SAVE"

( cd "$MACH" && ./gradlew runClient --offline --args="--quickPlaySingleplayer $SAVE" ) > "$CLIENT_LOG" 2>&1 &
CLIENT_PID=$!
e=0
while [ "$e" -lt 240 ]; do
  grep -q 'Loaded .* machine render descriptors' "$CLIENT_LOG" 2>/dev/null && break
  kill -0 "$CLIENT_PID" 2>/dev/null || { echo "client exited"; tail -20 "$CLIENT_LOG"; exit 1; }
  sleep 3; e=$((e+3))
done
sleep 25
SCREEN_OUT="${SHOT_OUT%.png}-screen.png"
if command -v powershell >/dev/null 2>&1; then
  powershell -NoProfile -ExecutionPolicy Bypass -File "$ROOT/hbm_work/gen/screenshot_mc.ps1" >/dev/null 2>&1 || true
  powershell -NoProfile -ExecutionPolicy Bypass -File "$ROOT/hbm_work/gen/capture_screen.ps1" -Out "$SCREEN_OUT" >/dev/null 2>&1 || true
fi
sleep 3
SHOT="$(find "$RUN/screenshots" -name '*.png' -mmin -2 2>/dev/null | sort | tail -1)"
if [ -n "$SHOT" ]; then
  cp "$SHOT" "$SHOT_OUT"; echo "screenshot: $SHOT_OUT"
else
  echo "  WARN no F2 screenshot"
fi
[ -f "$SCREEN_OUT" ] && echo "screen capture: $SCREEN_OUT"
kill "$CLIENT_PID" 2>/dev/null || true
taskkill //T //F //PID "$CLIENT_PID" >/dev/null 2>&1 || true
sleep 3
rm -rf "$RUN/saves/$SAVE"

if grep -E 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException|Crash report' "$CLIENT_LOG" | grep -vq test_energy_block_item; then
  echo "[r4-visual:$TYPE] FAIL"; grep -E 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException|Crash report' "$CLIENT_LOG" | head -8; exit 1
fi
echo "[r4-visual:$TYPE] PASS"
