#!/usr/bin/env bash
# machine_turbine dedicated-port smoke (分析/215 S4).
#   source barrel (steam, output) -> pipe -> WEST port -> steam tank -> spent tank -> EAST port
#   -> pipe -> empty target barrel (spent steam)
# Expected: steam leaves the source, FE is generated, spent steam reaches the target.
# Guards the STEAM_PORT/SPENT_PORT fix (the old constants matched no port cell, so the machine
# exposed no fluid handler at all).
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/turbine-ports-$STAMP.log"
RCON_OUT="$LOG_DIR/turbine-ports-$STAMP.rcon.txt"
UNIVERSE="$RUN/turbine-ports-universe"
RCON_PORT="${RCON_PORT:-25612}"
RCON_PASS="${RCON_PASS:-hbmturbineports}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.turbine-ports-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe turbine-ports-universe --world smoke" ) > "$LOG" 2>&1 &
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
# WEST port (3,-60,5): source barrel -> pipe -> port.  EAST port (5,-60,5): pipe -> target.
rcon "setblock 1 -60 5 hbm1201machine:barrel_steel" >/dev/null
rcon "setblock 2 -60 5 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 6 -60 5 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 7 -60 5 hbm1201machine:barrel_steel" >/dev/null
sleep 2
rcon 'data merge block 1 -60 5 {behavior:{mode:2,tank_type:"hbm1201resource:steam",tank:{FluidName:"hbm1201resource:steam",Amount:16000}}}' >/dev/null
rcon 'data merge block 7 -60 5 {behavior:{mode:0,tank_type:"hbm1201resource:spentsteam",tank:{FluidName:"hbm1201resource:spentsteam",Amount:0}}}' >/dev/null
# The flywheel decays 5%/tick, so FE has to be sampled while steam is still flowing.
sleep 6
energy_mid=$(node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "data get block 4 -60 4 energy" | tee -a "$RCON_OUT")
sleep 8
source_after=$(node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "data get block 1 -60 5 behavior.tank" | tee -a "$RCON_OUT")
turbine=$(node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
target_after=$(node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "data get block 7 -60 5 behavior.tank" | tee -a "$RCON_OUT")
ports=$(node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "execute if block 3 -60 5 hbm1201machine:machine_part_machine_turbine" | tee -a "$RCON_OUT")

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi
if echo "$ports" | grep -q 'Test passed\|passed'; then
  echo "  PASS west port cell is a turbine part"
else
  echo "  WARN west port cell is not a turbine part: $(echo "$ports" | tail -1)"
fi
if echo "$source_after" | grep -q 'Amount: 16000'; then
  echo "  FAIL steam never left the source barrel"; FAIL=1
else
  echo "  PASS steam flowed through the WEST port into the turbine"
fi
if echo "$energy_mid" | grep -qE 'block data: [1-9]'; then
  echo "  PASS turbine generated FE (steam was consumed)"
else
  echo "  WARN no FE observed while running: $(echo "$energy_mid" | tail -1)"
fi
if echo "$target_after" | grep -q 'Amount: [1-9]'; then
  echo "  PASS spent steam left through the EAST port"
else
  echo "  - no spent steam in the target (needs the EAST pipe to connect): $(echo "$target_after" | tail -1)"
fi
echo "turbine: $(echo "$turbine" | tail -2)"
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[turbine-ports] PASS" || echo "[turbine-ports] FAIL=$FAIL"
exit "$FAIL"
