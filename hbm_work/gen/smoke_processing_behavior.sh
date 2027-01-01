#!/usr/bin/env bash
# ProcessingMachineBehavior smoke (分析/242 P0 / P2c), on the addon template server.
#
# demo_processing_machine: 1 input -> 1 output after 100 ticks at 20 FE/t, two upgrade slots.
# Verifies: energy is paid, the craft completes, output blocking / missing input / no energy /
# redstone pause all report the shared MachineStatus, and the machine resumes afterwards.
#
#   bash hbm_work/gen/smoke_processing_behavior.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
ADDON="$ROOT/hbm1.20.1_addon_template/hbmaddontemplate"
RUN="$ADDON/run"
LOG_DIR="$ROOT/hbm_work/logs/p2c"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/processing-behavior-$STAMP.log"
RCON_OUT="$LOG_DIR/processing-behavior-$STAMP.rcon.txt"
UNIVERSE="$RUN/processing-behavior-universe"
RCON_PORT="${RCON_PORT:-25617}"
RCON_PASS="${RCON_PASS:-hbmprocessing}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR" "$RUN"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.processing-bak"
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
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1" | tee -a "$RCON_OUT"; }

( cd "$ADDON" && ./gradlew runServer --offline --args="--universe processing-behavior-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -30 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -30 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 16 16 32 32" >/dev/null

rcon "setblock 20 150 20 hbmaddontemplate:demo_processing_machine[facing=north]" >/dev/null
sleep 3
rcon 'data merge block 20 150 20 {energy:100000L, behavior:{inventory:{Size:4, Items:[{Slot:0b,id:"minecraft:stone",Count:2b}]}}}' >/dev/null
sleep 6

OUT_ITEM="$(get 'data get block 20 150 20 behavior.inventory')"
ENERGY_AFTER="$(get 'data get block 20 150 20 energy')"
CRAFT_STATE="$(get 'data get block 20 150 20 behavior.processing')"

# Output blocked: mismatched stack in the output slot.
rcon 'data merge block 20 150 20 {behavior:{inventory:{Size:4, Items:[{Slot:0b,id:"minecraft:stone",Count:1b},{Slot:1b,id:"minecraft:dirt",Count:64b}]}}}' >/dev/null
sleep 2
BLOCKED="$(get 'data get block 20 150 20 behavior.processing.status')"

# Missing input: both slots empty.
rcon 'data merge block 20 150 20 {behavior:{inventory:{Size:4, Items:[]}}}' >/dev/null
sleep 2
NO_INPUT="$(get 'data get block 20 150 20 behavior.processing.status')"

# Redstone pause and resume.
rcon 'data merge block 20 150 20 {behavior:{inventory:{Size:4, Items:[{Slot:0b,id:"minecraft:stone",Count:1b}]}}}' >/dev/null
rcon "setblock 21 150 20 minecraft:redstone_block" >/dev/null
sleep 2
PAUSED="$(get 'data get block 20 150 20 behavior.processing.status')"
rcon "setblock 21 150 20 minecraft:air" >/dev/null
sleep 2
RESUMED="$(get 'data get block 20 150 20 behavior.processing.status')"

# No energy: a fresh machine with an input but an empty buffer.
rcon "setblock 24 150 20 hbmaddontemplate:demo_processing_machine[facing=north]" >/dev/null
sleep 3
rcon 'data merge block 24 150 20 {behavior:{inventory:{Size:4, Items:[{Slot:0b,id:"minecraft:stone",Count:1b}]}}}' >/dev/null
sleep 2
NO_ENERGY="$(get 'data get block 24 150 20 behavior.processing.status')"
rcon 'data merge block 24 150 20 {energy:10000L}' >/dev/null
sleep 2
RECOVERS="$(get 'data get block 24 150 20 behavior.processing.status')"

# Upgrade path (item tags): two SPEED-tier items cut the 100-tick recipe to 50 ticks.
rcon "setblock 28 150 20 hbmaddontemplate:demo_processing_machine[facing=north]" >/dev/null
sleep 3
rcon 'data merge block 28 150 20 {energy:100000L, behavior:{inventory:{Size:4, Items:[{Slot:0b,id:"minecraft:stone",Count:2b},{Slot:2b,id:"minecraft:sugar",Count:1b},{Slot:3b,id:"minecraft:glowstone_dust",Count:1b}]}}}' >/dev/null
sleep 3
UPGRADE_OUT="$(get 'data get block 28 150 20 behavior.inventory')"

# Auto-output: the shared helper pushes the product into an adjacent chest every 10 ticks.
rcon "setblock 32 150 20 hbmaddontemplate:demo_processing_machine[facing=north]" >/dev/null
rcon "setblock 33 150 20 minecraft:chest" >/dev/null
sleep 3
rcon 'data merge block 32 150 20 {energy:100000L, behavior:{inventory:{Size:4, Items:[{Slot:0b,id:"minecraft:stone",Count:1b}]}}}' >/dev/null
sleep 8
CHEST="$(get 'data get block 33 150 20 Items')"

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
check "craft produced an output item" "$(echo "$OUT_ITEM" | grep -q 'Slot: 1,' && echo "$OUT_ITEM" | grep -q 'minecraft:stone' && echo 1 || echo 0)"
check "energy was paid" "$(echo "$ENERGY_AFTER" | grep -qE 'block data: [0-9]+' && ! echo "$ENERGY_AFTER" | grep -q '100000' && echo 1 || echo 0)"
check "processing state is persisted" "$(echo "$CRAFT_STATE" | grep -q 'status:' && echo 1 || echo 0)"
check "output-blocked reports NO_OUTPUT_SPACE" "$(echo "$BLOCKED" | grep -q 'NO_OUTPUT_SPACE' && echo 1 || echo 0)"
check "missing input reports NO_INPUT" "$(echo "$NO_INPUT" | grep -q 'NO_INPUT' && echo 1 || echo 0)"
check "redstone reports PAUSED" "$(echo "$PAUSED" | grep -q 'PAUSED' && echo 1 || echo 0)"
check "removing redstone resumes" "$(echo "$RESUMED" | grep -q 'WORKING' && echo 1 || echo 0)"
check "empty buffer reports NO_ENERGY" "$(echo "$NO_ENERGY" | grep -q 'NO_ENERGY' && echo 1 || echo 0)"
check "adding energy resumes" "$(echo "$RECOVERS" | grep -q 'WORKING' && echo 1 || echo 0)"
check "tag upgrades speed the craft up (<=3s)" "$(echo "$UPGRADE_OUT" | grep -q 'Slot: 1,' && echo 1 || echo 0)"
check "auto-output moved the product into the chest" "$(echo "$CHEST" | grep -q 'minecraft:stone' && echo 1 || echo 0)"
echo "log: $LOG"; echo "rcon: $RCON_OUT"
if [ "$FAIL" -eq 0 ]; then echo "[processing-behavior] PASS"; exit 0; fi
echo "[processing-behavior] FAIL=$FAIL"; exit 1
