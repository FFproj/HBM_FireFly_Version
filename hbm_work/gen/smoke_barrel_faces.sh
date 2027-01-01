#!/usr/bin/env bash
# Barrel per-face config smoke (分析/243 P2b): global mode as default + faceSettings overrides.
#
# Phase 1: global mode 3 (disabled), faceSettings EAST=INPUT
#   -> EAST pipe connects, SOUTH pipe does not.
# Phase 2: global mode 1 (both), faceSettings EAST=NONE
#   -> EAST pipe disconnects, SOUTH pipe connects.
#
#   bash hbm_work/gen/smoke_barrel_faces.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/p2b"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/barrel-faces-$STAMP.log"
RCON_OUT="$LOG_DIR/barrel-faces-$STAMP.rcon.txt"
UNIVERSE="$RUN/barrel-faces-universe"
RCON_PORT="${RCON_PORT:-25602}"
RCON_PASS="${RCON_PASS:-hbmbarrelfaces}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR" "$RUN"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.barrel-faces-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:flat
set_prop generate-structures false; set_prop spawn-protection 0; set_prop difficulty peaceful
grep -q '^eula=true' "$RUN/eula.txt" 2>/dev/null || printf 'eula=true\n' > "$RUN/eula.txt"
GRADLE_PID=""
cleanup() { if [ -n "$GRADLE_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$GRADLE_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*" | tee -a "$RCON_OUT"; }
rcon_raw() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe barrel-faces-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -30 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -30 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -4 -4 12 12" >/dev/null

# Barrel at 4,-60,4; pipes EAST (5,-60,4) and SOUTH (4,-60,5).
rcon "setblock 4 -60 4 hbm1201machine:barrel_steel" >/dev/null
rcon "setblock 5 -60 4 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 4 -60 5 hbm1201machine:fluid_pipe" >/dev/null
rcon 'data merge block 4 -60 4 {behavior:{mode:3}, faceSettings:{"0,0,0|east":{fluid:"INPUT"}}}' >/dev/null
# Force a neighbour update so both pipes recompute their arms.
rcon "setblock 6 -60 4 minecraft:stone" >/dev/null; rcon "setblock 6 -60 4 minecraft:air" >/dev/null
rcon "setblock 4 -60 6 minecraft:stone" >/dev/null; rcon "setblock 4 -60 6 minecraft:air" >/dev/null
sleep 2

arm() { # pipe block, expected arm property, marker position
  rcon_raw "setblock $3 minecraft:air" >/dev/null
  local reply
  reply="$(rcon_raw "execute if block $1 hbm1201machine:fluid_pipe[$2] run setblock $3 minecraft:stone")"
  echo "$reply" | grep -q 'Changed the block' && echo 1 || echo 0
}

EAST_1="$(arm "5 -60 4" "west=true" "0 -60 0")"
SOUTH_1="$(arm "4 -60 5" "north=false" "1 -60 0")"
echo "phase1 east(west=true)=$EAST_1 south(north=false)=$SOUTH_1"

# Phase 2: default both, EAST disabled by the per-face override.
rcon "data merge block 4 -60 4 {behavior:{mode:1}, faceSettings:{\"0,0,0|east\":{fluid:\"NONE\"}}}" >/dev/null
rcon "setblock 6 -60 4 minecraft:stone" >/dev/null; rcon "setblock 6 -60 4 minecraft:air" >/dev/null
rcon "setblock 4 -60 6 minecraft:stone" >/dev/null; rcon "setblock 4 -60 6 minecraft:air" >/dev/null
sleep 2

EAST_2="$(arm "5 -60 4" "west=false" "0 -60 0")"
SOUTH_2="$(arm "4 -60 5" "north=true" "1 -60 0")"
echo "phase2 east(west=false)=$EAST_2 south(north=true)=$SOUTH_2"

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
check() { local n="$1" ok="$2"; if [ "$ok" = "1" ]; then echo "  PASS  $n"; else echo "  FAIL  $n"; FAIL=$((FAIL + 1)); fi; }
check "global NONE + EAST override INPUT connects EAST" "$EAST_1"
check "global NONE leaves SOUTH disconnected" "$SOUTH_1"
check "face override NONE disconnects EAST" "$EAST_2"
check "global BOTH connects SOUTH" "$SOUTH_2"
check "no tick/class errors" "$(! grep -qE 'Exception ticking|VerifyError|Failed to create|Cannot load class' "$LOG" && echo 1 || echo 0)"
echo "[barrel-faces] log: $LOG"
if [ "$FAIL" -eq 0 ]; then echo "[barrel-faces] PASS"; exit 0; fi
echo "[barrel-faces] FAIL=$FAIL"; exit 1
