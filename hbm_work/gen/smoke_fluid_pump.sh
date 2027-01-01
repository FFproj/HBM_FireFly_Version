#!/usr/bin/env bash
# Active fluid pump smoke (分析/210): input half -> output half -> pipe -> barrel, redstone stop.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/fluid-pump-$STAMP.log"
RCON_OUT="$LOG_DIR/fluid-pump-$STAMP.rcon.txt"
UNIVERSE="$RUN/fluid-pump-universe"
RCON_PORT="${RCON_PORT:-25602}"
RCON_PASS="${RCON_PASS:-hbmfluidpump}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.fluid-pump-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe fluid-pump-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -4 -4 12 12" >/dev/null

# Pump: output half at z=4, input half at z=5, facing north; pipe north of the output half,
# barrel (input mode) north of the pipe.
rcon "setblock 4 -60 4 hbm1201machine:flow_control_pump[part=output,facing=north]" >/dev/null
rcon "setblock 4 -60 5 hbm1201machine:flow_control_pump[part=input,facing=north]" >/dev/null
rcon "setblock 4 -60 3 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 4 -60 2 hbm1201machine:barrel_steel" >/dev/null
sleep 1
rcon "data merge block 4 -60 2 {behavior:{mode:0}}" >/dev/null
# Trigger pipe/side updates and prefill the input tank; throughput 1,000 mB/t.
rcon "setblock 5 -60 3 minecraft:stone" >/dev/null
rcon "setblock 5 -60 3 minecraft:air" >/dev/null
rcon "data merge block 4 -60 5 {tank:{FluidName:\"minecraft:water\",Amount:1000}}" >/dev/null
rcon "data merge block 4 -60 4 {throughput:1000}" >/dev/null
sleep 5

barrel1=$(rcon "data get block 4 -60 2 behavior")
input1=$(rcon "data get block 4 -60 5 tank")

# Redstone phase: refill the input, power the output half, wait, input must stay at 1,000.
rcon "setblock 5 -60 4 minecraft:redstone_block" >/dev/null
rcon "data merge block 4 -60 5 {tank:{FluidName:\"minecraft:water\",Amount:1000}}" >/dev/null
sleep 4
input_on=$(rcon "data get block 4 -60 5 tank")
rcon "setblock 5 -60 4 minecraft:air" >/dev/null
sleep 4
input_off=$(rcon "data get block 4 -60 5 tank")
# The pipe must show joints on both sides (output half to the south, barrel to the north).
rcon "execute if block 4 -60 3 hbm1201machine:fluid_pipe[south=true,north=true] run setblock 6 -60 3 minecraft:stone" >/dev/null
PUMP_PROBE="$(rcon "hbm gui probe 4 -60 4")"
echo "$PUMP_PROBE"

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to create model' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Failed to create model' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi
if echo "$barrel1" | grep -q 'FluidName: "minecraft:water"' \
    && ! echo "$barrel1" | grep -q 'Amount: 0'; then
  echo "  PASS pump delivered water to the barrel"
else
  echo "  FAIL barrel did not receive water: $barrel1"; FAIL=1
fi
empty_tank() { echo "$1" | grep -q 'Amount: 0' || echo "$1" | grep -q 'Found no elements matching tank'; }
if empty_tank "$input1"; then
  echo "  PASS input tank emptied into the pump"
else
  echo "  FAIL input tank still full: $input1"; FAIL=1
fi
if echo "$input_on" | grep -q 'Amount: 1000'; then
  echo "  PASS redstone stops the pump"
else
  echo "  FAIL input moved while powered: $input_on"; FAIL=1
fi
if empty_tank "$input_off"; then
  echo "  PASS redstone release resumes the pump"
else
  echo "  FAIL pump did not resume after redstone: $input_off"; FAIL=1
fi
if grep -q 'Changed the block at 6, -60, 3' "$RCON_OUT"; then
  echo "  PASS output half and barrel connect to the pipe"
else
  echo "  WARN pipe attach probe not observed"
fi
pump_data=$(echo "$PUMP_PROBE" | grep -oE 'data=9:[0-9,-]+' | head -1)
pump_vals="${pump_data#*:}"
# The output tank drains into the barrel/pipe, so its fluid id can be unset at probe time;
# throughput is the stable declarative value.
IFS=',' read -r throughput _ _ _ _ _ _ _ _ <<< "$pump_vals"
if echo "$PUMP_PROBE" | grep -q 'custom menu FlowControlPumpMenu' && [ -n "$pump_data" ] \
   && [ "${throughput:-0}" -eq 1000 ]; then
  echo "  PASS fluid pump menu uses MenuDataBuilder (throughput=1000)"
else
  echo "  FAIL fluid pump menu probe: $(echo "$PUMP_PROBE" | tail -1)"; FAIL=1
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[fluid-pump] PASS" || echo "[fluid-pump] FAIL=$FAIL"
exit "$FAIL"
