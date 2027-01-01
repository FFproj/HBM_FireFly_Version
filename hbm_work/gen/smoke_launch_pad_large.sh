#!/usr/bin/env bash
# Large 9x9 launch pad smoke: deck fill, erector/lift state machine, power gate, launch,
# radar command through a rim port, and core-removal cleanup.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/launch-pad-large-$STAMP.log"
RCON_OUT="$LOG_DIR/launch-pad-large-$STAMP.rcon.txt"
UNIVERSE="$RUN/large-pad-universe"
RCON_PORT="${RCON_PORT:-25628}"
RCON_PASS="${RCON_PASS:-hbmlargepad}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.largepad-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe large-pad-universe --world smoke" ) > "$LOG" 2>&1 &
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

rcon "fill 0 59 0 16 63 16 air" >/dev/null
rcon "setblock 8 60 8 hbm1201machine:launch_pad_large[facing=north]" >/dev/null
sleep 1

ports_ok=1
for c in "4 60 6" "4 60 10" "12 60 6" "12 60 10" "6 60 4" "10 60 4" "6 60 12" "10 60 12"; do
  get "execute if block $c hbm1201machine:launch_pad_large_port" | grep -q 'Test passed' || ports_ok=0
done
parts_ok=1
for c in "4 60 4" "8 60 4" "12 60 12" "8 60 12" "4 60 8" "12 60 8" "6 60 6"; do
  get "execute if block $c hbm1201machine:launch_pad_large_part" | grep -q 'Test passed' || parts_ok=0
done
[ "$ports_ok" = 1 ] && echo "  PASS eight rim ports" || { echo "  FAIL rim ports"; fail=$((fail+1)); }
[ "$parts_ok" = 1 ] && echo "  PASS eighty deck cells" || { echo "  FAIL deck cells"; fail=$((fail+1)); }

initial=$(get "hbm radar largepad probe 8 60 8" | tee -a "$RCON_OUT")
check "empty pad reports no missile" 'formFactor=-1 .*canLaunch=false|canLaunch=false .*formFactor=-1' "$initial"
check "empty pad keeps the erector parked" 'lift=1.0 erector=90.0' "$initial"

# STRONG (KEROSENE_PEROXIDE, cap 8000) + designator + full power.
rcon 'data merge block 8 60 8 {energy:100000,fuel_type:"hbm1201resource:kerosene",fuel_p:0,fuel:{FluidName:"hbm1201resource:kerosene",Amount:8000},oxidizer_type:"hbm1201resource:peroxide",oxidizer_p:0,oxidizer:{FluidName:"hbm1201resource:peroxide",Amount:8000},inventory:{Size:7,Items:[{Slot:0b,id:"hbm1201machine:missile_strong",Count:1b},{Slot:1b,id:"hbm1201machine:designator",Count:1b,tag:{xCoord:100,zCoord:100}}]}}' >/dev/null
sleep 2
started=$(get "hbm radar largepad probe 8 60 8" | tee -a "$RCON_OUT")
check "loading missile sets the STRONG rig" 'formFactor=3' "$started"
check "erector starts rotating" 'erector=[0-8][0-9]\.[0-9]|erector=9\.' "$started"

sleep 12
ready=$(get "hbm radar largepad probe 8 60 8" | tee -a "$RCON_OUT")
# Old cycle: arm folds down and the lift drops the missile, then both return to the parked
# pose while the missile stays deployed on the deck.
check "arm returns to the parked pose with the missile deployed" 'lift=1\.0 erector=90\.0 erected=true' "$ready"
check "pad reports erected and launchable" 'erected=true .*canLaunch=true|canLaunch=true .*erected=true' "$ready"
check "pad state is READY" 'state=2' "$ready"

