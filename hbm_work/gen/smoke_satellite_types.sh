#!/usr/bin/env bash
# S4 satellite types + interface/designator support:
#   - all nine types registered with items and NBT round trip (debug selftest);
#   - debug launch + list for the eight new types;
#   - designator-style click/coord dispatch reaches the satellite hooks.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/sattypes-$STAMP.log"
RCON_OUT="$LOG_DIR/sattypes-$STAMP.rcon.txt"
UNIVERSE="$RUN/sattypes-universe"
RCON_PORT="${RCON_PORT:-25625}"
RCON_PASS="${RCON_PASS:-hbmsattypes}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.sattypes-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe sattypes-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 16 16" >/dev/null

FAIL=0
SELFTEST="$(get "hbm satellite debug selftest" | tee -a "$RCON_OUT")"
if echo "$SELFTEST" | grep -q '\[sattypes\] PASS tests='; then
  echo "  PASS types: registry/item/NBT/flags self-test"
else
  echo "  FAIL types: self-test failed: $SELFTEST"; FAIL=$((FAIL+1))
fi

declare -A TYPES=(
  [200]=mapper [201]=scanner [202]=radar [203]=laser
  [204]=resonator [205]=relay [206]=lunar_miner [207]=horizons
)
for freq in 200 201 202 203 204 205 206 207; do
  type="${TYPES[$freq]}"
  OUT="$(get "hbm satellite debug launch hbm1201machine:$type $freq" | tee -a "$RCON_OUT")"
  if echo "$OUT" | grep -q "launched hbm1201machine:$type freq=$freq"; then
    :
  else
    echo "  FAIL types: launch $type: $OUT"; FAIL=$((FAIL+1))
  fi
done
LIST="$(get "hbm satellite list" | tee -a "$RCON_OUT")"
for freq in 200 201 202 203 204 205 206 207; do
  type="${TYPES[$freq]}"
  if echo "$LIST" | grep -q "$freq - hbm1201machine:$type"; then
    echo "  PASS types: $type listed on $freq"
  else
    echo "  FAIL types: $type missing from list: $LIST"; FAIL=$((FAIL+1))
  fi
done

CLICK="$(get "hbm satellite debug click 203 0 0" | tee -a "$RCON_OUT")"
if echo "$CLICK" | grep -q 'click hbm1201machine:laser'; then
  echo "  PASS types: laser click hook reached"
else
  echo "  FAIL types: laser click failed: $CLICK"; FAIL=$((FAIL+1))
fi
COORD="$(get "hbm satellite debug coord 204 0 100 0" | tee -a "$RCON_OUT")"
if echo "$COORD" | grep -q 'coord hbm1201machine:resonator'; then
  echo "  PASS types: resonator coordinate hook reached"
else
  echo "  FAIL types: resonator coord failed: $COORD"; FAIL=$((FAIL+1))
fi

SETT="$(get "hbm satellite debug command 202 settarget 100 200" | tee -a "$RCON_OUT")"
GETT="$(get "hbm satellite debug command 202 gettarget" | tee -a "$RCON_OUT")"
if echo "$GETT" | grep -q "result='100;200'"; then
  echo "  PASS types: radar settarget/gettarget command path"
else
  echo "  FAIL types: radar target commands: $SETT / $GETT"; FAIL=$((FAIL+1))
fi

SURVEY="$(get "hbm satellite debug command 202 survey" | tee -a "$RCON_OUT")"
COUNT="$(get "hbm satellite debug command 202 count" | tee -a "$RCON_OUT")"
if echo "$COUNT" | grep -q "result='0'"; then
  echo "  PASS types: radar survey/count (no detectable entity in a fresh world)"
else
  echo "  FAIL types: radar survey/count: $SURVEY / $COUNT"; FAIL=$((FAIL+1))
fi

POS="$(get "hbm satellite debug command 202 getposition 1" | tee -a "$RCON_OUT")"
if echo "$POS" | grep -q "result=''"; then
  echo "  PASS types: radar out-of-range index returns empty result"
