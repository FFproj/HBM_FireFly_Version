#!/usr/bin/env bash
# Per-port role override smoke (分析/221).
#   machine_turbine WEST port: source barrel (steam) -> pipe -> port
#   1. override WEST = OUTPUT  -> the port must stop accepting: source stays full
#   2. override WEST = INPUT   -> delivery resumes: source drains, spent steam reaches the target
# Also checks that the override is persisted on the block entity (portSettings tag).
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/port-override-$STAMP.log"
RCON_OUT="$LOG_DIR/port-override-$STAMP.rcon.txt"
UNIVERSE="$RUN/port-override-universe"
RCON_PORT="${RCON_PORT:-25614}"
RCON_PASS="${RCON_PASS:-hbmportoverride}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.port-override-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe port-override-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 10 10" >/dev/null
rcon "setblock 4 -60 4 hbm1201machine:machine_turbine[facing=south]" >/dev/null
sleep 3
rcon "setblock 1 -60 5 hbm1201machine:barrel_steel" >/dev/null
rcon "setblock 2 -60 5 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 6 -60 5 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 7 -60 5 hbm1201machine:barrel_steel" >/dev/null
sleep 2
rcon 'data merge block 7 -60 5 {behavior:{mode:0,tank_type:"hbm1201resource:spentsteam",tank:{FluidName:"hbm1201resource:spentsteam",Amount:0}}}' >/dev/null
# Set the override before any fluid exists, so the sample is not a race with pipe transfer.
rcon 'data merge block 4 -60 4 {portSettings:{"-1,0,1":{role:"OUTPUT"}}}' >/dev/null
sleep 2
rcon 'data merge block 1 -60 5 {behavior:{mode:2,tank_type:"hbm1201resource:steam",tank:{FluidName:"hbm1201resource:steam",Amount:16000}}}' >/dev/null

# 1) WEST port overridden to OUTPUT: nothing may enter it.
sleep 8
source_blocked=$(get "data get block 1 -60 5 behavior.tank" | tee -a "$RCON_OUT")
stored_output=$(get 'data get block 4 -60 4 portSettings' | tee -a "$RCON_OUT")

# 2) WEST port back to INPUT: delivery resumes.
rcon 'data merge block 4 -60 4 {portSettings:{"-1,0,1":{role:"INPUT"}}}' >/dev/null
sleep 12
source_after=$(get "data get block 1 -60 5 behavior.tank" | tee -a "$RCON_OUT")
target_after=$(get "data get block 7 -60 5 behavior.tank" | tee -a "$RCON_OUT")

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi
if echo "$stored_output" | grep -q 'OUTPUT'; then
  echo "  PASS override persisted on the block entity"
else
  echo "  FAIL override not stored: $(echo "$stored_output" | tail -1)"; FAIL=1
fi
if echo "$source_blocked" | grep -q 'Amount: 16000'; then
  echo "  PASS OUTPUT port refuses the incoming steam (source untouched)"
else
  echo "  FAIL steam entered a port overridden to OUTPUT: $(echo "$source_blocked" | tail -1)"; FAIL=1
fi
if echo "$source_after" | grep -q 'Amount: 16000'; then
  echo "  FAIL INPUT override did not resume delivery"; FAIL=1
else
  echo "  PASS INPUT override resumes delivery"
fi
if echo "$target_after" | grep -q 'Amount: [1-9]'; then
  echo "  PASS spent steam still leaves through the EAST port"
else
  echo "  FAIL target stayed empty"; FAIL=1
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[port-override] PASS" || echo "[port-override] FAIL=$FAIL"
exit "$FAIL"
