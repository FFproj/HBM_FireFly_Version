#!/usr/bin/env bash
# Hydrotreater server smoke: fresh dedicated world, two machines (with/without catalyst),
# inject 64k oil + 64k hydrogen (pressure 1) + 1M FE, let them tick, then dump NBT.
#
#   bash hbm_work/gen/smoke_hydrotreater.sh
#
# Exit 0 = server started, recipes parsed, catalyst machine processed, catalyst-free one did not.
set -uo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/hydrotreater-server-smoke-$STAMP.log"
UNIVERSE="$RUN/hydrotreater-smoke-universe"
RCON_PORT="${RCON_PORT:-25577}"
RCON_PASS="${RCON_PASS:-hbmhydrotreater}"

export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"
rm -rf "$UNIVERSE" "$RUN/hydrotreater-smoke-universe"

PROPS="$RUN/server.properties"
PROPS_BAK="$RUN/server.properties.hydrotreater-bak"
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

echo "[hydrotreater] starting dedicated server (log: $LOG)"
(
  cd "$MACH"
  ./gradlew runServer --args="--universe hydrotreater-smoke-universe --world smoke"
) > "$LOG" 2>&1 &
GRADLE_PID=$!

wait_log() {
  local pattern="$1" timeout="$2" elapsed=0
  while [ "$elapsed" -lt "$timeout" ]; do
    if grep -q "$pattern" "$LOG" 2>/dev/null; then return 0; fi
    if ! kill -0 "$GRADLE_PID" 2>/dev/null; then
      echo "[hydrotreater] server exited before '$pattern'"; return 1
    fi
    sleep 2; elapsed=$((elapsed + 2))
  done
  return 1
}

if ! wait_log "Done (" 300; then
  echo "[hydrotreater] server did not start (see $LOG)"; tail -20 "$LOG"; exit 1
fi
sleep 3

rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*"; }

echo "[hydrotreater] forceload + place machines"
rcon "forceload add 0 0 3 3" >/dev/null
rcon "setblock 20 150 20 hbm1201machine:machine_hydrotreater" >/dev/null
rcon "setblock 44 150 44 hbm1201machine:machine_hydrotreater" >/dev/null
sleep 3

echo "[hydrotreater] with catalyst (20,150,20)"
rcon 'data merge block 20 150 20 {energy:1000000L,behavior:{t0_type:"hbm1201resource:oil",t0_p:0s,t0:{FluidName:"hbm1201resource:oil",Amount:64000},t1_type:"hbm1201resource:hydrogen",t1_p:1s,t1:{FluidName:"hbm1201resource:hydrogen",Amount:64000},inventory:{Size:11,Items:[{Slot:10,id:"hbm1201resource:catalytic_converter",Count:1b}]}}}' >/dev/null
sleep 4
CATALYST_DUMP="$(rcon "data get block 20 150 20")"
echo "$CATALYST_DUMP"
MENU_PROBE="$(rcon "hbm gui probe 20 150 20")"
echo "$MENU_PROBE"

echo "[hydrotreater] without catalyst (44,150,44)"
rcon 'data merge block 44 150 44 {energy:1000000L,behavior:{t0_type:"hbm1201resource:oil",t0_p:0s,t0:{FluidName:"hbm1201resource:oil",Amount:64000},t1_type:"hbm1201resource:hydrogen",t1_p:1s,t1:{FluidName:"hbm1201resource:hydrogen",Amount:64000}}}' >/dev/null
sleep 4
NO_CATALYST_DUMP="$(rcon "data get block 44 150 44")"
echo "$NO_CATALYST_DUMP"

rcon "save-all" >/dev/null
STOPPED=1
rcon "stop" >/dev/null
sleep 5
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true

echo "[hydrotreater] checking server log"
FAIL=0
check() {
  local name="$1" ok="$2"
  if [ "$ok" = "1" ]; then echo "  PASS  $name"; else echo "  FAIL  $name"; FAIL=$((FAIL + 1)); fi
}
check "server reached Done (" "$(grep -c 'Done (' "$LOG")"
check "no recipe parse errors" "$([ "$(grep -ci 'Parsing error loading recipe.*hydrotreating\|Couldn.t parse recipe.*hydrotreating' "$LOG")" = "0" ] && echo 1 || echo 0)"
check "oil -> desulfated oil" "$(echo "$CATALYST_DUMP" | grep -Eq 'oil_ds", Amount: [1-9]' && echo 1 || echo 0)"
check "oil -> sour gas" "$(echo "$CATALYST_DUMP" | grep -Eq 'sourgas", Amount: [1-9]' && echo 1 || echo 0)"
check "hydrogen consumed at pressure 1" "$(echo "$CATALYST_DUMP" | grep -q 't1_p: 1s' && ! echo "$CATALYST_DUMP" | grep -q 'hydrogen", Amount: 64000' && echo 1 || echo 0)"
check "catalyst machine consumed energy" "$(echo "$CATALYST_DUMP" | grep -Eq 'energy: [0-9]+L' && [ "$(echo "$CATALYST_DUMP" | grep -oE 'energy: [0-9]+L' | grep -oE '[0-9]+' | head -1)" -lt 1000000 ] && echo 1 || echo 0)"
check "no catalyst -> no desulfated oil" "$(! echo "$NO_CATALYST_DUMP" | grep -Eq 'oil_ds", Amount: [1-9]' && echo 1 || echo 0)"
check "no catalyst -> no sour gas" "$(! echo "$NO_CATALYST_DUMP" | grep -Eq 'sourgas", Amount: [1-9]' && echo 1 || echo 0)"
check "no catalyst -> energy untouched" "$(echo "$NO_CATALYST_DUMP" | grep -q 'energy: 1000000L' && echo 1 || echo 0)"
check "both machines formed" "$(echo "$CATALYST_DUMP$NO_CATALYST_DUMP" | grep -o 'formed: 1b' | wc -l | grep -qx 2 && echo 1 || echo 0)"
hydro_data=$(echo "$MENU_PROBE" | grep -oE 'data=15:[0-9,-]+' | head -1)
hydro_vals="${hydro_data#*:}"
# `running` is only 1 on even game ticks (old reform() cadence), so it is a flaky probe
# value; assert the oil tank and the first output tank instead (stable while processing).
IFS=',' read -r _ _ o_lo o_hi _ _ o1_lo o1_hi _ _ _ _ _ _ _ <<< "$hydro_vals"
hydro_oil=$(( ${o_lo:-0} + ${o_hi:-0} * 65536 ))
hydro_out1=$(( ${o1_lo:-0} + ${o1_hi:-0} * 65536 ))
check "hydrotreater menu uses MenuDataBuilder" "$(echo "$MENU_PROBE" | grep -q 'custom menu HydrotreaterMenu' && [ -n "$hydro_data" ] && [ "$hydro_oil" -gt 0 ] && [ "$hydro_out1" -gt 0 ] && echo 1 || echo 0)"

echo "[hydrotreater] log: $LOG"
if [ "$FAIL" -eq 0 ]; then echo "[hydrotreater] PASS"; exit 0; fi
echo "[hydrotreater] FAIL=$FAIL"; exit 1
