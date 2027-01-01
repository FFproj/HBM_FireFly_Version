#!/usr/bin/env bash
# Pumpjack smoke (采矿/石油批次, 分析/233).
#   A: ore_oil below the master -> oil + gas in the tanks
#   B: plain stone below -> drilled into hbm1201resource:oil_pipe
#   C: static assets/registrations (GUI, descriptor, pre-split, behaviour)
#   D: no server exceptions
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/pumpjack-$STAMP.log"
RCON_OUT="$LOG_DIR/pumpjack-$STAMP.rcon.txt"
UNIVERSE="$RUN/pumpjack-universe"
RCON_PORT="${RCON_PORT:-25622}"
RCON_PASS="${RCON_PASS:-hbmpumpjack}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

FAIL=0
A="$MACH/src/main/resources/assets/hbm1201machine"
SRC="$MACH/src/main/java/org/ffp/hbm1201machine"
for f in \
  "$SRC/common/machine/behavior/OilDrillBehavior.java" \
  "$SRC/common/machine/behavior/PumpjackBehavior.java" \
  "$SRC/common/menu/OilWellMenu.java" \
  "$SRC/client/screen/OilWellScreen.java" \
  "$A/textures/gui/machine/gui_well.png" \
  "$A/render/machines/machine_pumpjack.json" \
  "$A/models/machines/static/machine_pumpjack.obj"; do
  if [ -f "$f" ]; then echo "  PASS $(basename "$f") present"; else echo "  FAIL missing $f"; FAIL=1; fi
done
for g in rotor head carriage; do
  f="$A/models/machines/animated/machine_pumpjack/$g.obj"
  if [ -f "$f" ]; then echo "  PASS animated group $g pre-split"; else echo "  FAIL missing $f"; FAIL=1; fi
done
grep -q "PumpjackBehavior.MACHINE" "$SRC/common/event/CommonSetupEvents.java" \
  && echo "  PASS behavior registered" || { echo "  FAIL behavior not registered"; FAIL=1; }
grep -q "ModMenus.OIL_WELL" "$SRC/client/ClientSetupEvents.java" \
  && echo "  PASS screen registered" || { echo "  FAIL screen not registered"; FAIL=1; }
grep -q "hasMenu()" "$SRC/common/machine/behavior/OilDrillBehavior.java" \
  && grep -q "createMenu(" "$SRC/common/machine/behavior/OilDrillBehavior.java" \
  && echo "  PASS behaviour opens the oil-well menu" \
  || { echo "  FAIL behaviour does not open a menu"; FAIL=1; }

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.pumpjack-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe pumpjack-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 24 8" >/dev/null

# A: oil deposit below the master (7x4x3 shell auto-placed).
rcon "setblock 0 39 0 hbm1201resource:ore_oil" >/dev/null
rcon "setblock 0 40 0 hbm1201machine:machine_pumpjack" >/dev/null
rcon 'data merge block 0 40 0 {energy:250000}' >/dev/null

# B: plain stone below the master -> drill pipe.
rcon "setblock 10 39 0 minecraft:stone" >/dev/null
rcon "setblock 10 40 0 hbm1201machine:machine_pumpjack" >/dev/null
rcon 'data merge block 10 40 0 {energy:250000}' >/dev/null

sleep 8
oil=$(get "data get block 0 40 0 behavior.oil" | tee -a "$RCON_OUT")
gas=$(get "data get block 0 40 0 behavior.gas" | tee -a "$RCON_OUT")
indicator=$(get "data get block 0 40 0 behavior.indicator" | tee -a "$RCON_OUT")
pipe=$(rcon "execute if block 10 39 0 hbm1201resource:oil_pipe run data get block 10 40 0 behavior.indicator" | tee -a "$RCON_OUT")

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
  echo "  FAIL no oil in the tank: $(echo "$oil" | tail -1) [indicator: $(echo "$indicator" | tail -1)]"; FAIL=1
fi
if echo "$gas" | grep -qE 'Amount: [1-9][0-9]*'; then
  echo "  PASS deposit produced gas: $(echo "$gas" | tail -1)"
else
  echo "  FAIL no gas in the tank: $(echo "$gas" | tail -1)"; FAIL=1
fi
if echo "$pipe" | grep -qvE 'Test failed|No block was found'; then
  echo "  PASS stone below was drilled into oil_pipe"
else
  echo "  FAIL no oil_pipe: $(echo "$pipe" | tail -1)"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[pumpjack] PASS" || echo "[pumpjack] FAIL"
exit "$FAIL"
