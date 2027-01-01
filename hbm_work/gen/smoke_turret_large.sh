#!/usr/bin/env bash
# Regression for the 4x4 turret part crash (crash-2026-12-05_18.32.02-client):
# TurretLargeCoreBlock.setPlacedBy writes dx/dz=0 for the core's own row/column.
# Before the fix the 1..3 IntegerProperty rejected 0 and the client crashed.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/turret-large-$STAMP.log"
RCON_OUT="$LOG_DIR/turret-large-$STAMP.rcon.txt"
UNIVERSE="$RUN/turret-large-universe"
RCON_PORT="${RCON_PORT:-25791}"
RCON_PASS="${RCON_PASS:-hbmturretlarge}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.turret-large-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe turret-large-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

FAIL=0
state() {
  local x="$1" y="$2" z="$3" spec="$4"
  local out; out=$(rcon "setblock $x $y $z $spec replace")
  if echo "$out" | grep -q 'Changed the block'; then
    echo "  PASS $spec"
  else
    echo "  FAIL $spec: $out"; FAIL=1
  fi
}
checkBlock() {
  local x="$1" y="$2" z="$3" spec="$4"
  local out; out=$(rcon "execute if block $x $y $z $spec run time set 1000")
  if echo "$out" | grep -q 'Set the time'; then
    echo "  PASS placed $spec"
  else
    echo "  FAIL placed $spec: $out"; FAIL=1
  fi
}

# End-to-end: BlockItem.place -> setPlacedBy (the path that crashed the client).
rcon "fill 20 -60 4 23 -60 7 air replace" >/dev/null
place_out=$(rcon "hbm machine placeturret 20 -60 4")
if echo "$place_out" | grep -qE 'placeturret.*result=(SUCCESS|CONSUME)'; then
  echo "  PASS placeturret 20,-60,4"
else
  echo "  FAIL placeturret: $place_out"; FAIL=1
fi
checkBlock 21 -60 4 "hbm1201machine:turret_part_large[dx=1,dz=0]"
checkBlock 20 -60 5 "hbm1201machine:turret_part_large[dx=0,dz=1]"
checkBlock 23 -60 7 "hbm1201machine:turret_part_large[dx=3,dz=3]"

# Core and the four cells that need dx=0 or dz=0 (the old range rejected these).
state 4 -60 4 "hbm1201machine:turret_arty[facing=north]"
state 5 -60 4 "hbm1201machine:turret_part_large[facing=north,dx=1,dz=0]"
state 4 -60 5 "hbm1201machine:turret_part_large[facing=north,dx=0,dz=1]"
state 7 -60 4 "hbm1201machine:turret_part_large[facing=north,dx=3,dz=0]"
state 4 -60 7 "hbm1201machine:turret_part_large[facing=north,dx=0,dz=3]"
state 7 -60 7 "hbm1201machine:turret_part_large[facing=north,dx=3,dz=3]"
state 8 -60 8 "hbm1201machine:turret_part_large[facing=south,dx=0,dz=0]"
state 8 -60 9 "hbm1201machine:turret_himars[facing=east]"

if grep -qE 'Exception ticking|IllegalArgumentException|Cannot set property|NoClassDefFoundError' "$LOG"; then
  echo "  FAIL server exceptions"; grep -E 'Exception ticking|IllegalArgumentException|Cannot set property|NoClassDefFoundError' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[turret-large] PASS" || echo "[turret-large] FAIL"
exit "$FAIL"
