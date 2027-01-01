#!/usr/bin/env bash
# Batch 1044 visual check: legacy animated doors / hatches.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
SERVER_LOG="$LOG_DIR/legacy-doors-vis-$STAMP.server.log"
CLIENT_LOG="$LOG_DIR/legacy-doors-vis-$STAMP.client.log"
SHOT_OUT="$LOG_DIR/legacy-doors-vis-$STAMP.png"
RCON_PORT="${RCON_PORT:-25796}"
RCON_PASS="${RCON_PASS:-hbmlegacydoorvis}"
UNIVERSE="legacy-doors-vis-universe"
SAVE="LegacyDoors-Visual"
SPAWN="0 -60 -8"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE" "$RUN/saves/$SAVE"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.ldvis-bak"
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
rcon "forceload add -40 -16 40 40" >/dev/null
sleep 2

place() { rcon "setblock $1 $2 $3 hbm1201machine:$4[facing=south,open=$5]" >/dev/null; }
# Front row (z=10).
place -20 -60 10 fire_door false
place -14 -60 10 secure_access_door true
place -6 -60 10 sliding_blast_door false
place 2 -60 10 vault_door true
place 10 -60 10 large_vehicle_door false
place 17 -60 10 blast_door false
# Near row (z=6).
place -14 -60 6 cargo_door true
place -10 -60 6 qe_sliding_door false
place -6 -60 6 round_airlock_door true
place -2 -60 6 qe_containment false
place 2 -60 6 water_door true
place 5 -60 6 sliding_seal_door false
place 8 -60 6 silo_hatch_large false
place -22 -60 6 silo_hatch false
# Giant transition seal sits further back (z=40) so it fits the frame.
place 0 -60 40 transition_seal false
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
sleep 2
SHOT="$(find "$RUN/screenshots" -name '*.png' -mmin -2 2>/dev/null | sort | tail -1)"
if [ -n "$SHOT" ]; then cp "$SHOT" "$SHOT_OUT"; echo "screenshot: $SHOT_OUT"; else echo "  WARN no screenshot"; fi
kill "$CLIENT_PID" 2>/dev/null || true
taskkill //T //F //PID "$CLIENT_PID" >/dev/null 2>&1 || true
sleep 3
rm -f "$MACH/run/world-shot.flag"
rm -rf "$RUN/saves/$SAVE"

if grep -E 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException|Crash report|Unable to load model|Missing textures|Failed to bake' "$CLIENT_LOG" | grep -vq test_energy_block_item; then
  echo "[legacy-doors-vis] FAIL"; grep -E 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException|Crash report|Unable to load model|Missing textures|Failed to bake' "$CLIENT_LOG" | head -10; exit 1
fi
echo "[legacy-doors-vis] PASS"
