#!/usr/bin/env bash
# machine_intake port smoke (分析/224 P1).
#   powered intake -> pipe on its EAST face -> empty barrel (input, air)
# Expected: the pipe renders a joint on both sides (east/west wings) and AIR reaches the
# barrel, proving the new explicit port table (master cell, four horizontal faces) does not
# break the fluid path and the OUTPUT role still lets the network drain the tank.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/intake-ports-$STAMP.log"
RCON_OUT="$LOG_DIR/intake-ports-$STAMP.rcon.txt"
UNIVERSE="$RUN/intake-ports-universe"
RCON_PORT="${RCON_PORT:-25615}"
RCON_PASS="${RCON_PASS:-hbmintakeports}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.intake-ports-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe intake-ports-universe --world smoke" ) > "$LOG" 2>&1 &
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
rcon "setblock 4 -60 4 hbm1201machine:machine_intake[facing=south]" >/dev/null
rcon "setblock 5 -60 4 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 6 -60 4 hbm1201machine:barrel_steel" >/dev/null
sleep 2
rcon 'data merge block 6 -60 4 {behavior:{mode:0,tank_type:"hbm1201resource:air",tank:{FluidName:"hbm1201resource:air",Amount:0}}}' >/dev/null
# 2,000 FE buffer, 100 FE/t -> 20 powered ticks are enough to fill the 1,000 mB air tank.
rcon "data merge block 4 -60 4 {energy:2000}" >/dev/null
sleep 8
joint_east=$(get "execute if block 5 -60 4 hbm1201machine:fluid_pipe[east=true]" | tee -a "$RCON_OUT")
joint_west=$(get "execute if block 5 -60 4 hbm1201machine:fluid_pipe[west=true]" | tee -a "$RCON_OUT")
intake=$(get "data get block 4 -60 4" | tee -a "$RCON_OUT")
barrel=$(get "data get block 6 -60 4 behavior.tank" | tee -a "$RCON_OUT")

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
if echo "$joint_east" | grep -q 'Test passed'; then
  echo "  PASS pipe joins the intake's EAST face"
else
  echo "  FAIL pipe has no east joint to the intake: $(echo "$joint_east" | tail -1)"; FAIL=1
fi
if echo "$joint_west" | grep -q 'Test passed'; then
  echo "  PASS pipe joins the barrel on its WEST side"
else
  echo "  FAIL pipe has no west joint to the barrel: $(echo "$joint_west" | tail -1)"; FAIL=1
fi
if echo "$barrel" | grep -qE 'Amount: [1-9]'; then
  echo "  PASS AIR reached the barrel through the port"
else
  echo "  FAIL barrel stayed empty: $(echo "$barrel" | tail -1)"; FAIL=1
fi
if echo "$intake" | grep -qE 'energy: [0-9]+'; then
  echo "  PASS intake still serialises its flow tank/energy state"
else
  echo "  WARN intake data has no energy field; check manually"
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[intake-ports] PASS" || echo "[intake-ports] FAIL=$FAIL"
exit "$FAIL"
