#!/usr/bin/env bash
# Per-port (offset, face) runtime override smoke (分析/243 P2b-3, N1).
#
# machine_turbine at 4,-60,4 (facing south):
#   WEST port cell  (3,-60,5, offset -1,0,1) <- pipe 2,-60,5 <- steam barrel 1,-60,5
#   EAST port cell  (5,-60,5, offset  1,0,1) -> pipe 6,-60,5 -> spent-steam barrel 7,-60,5
#   POWER port cell (4,-60,6, offset  0,0,2) -> cable 4,-60,7 (north arm)
#
# Phase 1: faceSettings WEST=NONE, SOUTH(power)=NONE
#   -> WEST pipe arm drops, cable arm drops, EAST port keeps its arm, no steam moves.
# Phase 2: same keys = BOTH
#   -> arms return, steam flows WEST->turbine->EAST (other port unaffected all along).
# Phase 3: remove faceSettings, old portSettings role=UNSPECIFIED (OFF)
#   -> WEST pipe stays disconnected: legacy per-port OFF still wins after the face override.
#
#   bash hbm_work/gen/smoke_port_face_override.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n1"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/port-face-$STAMP.log"
RCON_OUT="$LOG_DIR/port-face-$STAMP.rcon.txt"
UNIVERSE="$RUN/port-face-universe"
RCON_PORT="${RCON_PORT:-25615}"
RCON_PASS="${RCON_PASS:-hbmportface}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.port-face-bak"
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
rcon_raw() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*"; }
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe port-face-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 10 10" >/dev/null
rcon "setblock 4 -60 4 hbm1201machine:machine_turbine[facing=south]" >/dev/null
sleep 3
rcon "setblock 1 -60 5 hbm1201machine:barrel_steel" >/dev/null
rcon "setblock 2 -60 5 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 6 -60 5 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 7 -60 5 hbm1201machine:barrel_steel" >/dev/null
rcon "setblock 4 -60 7 hbm1201machine:cable" >/dev/null
sleep 2
rcon 'data merge block 7 -60 5 {behavior:{mode:0,tank_type:"hbm1201resource:spentsteam",tank:{FluidName:"hbm1201resource:spentsteam",Amount:0}}}' >/dev/null

# pipe arm: does the pipe at $1 expose the $2 arm? (probe with an unrelated block)
arm() {
  rcon_raw "setblock 0 -60 0 minecraft:air" >/dev/null
  local reply
  reply="$(rcon_raw "execute if block $1 hbm1201machine:fluid_pipe[$2] run setblock 0 -60 0 minecraft:stone")"
  echo "$reply" | grep -q 'Changed the block' && echo 1 || echo 0
}
cable_arm() { # cable at 4,-60,7: does it have the given arm?
  rcon_raw "setblock 0 -60 0 minecraft:air" >/dev/null
  local reply
  reply="$(rcon_raw "execute if block 4 -60 7 hbm1201machine:cable[$1] run setblock 0 -60 0 minecraft:stone")"
  echo "$reply" | grep -q 'Changed the block' && echo 1 || echo 0
}

# --- Phase 1: face overrides off ------------------------------------------------
rcon 'data merge block 4 -60 4 {faceSettings:{"-1,0,1|west":{fluid:"NONE"},"0,0,2|south":{energy:"NONE"}}}' >/dev/null
sleep 2
rcon 'data merge block 1 -60 5 {behavior:{mode:2,tank_type:"hbm1201resource:steam",tank:{FluidName:"hbm1201resource:steam",Amount:16000}}}' >/dev/null
sleep 8

WEST_1="$(arm "2 -60 5" "east=false")"
EAST_1="$(arm "6 -60 5" "west=true")"
CABLE_1="$(cable_arm north=false)"
SOURCE_1="$(get "data get block 1 -60 5 behavior.tank" | tee -a "$RCON_OUT")"
STORED_1="$(get 'data get block 4 -60 4 faceSettings' | tee -a "$RCON_OUT")"

# --- Phase 2: face overrides back to BOTH --------------------------------------
rcon 'data merge block 4 -60 4 {faceSettings:{"-1,0,1|west":{fluid:"BOTH"},"0,0,2|south":{energy:"BOTH"}}}' >/dev/null
sleep 2
WEST_2="$(arm "2 -60 5" "east=true")"
EAST_2="$(arm "6 -60 5" "west=true")"
CABLE_2="$(cable_arm north=true)"
sleep 10
SOURCE_2="$(get "data get block 1 -60 5 behavior.tank" | tee -a "$RCON_OUT")"
TARGET_2="$(get "data get block 7 -60 5 behavior.tank" | tee -a "$RCON_OUT")"

# --- Phase 3: remove the face keys; the legacy portSettings OFF must rule ------
rcon 'data merge block 4 -60 4 {portSettings:{"-1,0,1":{role:"UNSPECIFIED"}}}' >/dev/null
rcon 'data remove block 4 -60 4 faceSettings' >/dev/null
sleep 2
WEST_3="$(arm "2 -60 5" "east=false")"
CABLE_3="$(cable_arm north=true)"
# The tank unbound its type when it emptied, so restore type + fluid together.
rcon 'data merge block 1 -60 5 {behavior:{tank_type:"hbm1201resource:steam",tank:{FluidName:"hbm1201resource:steam",Amount:16000}}}' >/dev/null
sleep 8
SOURCE_3="$(get "data get block 1 -60 5 behavior.tank" | tee -a "$RCON_OUT")"

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
check() { local n="$1" ok="$2"; if [ "$ok" = "1" ]; then echo "  PASS  $n"; else echo "  FAIL  $n"; FAIL=$((FAIL + 1)); fi; }
if grep -qE 'Exception ticking|VerifyError|NoClassDefFoundError|Invalid packet' "$LOG"; then
  echo "  FAIL  no server exceptions"
  grep -E 'Exception ticking|VerifyError|NoClassDefFoundError|Invalid packet' "$LOG" | head -5
  FAIL=$((FAIL + 1))
else
  echo "  PASS  no server exceptions"
fi
check "faceSettings stored on the block entity" "$(echo "$STORED_1" | grep -q 'NONE' && echo 1 || echo 0)"
check "WEST face NONE disconnects the WEST pipe" "$WEST_1"
check "WEST face NONE keeps the EAST port pipe connected" "$EAST_1"
check "SOUTH face NONE disconnects the cable" "$CABLE_1"
check "WEST face NONE stops steam delivery" "$(echo "$SOURCE_1" | grep -q 'Amount: 16000' && echo 1 || echo 0)"
check "WEST face BOTH reconnects the pipe" "$WEST_2"
check "SOUTH face BOTH reconnects the cable" "$CABLE_2"
check "steam flows again after the face override" "$(! echo "$SOURCE_2" | grep -q 'Amount: 16000' && echo 1 || echo 0)"
check "spent steam still leaves through the EAST port" "$(echo "$TARGET_2" | grep -q 'Amount: [1-9]' && echo 1 || echo 0)"
check "legacy portSettings OFF still disconnects after the face keys are gone" "$WEST_3"
check "removing the energy face key restores the cable" "$CABLE_3"
check "legacy portSettings OFF still stops steam delivery" "$(echo "$SOURCE_3" | grep -q 'Amount: 16000' && echo 1 || echo 0)"
echo "log: $LOG"; echo "rcon: $RCON_OUT"
if [ "$FAIL" -eq 0 ]; then echo "[port-face] PASS"; exit 0; fi
echo "[port-face] FAIL=$FAIL"; exit 1
