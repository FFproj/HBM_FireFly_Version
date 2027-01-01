#!/usr/bin/env bash
# Visual check for the storage tank family fluid cues (分析/201):
#   barrel_steel   -> danger diamond (poison/flammability/reactivity/symbol)
#   machine_bat9000-> four danger diamonds around the cylinder
#   machine_orbus  -> coloured fill sphere (radius = fill, fluid colour)
#   bash hbm_work/gen/smoke_storage_visual.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
SERVER_LOG="$LOG_DIR/storage-visual-$STAMP.server.log"
CLIENT_LOG="$LOG_DIR/storage-visual-$STAMP.client.log"
SHOT_OUT="$LOG_DIR/storage-visual-$STAMP.png"
RCON_PORT="${RCON_PORT:-25588}"
RCON_PASS="${RCON_PASS:-hbmstorage}"
UNIVERSE="storage-visual-universe"
SAVE="Storage-Visual"
SPAWN="0 -60 0"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE" "$RUN/saves/$SAVE"

fill() { # x, z, block, fluid id, amount
  rcon "setblock $1 -60 $2 hbm1201machine:$3[facing=south]" >/dev/null
  rcon "data merge block $1 -60 $2 {behavior:{tank_type:\"$4\",tank:{FluidName:\"$4\",Amount:$5}}}" >/dev/null
}

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.storage-bak"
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
rcon "gamerule doDaylightCycle false" >/dev/null
rcon "gamerule spawnRadius 0" >/dev/null
rcon "time set day" >/dev/null
rcon "weather clear" >/dev/null
rcon "forceload add -14 -2 14 18" >/dev/null
sleep 2
fill -8 12 barrel_steel hbm1201resource:chlorine 16000
fill 0 12 machine_bat9000 minecraft:water 1200000
fill 8 12 machine_orbus hbm1201resource:balefire 512000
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
sleep 30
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
  echo "[storage-visual] FAIL"; grep -E 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException|Crash report' "$CLIENT_LOG" | head -8; exit 1
fi
echo "[storage-visual] PASS"
