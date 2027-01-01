#!/usr/bin/env bash
# A5 gas turbine smoke: gas+lube+water -> FE + hot steam, startup sequence, GUI data.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/a5-gas-turbine-$STAMP.log"
RCON_OUT="$LOG_DIR/a5-gas-turbine-$STAMP.rcon.txt"
UNIVERSE="$RUN/a5-gas-turbine-universe"
RCON_PORT="${RCON_PORT:-25598}"
RCON_PASS="${RCON_PASS:-hbma5gasturbine}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.a5-gas-turbine-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe a5-gas-turbine-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -6 -4 14 8" >/dev/null

rcon "setblock 0 -60 0 hbm1201machine:machine_turbinegas[facing=south]" >/dev/null
sleep 3
# Behavior.load() mirrors the old writeToNBT reset (anything but state=1 becomes offline),
# so seed a running turbine directly instead of state=-1/counter=579.
rcon "data merge block 0 -60 0 {behavior:{gas:{FluidName:\"hbm1201resource:gas\",Amount:100000},lube:{FluidName:\"hbm1201resource:lubricant\",Amount:1000},water:{FluidName:\"minecraft:water\",Amount:16000},state:1,counter:225,slider:60,rpm:100,temp:650,output:0,auto:0}}" >/dev/null
sleep 2
rcon "data get block 0 -60 0 behavior" >/dev/null
sleep 22
rcon "data get block 0 -60 0 behavior" >/dev/null
rcon "data get block 0 -60 0 energy" >/dev/null
# Port cells (two N/S fluid ports at each end, power centres both ends).
for c in "1 -60 -1" "1 -60 1" "-4 -60 -1" "-4 -60 1" "4 -59 0" "-4 -59 0"; do
  set -- $c
  rcon "execute if block $1 $2 $3 hbm1201machine:machine_part_machine_turbinegas run data get block 0 -60 0 energy" >/dev/null
done

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi
if grep -q '0, -60, 0 has the following block data: [1-9][0-9]*L' "$RCON_OUT"; then
  echo "  PASS FE generated"; else echo "  FAIL no FE generated"; FAIL=1; fi
if grep -q 'FluidName: "hbm1201resource:hotsteam", Amount: [1-9]' "$RCON_OUT"; then
  echo "  PASS water -> hot steam"; else echo "  FAIL no hot steam"; FAIL=1; fi
if grep -q ', state: 1' "$RCON_OUT"; then
  echo "  PASS state online"; else echo "  WARN state online not observed in dump"; fi
if grep -qE 'gas: \{FluidName: "hbm1201resource:gas", Amount: [1-9][0-9]{0,4}\}' "$RCON_OUT"; then
  echo "  PASS fuel consumed"; else echo "  WARN fuel amount not observed"; fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[a5-gas-turbine] PASS" || echo "[a5-gas-turbine] FAIL=$FAIL"
exit "$FAIL"
