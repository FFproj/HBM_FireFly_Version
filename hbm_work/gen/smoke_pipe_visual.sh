#!/usr/bin/env bash
# Visual check for the legacy pipe/cable OBJ models (P2.5 / 845b).
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
SERVER_LOG="$LOG_DIR/pipe-visual-$STAMP.server.log"
CLIENT_LOG="$LOG_DIR/pipe-visual-$STAMP.client.log"
SHOT_OUT="$LOG_DIR/pipe-visual-$STAMP.png"
RCON_PORT="${RCON_PORT:-25792}"
RCON_PASS="${RCON_PASS:-hbmpipevis}"
UNIVERSE="pipe-visual-universe"
SAVE="Pipe-Visual"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE" "$RUN/saves/$SAVE"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.pipe-vis-bak"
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
rcon "forceload add -12 -2 12 26" >/dev/null
sleep 2

# Fluid pipe: straight west-east line, centre T with an up branch, plus a corner.
rcon "setblock -6 -59 4 hbm1201machine:fluid_pipe[north=false,east=true,south=false,west=false,up=false,down=false,skin=1]" >/dev/null
rcon "setblock -5 -59 4 hbm1201machine:fluid_pipe[north=false,east=true,south=false,west=true,up=false,down=false,skin=2]" >/dev/null
rcon "setblock -4 -59 4 hbm1201machine:fluid_pipe[north=false,east=true,south=true,west=true,up=true,down=false]" >/dev/null
rcon "setblock -3 -59 4 hbm1201machine:fluid_pipe[north=false,east=true,south=false,west=true,up=false,down=false]" >/dev/null
rcon "setblock -2 -59 4 hbm1201machine:fluid_pipe[north=false,east=false,south=false,west=true,up=false,down=false]" >/dev/null
rcon "setblock -4 -58 4 hbm1201machine:fluid_pipe[north=false,east=false,south=false,west=false,up=true,down=true]" >/dev/null
rcon "setblock -2 -59 5 hbm1201machine:fluid_pipe[north=true,east=false,south=true,west=false,up=false,down=false]" >/dev/null

# Paintable full-cube variants, painted with ordinary blocks.
rcon "setblock -6 -59 7 hbm1201machine:fluid_duct_paintable" >/dev/null
rcon "hbm paint set -6 -59 7 minecraft:stone" >/dev/null
rcon "setblock -5 -59 7 hbm1201machine:red_cable_paintable" >/dev/null
rcon "hbm paint set -5 -59 7 minecraft:iron_block" >/dev/null

# Red cable: parallel line with an L and a junction.
rcon "setblock 2 -59 4 hbm1201machine:cable[north=false,east=true,south=false,west=false,up=false,down=false]" >/dev/null
rcon "setblock 3 -59 4 hbm1201machine:cable[north=false,east=true,south=false,west=true,up=false,down=false]" >/dev/null
rcon "setblock 4 -59 4 hbm1201machine:cable[north=false,east=true,south=true,west=true,up=true,down=false]" >/dev/null
rcon "setblock 5 -59 4 hbm1201machine:cable[north=false,east=false,south=false,west=true,up=false,down=false]" >/dev/null
rcon "setblock 4 -59 5 hbm1201machine:cable[north=true,east=false,south=true,west=false,up=false,down=false]" >/dev/null

rcon "setworldspawn -4 -60 1" >/dev/null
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
  kill -0 "$CLIENT_PID" 2>/dev/null || { echo "client exited"; tail -30 "$CLIENT_LOG"; exit 1; }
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
[ -n "$SHOT" ] && { cp "$SHOT" "$SHOT_OUT"; echo "screenshot: $SHOT_OUT"; }
[ -f "$SCREEN_OUT" ] && echo "screen capture: $SCREEN_OUT"
kill "$CLIENT_PID" 2>/dev/null || true
taskkill //T //F //PID "$CLIENT_PID" >/dev/null 2>&1 || true
sleep 3
rm -rf "$RUN/saves/$SAVE"
echo "client log: $CLIENT_LOG"
[ -f "$SHOT_OUT" ] || [ -f "$SCREEN_OUT" ]
