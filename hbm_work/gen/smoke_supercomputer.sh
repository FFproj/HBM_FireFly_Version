#!/usr/bin/env bash
# P1g supercomputer + drive enclosure (分析/797).
#   A: copy recipe (flight-sim flash + empty flash) completes and yields two copies
#   B: flight-simulation recipe consumes water and outputs spent steam
#   C: drive enclosure holds drive items in its 12 slots
#   D: both menus open
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/supercomputer-$STAMP.log"
RCON_OUT="$LOG_DIR/supercomputer-$STAMP.rcon.txt"
UNIVERSE="$RUN/supercomputer-universe"
RCON_PORT="${RCON_PORT:-25669}"
RCON_PASS="${RCON_PASS:-hbmsc}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.sc-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe supercomputer-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -16 -16 96 32" >/dev/null

# A: copy recipe, one tick from completion.
rcon "setblock 4 -60 4 hbm1201machine:machine_supercomputer[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {energy:1000000,behavior:{progress:17999,inventory:{Size:8,Items:[{Slot:2b,id:"hbm1201machine:drive_flash_flightsim",Count:1b},{Slot:3b,id:"hbm1201machine:drive_flash_empty",Count:1b}]}}}' >/dev/null

# B: flight simulation, water -> spent steam.
rcon "setblock 24 -60 4 hbm1201machine:machine_supercomputer[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {energy:1000000,behavior:{progress:17999,inventory:{Size:8,Items:[{Slot:2b,id:"hbm1201machine:drive_flash_empty",Count:1b}]},in_type:"minecraft:water",in:{FluidName:"minecraft:water",Amount:16000}}}' >/dev/null

# C: drive enclosure.
rcon "setblock 44 -60 4 hbm1201machine:machine_tape_drive[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 44 -60 4 {behavior:{inventory:{Size:12,Items:[{Slot:0b,id:"hbm1201machine:drive_disk_empty",Count:1b},{Slot:1b,id:"hbm1201machine:drive_klaus",Count:1b}]}}}' >/dev/null

sleep 4
be_a=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
be_b=$(get "data get block 24 -60 4 behavior" | tee -a "$RCON_OUT")
be_c=$(get "data get block 44 -60 4 behavior" | tee -a "$RCON_OUT")
menu_a=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")
menu_c=$(get "hbm gui probe 44 -60 4" | tee -a "$RCON_OUT")

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG"; then
  echo "  FAIL server/recipe exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
# The old copy recipe rolls a chance for a broken drive, so accept either result:
# two drives of the same kind (flight-sim or broken) and no empty drive left over.
if echo "$be_a" | grep -qE 'id: "hbm1201machine:drive_flash_(flightsim|broken)".*Count: 2b' \
  && ! echo "$be_a" | grep -q 'drive_flash_empty'; then
  echo "  PASS copy recipe produced two drives (success or chance-broken)"
else
  echo "  FAIL copy output: $(echo "$be_a" | tail -4)"; FAIL=1
fi
if echo "$be_b" | grep -qE 'id: "hbm1201machine:drive_(flash_flightsim|flash_broken)"' \
  && echo "$be_b" | grep -q 'FluidName: "hbm1201resource:spentsteam", Amount: 16000'; then
  echo "  PASS simulation consumed water and produced spent steam"
else
  echo "  FAIL simulation output: $(echo "$be_b" | tail -5)"; FAIL=1
fi
if echo "$be_c" | grep -q 'drive_disk_empty' && echo "$be_c" | grep -q 'drive_klaus'; then
  echo "  PASS drive enclosure holds drive items"
else
  echo "  FAIL tape drive inventory: $(echo "$be_c" | tail -3)"; FAIL=1
fi
if echo "$menu_a" | grep -q 'custom menu SupercomputerMenu' \
  && echo "$menu_c" | grep -q 'custom menu TapeDriveMenu'; then
  echo "  PASS both menus open"
else
  echo "  FAIL menu probes: A=$menu_a C=$menu_c"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[supercomputer] PASS" || echo "[supercomputer] FAIL"
exit "$FAIL"
