#!/usr/bin/env bash
# Electrolyser server smoke: fresh dedicated world, place two electrolysers, fill water and
# potassium-chloride, let them tick, then dump the block NBT (fluid outputs + solid byproduct).
#
#   bash hbm_work/gen/smoke_electrolyser.sh
#
# Exit 0 = server started, recipes parsed without errors, both machines processed.
set -uo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/electrolyser-server-smoke-$STAMP.log"
UNIVERSE="$RUN/electrolyser-smoke-universe"
RCON_PORT="${RCON_PORT:-25576}"
RCON_PASS="${RCON_PASS:-hbmelectrolysis}"

export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"
rm -rf "$UNIVERSE" "$RUN/electrolyser-smoke-universe"

PROPS="$RUN/server.properties"
PROPS_BAK="$RUN/server.properties.electrolysis-bak"
if [ -f "$PROPS" ]; then cp "$PROPS" "$PROPS_BAK"; else : > "$PROPS"; fi
restore_props() {
  if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi
}

set_prop() {
  local key="$1" value="$2"
  if grep -q "^${key}=" "$PROPS" 2>/dev/null; then
    sed -i "s/^${key}=.*/${key}=${value}/" "$PROPS"
  else
    printf '%s=%s\n' "$key" "$value" >> "$PROPS"
  fi
}
set_prop enable-rcon true
set_prop rcon.port "$RCON_PORT"
set_prop rcon.password "$RCON_PASS"
set_prop online-mode false
set_prop enable-query false
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"

cleanup() {
  if [ "${STOPPED:-0}" = "0" ]; then
    STOPPED=1
    node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true
    sleep 5
    kill "${GRADLE_PID:-0}" 2>/dev/null || true
  fi
  restore_props
}
trap cleanup EXIT

echo "[electrolysis] starting dedicated server (log: $LOG)"
(
  cd "$MACH"
  ./gradlew runServer --args="--universe electrolyser-smoke-universe --world smoke"
) > "$LOG" 2>&1 &
GRADLE_PID=$!

wait_log() {
  local pattern="$1" timeout="$2" elapsed=0
  while [ "$elapsed" -lt "$timeout" ]; do
    if grep -q "$pattern" "$LOG" 2>/dev/null; then return 0; fi
    if ! kill -0 "$GRADLE_PID" 2>/dev/null; then
      echo "[electrolysis] server exited before '$pattern'"; return 1
    fi
    sleep 2; elapsed=$((elapsed + 2))
  done
  return 1
}

if ! wait_log "Done (" 300; then
  echo "[electrolysis] server did not start (see $LOG)"; tail -20 "$LOG"; exit 1
fi
sleep 3

rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*"; }

echo "[electrolysis] forceload + place machines"
rcon "forceload add 0 0 4 3" >/dev/null
rcon "setblock 20 150 20 hbm1201machine:machine_electrolyser" >/dev/null
rcon "setblock 44 150 44 hbm1201machine:machine_electrolyser" >/dev/null
rcon "setblock 56 150 20 hbm1201machine:machine_electrolyser" >/dev/null
rcon "setblock 68 150 20 hbm1201machine:machine_electrolyser" >/dev/null
sleep 3

echo "[electrolysis] water test (20,150,20)"
rcon 'data merge block 20 150 20 {energy:20000000L,behavior:{t0_type:"minecraft:water",t0_p:0s,t0:{FluidName:"minecraft:water",Amount:16000}}}' >/dev/null
sleep 5
WATER_DUMP="$(rcon "data get block 20 150 20")"
echo "$WATER_DUMP"
MENU_PROBE="$(rcon "hbm gui probe 20 150 20")"
echo "[electrolysis] menu probe: $MENU_PROBE"

echo "[electrolysis] potassium chloride test (44,150,44)"
rcon 'data merge block 44 150 44 {energy:20000000L,behavior:{t0_type:"hbm1201resource:potassium_chloride",t0_p:0s,t0:{FluidName:"hbm1201resource:potassium_chloride",Amount:16000}}}' >/dev/null
sleep 5
POTASSIUM_DUMP="$(rcon "data get block 44 150 44")"
echo "$POTASSIUM_DUMP"

echo "[electrolysis] water-bucket container fill + EMPTY-save migration (56,150,20)"
rcon 'data merge block 56 150 20 {energy:1000000L,behavior:{t0_type:"minecraft:empty",inventory:{Size:14,Items:[{Slot:5,id:"minecraft:water_bucket",Count:1b}]}}}' >/dev/null
sleep 3
FILL_DUMP="$(rcon "data get block 56 150 20")"
echo "$FILL_DUMP"

echo "[electrolysis] metal test (68,150,20): crystal_iron + nitric acid"
# Seed the metal progress near completion so one 600-tick operation lands inside the window.
rcon 'data merge block 68 150 20 {energy:20000000L,behavior:{mode:1,progressMetal:596,t3_type:"hbm1201resource:nitric_acid",t3_p:0s,t3:{FluidName:"hbm1201resource:nitric_acid",Amount:16000},inventory:{Size:21,Items:[{Slot:14,id:"hbm1201resource:crystal_iron",Count:1b}]}}}' >/dev/null
sleep 4
METAL_DUMP="$(rcon "data get block 68 150 20")"
echo "$METAL_DUMP"
METAL_PROBE="$(rcon "hbm gui probe 68 150 20")"
echo "[electrolysis] metal menu probe: $METAL_PROBE"

