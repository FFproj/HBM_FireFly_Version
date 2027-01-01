#!/usr/bin/env bash
# Fluid storage unbind smoke (2026-11-03).
#   A: water bucket -> barrel tank holds water
#   B: empty bucket in the unload slot drains the tank to 0
#   C: a lava bucket can then fill the same (now empty) tank
# C fails on the old "empty generic tank remembers its fluid" behaviour.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/fluid-unbind-$STAMP.log"
RCON_OUT="$LOG_DIR/fluid-unbind-$STAMP.rcon.txt"
UNIVERSE="$RUN/fluid-unbind-universe"
RCON_PORT="${RCON_PORT:-25630}"
RCON_PASS="${RCON_PASS:-hbmunbind}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.fluid-unbind-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe fluid-unbind-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -4 -64 12 12" >/dev/null

# mode 1 = input + output.
rcon "setblock 4 -60 4 hbm1201machine:barrel_steel" >/dev/null
sleep 1
rcon "data merge block 4 -60 4 {behavior:{mode:1,inventory:{Size:6,Items:[{Slot:2b,id:\"minecraft:water_bucket\",Count:1b}]}}}" >/dev/null
sleep 4
water=$(rcon "data get block 4 -60 4 behavior")
echo "$water"

# Drain the tank into an empty bucket (slot 4 = unload input).
rcon "data merge block 4 -60 4 {behavior:{inventory:{Size:6,Items:[{Slot:4b,id:\"minecraft:bucket\",Count:1b}]}}}" >/dev/null
sleep 4
drained=$(rcon "data get block 4 -60 4 behavior")
echo "$drained"

# The tank is empty now: a lava bucket must be accepted (the old code was still bound to water).
rcon "data merge block 4 -60 4 {behavior:{inventory:{Size:6,Items:[{Slot:2b,id:\"minecraft:lava_bucket\",Count:1b}]}}}" >/dev/null
sleep 4
lava=$(rcon "data get block 4 -60 4 behavior")
echo "$lava"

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
if echo "$water" | grep -q 'FluidName: "minecraft:water", Amount: 1000'; then
  echo "  PASS water bucket filled the tank"
else
  echo "  FAIL water not loaded: $(echo "$water" | tail -1)"; FAIL=1
fi
# An empty tank writes no `tank`/`tank_type` keys at all (writeTo keeps the type only when set).
if echo "$drained" | grep -q 'minecraft:water_bucket' \
    && ! echo "$drained" | grep -q 'tank:'; then
  echo "  PASS empty bucket drained the tank and cleared the type"
else
  echo "  FAIL tank not drained: $(echo "$drained" | tail -1)"; FAIL=1
fi
if echo "$lava" | grep -q 'FluidName: "minecraft:lava", Amount: 1000'; then
  echo "  PASS emptied tank accepted lava (type unbound)"
else
  echo "  FAIL emptied tank still bound: $(echo "$lava" | tail -1)"; FAIL=1
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[fluid-unbind] PASS" || echo "[fluid-unbind] FAIL=$FAIL"
exit "$FAIL"
