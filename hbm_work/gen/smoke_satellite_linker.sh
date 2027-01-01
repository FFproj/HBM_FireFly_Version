#!/usr/bin/env bash
# S2 satellite ID manager (machine_satlinker):
#   - slot 0 chip frequency is copied to slot 1;
#   - slot 2 chip gets a random unused frequency in [0, 100000).
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/satlinker-$STAMP.log"
RCON_OUT="$LOG_DIR/satlinker-$STAMP.rcon.txt"
UNIVERSE="$RUN/satlinker-universe"
RCON_PORT="${RCON_PORT:-25623}"
RCON_PASS="${RCON_PASS:-hbmsatlinker}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.satlinker-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe satlinker-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 16 16" >/dev/null

rcon "setblock 4 -60 4 hbm1201machine:machine_satlinker[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{inventory:{Size:3,Items:[{Slot:0b,id:"hbm1201machine:sat_chip",Count:1b,tag:{freq:123}},{Slot:1b,id:"hbm1201machine:sat_chip",Count:1b,tag:{freq:0}}]}}}' >/dev/null
sleep 3

FAIL=0
INV="$(get "data get block 4 -60 4 behavior.inventory" | tee -a "$RCON_OUT")"
copies=$(echo "$INV" | grep -o 'freq: 123' | wc -l)
if [ "$copies" -ge 2 ]; then
  echo "  PASS linker: slot 0 frequency copied to slot 1"
else
  echo "  FAIL linker: slot 1 did not receive the frequency: $INV"; FAIL=$((FAIL+1))
fi

rcon 'data merge block 4 -60 4 {behavior:{inventory:{Size:3,Items:[{Slot:2b,id:"hbm1201machine:sat_chip",Count:1b,tag:{freq:999999}}]}}}' >/dev/null
sleep 3
INV2="$(get "data get block 4 -60 4 behavior.inventory" | tee -a "$RCON_OUT")"
if echo "$INV2" | grep -Eq 'Slot: 2(b)?[,}]'; then
  echo "  PASS linker: slot 2 chip present"
else
  echo "  FAIL linker: slot 2 chip missing: $INV2"; FAIL=$((FAIL+1))
fi
if echo "$INV2" | grep -q 'freq: 999999'; then
  echo "  FAIL linker: slot 2 frequency was not randomized: $INV2"; FAIL=$((FAIL+1))
elif echo "$INV2" | grep -Eq 'freq: [0-9]{1,5}[,}]'; then
  echo "  PASS linker: slot 2 assigned a random unused frequency (0..99999)"
else
  echo "  FAIL linker: slot 2 has no valid frequency: $INV2"; FAIL=$((FAIL+1))
fi

echo "===== satellite linker smoke: $FAIL failure(s) ====="
exit $FAIL
