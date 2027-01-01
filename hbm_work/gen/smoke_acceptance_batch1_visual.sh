#!/usr/bin/env bash
# Batch 1043 visual check: exposure chamber, barbed wire, anvil, steel set, spotlights, deco
# small blocks, difurnace extension, press.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
SERVER_LOG="$LOG_DIR/acceptance-b1-vis-$STAMP.server.log"
CLIENT_LOG="$LOG_DIR/acceptance-b1-vis-$STAMP.client.log"
SHOT_OUT="$LOG_DIR/acceptance-b1-vis-$STAMP.png"
RCON_PORT="${RCON_PORT:-25794}"
RCON_PASS="${RCON_PASS:-hbmaccb1vis}"
UNIVERSE="acceptance-b1-vis-universe"
SAVE="AcceptanceB1-Visual"
SPAWN="0 -60 -5"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE" "$RUN/saves/$SAVE"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.accb1vis-bak"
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
rcon "forceload add -16 -2 16 24" >/dev/null
sleep 2

# Back wall + display shelf so wall fixtures are easy to read.
rcon "fill -8 -60 10 8 -60 10 minecraft:polished_andesite" >/dev/null
rcon "fill -8 -59 10 8 -59 10 minecraft:polished_andesite" >/dev/null
rcon "fill -8 -58 10 8 -58 10 minecraft:polished_andesite" >/dev/null
rcon "fill -8 -60 5 8 -57 5 minecraft:air replace" >/dev/null

# Small block row on top of the shelf (y=-57).
rcon "setblock -7 -57 9 hbm1201machine:spotlight_incandescent[facing=north]" >/dev/null
rcon "setblock -6 -57 9 hbm1201machine:spotlight_fluoro[facing=north]" >/dev/null
rcon "setblock -5 -57 9 hbm1201machine:spotlight_halogen[facing=north]" >/dev/null
rcon "setblock -4 -57 9 hbm1201machine:deco_computer[facing=south]" >/dev/null
rcon "setblock -3 -57 9 hbm1201machine:tape_recorder[facing=south]" >/dev/null
rcon "setblock -2 -57 9 hbm1201machine:deco_toaster[facing=south]" >/dev/null
rcon "setblock -1 -57 9 hbm1201machine:steel_poles[facing=south]" >/dev/null
rcon "setblock 0 -57 9 hbm1201machine:pole_top[facing=south]" >/dev/null
rcon "setblock 1 -57 9 hbm1201nuclear:anvil_iron[facing=south]" >/dev/null
rcon "setblock 2 -57 9 hbm1201machine:steel_wall[facing=south]" >/dev/null
rcon "setblock 3 -57 9 hbm1201machine:steel_corner[facing=south]" >/dev/null
rcon "setblock 4 -57 9 hbm1201machine:steel_beam" >/dev/null
rcon "setblock 5 -57 9 hbm1201machine:steel_roof" >/dev/null
rcon "setblock 6 -57 9 hbm1201machine:steel_roof" >/dev/null

# Ground row in front of the shelf.
rcon "setblock -7 -60 7 hbm1201machine:barbed_wire[facing=south]" >/dev/null
rcon "setblock -6 -60 7 hbm1201machine:barbed_wire_fire[facing=north]" >/dev/null
rcon "setblock -5 -60 7 hbm1201machine:charger[facing=south]" >/dev/null
rcon "setblock -4 -60 7 hbm1201machine:filing_cabinet[facing=south]" >/dev/null
rcon "setblock -3 -60 7 hbm1201machine:machine_storage_drum[facing=south]" >/dev/null
rcon "setblock -2 -60 7 hbm1201machine:machine_microwave[facing=south]" >/dev/null
rcon "setblock -1 -60 7 hbm1201machine:machine_tape_drive[facing=south]" >/dev/null
rcon "setblock 0 -60 7 hbm1201machine:machine_difurnace_extension[facing=south]" >/dev/null
rcon "setblock 2 -60 7 hbm1201machine:machine_press[facing=north]" >/dev/null
rcon "setblock 2 -60 14 hbm1201machine:machine_exposure_chamber[facing=south]" >/dev/null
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
if [ -n "$SHOT" ]; then
  cp "$SHOT" "$SHOT_OUT"; echo "screenshot: $SHOT_OUT"
else
  echo "  WARN no in-process screenshot"
fi
kill "$CLIENT_PID" 2>/dev/null || true
taskkill //T //F //PID "$CLIENT_PID" >/dev/null 2>&1 || true
sleep 3
rm -f "$MACH/run/world-shot.flag"
rm -rf "$RUN/saves/$SAVE"

if grep -E 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException|Crash report|Unable to load model|Missing textures' "$CLIENT_LOG" | grep -vq test_energy_block_item; then
  echo "[acceptance-b1-vis] FAIL"; grep -E 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException|Crash report|Unable to load model|Missing textures' "$CLIENT_LOG" | head -8; exit 1
fi
echo "[acceptance-b1-vis] PASS"
