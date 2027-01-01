#!/usr/bin/env bash
# conveyor infrastructure: classic belt + EntityMovingItem movement.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/conveyor-$STAMP.log"
RCON_OUT="$LOG_DIR/conveyor-$STAMP.rcon.txt"
UNIVERSE="$RUN/conveyor-universe"
RCON_PORT="${RCON_PORT:-25629}"
RCON_PASS="${RCON_PASS:-hbmconveyor}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.conveyor-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe conveyor-universe --world smoke" ) > "$LOG" 2>&1 &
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
for x in 4 5 6 7 8 9 10 11 12; do
  rcon "setblock $x -60 4 hbm1201machine:conveyor[facing=east]" >/dev/null
done
sleep 1

rcon 'summon hbm1201machine:moving_item 4.5 -59.75 4.5 {Item:{id:"minecraft:iron_ingot",Count:1b}}' >/dev/null
sleep 1
POS="$(get "data get entity @e[type=hbm1201machine:moving_item,limit=1] Pos" | tee -a "$RCON_OUT")"
if echo "$POS" | grep -Eq '\[[5-9]\.[0-9]+d,'; then
  echo "  PASS conveyor: moving item travelled east"
else
  echo "  FAIL conveyor: moving item did not travel: $POS"; FAIL=$((FAIL+1))
fi

# A dropped item inside a belt block becomes a moving item.
rcon 'summon minecraft:item 4.5 -58.0 4.5 {Age:100s,PickupDelay:0s,Item:{id:"minecraft:iron_ingot",Count:1b}}' >/dev/null
sleep 2
COUNT="$(rcon "execute if entity @e[type=hbm1201machine:moving_item]")"
if echo "$COUNT" | grep -q 'Test passed'; then
  echo "  PASS conveyor: dropped item converted to a moving item"
else
  echo "  FAIL conveyor: dropped item was not converted"; FAIL=$((FAIL+1))
fi

echo "===== conveyor smoke: $FAIL failure(s) ====="
exit $FAIL
