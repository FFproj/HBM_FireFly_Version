#!/usr/bin/env bash
# Fracking tower smoke (采矿/石油批次, 分析/235).
#   A: ore_oil + fracksol -> oil/gas up, fracksol consumed
#   B: no fracksol -> indicator 3, no oil
#   C: static checks (behaviour, slice model, registration/FGUI)
#   D: no server exceptions
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/fracking-$STAMP.log"
RCON_OUT="$LOG_DIR/fracking-$STAMP.rcon.txt"
UNIVERSE="$RUN/fracking-universe"
RCON_PORT="${RCON_PORT:-25624}"
RCON_PASS="${RCON_PASS:-hbmfracking}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

FAIL=0
A="$MACH/src/main/resources/assets/hbm1201machine"
SRC="$MACH/src/main/java/org/ffp/hbm1201machine"
for f in \
  "$SRC/common/machine/behavior/FrackingTowerBehavior.java" \
  "$SRC/common/menu/OilWellMenu.java" \
  "$SRC/client/screen/OilWellScreen.java" \
  "$A/models/block/machine_fracking_tower.json"; do
  if [ -f "$f" ]; then echo "  PASS $(basename "$f") present"; else echo "  FAIL missing $f"; FAIL=1; fi
done
grep -q "FrackingTowerBehavior.MACHINE" "$SRC/common/event/CommonSetupEvents.java" \
  && echo "  PASS behavior registered" || { echo "  FAIL behavior not registered"; FAIL=1; }
grep -q '"mode": "whole"' "$A/models/block/machine_fracking_tower.json" \
  && echo "  PASS block model uses the whole path" \
  || { echo "  FAIL block model is not whole mode"; FAIL=1; }
grep -q "fracksolAmount" "$SRC/common/menu/OilWellMenu.java" \
  && grep -q "fracksolAmount" "$SRC/client/screen/OilWellScreen.java" \
  && echo "  PASS third tank wired into the GUI" \
  || { echo "  FAIL third tank missing from the GUI"; FAIL=1; }

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.fracking-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe fracking-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -16 -16 48 16" >/dev/null

# A: deposit + 1,000 mB fracksol.
rcon "setblock 0 39 0 hbm1201resource:ore_oil" >/dev/null
rcon "setblock 0 40 0 hbm1201machine:machine_fracking_tower" >/dev/null
rcon 'data merge block 0 40 0 {energy:5000000,behavior:{fracksol:{FluidName:"hbm1201resource:fracksol",Amount:1000},fracksol_type:"hbm1201resource:fracksol"}}' >/dev/null

# B: deposit but no fracksol -> indicator 3.
rcon "setblock 12 39 0 hbm1201resource:ore_oil" >/dev/null
rcon "setblock 12 40 0 hbm1201machine:machine_fracking_tower" >/dev/null
rcon 'data merge block 12 40 0 {energy:5000000}' >/dev/null

sleep 12
oil=$(get "data get block 0 40 0 behavior.oil" | tee -a "$RCON_OUT")
gas=$(get "data get block 0 40 0 behavior.gas" | tee -a "$RCON_OUT")
fracksol=$(get "data get block 0 40 0 behavior.fracksol" | tee -a "$RCON_OUT")
ind_a=$(get "data get block 0 40 0 behavior.indicator" | tee -a "$RCON_OUT")
oil_b=$(get "data get block 12 40 0 behavior.oil" | tee -a "$RCON_OUT")
ind_b=$(get "data get block 12 40 0 behavior.indicator" | tee -a "$RCON_OUT")

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Couldn.t parse ingredient' "$LOG"; then
  echo "  FAIL server/recipe exceptions"
  grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Couldn.t parse ingredient' "$LOG" | head -5
  FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
if echo "$oil" | grep -qE 'Amount: [1-9][0-9]*'; then
  echo "  PASS deposit produced oil: $(echo "$oil" | tail -1)"
else
  echo "  FAIL no oil: $(echo "$oil" | tail -1) [indicator: $(echo "$ind_a" | tail -1)]"; FAIL=1
fi
if echo "$gas" | grep -qE 'Amount: [1-9][0-9]*'; then
  echo "  PASS deposit produced gas: $(echo "$gas" | tail -1)"
else
  echo "  FAIL no gas: $(echo "$gas" | tail -1)"; FAIL=1
fi
frac_amount=$(echo "$fracksol" | grep -oE 'Amount: [0-9]+' | head -1 | grep -oE '[0-9]+')
if [ -z "$frac_amount" ]; then
  echo "  PASS fracksol fully consumed"
elif [ "$frac_amount" -lt 1000 ]; then
  echo "  PASS fracksol consumed to $frac_amount mB"
else
  echo "  FAIL fracksol unchanged: $(echo "$fracksol" | tail -1)"; FAIL=1
fi
if echo "$ind_b" | grep -qE ': 3$'; then
  echo "  PASS no fracksol reports indicator 3"
else
  echo "  FAIL no-fracksol indicator: $(echo "$ind_b" | tail -1)"; FAIL=1
fi
if echo "$oil_b" | grep -q 'No such element\|Found no elements'; then
  echo "  PASS no-fracksol machine produced no oil"
else
  echo "  FAIL no-fracksol machine produced oil: $(echo "$oil_b" | tail -1)"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[fracking] PASS" || echo "[fracking] FAIL"
exit "$FAIL"
