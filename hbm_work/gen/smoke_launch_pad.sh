#!/usr/bin/env bash
# Small launch pad smoke: 3x3 parts, loading delay, fuel/power, launch, removal cleanup.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/launch-pad-$STAMP.log"
RCON_OUT="$LOG_DIR/launch-pad-$STAMP.rcon.txt"
UNIVERSE="$RUN/launch-pad-universe"
RCON_PORT="${RCON_PORT:-25627}"
RCON_PASS="${RCON_PASS:-hbmlaunchpad}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.launchpad-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe launch-pad-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 32 32" >/dev/null

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }

rcon "fill 6 59 6 10 61 10 air" >/dev/null
rcon "setblock 8 60 8 hbm1201machine:launch_pad[facing=north]" >/dev/null
sleep 1

corners_ok=1
for c in "7 60 7" "9 60 7" "7 60 9" "9 60 9"; do
  get "execute if block $c hbm1201machine:launch_pad_port" | grep -q 'Test passed' || corners_ok=0
done
plates_ok=1
for c in "8 60 7" "8 60 9" "7 60 8" "9 60 8"; do
  get "execute if block $c hbm1201machine:launch_pad_plate" | grep -q 'Test passed' || plates_ok=0
done
[ "$corners_ok" = 1 ] && echo "  PASS four corner ports" || { echo "  FAIL corner ports"; fail=$((fail+1)); }
[ "$plates_ok" = 1 ] && echo "  PASS four edge plates" || { echo "  FAIL edge plates"; fail=$((fail+1)); }

# Load energy + kerosene/peroxide + missile_strong (KEROSENE_PEROXIDE, cap 8000) + designator.
rcon 'data merge block 8 60 8 {energy:100000,fuel_type:"hbm1201resource:kerosene",fuel_p:0,fuel:{FluidName:"hbm1201resource:kerosene",Amount:8000},oxidizer_type:"hbm1201resource:peroxide",oxidizer_p:0,oxidizer:{FluidName:"hbm1201resource:peroxide",Amount:8000},inventory:{Size:7,Items:[{Slot:0b,id:"hbm1201machine:missile_strong",Count:1b},{Slot:1b,id:"hbm1201machine:designator",Count:1b,tag:{xCoord:100,zCoord:100}}]}}' >/dev/null
initial=$(get "hbm radar pad probe 8 60 8" | tee -a "$RCON_OUT")
check "pad starts in the loading delay" 'state=1 .*canLaunch=false|canLaunch=false .*state=1' "$initial"
sleep 6
probe=$(get "hbm radar pad probe 8 60 8" | tee -a "$RCON_OUT")
check "pad reports launchable after the loading delay" 'canLaunch=true' "$probe"

rcon "setblock 8 60 6 minecraft:redstone_block" >/dev/null
sleep 3
launched=$(get "execute if entity @e[type=hbm1201machine:missile_prebuilt]" | tee -a "$RCON_OUT")
check "redstone rising edge launches the pad" 'Test passed' "$launched"
energy=$(get "data get block 8 60 8 energy" | tee -a "$RCON_OUT")
check "launch drains 75k FE" '25000' "$energy"
fuel_amount=$(get "data get block 8 60 8 fuel" | tee -a "$RCON_OUT")
check "fuel tank drained to zero" 'Found no elements' "$fuel_amount"
ox_amount=$(get "data get block 8 60 8 oxidizer" | tee -a "$RCON_OUT")
check "oxidizer tank drained to zero" 'Found no elements' "$ox_amount"
ox_type=$(get "data get block 8 60 8 oxidizer_type" | tee -a "$RCON_OUT")
check "tank keeps its type after draining" 'peroxide' "$ox_type"
inv=$(get "data get block 8 60 8 inventory" | tee -a "$RCON_OUT")
if echo "$inv" | grep -q 'missile_strong'; then
  echo "  FAIL missile slot was not consumed: $inv"; fail=$((fail+1))
else
  echo "  PASS missile slot consumed"
fi

