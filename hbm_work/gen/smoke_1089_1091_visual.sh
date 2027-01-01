#!/usr/bin/env bash
# Visual acceptance for 1089-1091 additions: egg_glyphid/bobblehead items in hotbar and
# rad_absorber / tesla / drone_waypoint / dungeon_chain / ash_digamma placed in a flat world.
#   bash hbm_work/gen/smoke_1089_1091_visual.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
SERVER_LOG="$LOG_DIR/batch-1089-1091-visual-$STAMP.server.log"
CLIENT_LOG="$LOG_DIR/batch-1089-1091-visual-$STAMP.client.log"
SHOT_OUT="$LOG_DIR/batch-1089-1091-visual-$STAMP.png"
RCON_PORT="${RCON_PORT:-25612}"
RCON_PASS="${RCON_PASS:-hbmbatch1089vis}"
UNIVERSE="batch-1089-1091-visual-universe"
SAVE="Batch1089-1091-Visual"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE" "$RUN/saves/$SAVE"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.batch-vis-bak"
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
rcon "forceload add -8 -8 8 8" >/dev/null
sleep 2
# Row at z=4 (in front of the spawn at 0,-60,0).
rcon "setblock -5 -60 4 hbm1201resource:rad_absorber_red" >/dev/null
rcon "setblock -3 -60 4 hbm1201resource:rad_absorber_green" >/dev/null
rcon "setblock -1 -60 4 hbm1201resource:rad_absorber_pink" >/dev/null
rcon "setblock 1 -60 4 hbm1201resource:tesla" >/dev/null
rcon "setblock 3 -60 4 hbm1201resource:drone_waypoint[facing=up]" >/dev/null
rcon "setblock 5 -60 4 hbm1201resource:ash_digamma" >/dev/null
# Hanging chain: stone at y=-57, two chain blocks below ending in air.
rcon "setblock -4 -57 6 minecraft:stone" >/dev/null
rcon "setblock -4 -58 6 hbm1201resource:dungeon_chain[end=false]" >/dev/null
rcon "setblock -4 -59 6 hbm1201resource:dungeon_chain[end=true]" >/dev/null
# Wall chain: support at z=7, chain at z=6 facing north/wall.
rcon "setblock -2 -59 7 minecraft:stone" >/dev/null
rcon "setblock -2 -59 6 hbm1201resource:dungeon_chain[facing=north,wall=true,end=true]" >/dev/null
rcon "setblock -2 -60 6 hbm1201resource:dungeon_chain[facing=north,wall=true,end=false]" >/dev/null
# Items in hotbar for icon check.
for item in \
  hbm1201resource:egg_glyphid \
  hbm1201resource:bobblehead_clawd \
  hbm1201nuclear:heart_piece \
  hbm1201nuclear:morning_glory \
  hbm1201machine:rbmk_pellet_heu235 \
  hbm1201resource:coin_creeper; do
  rcon "give @a $item 1" >/dev/null
done
rcon "setworldspawn 0 -60 0" >/dev/null
rcon "tp @a 0 -60 0 0 12" >/dev/null
sleep 8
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

if grep -E 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException|Crash report|BUILD FAILED|Gradle build daemon disappeared' "$CLIENT_LOG" | grep -vq test_energy_block_item; then
  echo "[batch-1089-1091-visual] FAIL"; grep -E 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException|Crash report|BUILD FAILED|Gradle build daemon disappeared' "$CLIENT_LOG" | head -8; exit 1
fi
if [ ! -f "$SHOT_OUT" ] && [ ! -f "$SCREEN_OUT" ]; then
  echo "[batch-1089-1091-visual] FAIL no screenshot"; exit 1
fi
echo "[batch-1089-1091-visual] PASS"
