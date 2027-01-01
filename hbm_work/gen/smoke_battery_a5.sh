#!/usr/bin/env bash
# Battery block smoke: FE item -> buffer (input slot) and buffer -> FE item (output slot),
# both through MachineItemInteractions.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/battery-a5-$STAMP.log"
RCON_OUT="$LOG_DIR/battery-a5-$STAMP.rcon.txt"
UNIVERSE="$RUN/battery-a5-universe"
RCON_PORT="${RCON_PORT:-25590}"
RCON_PASS="${RCON_PASS:-hbmbattery}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.battery-a5-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe battery-a5-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -2 -2 2 2" >/dev/null
rcon "setblock 4 -60 4 hbm1201machine:machine_battery" >/dev/null
sleep 1
# Phase 1: charged item in the input slot -> machine buffer.
rcon 'data merge block 4 -60 4 {behavior:{inventory:{Size:2,Items:[{Slot:0b,id:"hbm1201resource:battery_lithium",Count:1b,tag:{Energy:100000}}]}}}' >/dev/null
sleep 5
ENERGY="$(rcon "data get block 4 -60 4 energy")"
echo "$ENERGY"
# Phase 2: empty item in the output slot -> charged from the buffer.
rcon 'data merge block 4 -60 4 {behavior:{inventory:{Size:2,Items:[{Slot:1b,id:"hbm1201resource:battery_lithium",Count:1b,tag:{Energy:0}}]}}}' >/dev/null
sleep 3
INV="$(rcon "data get block 4 -60 4 behavior.inventory")"
MENU="$(rcon "hbm gui probe 4 -60 4")"
echo "$INV"

# GUI controls: button 0 cycles redLow, 1 cycles redHigh, 2 cycles priority (LOW->NORMAL->HIGH).
BTN0="$(rcon "hbm gui button 4 -60 4 0")"
BTN1="$(rcon "hbm gui button 4 -60 4 1")"
BTN2="$(rcon "hbm gui button 4 -60 4 2")"
MENU2="$(rcon "hbm gui probe 4 -60 4")"

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Unknown packet' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi
if echo "$ENERGY" | grep -qE 'data: [1-9][0-9]*L?$'; then
  echo "  PASS input battery discharged into the buffer"
else
  echo "  FAIL buffer stayed empty: $(echo "$ENERGY" | tail -1)"; FAIL=1
fi
if echo "$INV" | grep -qE 'Energy: [1-9][0-9]*'; then
  echo "  PASS output battery accepted charge from the buffer"
else
  echo "  FAIL output battery not charged: $(echo "$INV" | tail -1)"; FAIL=1
fi
if echo "$MENU" | grep -q 'custom menu BatteryMenu'; then
  echo "  PASS battery menu"
else
  echo "  WARN battery menu probe: $(echo "$MENU" | tail -1)"
fi
if echo "$BTN0" | grep -q 'handled=true' && echo "$BTN1" | grep -q 'handled=true' \
   && echo "$BTN2" | grep -q 'handled=true'; then
  echo "  PASS battery GUI buttons handled"
else
  echo "  FAIL battery GUI buttons: $(echo "$BTN0" | tail -1) / $(echo "$BTN1" | tail -1) / $(echo "$BTN2" | tail -1)"; FAIL=1
fi
BTN_DATA="$(echo "$MENU2" | grep -oE 'data=6:[0-9,-]+' | head -1)"
BTN_VALS="${BTN_DATA#*:}"
IFS=',' read -r _ _ low_val high_val prio_val _mode <<< "$BTN_VALS"
if [ "${low_val:-}" = "1" ] && [ "${high_val:-}" = "3" ] && [ "${prio_val:-}" = "2" ]; then
  echo "  PASS battery GUI buttons updated redLow=1 redHigh=3 priority=2"
else
  echo "  FAIL battery GUI button states: $MENU2"; FAIL=1
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[battery-a5] PASS" || echo "[battery-a5] FAIL=$FAIL"
exit "$FAIL"