else
  echo "  FAIL types: radar out-of-range index: $POS"; FAIL=$((FAIL+1))
fi

rcon "setblock 8 60 8 hbm1201machine:machine_radar" >/dev/null
PROBE="$(get "hbm gui probe 8 60 8" | tee -a "$RCON_OUT")"
if echo "$PROBE" | grep -q "custom menu RadarMenu data="; then
  echo "  PASS types: radar menu probe (custom RadarMenu)"
else
  echo "  FAIL types: radar menu probe: $PROBE"; FAIL=$((FAIL+1))
fi

BTN="$(get "hbm gui button 8 60 8 0" | tee -a "$RCON_OUT")"
if echo "$BTN" | grep -q "handled=true"; then
  echo "  PASS types: radar toggle button handled"
else
  echo "  FAIL types: radar toggle button: $BTN"; FAIL=$((FAIL+1))
fi

MAPBTN="$(get "hbm gui button 8 60 8 5" | tee -a "$RCON_OUT")"
if echo "$MAPBTN" | grep -q "handled=true"; then
  echo "  PASS types: radar map toggle handled"
else
  echo "  FAIL types: radar map toggle: $MAPBTN"; FAIL=$((FAIL+1))
fi

CLEAR="$(get "hbm gui button 8 60 8 6" | tee -a "$RCON_OUT")"
if echo "$CLEAR" | grep -q "handled=true"; then
  echo "  PASS types: radar clear button handled"
else
  echo "  FAIL types: radar clear button: $CLEAR"; FAIL=$((FAIL+1))
fi

rcon 'data merge block 8 60 8 {energy:100000L}' >/dev/null
rcon "hbm radar jam 8 60 8 400" >/dev/null
sleep 2
JAM="$(get "hbm radar probe 8 60 8" | tee -a "$RCON_OUT")"
if echo "$JAM" | grep -q "jammed=true"; then
  echo "  PASS types: radar jam state (debug force)"
else
  echo "  FAIL types: radar jam state: $JAM"; FAIL=$((FAIL+1))
fi

rcon 'summon item 0 60 0 {Item:{id:"hbm1201machine:radar_linker",Count:1b}}' >/dev/null
LINKER="$(get 'data get entity @e[type=item,x=0,y=60,z=0,distance=..3,limit=1] Item.id' | tee -a "$RCON_OUT")"
if echo "$LINKER" | grep -q "hbm1201machine:radar_linker"; then
  echo "  PASS types: radar_linker item registered"
else
  echo "  FAIL types: radar_linker item: $LINKER"; FAIL=$((FAIL+1))
fi

# Satellite ground station (machine_satlink): block registers, the behaviour attaches and the
# station connects to an existing satellite on the merged frequency.
SETB="$(get "setblock 12 60 12 hbm1201machine:machine_satlink" | tee -a "$RCON_OUT")"
if echo "$SETB" | grep -qi "Changed the block"; then
  echo "  PASS satlink: block registered"
else
  echo "  FAIL satlink: setblock: $SETB"; FAIL=$((FAIL+1))
fi
rcon 'data merge block 12 60 12 {behavior:{freq:202,connected:0b,info:[]}}' >/dev/null
sleep 3
PROBE_SL="$(get 'hbm satellite debug satlink 12 60 12' | tee -a "$RCON_OUT")"
echo "  info: $PROBE_SL"
CONN="$(get 'data get block 12 60 12 behavior.connected' | tee -a "$RCON_OUT")"
if echo "$CONN" | grep -q "1b"; then
  echo "  PASS satlink: connects to the satellite on freq 202"
else
  echo "  FAIL satlink: connected flag: $CONN"; FAIL=$((FAIL+1))
fi
INFO="$(get 'data get block 12 60 12 behavior.info' | tee -a "$RCON_OUT")"
if echo "$INFO" | grep -q "translate"; then
  echo "  PASS satlink: info lines come from Satellite.info"
else
  echo "  FAIL satlink: info lines: $INFO"; FAIL=$((FAIL+1))
fi

echo "===== satellite types smoke: $FAIL failure(s) ====="
exit $FAIL