rcon "save-all" >/dev/null
STOPPED=1
rcon "stop" >/dev/null
sleep 5
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true

echo "[electrolysis] checking server log"
FAIL=0
check() {
  local name="$1" ok="$2"
  if [ "$ok" = "1" ]; then echo "  PASS  $name"; else echo "  FAIL  $name"; FAIL=$((FAIL + 1)); fi
}
check "server reached Done (" "$(grep -c 'Done (' "$LOG")"
check "no recipe parse errors" "$([ "$(grep -ci 'Parsing error loading recipe.*electrolysis\|Couldn.t parse recipe.*electrolysis' "$LOG")" = "0" ] && echo 1 || echo 0)"
check "water -> hydrogen" "$(echo "$WATER_DUMP" | grep -Eq 'hydrogen", Amount: [1-9]' && echo 1 || echo 0)"
check "water -> oxygen" "$(echo "$WATER_DUMP" | grep -Eq 'oxygen", Amount: [1-9]' && echo 1 || echo 0)"
# Seeded at 20,000,000 FE; 10,000 FE/t means ~1M (about 100 ticks) is spent in the 5 s window.
# The assertion only requires a real decrease (the old "< 1,000,000" threshold could never pass).
check "water consumed energy" "$(echo "$WATER_DUMP" | grep -Eq 'energy: [0-9]+L' && [ "$(echo "$WATER_DUMP" | grep -oE 'energy: [0-9]+L' | grep -oE '[0-9]+' | head -1)" -lt 20000000 ] && echo 1 || echo 0)"
check "potassium chloride -> chlorine" "$(echo "$POTASSIUM_DUMP" | grep -Eq 'chlorine", Amount: [1-9]' && echo 1 || echo 0)"
check "potassium chloride -> dust byproduct" "$(echo "$POTASSIUM_DUMP" | grep -Eq 'hbm1201resource:dust", Count: [1-9]' && echo 1 || echo 0)"
check "water bucket fills input tank" "$(echo "$FILL_DUMP" | grep -q 't0_type: "minecraft:water"' && echo "$FILL_DUMP" | grep -q 'Amount: 1000' && echo 1 || echo 0)"
check "water bucket -> empty bucket in slot 6" "$(echo "$FILL_DUMP" | grep -q 'Slot: 6, id: "minecraft:bucket"' && echo 1 || echo 0)"
check "EMPTY save migrated to water" "$(! echo "$FILL_DUMP" | grep -q 'minecraft:empty' && echo 1 || echo 0)"
check "all machines formed" "$(echo "$WATER_DUMP$POTASSIUM_DUMP$FILL_DUMP$METAL_DUMP" | grep -o 'formed: 1b' | wc -l | grep -qx 4 && echo 1 || echo 0)"
check "metal: iron molten stack" "$(echo "$METAL_DUMP" | grep -q 'leftStack: {Amount: 432, Material: "hbm1201resource:iron"' && echo 1 || echo 0)"
check "metal: lithium byproduct" "$(echo "$METAL_DUMP" | grep -Eq 'hbm1201resource:powder_lithium_tiny", Count: 3' && echo 1 || echo 0)"
check "metal: acid consumed 100 mB" "$(echo "$METAL_DUMP" | grep -Eq 'Amount: 15900' && echo 1 || echo 0)"
check "metal: crystal consumed" "$(! echo "$METAL_DUMP" | grep -Eq 'Slot: 14, id: "hbm1201resource:crystal_iron", Count: [1-9]' && echo 1 || echo 0)"
check "metal: menu switches to ElectrolyserMetalMenu" "$(echo "$METAL_PROBE" | grep -q 'custom menu ElectrolyserMetalMenu' && echo 1 || echo 0)"
elec_data=$(echo "$MENU_PROBE" | grep -oE 'data=16:[0-9,-]+' | head -1)
elec_vals="${elec_data#*:}"
IFS=',' read -r _ _ _ _ _ o1_lo o1_hi _ _ _ _ _ _ m_dur m_usage _ <<< "$elec_vals"
elec_out=$(( ${o1_lo:-0} + ${o1_hi:-0} * 65536 ))
check "electrolyser menu uses MenuDataBuilder" "$(echo "$MENU_PROBE" | grep -q 'custom menu ElectrolyserMenu' && [ -n "$elec_data" ] && [ "$elec_out" -gt 0 ] && [ "${m_usage:-0}" -eq 10000 ] && [ "${m_dur:-0}" -gt 0 ] && echo 1 || echo 0)"

echo "[electrolysis] log: $LOG"
if [ "$FAIL" -eq 0 ]; then echo "[electrolysis] PASS"; exit 0; fi
echo "[electrolysis] FAIL=$FAIL"; exit 1
