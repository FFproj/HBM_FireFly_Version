#!/usr/bin/env bash
# P1d annihilator (分析/794).
#   A: 5 dirt in the trash + 1 dirt in the monitor -> monitor shows 5, tank water voided
#   B: same item in a different pool ("Test") -> independent counter
#   C: payout-request slot consumes 2 dirt and counts them
#   D: menu exposes monitor/tank data slots
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/annihilator-$STAMP.log"
RCON_OUT="$LOG_DIR/annihilator-$STAMP.rcon.txt"
UNIVERSE="$RUN/annihilator-universe"
RCON_PORT="${RCON_PORT:-25666}"
RCON_PASS="${RCON_PASS:-hbmannihilator}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.annihilator-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe annihilator-universe --world smoke" ) > "$LOG" 2>&1 &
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

rcon "setblock 4 -60 4 hbm1201machine:machine_annihilator[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{pool:"Recycling",inventory:{Size:11,Items:[{Slot:0b,id:"minecraft:dirt",Count:5b},{Slot:8b,id:"minecraft:dirt",Count:1b}]},tank_type:"minecraft:water",tank:{FluidName:"minecraft:water",Amount:1000}}}' >/dev/null

rcon "setblock 24 -60 4 hbm1201machine:machine_annihilator[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {behavior:{pool:"Test",inventory:{Size:11,Items:[{Slot:0b,id:"minecraft:dirt",Count:3b},{Slot:8b,id:"minecraft:dirt",Count:1b}]}}}' >/dev/null

rcon "setblock 44 -60 4 hbm1201machine:machine_annihilator[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 44 -60 4 {behavior:{pool:"Request",inventory:{Size:11,Items:[{Slot:8b,id:"minecraft:dirt",Count:1b},{Slot:9b,id:"minecraft:dirt",Count:2b}]}}}' >/dev/null

sleep 5
be_a=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
be_b=$(get "data get block 24 -60 4 behavior" | tee -a "$RCON_OUT")
be_c=$(get "data get block 44 -60 4 behavior" | tee -a "$RCON_OUT")
menu_a=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")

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
if echo "$be_a" | grep -q 'monitor: 5L' && ! echo "$be_a" | grep -q 'Amount: 1000'; then
  echo "  PASS trash counted and the water tank was voided"
else
  echo "  FAIL recycling pool: $(echo "$be_a" | tail -4)"; FAIL=1
fi
if echo "$be_b" | grep -q 'pool: "Test"' && echo "$be_b" | grep -q 'monitor: 3L'; then
  echo "  PASS separate pool counted independently"
else
  echo "  FAIL test pool: $(echo "$be_b" | tail -4)"; FAIL=1
fi
if echo "$be_c" | grep -q 'monitor: 2L' && ! echo "$be_c" | grep -q 'Slot: 9'; then
  echo "  PASS payout request consumed and counted"
else
  echo "  FAIL request slot: $(echo "$be_c" | tail -4)"; FAIL=1
fi
menu_a_data=$(echo "$menu_a" | grep -oE 'data=5:[0-9,-]+' | head -1)
if echo "$menu_a" | grep -q 'custom menu AnnihilatorMenu' && [ -n "$menu_a_data" ]; then
  echo "  PASS annihilator menu uses MenuDataBuilder ($menu_a_data)"
else
  echo "  FAIL annihilator menu probe: $menu_a"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[annihilator] PASS" || echo "[annihilator] FAIL"
exit "$FAIL"
