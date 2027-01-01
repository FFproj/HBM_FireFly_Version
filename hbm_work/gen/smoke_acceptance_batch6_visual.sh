#!/usr/bin/env bash
# Batch 1096 visual check: rock mill model + 5x3x5 shell, supercomputer / bigasstank /
# excavator ports rendered on the model.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
SERVER_LOG="$LOG_DIR/acceptance-b6-vis-$STAMP.server.log"
CLIENT_LOG="$LOG_DIR/acceptance-b6-vis-$STAMP.client.log"
SHOT_OUT="$LOG_DIR/acceptance-b6-vis-$STAMP.png"
RCON_PORT="${RCON_PORT:-25807}"
RCON_PASS="${RCON_PASS:-hbmacceptb6vis}"
UNIVERSE="acceptance-b6-vis-universe"
SAVE="AcceptanceB6-Visual"
SPAWN="0 -60 -14"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE" "$RUN/saves/$SAVE"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.accb6vis-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:flat
set_prop generate-structures false; set_prop spawn-protection 0; set_prop difficulty peaceful
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
SERVER_PID=""
cleanup() { if [ -n "$SERVER_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$SERVER_PID" 2>/dev/null || true; fi; restore_props; rm -f "$MACH/run/world-shot.flag"; }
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
rcon "forceload add -64 -16 48 64" >/dev/null
sleep 2

rcon "setblock -30 -60 6 hbm1201machine:machine_supercomputer[facing=south]" >/dev/null
rcon "setblock -52 -60 8 hbm1201machine:machine_excavator[facing=south]" >/dev/null
rcon "setblock 0 -60 8 hbm1201machine:machine_rockmill[facing=south]" >/dev/null
rcon "setblock 24 -60 8 hbm1201machine:machine_bigasstank[facing=south]" >/dev/null
rcon "setworldspawn $SPAWN" >/dev/null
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
: > "$MACH/run/world-shot.flag"
e=0
while [ "$e" -lt 240 ]; do
  grep -q 'Loaded .* machine render descriptors' "$CLIENT_LOG" 2>/dev/null && break
  kill -0 "$CLIENT_PID" 2>/dev/null || { echo "client exited"; tail -20 "$CLIENT_LOG"; exit 1; }
  sleep 3; e=$((e+3))
done
e=0
while [ "$e" -lt 90 ]; do
  grep -q '\[hbm-world-shot\] done' "$CLIENT_LOG" 2>/dev/null && break
  sleep 2; e=$((e+2))
done
sleep 6
SHOT="$(find "$RUN/screenshots" -name '*.png' -mmin -3 2>/dev/null | sort | tail -1)"
if [ -n "$SHOT" ] && file "$SHOT" | grep -q 'PNG image'; then
  cp "$SHOT" "$SHOT_OUT"; echo "screenshot: $SHOT_OUT"
else
  echo "  WARN no valid screenshot (shot=${SHOT:-none})"
fi
taskkill //T //F //PID "$CLIENT_PID" >/dev/null 2>&1 || true
sleep 3
rm -f "$MACH/run/world-shot.flag"
rm -rf "$RUN/saves/$SAVE"

if grep -E 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException|Crash report|Unable to load model|Missing textures|Failed to bake' "$CLIENT_LOG" | grep -vq test_energy_block_item; then
  echo "[acceptance-b6-vis] FAIL"; grep -E 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException|Crash report|Unable to load model|Missing textures|Failed to bake' "$CLIENT_LOG" | head -10; exit 1
fi
echo "[acceptance-b6-vis] PASS"
