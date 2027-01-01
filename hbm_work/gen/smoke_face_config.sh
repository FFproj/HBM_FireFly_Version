#!/usr/bin/env bash
# Unified face-config menu smoke (分析/243 P3a / N2).
#
# Drives MachineFaceConfigMenu.applyClick through the dev-only
#   /hbm face click <master> <ox> <oy> <oz> <button>
# command (the exact code path of the GUI buttons), then verifies the persisted faceSettings
# and the pipe/cable joints. A separate /data merge assertion covers the NBT path.
#
# Port cell (machine_turbine WEST port, offset -1,0,1):
#   button 13 = WEST/FLUID cycle (INPUT -> OUT)  -> steam blocked
#   button 110 = RESET                            -> steam flows again
#   button 8  = NORTH/ENERGY                     -> rejected (static boundary)
# Power port (offset 0,0,2, SOUTH/ENERGY):
#   button 11 = SOUTH/ENERGY cycle (BOTH -> NONE) -> cable disconnects
#   button 110 = RESET                            -> cable reconnects
# Barrel (offset 0,0,0):
#   button 16 = EAST/FLUID cycle (INPUT -> OUT)   -> pipe stays connected
#   button 100 = ALL NONE                          -> both pipes disconnect
#   button 103 = ALL BOTH                          -> both pipes reconnect
#   button 110 = RESET                             -> overrides gone
#
#   bash hbm_work/gen/smoke_face_config.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n2"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/face-config-$STAMP.log"
RCON_OUT="$LOG_DIR/face-config-$STAMP.rcon.txt"
UNIVERSE="$RUN/face-config-universe"
RCON_PORT="${RCON_PORT:-25616}"
RCON_PASS="${RCON_PASS:-hbmfaceconfig}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.face-config-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe face-config-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -30 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -30 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 12 12" >/dev/null

# Turbine + drain circuit.
rcon "setblock 4 -60 4 hbm1201machine:machine_turbine[facing=south]" >/dev/null
sleep 3
rcon "setblock 1 -60 5 hbm1201machine:barrel_steel" >/dev/null
rcon "setblock 2 -60 5 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 6 -60 5 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 7 -60 5 hbm1201machine:barrel_steel" >/dev/null
rcon "setblock 4 -60 7 hbm1201machine:cable" >/dev/null
# Barrel used for the single-block menu path.
rcon "setblock 9 -60 4 hbm1201machine:barrel_steel" >/dev/null
rcon "setblock 10 -60 4 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 9 -60 5 hbm1201machine:fluid_pipe" >/dev/null
sleep 2
rcon 'data merge block 7 -60 5 {behavior:{mode:0,tank_type:"hbm1201resource:spentsteam",tank:{FluidName:"hbm1201resource:spentsteam",Amount:0}}}' >/dev/null

pipe_arm() {
  rcon_raw "setblock 0 -60 0 minecraft:air" >/dev/null
  local reply
  reply="$(rcon_raw "execute if block $1 hbm1201machine:fluid_pipe[$2] run setblock 0 -60 0 minecraft:stone")"
  echo "$reply" | grep -q 'Changed the block' && echo 1 || echo 0
}
cable_arm() {
  rcon_raw "setblock 0 -60 0 minecraft:air" >/dev/null
  local reply
  reply="$(rcon_raw "execute if block 4 -60 7 hbm1201machine:cable[$1] run setblock 0 -60 0 minecraft:stone")"
  echo "$reply" | grep -q 'Changed the block' && echo 1 || echo 0
}
click() { get "hbm face click $1" | tee -a "$RCON_OUT"; }

# --- A. port cell: WEST/FLUID OUT blocks, RESET restores -----------------------
CLICK_A="$(click "4 -60 4 -1 0 1 13")"
STORED_A="$(get 'data get block 4 -60 4 faceSettings' | tee -a "$RCON_OUT")"
rcon 'data merge block 1 -60 5 {behavior:{mode:2,tank_type:"hbm1201resource:steam",tank:{FluidName:"hbm1201resource:steam",Amount:16000}}}' >/dev/null
sleep 8
SOURCE_A="$(get "data get block 1 -60 5 behavior.tank" | tee -a "$RCON_OUT")"

CLICK_RESET="$(click "4 -60 4 -1 0 1 110")"
STORED_RESET="$(get 'data get block 4 -60 4 faceSettings' | tee -a "$RCON_OUT")"
sleep 8
SOURCE_B="$(get "data get block 1 -60 5 behavior.tank" | tee -a "$RCON_OUT")"
TARGET_B="$(get "data get block 7 -60 5 behavior.tank" | tee -a "$RCON_OUT")"

# --- B. static boundary is enforced -------------------------------------------
CLICK_BAD="$(click "4 -60 4 -1 0 1 8")"
STORED_BAD="$(get 'data get block 4 -60 4 faceSettings' | tee -a "$RCON_OUT")"

