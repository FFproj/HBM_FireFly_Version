#!/usr/bin/env bash
# Build a flat test world with arc furnace + press + epress near spawn, then quick-play a client
# copy. Exercises the real BER/LID/OSCILLATE_ROT/display-item packet path in a rendered world.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
SERVER_LOG="$LOG_DIR/r4-world-$STAMP.server.log"
CLIENT_LOG="$LOG_DIR/r4-world-$STAMP.client.log"
RCON_PORT="${RCON_PORT:-25585}"
RCON_PASS="${RCON_PASS:-hbmr4world}"
UNIVERSE="r4-world-universe"
SAVE="R4-RenderTest"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"
rm -rf "$RUN/$UNIVERSE" "$RUN/saves/$SAVE"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.r4-world-bak"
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
rcon "setblock 4 -59 4 hbm1201machine:machine_arc_furnace[facing=north]" >/dev/null
rcon 'data merge block 4 -59 4 {behavior:{inventory:{Size:30,Items:[{Slot:0b,id:"hbm1201resource:arc_electrode_graphite",Count:1b},{Slot:1b,id:"hbm1201resource:arc_electrode_graphite",Count:1b},{Slot:2b,id:"hbm1201resource:arc_electrode_graphite",Count:1b},{Slot:3b,id:"hbm1201resource:battery_lithium",Count:1b},{Slot:5b,id:"hbm1201resource:ore_uranium",Count:8b}]}}}' >/dev/null
rcon "setblock 9 -59 4 hbm1201machine:machine_press[facing=north]" >/dev/null
rcon 'data merge block 9 -59 4 {behavior:{inventory:{Size:13,Items:[{Slot:0b,id:"minecraft:coal",Count:8b},{Slot:1b,id:"hbm1201resource:stamp_stone_circuit",Count:1b},{Slot:2b,id:"hbm1201resource:billet_silicon",Count:4b}]}}}' >/dev/null
rcon "setblock 12 -59 4 hbm1201machine:machine_epress[facing=north]" >/dev/null
rcon 'data merge block 12 -59 4 {behavior:{inventory:{Size:5,Items:[{Slot:0b,id:"hbm1201resource:battery_redstone",Count:1b},{Slot:1b,id:"hbm1201resource:stamp_stone_circuit",Count:1b},{Slot:2b,id:"hbm1201resource:billet_silicon",Count:4b}]}}}' >/dev/null
rcon "setworldspawn 8 -59 -6" >/dev/null
sleep 8
rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$SERVER_PID" 2>/dev/null || true
wait "$SERVER_PID" 2>/dev/null || true
SERVER_PID=""

# Copy the dedicated-server world into the client saves (same level structure).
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
# Try to take an in-game screenshot (F2) for visual inspection. If the window cannot be focused,
# the log checks below are still valid.
if command -v powershell >/dev/null 2>&1; then
  powershell -NoProfile -Command "\$w = New-Object -ComObject WScript.Shell; \$w.AppActivate('Minecraft') | Out-Null; Start-Sleep -Milliseconds 800; \$w.SendKeys('{F2}')" >/dev/null 2>&1 || true
fi
sleep 3
SHOT="$(find "$RUN/screenshots" -name '*.png' -mmin -2 2>/dev/null | sort | tail -1)"
if [ -n "$SHOT" ]; then cp "$SHOT" "$LOG_DIR/r4-world-$STAMP.png"; echo "screenshot: $LOG_DIR/r4-world-$STAMP.png"; else echo "  WARN no screenshot (window focus/F2 failed)"; fi
kill "$CLIENT_PID" 2>/dev/null || true
taskkill //T //F //PID "$CLIENT_PID" >/dev/null 2>&1 || true
sleep 3
rm -rf "$RUN/saves/$SAVE"

FAIL=0
check() { local label="$1" pattern="$2"; if grep -E "$pattern" "$CLIENT_LOG" | grep -vq 'test_energy_block_item'; then echo "  FAIL $label"; grep -E "$pattern" "$CLIENT_LOG" | grep -v 'test_energy_block_item' | head -8; FAIL=1; else echo "  PASS $label"; fi; }
check "no crash" 'Crash report|Failed to start the minecraft server'
check "no render exception" 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException'
check "no descriptor error" 'Skipping render descriptor|Duplicate render descriptor|Failed to load static machine model'
check "no item render error" 'ItemRenderer.*Exception|renderStatic.*Exception'
grep -E 'Loaded [0-9]+ machine render descriptors|Using pre-split grouped model' "$CLIENT_LOG" | tail -12 || true
echo "server log: $SERVER_LOG"; echo "client log: $CLIENT_LOG"
[ "$FAIL" -eq 0 ] && echo "[r4-world] PASS" || echo "[r4-world] FAIL=$FAIL"
exit "$FAIL"
