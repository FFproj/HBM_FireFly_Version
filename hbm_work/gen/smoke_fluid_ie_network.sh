#!/usr/bin/env bash
# IE-style direct fluid routing smoke (分析/211).
#   source barrel (output) -> 3 pipes -> full target barrel (input)
#   expected: no transfer while the target is full (pipes store nothing), source untouched;
#   after freeing the target, fluid flows directly source -> target.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/fluid-ie-$STAMP.log"
RCON_OUT="$LOG_DIR/fluid-ie-$STAMP.rcon.txt"
UNIVERSE="$RUN/fluid-ie-universe"
RCON_PORT="${RCON_PORT:-25608}"
RCON_PASS="${RCON_PASS:-hbmfluidie}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.fluid-ie-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe fluid-ie-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -4 -2 12 10" >/dev/null
rcon "setblock 0 -60 4 hbm1201machine:barrel_steel" >/dev/null
rcon "setblock 1 -60 4 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 2 -60 4 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 3 -60 4 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 4 -60 4 hbm1201machine:barrel_steel" >/dev/null
sleep 2
# Target full, source full: no room -> no transfer, and the pipes hold nothing.
rcon 'data merge block 4 -60 4 {behavior:{mode:0,tank_type:"minecraft:water",tank:{FluidName:"minecraft:water",Amount:16000}}}' >/dev/null
rcon 'data merge block 0 -60 4 {behavior:{mode:2,tank_type:"minecraft:water",tank:{FluidName:"minecraft:water",Amount:16000}}}' >/dev/null
sleep 6
pipe=$(node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "data get block 2 -60 4 Buffer" | tee -a "$RCON_OUT")
source_blocked=$(node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "data get block 0 -60 4 behavior.tank" | tee -a "$RCON_OUT")
# Free the target: direct routing should move source -> target.
rcon 'data merge block 4 -60 4 {behavior:{tank:{FluidName:"minecraft:water",Amount:0}}}' >/dev/null
sleep 10
source_after=$(node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "data get block 0 -60 4 behavior.tank" | tee -a "$RCON_OUT")
target_after=$(node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "data get block 4 -60 4 behavior.tank" | tee -a "$RCON_OUT")
# Break the middle pipe: the graph splits and flow must stop; replace it and flow resumes.
rcon "setblock 2 -60 4 minecraft:air" >/dev/null
sleep 4
source_split=$(node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "data get block 0 -60 4 behavior.tank" | tee -a "$RCON_OUT")
rcon "setblock 2 -60 4 hbm1201machine:fluid_pipe" >/dev/null
sleep 8
source_relinked=$(node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "data get block 0 -60 4 behavior.tank" | tee -a "$RCON_OUT")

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
if echo "$pipe" | grep -q 'Found no elements\|not a block entity'; then
  echo "  PASS pipes hold no fluid (no Buffer tag)"
else
  echo "  FAIL pipe still has a Buffer: $pipe"; FAIL=1
fi
if echo "$source_blocked" | grep -q 'Amount: 16000'; then
  echo "  PASS full target leaves the source untouched (no pipe backpressure storage)"
else
  echo "  FAIL source drained into a full network: $source_blocked"; FAIL=1
fi
if echo "$source_after" | grep -q 'Amount: 16000'; then
  echo "  FAIL source did not drain after freeing the target"; FAIL=1
else
  echo "  PASS source drained after freeing the target"
fi
if echo "$target_after" | grep -q 'Amount: [1-9]'; then
  echo "  PASS target received fluid directly"
else
  echo "  FAIL target stayed empty"; echo "$target_after" | head -2; FAIL=1
fi
if echo "$source_relinked" | grep -q 'Amount: 16000'; then
  echo "  FAIL source did not resume after reconnecting"; FAIL=1
else
  echo "  PASS source resumes after reconnecting"
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[fluid-ie] PASS" || echo "[fluid-ie] FAIL=$FAIL"
exit "$FAIL"
