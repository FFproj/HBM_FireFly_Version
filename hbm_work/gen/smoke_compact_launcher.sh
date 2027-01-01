#!/usr/bin/env bash
# Compact launcher smoke: 3x3 parts, capacities, designator/redstone launch, removal cleanup.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/compact-launcher-$STAMP.log"
RCON_OUT="$LOG_DIR/compact-launcher-$STAMP.rcon.txt"
UNIVERSE="$RUN/compact-launcher-universe"
RCON_PORT="${RCON_PORT:-25626}"
RCON_PASS="${RCON_PASS:-hbmcompact}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.compact-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe compact-launcher-universe --world smoke" ) > "$LOG" 2>&1 &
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

# Clean the 3x3 area, then place the core (onPlace installs 8 dummies).
rcon "fill 6 59 6 10 61 10 air" >/dev/null
rcon "fill 6 60 6 10 60 10 air" >/dev/null
rcon "setblock 8 60 8 hbm1201machine:compact_launcher" >/dev/null
sleep 1

corners_ok=1
for c in "7 60 7" "9 60 7" "7 60 9" "9 60 9"; do
  get "execute if block $c hbm1201machine:compact_launcher_port" | grep -q 'Test passed' || corners_ok=0
done
plates_ok=1
for c in "8 60 7" "8 60 9" "7 60 8" "9 60 8"; do
  get "execute if block $c hbm1201machine:compact_launcher_plate" | grep -q 'Test passed' || plates_ok=0
done
[ "$corners_ok" = 1 ] && echo "  PASS four corner ports" || { echo "  FAIL corner ports"; fail=$((fail+1)); }
[ "$plates_ok" = 1 ] && echo "  PASS four edge plates" || { echo "  FAIL edge plates"; fail=$((fail+1)); }

# Load missile + designator + energy, then redstone on a ring cell.
rcon 'data merge block 8 60 8 {energy:100000}' >/dev/null
rcon 'data merge block 8 60 8 {inventory:{Size:8,Items:[{Slot:0b,id:"hbm1201machine:missile_test",Count:1b},{Slot:1b,id:"hbm1201machine:designator",Count:1b,tag:{xCoord:100,zCoord:100}}]}}' >/dev/null
rcon "setblock 8 60 6 minecraft:redstone_block" >/dev/null
sleep 1
rcon "hbm radar compact probe 8 60 8" >/dev/null
sleep 2
launched=$(get "execute if entity @e[type=hbm1201machine:missile_prebuilt]" | tee -a "$RCON_OUT")
check "redstone on the 3x3 ring launches" 'Test passed' "$launched"
energy=$(get "data get block 8 60 8 energy" | tee -a "$RCON_OUT")
check "launch drains 75k FE (energy 25000)" '25000' "$energy"
inv=$(get "data get block 8 60 8 inventory" | tee -a "$RCON_OUT")
if echo "$inv" | grep -q 'missile_test'; then
  echo "  FAIL missile slot was not consumed: $inv"; fail=$((fail+1))
else
  echo "  PASS missile slot consumed"
fi

# Solid cap: 24750 + 250 = 25000, then no further increase.
rcon 'data merge block 8 60 8 {solid:24750,inventory:{Size:8,Items:[{Slot:4b,id:"hbm1201machine:rocket_fuel",Count:2b}]}}' >/dev/null
sleep 2
solid=$(get "data get block 8 60 8 solid" | tee -a "$RCON_OUT")
check "solid fuel caps at 25000" '25000' "$solid"
rcon 'data merge block 8 60 8 {solid:25000,inventory:{Size:8,Items:[{Slot:4b,id:"hbm1201machine:rocket_fuel",Count:1b}]}}' >/dev/null
sleep 2
solid2=$(get "data get block 8 60 8 solid" | tee -a "$RCON_OUT")
check "no solid loading above the cap" '25000' "$solid2"
cap_inv=$(get "data get block 8 60 8 inventory" | tee -a "$RCON_OUT")
check "over-cap solid item is left in the slot" 'rocket_fuel' "$cap_inv"

# Removing the core removes all eight dummies.
rcon "setblock 8 60 8 air" >/dev/null
sleep 1
parts_left=0
for c in "7 60 7" "9 60 7" "7 60 9" "9 60 9" "8 60 7" "8 60 9" "7 60 8" "9 60 8"; do
  if get "execute if block $c hbm1201machine:compact_launcher_port" | grep -q 'Test passed'; then
    parts_left=$((parts_left+1))
  elif get "execute if block $c hbm1201machine:compact_launcher_plate" | grep -q 'Test passed'; then
    parts_left=$((parts_left+1))
  fi
done
if [ "$parts_left" = 0 ]; then
  echo "  PASS core removal cleared all eight dummies"
else
  echo "  FAIL $parts_left dummy block(s) survived core removal"; fail=$((fail+1))
fi

drops=$(get 'execute if entity @e[type=minecraft:item,nbt={Item:{id:"hbm1201machine:rocket_fuel"}}]' | tee -a "$RCON_OUT")
check "core removal drops the inventory" 'Test passed' "$drops"

# Radar command through a corner port: the part BE forwards to the core.
rcon "setblock 8 60 6 air" >/dev/null
rcon "setblock 8 60 8 hbm1201machine:compact_launcher" >/dev/null
rcon 'data merge block 8 60 8 {energy:100000,inventory:{Size:8,Items:[{Slot:0b,id:"hbm1201machine:missile_test",Count:1b}]}}' >/dev/null
rcon "setblock 24 60 8 hbm1201machine:machine_radar[facing=south]" >/dev/null
rcon 'data merge block 24 60 8 {energy:100000}' >/dev/null
rcon "hbm radar linker 24 60 8 0 7 60 7" >/dev/null
rcon 'hbm radar spawnblip 24 60 8 "hbm1201machine:missile_generic"' >/dev/null
sleep 2
radar_fire=$(get "hbm radar command 24 60 8 0" | tee -a "$RCON_OUT")
check "radar command through a corner port launches" 'fired=true' "$radar_fire"

# Edge plate link: linker clicked on a non-port cell must still reach the core.
rcon "kill @e[type=hbm1201machine:missile_prebuilt]" >/dev/null
rcon 'data merge block 8 60 8 {energy:100000,inventory:{Size:8,Items:[{Slot:0b,id:"hbm1201machine:missile_test",Count:1b}]}}' >/dev/null
rcon 'data merge block 24 60 8 {energy:100000}' >/dev/null
rcon "hbm radar linker 24 60 8 1 8 60 7" >/dev/null
rcon 'hbm radar spawnblip 24 60 8 "hbm1201machine:missile_generic"' >/dev/null
sleep 2
plate_fire=$(get "hbm radar command 24 60 8 1" | tee -a "$RCON_OUT")
check "radar command through an edge plate launches" 'fired=true' "$plate_fire"

echo "===== compact launcher smoke: $fail failure(s) ====="
exit $fail