# The held signal must not launch a second missile: only the rising edge fires.
rcon 'data merge block 8 60 8 {energy:100000,fuel:{FluidName:"hbm1201resource:kerosene",Amount:8000},oxidizer:{FluidName:"hbm1201resource:peroxide",Amount:8000},inventory:{Size:7,Items:[{Slot:0b,id:"hbm1201machine:missile_strong",Count:1b},{Slot:1b,id:"hbm1201machine:designator",Count:1b,tag:{xCoord:100,zCoord:100}}]}}' >/dev/null
sleep 6
held=$(get "data get block 8 60 8 inventory" | tee -a "$RCON_OUT")
check "held redstone does not re-launch" 'missile_strong' "$held"

# Radar command through a corner port, then through an edge plate.
rcon "setblock 24 60 8 hbm1201machine:machine_radar[facing=south]" >/dev/null
rcon 'data merge block 24 60 8 {energy:100000}' >/dev/null
rcon "hbm radar linker 24 60 8 0 7 60 7" >/dev/null
rcon 'hbm radar spawnblip 24 60 8 "hbm1201machine:missile_generic"' >/dev/null
sleep 2
port_fire=$(get "hbm radar command 24 60 8 0" | tee -a "$RCON_OUT")
check "radar command through a corner port launches" 'fired=true' "$port_fire"

rcon "kill @e[type=hbm1201machine:missile_prebuilt]" >/dev/null
rcon 'data merge block 8 60 8 {energy:100000,fuel:{FluidName:"hbm1201resource:kerosene",Amount:8000},oxidizer:{FluidName:"hbm1201resource:peroxide",Amount:8000},inventory:{Size:7,Items:[{Slot:0b,id:"hbm1201machine:missile_strong",Count:1b},{Slot:1b,id:"hbm1201machine:designator",Count:1b,tag:{xCoord:100,zCoord:100}}]}}' >/dev/null
sleep 6
rcon 'data merge block 24 60 8 {energy:100000}' >/dev/null
rcon "hbm radar linker 24 60 8 1 8 60 7" >/dev/null
rcon 'hbm radar spawnblip 24 60 8 "hbm1201machine:missile_generic"' >/dev/null
sleep 2
plate_fire=$(get "hbm radar command 24 60 8 1" | tee -a "$RCON_OUT")
check "radar command through an edge plate launches" 'fired=true' "$plate_fire"

# Breaking one edge plate must dismantle the whole pad (sliced-machine rule) and drop both
# the core item and the stored inventory.
rcon "hbm radar launcher breakpart 8 60 7" >/dev/null
sleep 1
parts_left=0
for c in "8 60 8" "7 60 7" "9 60 7" "7 60 9" "9 60 9" "8 60 7" "8 60 9" "7 60 8" "9 60 8"; do
  if get "execute if block $c hbm1201machine:launch_pad_port" | grep -q 'Test passed'; then
    parts_left=$((parts_left+1))
  elif get "execute if block $c hbm1201machine:launch_pad_plate" | grep -q 'Test passed'; then
    parts_left=$((parts_left+1))
  elif get "execute if block $c hbm1201machine:launch_pad" | grep -q 'Test passed'; then
    parts_left=$((parts_left+1))
  fi
done
if [ "$parts_left" = 0 ]; then
  echo "  PASS breaking a plate dismantled the whole pad"
else
  echo "  FAIL $parts_left launcher block(s) survived the part break"; fail=$((fail+1))
fi
drops=$(get 'execute if entity @e[type=minecraft:item,nbt={Item:{id:"hbm1201machine:designator"}}]' | tee -a "$RCON_OUT")
check "dismantle drops the inventory" 'Test passed' "$drops"
pad_drop=$(get 'execute if entity @e[type=minecraft:item,nbt={Item:{id:"hbm1201machine:launch_pad"}}]' | tee -a "$RCON_OUT")
check "dismantle drops the pad item once" 'Test passed' "$pad_drop"

echo "===== launch pad smoke: $fail failure(s) ====="
exit $fail
