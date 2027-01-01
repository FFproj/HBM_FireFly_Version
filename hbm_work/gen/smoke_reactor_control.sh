#!/usr/bin/env bash
# P1k reactor remote control (分析/801).
#   A: sensor in the controller links to a research reactor and drives its rod target
#   B: no sensor -> not linked
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/reactor-control-$STAMP.log"
RCON_OUT="$LOG_DIR/reactor-control-$STAMP.rcon.txt"
UNIVERSE="$RUN/reactor-control-universe"
RCON_PORT="${RCON_PORT:-25673}"
RCON_PASS="${RCON_PASS:-hbmrcontrol}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.rcontrol-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe reactor-control-universe --world smoke" ) > "$LOG" 2>&1 &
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

# Reactor at (4,-60,4) with heat 30,000.
rcon "setblock 4 -60 4 hbm1201machine:machine_reactor_small[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{level:0.2d,targetLevel:0.2d,heat:30000,inventory:{Size:12}}}' >/dev/null

# Controller with a sensor pointing at the reactor; linear curve 0..100% over heat 0..40000.
rcon "setblock 24 -60 4 hbm1201machine:machine_controller[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {behavior:{function:0,levelLower:0.0d,levelUpper:100.0d,heatLower:0.0d,heatUpper:40000.0d,inventory:{Size:1,Items:[{Slot:0b,id:"hbm1201machine:reactor_sensor",Count:1b,tag:{x:4,y:-60,z:4}}]}}}' >/dev/null

# Controller without a sensor.
rcon "setblock 44 -60 4 hbm1201machine:machine_controller[facing=north]" >/dev/null

sleep 4
reactor_be=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
menu_a=$(get "hbm gui probe 24 -60 4" | tee -a "$RCON_OUT")
menu_b=$(get "hbm gui probe 44 -60 4" | tee -a "$RCON_OUT")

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
if echo "$reactor_be" | grep -qE 'targetLevel: 0\.7[0-9]*d'; then
  echo "  PASS controller drove the reactor target to ~75%"
else
  echo "  FAIL reactor target: $(echo "$reactor_be" | tail -3)"; FAIL=1
fi
menu_a_data=$(echo "$menu_a" | grep -oE 'data=9:[0-9,-]+' | head -1)
if echo "$menu_a" | grep -q 'custom menu ReactorControlMenu' && echo "$menu_a_data" | grep -qE '^data=9:1,'; then
  echo "  PASS linked controller menu reports linked=1 ($menu_a_data)"
else
  echo "  FAIL linked controller probe: $menu_a"; FAIL=1
fi
menu_b_data=$(echo "$menu_b" | grep -oE 'data=9:[0-9,-]+' | head -1)
if echo "$menu_b" | grep -q 'custom menu ReactorControlMenu' && echo "$menu_b_data" | grep -qE '^data=9:0,'; then
  echo "  PASS sensorless controller reports linked=0"
else
  echo "  FAIL sensorless controller probe: $menu_b"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[reactor-control] PASS" || echo "[reactor-control] FAIL"
exit "$FAIL"