# Rising edge outside the 9x9 deck; the pad must launch and start retracting.
rcon "setblock 8 60 3 minecraft:redstone_block" >/dev/null
sleep 2
launched=$(get "execute if entity @e[type=hbm1201machine:missile_prebuilt]" | tee -a "$RCON_OUT")
check "redstone rising edge launches the pad" 'Test passed' "$launched"
energy=$(get "data get block 8 60 8 energy" | tee -a "$RCON_OUT")
check "launch drains 75k FE" '25000' "$energy"
after=$(get "hbm radar largepad probe 8 60 8" | tee -a "$RCON_OUT")
check "launch clears the erected flag" 'erected=false' "$after"

# Remove the signal, wait for the arm to fold back to its rest pose.
rcon "setblock 8 60 3 air" >/dev/null
sleep 12
rest=$(get "hbm radar largepad probe 8 60 8" | tee -a "$RCON_OUT")
check "pad returns to the rest pose after launch" 'lift=1\.0 erector=90\.0' "$rest"
# With the slot empty the old pad clears readyToLoad; the next missile re-arms it.
check "empty slot clears ready-to-load" 'ready=false' "$rest"

# Radar command through a rim port [-4, -2].
rcon "kill @e[type=hbm1201machine:missile_prebuilt]" >/dev/null
rcon 'data merge block 8 60 8 {energy:100000,fuel:{FluidName:"hbm1201resource:kerosene",Amount:8000},oxidizer:{FluidName:"hbm1201resource:peroxide",Amount:8000},inventory:{Size:7,Items:[{Slot:0b,id:"hbm1201machine:missile_strong",Count:1b},{Slot:1b,id:"hbm1201machine:designator",Count:1b,tag:{xCoord:100,zCoord:100}}]}}' >/dev/null
sleep 12
rcon "setblock 24 60 8 hbm1201machine:machine_radar[facing=south]" >/dev/null
rcon 'data merge block 24 60 8 {energy:100000}' >/dev/null
rcon "hbm radar linker 24 60 8 0 4 60 6" >/dev/null
rcon 'hbm radar spawnblip 24 60 8 "hbm1201machine:missile_generic"' >/dev/null
sleep 2
port_fire=$(get "hbm radar command 24 60 8 0" | tee -a "$RCON_OUT")
check "radar command through a rim port launches" 'fired=true' "$port_fire"

# Below 75k FE the loading animation still runs; only the launch stays gated.
rcon "kill @e[type=hbm1201machine:missile_prebuilt]" >/dev/null
sleep 12
rcon 'data merge block 8 60 8 {energy:0,inventory:{Size:7,Items:[{Slot:0b,id:"hbm1201machine:missile_strong",Count:1b},{Slot:1b,id:"hbm1201machine:designator",Count:1b,tag:{xCoord:100,zCoord:100}}]}}' >/dev/null
sleep 3
unpowered=$(get "hbm radar largepad probe 8 60 8" | tee -a "$RCON_OUT")
check "loading animates below 75k FE" 'erector=[0-8][0-9]\.[0-9]|erector=9\.' "$unpowered"
check "power gate keeps the pad unlaunchable" 'canLaunch=false' "$unpowered"

# Removing the core clears all eighty deck cells.
rcon "setblock 8 60 8 minecraft:air" >/dev/null
sleep 1
parts_left=0
for c in "4 60 6" "12 60 10" "6 60 4" "10 60 12" "4 60 4" "8 60 4" "12 60 12" "8 60 12"; do
  if get "execute if block $c hbm1201machine:launch_pad_large_port" | grep -q 'Test passed'; then
    parts_left=$((parts_left+1))
  elif get "execute if block $c hbm1201machine:launch_pad_large_part" | grep -q 'Test passed'; then
    parts_left=$((parts_left+1))
  fi
done
if [ "$parts_left" = 0 ]; then
  echo "  PASS core removal cleared the deck"
else
  echo "  FAIL $parts_left large-pad cell(s) survived core removal"; fail=$((fail+1))
fi

echo "===== launch pad large smoke: $fail failure(s) ====="
exit $fail
