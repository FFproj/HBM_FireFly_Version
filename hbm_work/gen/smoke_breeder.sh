#!/usr/bin/env bash
# P1j breeding reactor + rods (分析/800).
#   A: research reactor (4 passive plates + water) drives a breeder: rod_co -> rod_co60
#   B: breeder without adjacent flux keeps the rod unchanged
#   C: breeder menu exposes flux/progress
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/breeder-$STAMP.log"
RCON_OUT="$LOG_DIR/breeder-$STAMP.rcon.txt"
UNIVERSE="$RUN/breeder-universe"
RCON_PORT="${RCON_PORT:-25672}"
RCON_PASS="${RCON_PASS:-hbmbreeder}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.breeder-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe breeder-universe --world smoke" ) > "$LOG" 2>&1 &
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

# A: research reactor at (4,-60,5) with four passive plates, water on its sides.
rcon "setblock 4 -60 5 hbm1201machine:machine_reactor_small[facing=north]" >/dev/null
for y in -60 -59 -58; do
  for x in 3 5; do rcon "setblock $x $y 5 minecraft:water" >/dev/null; done
  for z in 4 6; do rcon "setblock 4 $y $z minecraft:water" >/dev/null; done
done
rcon "setblock 4 -57 5 minecraft:water" >/dev/null
rcon "setblock 4 -61 5 minecraft:water" >/dev/null
sleep 1
rcon 'data merge block 4 -60 5 {behavior:{level:1.0d,targetLevel:1.0d,heat:0,inventory:{Size:12,Items:[{Slot:0b,id:"hbm1201resource:plate_fuel_ra226be",Count:1b},{Slot:1b,id:"hbm1201resource:plate_fuel_ra226be",Count:1b},{Slot:2b,id:"hbm1201resource:plate_fuel_ra226be",Count:1b},{Slot:3b,id:"hbm1201resource:plate_fuel_ra226be",Count:1b}]}}}' >/dev/null

rcon "setblock 4 -60 4 hbm1201machine:machine_reactor_breeding[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{progress:0.0f,inventory:{Size:2,Items:[{Slot:0b,id:"hbm1201machine:rod_co",Count:1b}]}}}' >/dev/null

# B: breeder without a reactor nearby.
rcon "setblock 24 -60 4 hbm1201machine:machine_reactor_breeding[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {behavior:{progress:0.0f,inventory:{Size:2,Items:[{Slot:0b,id:"hbm1201machine:rod_co",Count:1b}]}}}' >/dev/null

sleep 22
be_a=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
be_b=$(get "data get block 24 -60 4 behavior" | tee -a "$RCON_OUT")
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
if echo "$be_a" | grep -q 'hbm1201machine:rod_co60' && ! echo "$be_a" | grep -q 'hbm1201machine:rod_co"'; then
  echo "  PASS cobalt rod bred into cobalt-60"
else
  echo "  FAIL breeder output: $(echo "$be_a" | tail -4)"; FAIL=1
fi
if echo "$be_b" | grep -q 'hbm1201machine:rod_co' && ! echo "$be_b" | grep -q 'rod_co60'; then
  echo "  PASS no flux left the rod unchanged"
else
  echo "  FAIL no-flux case: $(echo "$be_b" | tail -4)"; FAIL=1
fi
menu_a_data=$(echo "$menu_a" | grep -oE 'data=2:[0-9,-]+' | head -1)
if echo "$menu_a" | grep -q 'custom menu BreederMenu' && [ -n "$menu_a_data" ]; then
  echo "  PASS breeder menu uses MenuDataBuilder ($menu_a_data)"
else
  echo "  FAIL breeder menu probe: $menu_a"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[breeder] PASS" || echo "[breeder] FAIL"
exit "$FAIL"
