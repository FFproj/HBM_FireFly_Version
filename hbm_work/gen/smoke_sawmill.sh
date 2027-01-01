#!/usr/bin/env bash
# Sawmill smoke (加工批次 2c, 分析/231).
#   A: log -> 6 planks (vanilla planks result x6/4), heat pulled from an electric heater below
#   B: planks -> 6 sticks
#   C: no blade -> input untouched, no progress
#   D: 3x2x3 slice parts are placed around the master
#   E: no server exceptions
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/sawmill-$STAMP.log"
RCON_OUT="$LOG_DIR/sawmill-$STAMP.rcon.txt"
UNIVERSE="$RUN/sawmill-universe"
RCON_PORT="${RCON_PORT:-25621}"
RCON_PASS="${RCON_PASS:-hbmsawmill}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

FAIL=0
A="$MACH/src/main/resources/assets/hbm1201machine"
SRC="$MACH/src/main/java/org/ffp/hbm1201machine"
for f in \
  "$SRC/common/machine/behavior/SawmillBehavior.java" \
  "$A/blockstates/machine_part_machine_sawmill.json" \
  "$A/models/block/machine_part_machine_sawmill.json" \
  "$A/models/item/machine_part_machine_sawmill.json"; do
  if [ -f "$f" ]; then echo "  PASS $(basename "$f") present"; else echo "  FAIL missing $f"; FAIL=1; fi
done
grep -q "put_machine_sawmill" "$SRC/common/init/SliceManifests.java" \
  && echo "  PASS slice manifest registered" || { echo "  FAIL slice manifest missing"; FAIL=1; }
grep -q "SawmillBehavior.MACHINE" "$SRC/common/event/CommonSetupEvents.java" \
  && echo "  PASS behavior registered" || { echo "  FAIL behavior not registered"; FAIL=1; }
grep -q "be.behavior().onUse" "$SRC/common/block/SlicedMachinePartBlock.java" \
  && echo "  PASS part cells delegate onUse to the master" \
  || { echo "  FAIL part cells do not delegate onUse"; FAIL=1; }
grep -q "interceptsPlacement" "$SRC/common/machine/behavior/SawmillBehavior.java" \
  && grep -q "interceptsPlacement" "$SRC/common/block/MachineBlock.java" \
  && grep -q "interceptsPlacement" "$SRC/common/block/SlicedMachinePartBlock.java" \
  && echo "  PASS block-item inputs are claimed before placement" \
  || { echo "  FAIL block-item inputs are not claimed"; FAIL=1; }
grep -q "StatusLineProvider" "$SRC/common/machine/behavior/SawmillBehavior.java" \
  && grep -q "StatusLines.progress" "$SRC/common/machine/behavior/SawmillBehavior.java" \
  && echo "  PASS sawmill exposes a progress status line" \
  || { echo "  FAIL sawmill status line missing"; FAIL=1; }

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.sawmill-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe sawmill-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 20 8" >/dev/null

# A: log -> planks on a sawmill heated by an electric heater below the master.
rcon "setblock 0 -61 0 hbm1201machine:heater_electric" >/dev/null
rcon 'data merge block 0 -61 0 {energy:1000000,behavior:{setting:10}}' >/dev/null
rcon "setblock 0 -60 0 hbm1201machine:machine_sawmill[facing=south]" >/dev/null
rcon 'data merge block 0 -60 0 {behavior:{inventory:{Size:3,Items:[{Slot:0b,id:"minecraft:oak_log",Count:1b}]}}}' >/dev/null

# B: planks -> sticks.
rcon "setblock 5 -61 0 hbm1201machine:heater_electric" >/dev/null
rcon 'data merge block 5 -61 0 {energy:1000000,behavior:{setting:10}}' >/dev/null
rcon "setblock 5 -60 0 hbm1201machine:machine_sawmill[facing=south]" >/dev/null
rcon 'data merge block 5 -60 0 {behavior:{inventory:{Size:3,Items:[{Slot:0b,id:"minecraft:oak_planks",Count:1b}]}}}' >/dev/null

# C: no blade -> input untouched.
rcon "setblock 10 -61 0 hbm1201machine:heater_electric" >/dev/null
rcon 'data merge block 10 -61 0 {energy:1000000,behavior:{setting:10}}' >/dev/null
rcon "setblock 10 -60 0 hbm1201machine:machine_sawmill[facing=south]" >/dev/null
rcon 'data merge block 10 -60 0 {behavior:{hasBlade:false,inventory:{Size:3,Items:[{Slot:0b,id:"minecraft:oak_log",Count:1b}]}}}' >/dev/null

sleep 10
a_inv=$(get "data get block 0 -60 0 behavior.inventory" | tee -a "$RCON_OUT")
b_inv=$(get "data get block 5 -60 0 behavior.inventory" | tee -a "$RCON_OUT")
c_inv=$(get "data get block 10 -60 0 behavior.inventory" | tee -a "$RCON_OUT")
c_blade=$(get "data get block 10 -60 0 behavior.hasBlade" | tee -a "$RCON_OUT")
slice=$(rcon "execute if block 1 -60 0 hbm1201machine:machine_part_machine_sawmill run data get block 0 -60 0 behavior.progress" | tee -a "$RCON_OUT")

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
if echo "$a_inv" | grep -q 'Slot: 1, id: "minecraft:oak_planks", Count: 6b'; then
  echo "  PASS log milled into six planks"
else
  echo "  FAIL log -> planks: $(echo "$a_inv" | tail -1)"; FAIL=1
fi
if echo "$b_inv" | grep -q 'Slot: 1, id: "minecraft:stick", Count: 6b'; then
  echo "  PASS planks milled into six sticks"
else
  echo "  FAIL planks -> sticks: $(echo "$b_inv" | tail -1)"; FAIL=1
fi
if echo "$c_inv" | grep -qE 'Slot: 0, id: "minecraft:oak_log", Count: 1b' && ! echo "$c_inv" | grep -q 'planks'; then
  echo "  PASS missing blade leaves the input untouched"
else
  echo "  FAIL missing blade: $(echo "$c_inv" | tail -1) [blade: $(echo "$c_blade" | tail -1)]"; FAIL=1
fi
if echo "$slice" | grep -qvE 'Test failed|No block was found'; then
  echo "  PASS 3x2x3 slice part present at 1,-60,0"
else
  echo "  FAIL slice part missing: $(echo "$slice" | tail -1)"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[sawmill] PASS" || echo "[sawmill] FAIL"
exit "$FAIL"
