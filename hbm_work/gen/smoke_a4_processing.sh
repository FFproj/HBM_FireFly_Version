#!/usr/bin/env bash
# A4 batch server smoke: liquefactor (coal -> coaloil) and solidifier (water -> ice) with items
# injected through /data merge block, then read back the tank/output and render state.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/a4-processing-$STAMP.log"
RCON_OUT="$LOG_DIR/a4-processing-$STAMP.rcon.txt"
UNIVERSE="$RUN/a4-processing-universe"
RCON_PORT="${RCON_PORT:-25587}"
RCON_PASS="${RCON_PASS:-hbma4proc}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.a4-processing-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe a4-processing-universe --world smoke" ) > "$LOG" 2>&1 &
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

# Liquefactor: 4 coal + lithium battery, output tank should fill with coaloil.
rcon "setblock 4 -60 4 hbm1201machine:machine_liquefactor[facing=north]" >/dev/null
rcon 'data merge block 4 -60 4 {behavior:{inventory:{Size:4,Items:[{Slot:0b,id:"minecraft:coal",Count:4b},{Slot:1b,id:"hbm1201resource:battery_lithium",Count:1b}]}}}' >/dev/null
sleep 8
rcon "hbm renderstate 4 -60 4" >/dev/null
rcon "data get block 4 -60 4 behavior.tank" >/dev/null
rcon "data get block 4 -60 4 behavior.tank_type" >/dev/null

# Solidifier: water 1000 mB + lithium battery, output slot should get ice.
rcon "setblock 9 -60 4 hbm1201machine:machine_solidifier[facing=north]" >/dev/null
rcon 'data merge block 9 -60 4 {behavior:{tank_type:"minecraft:water",tank:{FluidName:"minecraft:water",Amount:1000},inventory:{Size:5,Items:[{Slot:1b,id:"hbm1201resource:battery_lithium",Count:1b}]}}}' >/dev/null
sleep 8
rcon "hbm renderstate 9 -60 4" >/dev/null
rcon "data get block 9 -60 4 behavior.inventory" >/dev/null
LIQ_PROBE="$(rcon "hbm gui probe 4 -60 4")"
echo "$LIQ_PROBE"
SOL_PROBE="$(rcon "hbm gui probe 9 -60 4")"
echo "$SOL_PROBE"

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
if grep -qE 'Failed to parse recipe|Parsing error' "$LOG"; then
  echo "  FAIL recipe parse"; grep -E 'Failed to parse recipe|Parsing error' "$LOG" | head -8; FAIL=1
else
  echo "  PASS recipes parsed"
fi
if grep -q 'coaloil' "$RCON_OUT"; then echo "  PASS liquefactor produced coaloil"; else echo "  WARN liquefactor output not observed"; fi
if grep -q 'minecraft:ice' "$RCON_OUT"; then echo "  PASS solidifier produced ice"; else echo "  WARN solidifier output not observed"; fi
if grep -q '\[renderstate\].*machine_liquefactor' "$RCON_OUT"; then echo "  PASS renderstate liquefactor"; else echo "  WARN renderstate liquefactor not observed"; fi
liq_data=$(echo "$LIQ_PROBE" | grep -oE 'data=10:[0-9,-]+' | head -1)
liq_vals="${liq_data#*:}"
IFS=',' read -r e_lo e_hi t_lo t_hi t_fluid _ _ _ _ _ <<< "$liq_vals"
liq_energy=$(( ${e_lo:-0} + ${e_hi:-0} * 65536 ))
liq_tank=$(( ${t_lo:-0} + ${t_hi:-0} * 65536 ))
if echo "$LIQ_PROBE" | grep -q 'custom menu LiquefactorMenu' && [ -n "$liq_data" ] \
   && [ "$liq_energy" -gt 0 ] && [ "$liq_tank" -gt 0 ] && [ "${t_fluid:--1}" -ne -1 ]; then
  echo "  PASS liquefactor menu uses MenuDataBuilder (energy=$liq_energy, tank=$liq_tank)"
else
  echo "  FAIL liquefactor menu probe: $(echo "$LIQ_PROBE" | tail -1)"; FAIL=1
fi
# The 1,000 mB water seed can be fully solidified before the probe, so assert the recipe
# constants exposed through the data slots (duration/usage) instead of the tank.
sol_data=$(echo "$SOL_PROBE" | grep -oE 'data=10:[0-9,-]+' | head -1)
sol_vals="${sol_data#*:}"
IFS=',' read -r e_lo e_hi _ _ _ _ _ duration usage _ <<< "$sol_vals"
sol_energy=$(( ${e_lo:-0} + ${e_hi:-0} * 65536 ))
if echo "$SOL_PROBE" | grep -q 'custom menu SolidifierMenu' && [ -n "$sol_data" ] \
   && [ "$sol_energy" -gt 0 ] && [ "${duration:-0}" -gt 0 ] && [ "${usage:-0}" -gt 0 ]; then
  echo "  PASS solidifier menu uses MenuDataBuilder (energy=$sol_energy, duration=$duration, usage=$usage)"
else
  echo "  FAIL solidifier menu probe: $(echo "$SOL_PROBE" | tail -1)"; FAIL=1
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[a4-processing] PASS" || echo "[a4-processing] FAIL=$FAIL"
exit "$FAIL"
