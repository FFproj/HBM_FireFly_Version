#!/usr/bin/env bash
# Rusted silo pad smoke: 3x3 corner/plate cells, code+key+designator gate, one-shot launch,
# release-to-slot, radar command through a plate, and core-removal cleanup.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/launch-pad-rusted-$STAMP.log"
RCON_OUT="$LOG_DIR/launch-pad-rusted-$STAMP.rcon.txt"
UNIVERSE="$RUN/rusted-pad-universe"
RCON_PORT="${RCON_PORT:-25629}"
RCON_PASS="${RCON_PASS:-hbmrustedpad}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.rustedpad-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe rusted-pad-universe --world smoke" ) > "$LOG" 2>&1 &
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

rcon "fill 4 59 4 12 63 12 air" >/dev/null
rcon "setblock 8 60 8 hbm1201machine:launch_pad_rusted[facing=north]" >/dev/null
sleep 1

corners_ok=1
for c in "7 60 7" "9 60 7" "7 60 9" "9 60 9"; do
  get "execute if block $c hbm1201machine:launch_pad_rusted_corner" | grep -q 'Test passed' || corners_ok=0
done
plates_ok=1
for c in "8 60 7" "8 60 9" "7 60 8" "9 60 8"; do
  get "execute if block $c hbm1201machine:launch_pad_rusted_plate" | grep -q 'Test passed' || plates_ok=0
done
[ "$corners_ok" = 1 ] && echo "  PASS four corner columns" || { echo "  FAIL corner columns"; fail=$((fail+1)); }
[ "$plates_ok" = 1 ] && echo "  PASS four deck plates" || { echo "  FAIL deck plates"; fail=$((fail+1)); }

initial=$(get "hbm radar rustedpad probe 8 60 8" | tee -a "$RCON_OUT")
check "placed pad starts with a loaded missile" 'loaded=true' "$initial"
check "no code/key/designator blocks the launch" 'canLaunch=false' "$initial"

# Insert the code, key and a prepared designator.
rcon 'data merge block 8 60 8 {inventory:{Size:4,Items:[{Slot:1b,id:"hbm1201machine:launch_code",Count:1b},{Slot:2b,id:"hbm1201machine:launch_key",Count:1b},{Slot:3b,id:"hbm1201machine:designator",Count:1b,tag:{xCoord:100,zCoord:100}}]}}' >/dev/null
sleep 1
armed=$(get "hbm radar rustedpad probe 8 60 8" | tee -a "$RCON_OUT")
check "code and key are recognised" 'code=true key=true' "$armed"
check "armed pad reports launchable" 'canLaunch=true' "$armed"

rcon "setblock 8 60 6 minecraft:redstone_block" >/dev/null
sleep 2
launched=$(get "execute if entity @e[type=hbm1201machine:missile_prebuilt]" | tee -a "$RCON_OUT")
check "redstone rising edge fires the rusted pad" 'Test passed' "$launched"
fired=$(get "hbm radar rustedpad probe 8 60 8" | tee -a "$RCON_OUT")
check "launch clears the loaded missile" 'loaded=false' "$fired"
check "launch consumes the code but keeps the key" 'code=false key=true' "$fired"
rcon "setblock 8 60 6 air" >/dev/null

# Fresh pad: release the missile into the output slot.
rcon "kill @e[type=hbm1201machine:missile_prebuilt]" >/dev/null
rcon "setblock 8 60 8 minecraft:air" >/dev/null
sleep 1
rcon "setblock 8 60 8 hbm1201machine:launch_pad_rusted[facing=north]" >/dev/null
sleep 1
release=$(get "hbm radar rustedpad release 8 60 8" | tee -a "$RCON_OUT")
check "release ejects the missile" 'released=true' "$release"
released=$(get "hbm radar rustedpad probe 8 60 8" | tee -a "$RCON_OUT")
check "released pad is no longer loaded" 'loaded=false' "$released"
check "output slot holds the damaged missile" 'output=true' "$released"
release2=$(get "hbm radar rustedpad release 8 60 8" | tee -a "$RCON_OUT")
check "release refuses an occupied output" 'released=false' "$release2"

# Radar command through a deck plate.
rcon "setblock 8 60 8 minecraft:air" >/dev/null
sleep 1
rcon "setblock 8 60 8 hbm1201machine:launch_pad_rusted[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 8 60 8 {inventory:{Size:4,Items:[{Slot:1b,id:"hbm1201machine:launch_code",Count:1b},{Slot:2b,id:"hbm1201machine:launch_key",Count:1b},{Slot:3b,id:"hbm1201machine:designator",Count:1b,tag:{xCoord:100,zCoord:100}}]}}' >/dev/null
rcon "setblock 24 60 8 hbm1201machine:machine_radar[facing=south]" >/dev/null
rcon 'data merge block 24 60 8 {energy:100000}' >/dev/null
rcon "hbm radar linker 24 60 8 0 8 60 7" >/dev/null
rcon 'hbm radar spawnblip 24 60 8 "hbm1201machine:missile_generic"' >/dev/null
sleep 2
port_fire=$(get "hbm radar command 24 60 8 0" | tee -a "$RCON_OUT")
check "radar command through a deck plate launches" 'fired=true' "$port_fire"

# Removing the core clears the eight cells.
rcon "setblock 8 60 8 minecraft:air" >/dev/null
sleep 1
parts_left=0
for c in "7 60 7" "9 60 7" "7 60 9" "9 60 9" "8 60 7" "8 60 9" "7 60 8" "9 60 8"; do
  if get "execute if block $c hbm1201machine:launch_pad_rusted_corner" | grep -q 'Test passed'; then
    parts_left=$((parts_left+1))
  elif get "execute if block $c hbm1201machine:launch_pad_rusted_plate" | grep -q 'Test passed'; then
    parts_left=$((parts_left+1))
  fi
done
if [ "$parts_left" = 0 ]; then
  echo "  PASS core removal cleared the eight cells"
else
  echo "  FAIL $parts_left rusted-pad cell(s) survived core removal"; fail=$((fail+1))
fi

echo "===== launch pad rusted smoke: $fail failure(s) ====="
exit $fail
