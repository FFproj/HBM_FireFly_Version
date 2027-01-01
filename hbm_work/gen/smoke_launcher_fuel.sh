#!/usr/bin/env bash
# Launcher fluid-container smoke: canisters/tanks in the fuel/oxidizer slots must load the
# pad and launch-table tanks for a liquid-fuel pre-built missile.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/launcher-fuel-$STAMP.log"
RCON_OUT="$LOG_DIR/launcher-fuel-$STAMP.rcon.txt"
UNIVERSE="$RUN/launcher-fuel-universe"
RCON_PORT="${RCON_PORT:-25630}"
RCON_PASS="${RCON_PASS:-hbmfueltest}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.fuel-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe launcher-fuel-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 64 64" >/dev/null

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }

TANK='{FluidName:"hbm1201resource:kerosene",Amount:1000}'
OX='{FluidName:"hbm1201resource:peroxide",Amount:1000}'

# Small silo pad with a STRONG (kerosene/peroxide) missile and universal tanks.
rcon "setblock 8 60 8 hbm1201machine:launch_pad[facing=north]" >/dev/null
sleep 1
rcon "data merge block 8 60 8 {inventory:{Size:7,Items:[{Slot:0b,id:\"hbm1201machine:missile_strong\",Count:1b},{Slot:3b,id:\"hbm1201resource:fluid_tank_full\",Count:1b,tag:$TANK},{Slot:5b,id:\"hbm1201resource:fluid_tank_full\",Count:1b,tag:$OX}]}}" >/dev/null
sleep 3
pad=$(get "data get block 8 60 8 fuel" | tee -a "$RCON_OUT")
check "small pad loads kerosene from a tank" '1000' "$pad"
pad_ox=$(get "data get block 8 60 8 oxidizer" | tee -a "$RCON_OUT")
check "small pad loads peroxide from a tank" '1000' "$pad_ox"

# Launch table with a pre-built liquid missile and the same containers.
rcon "setblock 20 60 8 hbm1201machine:launch_table[facing=north]" >/dev/null
sleep 1
rcon "data merge block 20 60 8 {inventory:{Size:8,Items:[{Slot:0b,id:\"hbm1201machine:missile_strong\",Count:1b},{Slot:2b,id:\"hbm1201resource:fluid_tank_full\",Count:1b,tag:$TANK},{Slot:3b,id:\"hbm1201resource:fluid_tank_full\",Count:1b,tag:$OX}]}}" >/dev/null
sleep 3
table=$(get "data get block 20 60 8 fuel" | tee -a "$RCON_OUT")
check "launch table loads kerosene for a pre-built missile" '1000' "$table"
table_ox=$(get "data get block 20 60 8 oxidizer" | tee -a "$RCON_OUT")
check "launch table loads peroxide for a pre-built missile" '1000' "$table_ox"

# Large pad with the same setup.
rcon "setblock 40 60 8 hbm1201machine:launch_pad_large[facing=north]" >/dev/null
sleep 1
rcon "data merge block 40 60 8 {inventory:{Size:7,Items:[{Slot:0b,id:\"hbm1201machine:missile_strong\",Count:1b},{Slot:3b,id:\"hbm1201resource:fluid_tank_full\",Count:1b,tag:$TANK},{Slot:5b,id:\"hbm1201resource:fluid_tank_full\",Count:1b,tag:$OX}]}}" >/dev/null
sleep 3
large=$(get "data get block 40 60 8 fuel" | tee -a "$RCON_OUT")
check "large pad loads kerosene from a tank" '1000' "$large"
large_ox=$(get "data get block 40 60 8 oxidizer" | tee -a "$RCON_OUT")
check "large pad loads peroxide from a tank" '1000' "$large_ox"

# Pipe path: the same Forge capability pipes use must accept fluid on a horizontal side.
cap=$(get 'hbm radar pad fill 40 60 8 "hbm1201resource:kerosene" 500' | tee -a "$RCON_OUT")
check "large pad accepts kerosene through the fluid capability" 'filled=500' "$cap"

echo "===== launcher fuel smoke: $fail failure(s) ====="
exit $fail
