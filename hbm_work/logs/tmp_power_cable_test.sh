#!/usr/bin/env bash
# Diagnostic: place cables/pipes next to the newly typed power/fluid machines and read the
# connection arms. Uses /setblock (bypasses the player placement path) so it isolates the
# gating logic. Results are printed as PASS/FAIL per expectation.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/power-cable-$STAMP.log"
RCON_OUT="$LOG_DIR/power-cable-$STAMP.rcon.txt"
UNIVERSE="$RUN/power-cable-universe"
RCON_PORT="${RCON_PORT:-25621}"
RCON_PASS="${RCON_PASS:-hbmpowercable}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.power-cable-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe power-cable-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 80 80" >/dev/null

# place <x> <y> <z> <machine> then wait for slice parts
place() { rcon "setblock $1 $2 $3 hbm1201machine:$4[facing=south]" >/dev/null; sleep 3; }
# probe <marker> <cablepos x y z> <state>   (marker shows up in rcon output if true)
probe() { rcon "execute if block $2 $3 $4 $5 run setblock 0 150 0 minecraft:stone" >/dev/null; }
nudge() { rcon "setblock $1 $2 $3 minecraft:stone" >/dev/null; rcon "setblock $1 $2 $3 minecraft:air" >/dev/null; }
expect() { # name marker pattern
  if grep -q "Changed the block at 0, 150, 0" "$RCON_OUT" && grep -q "$1" "$LOG_DIR/.power-cable-$1.flag" 2>/dev/null; then :; fi
}

mark() { echo "$1" >> "$LOG_DIR/.power-cable-marks"; }
reset_marks() { : > "$RCON_OUT"; }

# ---- A: heater_electric (10,150,10), port (0,0,2)=SOUTH -> cable at (10,150,13), north arm
place 10 150 10 heater_electric
rcon "setblock 10 150 13 hbm1201machine:cable" >/dev/null; nudge 10 150 14
rcon "execute if block 10 150 13 hbm1201machine:cable[north=true] run setblock 0 150 1 minecraft:stone" >/dev/null
rcon "setblock 10 150 13 minecraft:air" >/dev/null
# wrong face: east of the port (11,150,12), west arm must be false
rcon "setblock 11 150 12 hbm1201machine:cable" >/dev/null; nudge 12 150 12
rcon "execute if block 11 150 12 hbm1201machine:cable[west=true] run setblock 0 150 2 minecraft:stone" >/dev/null
rcon "setblock 11 150 12 minecraft:air" >/dev/null

# ---- B: epress (20,150,10), master port -> cable at (21,150,10), west arm
place 20 150 10 machine_epress
rcon "setblock 21 150 10 hbm1201machine:cable" >/dev/null; nudge 22 150 10
rcon "execute if block 21 150 10 hbm1201machine:cable[west=true] run setblock 0 150 3 minecraft:stone" >/dev/null
rcon "setblock 21 150 10 minecraft:air" >/dev/null

# ---- C: arc furnace (30,150,10), port (1,0,2)=SOUTH -> cable at (31,150,13), north arm
place 30 150 10 machine_arc_furnace
rcon "setblock 31 150 13 hbm1201machine:cable" >/dev/null; nudge 31 150 14
rcon "execute if block 31 150 13 hbm1201machine:cable[north=true] run setblock 0 150 4 minecraft:stone" >/dev/null
rcon "setblock 31 150 13 minecraft:air" >/dev/null

# ---- D: stirling (40,150,10) -> cable at (41,150,10), west arm
place 40 150 10 machine_stirling
rcon "setblock 41 150 10 hbm1201machine:cable" >/dev/null; nudge 42 150 10
rcon "execute if block 41 150 10 hbm1201machine:cable[west=true] run setblock 0 150 5 minecraft:stone" >/dev/null
rcon "setblock 41 150 10 minecraft:air" >/dev/null

# ---- E: boiler (50,150,10), port (1,0,0)=EAST -> cable/pipe at (52,150,10), west arm
place 50 150 10 machine_boiler
rcon "setblock 52 150 10 hbm1201machine:cable" >/dev/null; nudge 53 150 10
rcon "execute if block 52 150 10 hbm1201machine:cable[west=true] run setblock 0 150 6 minecraft:stone" >/dev/null
rcon "setblock 52 150 10 minecraft:air" >/dev/null
rcon "setblock 52 150 10 hbm1201machine:fluid_pipe" >/dev/null; nudge 53 150 10
rcon "execute if block 52 150 10 hbm1201machine:fluid_pipe[west=true] run setblock 0 150 7 minecraft:stone" >/dev/null
rcon "setblock 52 150 10 minecraft:air" >/dev/null

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError' "$LOG" | head -5; FAIL=1
else echo "  PASS no server exceptions"; fi
check() { # expected(name) marker condition
  if grep -q "Changed the block at 0, 150, $2" "$RCON_OUT"; then
    echo "  PASS $1"
  else
    echo "  FAIL $1 (marker $2 not set)"; FAIL=1
  fi
}
check "heater_electric south cable arm" 1
check "epress west cable arm" 3
check "arc furnace south cable arm" 4
check "stirling west cable arm" 5
check "boiler east pipe arm (fluid)" 7
# negative: heater wrong face and boiler cable must NOT connect
if grep -q "Changed the block at 0, 150, 2" "$RCON_OUT"; then
  echo "  FAIL heater_electric wrong face accepted a cable"; FAIL=1
else echo "  PASS heater_electric wrong face rejects cable"; fi
if grep -q "Changed the block at 0, 150, 6" "$RCON_OUT"; then
  echo "  FAIL boiler port accepted a cable"; FAIL=1
else echo "  PASS boiler port rejects cable"; fi

echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[power-cable] PASS" || echo "[power-cable] FAIL=$FAIL"
exit "$FAIL"
