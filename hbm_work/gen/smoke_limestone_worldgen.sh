#!/usr/bin/env bash
# 870: limestone ore feature loads and places into stone.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/limestone-worldgen-$STAMP.log"
RCON_OUT="$LOG_DIR/limestone-worldgen-$STAMP.rcon.txt"
UNIVERSE="$RUN/limestone-worldgen-universe"
RCON_PORT="${RCON_PORT:-25715}"
RCON_PASS="${RCON_PASS:-hbmlime}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.lime-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe limestone-worldgen-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

FAIL=0
# The vein is a sphere around the origin; a single block layer leaves it nowhere to
# spread vertically and the whole feature can be discarded. Fill a 3D stone pocket.
rcon "fill 0 -64 0 15 -58 15 minecraft:stone" >/dev/null
rcon "place feature hbm1201resource:ore_limestone 8 -61 8" >/dev/null
sleep 2

out=$(get "fill 0 -64 0 15 -58 15 minecraft:air replace hbm1201resource:limestone")
if echo "$out" | grep -qE 'Successfully filled [1-9]'; then
  echo "  PASS limestone feature placed ($out)"
else
  echo "  FAIL limestone feature: $out"; FAIL=1
fi

if grep -qE 'Failed to parse|Unknown feature|Feature placement|Exception in thread "Server thread"|Couldn.t parse loot table' "$LOG"; then
  echo "  FAIL worldgen exceptions"; grep -E 'Failed to parse|Unknown feature|Feature placement|Exception in thread "Server thread"|Couldn.t parse loot table' "$LOG" | head -8; FAIL=1
else
  echo "  PASS no worldgen exceptions"
fi

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[limestone-worldgen] PASS" || echo "[limestone-worldgen] FAIL"
exit "$FAIL"