# --- C. energy port: SOUTH/ENERGY NONE drops the cable ------------------------
CLICK_C="$(click "4 -60 4 0 0 2 11")"
sleep 2
CABLE_OFF="$(cable_arm north=false)"
STORED_C="$(get 'data get block 4 -60 4 faceSettings' | tee -a "$RCON_OUT")"
CLICK_C_RESET="$(click "4 -60 4 0 0 2 110")"
sleep 2
CABLE_ON="$(cable_arm north=true)"

# --- D. barrel: single-click, batch and reset ---------------------------------
CLICK_D="$(click "9 -60 4 0 0 0 16")"
BARREL_D="$(get 'data get block 9 -60 4 faceSettings' | tee -a "$RCON_OUT")"
BARREL_PIPE_D="$(pipe_arm "10 -60 4" "west=true")"

CLICK_ALL_NONE="$(click "9 -60 4 0 0 0 100")"
sleep 2
BARREL_OFF_E="$(pipe_arm "10 -60 4" "west=false")"
BARREL_OFF_S="$(pipe_arm "9 -60 5" "north=false")"

CLICK_ALL_BOTH="$(click "9 -60 4 0 0 0 103")"
sleep 2
BARREL_ON_E="$(pipe_arm "10 -60 4" "west=true")"
BARREL_ON_S="$(pipe_arm "9 -60 5" "north=true")"

CLICK_D_RESET="$(click "9 -60 4 0 0 0 110")"
BARREL_RESET="$(get 'data get block 9 -60 4 faceSettings' | tee -a "$RCON_OUT")"

# --- NBT path (the /data merge route) still works -----------------------------
rcon 'data merge block 9 -60 4 {faceSettings:{"0,0,0|east":{fluid:"NONE"}}}' >/dev/null
sleep 2
BARREL_NBT_OFF="$(pipe_arm "10 -60 4" "west=false")"
rcon 'data remove block 9 -60 4 faceSettings' >/dev/null
sleep 2
BARREL_NBT_ON="$(pipe_arm "10 -60 4" "west=true")"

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

check "port cell WEST/FLUID click applied" "$(echo "$CLICK_A" | grep -q 'applied' && echo 1 || echo 0)"
check "port faceSettings stores OUT" "$(echo "$STORED_A" | grep -q 'OUT' && echo 1 || echo 0)"
check "port OUT blocks the steam" "$(echo "$SOURCE_A" | grep -q 'Amount: 16000' && echo 1 || echo 0)"
check "port RESET applied" "$(echo "$CLICK_RESET" | grep -q 'applied' && echo 1 || echo 0)"
check "port RESET clears faceSettings" "$(echo "$STORED_RESET" | grep -q 'Found no elements' && echo 1 || echo 0)"
check "port RESET resumes steam delivery" "$(! echo "$SOURCE_B" | grep -q 'Amount: 16000' && echo 1 || echo 0)"
check "spent steam leaves through the EAST port" "$(echo "$TARGET_B" | grep -q 'Amount: [1-9]' && echo 1 || echo 0)"
check "unsupported face/capability is rejected" "$(echo "$CLICK_BAD" | grep -q 'rejected' && echo 1 || echo 0)"
check "rejected click writes no faceSettings" "$(echo "$STORED_BAD" | grep -q 'Found no elements' && echo 1 || echo 0)"
check "energy SOUTH/ENERGY click applied" "$(echo "$CLICK_C" | grep -q 'applied' && echo 1 || echo 0)"
check "energy faceSettings stores NONE" "$(echo "$STORED_C" | grep -q 'NONE' && echo 1 || echo 0)"
check "energy NONE disconnects the cable" "$CABLE_OFF"
check "energy RESET reconnects the cable" "$CABLE_ON"
check "barrel EAST/FLUID click applied" "$(echo "$CLICK_D" | grep -q 'applied' && echo 1 || echo 0)"
check "barrel faceSettings stores OUT" "$(echo "$BARREL_D" | grep -q 'OUT' && echo 1 || echo 0)"
check "barrel OUT keeps the pipe connected" "$BARREL_PIPE_D"
check "barrel ALL NONE disconnects EAST" "$BARREL_OFF_E"
check "barrel ALL NONE disconnects SOUTH" "$BARREL_OFF_S"
check "barrel ALL BOTH reconnects EAST" "$BARREL_ON_E"
check "barrel ALL BOTH reconnects SOUTH" "$BARREL_ON_S"
check "barrel RESET clears faceSettings" "$(echo "$BARREL_RESET" | grep -q 'Found no elements' && echo 1 || echo 0)"
check "/data merge NONE disconnects the pipe" "$BARREL_NBT_OFF"
check "/data merge removal reconnects the pipe" "$BARREL_NBT_ON"
echo "log: $LOG"; echo "rcon: $RCON_OUT"
if [ "$FAIL" -eq 0 ]; then echo "[face-config] PASS"; exit 0; fi
echo "[face-config] FAIL=$FAIL"; exit 1
