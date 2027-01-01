#!/usr/bin/env bash
# Ashpit smoke (燃烧副产批次, 分析/237).
#   A: firebox burns coal above the ashpit -> ash_coal counter grows
#   B: a second burn crosses the 2000 threshold -> powder_ash_coal in slot 0
#   C: direct wood-ash seed -> powder_ash_wood
#   D: static checks + no server exceptions
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/ashpit-$STAMP.log"
RCON_OUT="$LOG_DIR/ashpit-$STAMP.rcon.txt"
UNIVERSE="$RUN/ashpit-universe"
RCON_PORT="${RCON_PORT:-25626}"
RCON_PASS="${RCON_PASS:-hbmasnpit}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

FAIL=0
A="$MACH/src/main/resources/assets/hbm1201machine"
SRC="$MACH/src/main/java/org/ffp/hbm1201machine"
for f in \
  "$SRC/common/machine/behavior/AshpitBehavior.java" \
  "$SRC/common/menu/AshpitMenu.java" \
  "$SRC/client/screen/AshpitScreen.java" \
  "$A/textures/gui/machine/gui_ashpit.png"; do
  if [ -f "$f" ]; then echo "  PASS $(basename "$f") present"; else echo "  FAIL missing $f"; FAIL=1; fi
done
grep -q "AshpitBehavior.MACHINE" "$SRC/common/event/CommonSetupEvents.java" \
  && echo "  PASS behavior registered" || { echo "  FAIL behavior not registered"; FAIL=1; }
grep -q "ModMenus.ASHPIT" "$SRC/client/ClientSetupEvents.java" \
  && echo "  PASS screen registered" || { echo "  FAIL screen not registered"; FAIL=1; }
grep -q "AshpitBehavior.addAshBelow" "$SRC/common/machine/behavior/HeaterFireboxBehavior.java" \
  && echo "  PASS firebox ash hook wired" || { echo "  FAIL firebox hook missing"; FAIL=1; }

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.ashpit-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe ashpit-universe --world smoke" ) > "$LOG" 2>&1 &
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

# A/B: ashpit below a firebox burning coal.
rcon "setblock 0 39 0 hbm1201machine:machine_ashpit" >/dev/null
rcon "setblock 0 40 0 hbm1201machine:heater_firebox" >/dev/null
rcon 'data merge block 0 40 0 {behavior:{inventory:{Size:2,Items:[{Slot:0b,id:"minecraft:coal",Count:2b}]}}}' >/dev/null

sleep 3
level1=$(get "data get block 0 39 0 behavior.ash_coal" | tee -a "$RCON_OUT")
fb_inv=$(get "data get block 0 40 0 behavior.inventory" | tee -a "$RCON_OUT")
fb_burn=$(get "data get block 0 40 0 behavior.burnTime" | tee -a "$RCON_OUT")
ash_all=$(get "data get block 0 39 0 behavior" | tee -a "$RCON_OUT")

# Force the firebox to finish the current fuel so it consumes the second coal.
rcon 'data merge block 0 40 0 {behavior:{burnTime:0}}' >/dev/null
sleep 3
level2=$(get "data get block 0 39 0 behavior.ash_coal" | tee -a "$RCON_OUT")
ash_inv=$(get "data get block 0 39 0 behavior.inventory" | tee -a "$RCON_OUT")

# C: direct wood-ash seed.
rcon "setblock 5 39 0 hbm1201machine:machine_ashpit" >/dev/null
rcon 'data merge block 5 39 0 {behavior:{ash_wood:2000}}' >/dev/null
sleep 3
wood_inv=$(get "data get block 5 39 0 behavior.inventory" | tee -a "$RCON_OUT")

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

if echo "$ash_all" | grep -q 'powder_ash_coal' || echo "$level1" | grep -qE ': [1-9][0-9]*';
then
  echo "  PASS first firebox burn produced coal ash"
else
  echo "  FAIL no coal ash after the first burn: $(echo "$ash_all" | tail -1)"; FAIL=1
fi
if echo "$ash_inv" | grep -qE 'powder_ash_coal", Count: [2-9]';
then
  echo "  PASS second burn produced another powder_ash_coal"
else
  echo "  FAIL second burn did not produce a second ash: $(echo "$ash_inv" | tail -1)"; FAIL=1
fi
if echo "$wood_inv" | grep -q 'hbm1201resource:powder_ash_wood'; then
  echo "  PASS wood-ash seed produced powder_ash_wood"
else
  echo "  FAIL no powder_ash_wood: $(echo "$wood_inv" | tail -1)"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[ashpit] PASS" || echo "[ashpit] FAIL"
exit "$FAIL"
