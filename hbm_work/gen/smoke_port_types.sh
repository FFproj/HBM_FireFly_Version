#!/usr/bin/env bash
# Phase 3 smoke: legacy port type gating on an industrial turbine.
#   steam port (FLUID) must accept a pipe but reject a cable
#   power port (ENERGY) must accept a cable but reject a pipe
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/port-types-$STAMP.log"
RCON_OUT="$LOG_DIR/port-types-$STAMP.rcon.txt"
UNIVERSE="$RUN/port-types-universe"
RCON_PORT="${RCON_PORT:-25606}"
RCON_PASS="${RCON_PASS:-hbmporttypes}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.port-types-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe port-types-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -4 -4 14 14" >/dev/null

# Industrial turbine at (4,-60,4), south: structure x 3..5, y -60..-58, z 1..7.
# Steam port (1,0,3) -> (5,-60,7); old connDir EAST, cable/pipe at (6,-60,7), WEST arm.
# Power port (0,1,-3) -> (4,-59,1); old connDir NORTH, cable/pipe at (4,-59,0), SOUTH arm.
rcon "setblock 4 -60 4 hbm1201machine:machine_industrial_turbine[facing=south]" >/dev/null
sleep 3

# 1) FLUID port: cable must NOT connect.
rcon "setblock 6 -60 7 hbm1201machine:cable" >/dev/null
rcon "setblock 6 -60 6 minecraft:stone" >/dev/null
rcon "setblock 6 -60 6 minecraft:air" >/dev/null
rcon "execute if block 6 -60 7 hbm1201machine:cable[west=true] run setblock 0 -60 0 minecraft:stone" >/dev/null
rcon "setblock 6 -60 7 minecraft:air" >/dev/null

# 2) FLUID port: pipe must connect.
rcon "setblock 6 -60 7 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 6 -60 6 minecraft:stone" >/dev/null
rcon "setblock 6 -60 6 minecraft:air" >/dev/null
rcon "execute if block 6 -60 7 hbm1201machine:fluid_pipe[west=true] run setblock 0 -60 1 minecraft:stone" >/dev/null
rcon "setblock 6 -60 7 minecraft:air" >/dev/null

# 3) ENERGY port: cable must connect.
rcon "setblock 4 -59 0 hbm1201machine:cable" >/dev/null
rcon "setblock 4 -59 -1 minecraft:stone" >/dev/null
rcon "setblock 4 -59 -1 minecraft:air" >/dev/null
rcon "execute if block 4 -59 0 hbm1201machine:cable[south=true] run setblock 0 -60 2 minecraft:stone" >/dev/null
rcon "setblock 4 -59 0 minecraft:air" >/dev/null

# 4) ENERGY port: pipe must NOT connect.
rcon "setblock 4 -59 0 hbm1201machine:fluid_pipe" >/dev/null
rcon "setblock 4 -59 -1 minecraft:stone" >/dev/null
rcon "setblock 4 -59 -1 minecraft:air" >/dev/null
rcon "execute if block 4 -59 0 hbm1201machine:fluid_pipe[south=true] run setblock 0 -60 3 minecraft:stone" >/dev/null
rcon "setblock 4 -59 0 minecraft:air" >/dev/null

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
if grep -q 'Changed the block at 0, -60, 0' "$RCON_OUT"; then
  echo "  FAIL steam port accepted a cable"; FAIL=1; else echo "  PASS steam port rejects cable"; fi
if grep -q 'Changed the block at 0, -60, 1' "$RCON_OUT"; then
  echo "  PASS steam port accepts pipe"; else echo "  FAIL steam port rejected pipe"; FAIL=1; fi
if grep -q 'Changed the block at 0, -60, 2' "$RCON_OUT"; then
  echo "  PASS power port accepts cable"; else echo "  FAIL power port rejected cable"; FAIL=1; fi
if grep -q 'Changed the block at 0, -60, 3' "$RCON_OUT"; then
  echo "  FAIL power port accepted a pipe"; FAIL=1; else echo "  PASS power port rejects pipe"; fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[port-types] PASS" || echo "[port-types] FAIL=$FAIL"
exit "$FAIL"
