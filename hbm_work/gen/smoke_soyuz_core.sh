#!/usr/bin/env bash
# soyuz struct core: builds the 13x13 component pad + concrete legs + scaffold tower around a
# struct_soyuz_core, waits for the 20-tick check, then verifies the launcher conversion.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/soyuzcore-$STAMP.log"
RCON_OUT="$LOG_DIR/soyuzcore-$STAMP.rcon.txt"
UNIVERSE="$RUN/soyuzcore-universe"
RCON_PORT="${RCON_PORT:-25627}"
RCON_PASS="${RCON_PASS:-hbmsoyuzcore}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.soyuzcore-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe soyuzcore-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -8 -8 24 24" >/dev/null

FAIL=0
BUILD="$(get "hbm machine placelauncher 4 -60 4" | tee -a "$RCON_OUT")"
if echo "$BUILD" | grep -Eq '\[placelauncher\] result=(SUCCESS|CONSUME)'; then
  echo "  PASS soyuz: launcher item placement built the pad"
else
  echo "  FAIL soyuz: launcher item placement failed: $BUILD"; FAIL=$((FAIL+1))
fi
sleep 3

if get "execute if block 4 -56 4 hbm1201machine:soyuz_launcher" | grep -q 'Test passed'; then
  echo "  PASS soyuz: launcher placed at y+4"
else
  echo "  FAIL soyuz: no launcher at 4,-56,4"; FAIL=$((FAIL+1))
fi
if get "execute if block 4 -60 4 hbm1201machine:struct_soyuz_core" | grep -q 'Test passed'; then
  echo "  FAIL soyuz: struct core was not consumed"; FAIL=$((FAIL+1))
else
  echo "  PASS soyuz: struct core consumed"
fi
if get "execute if block 7 -60 7 hbm1201machine:machine_part_soyuz_launcher" | grep -q 'Test passed'; then
  echo "  PASS soyuz: launcher multiblock parts placed (bottom leg has collision)"
else
  echo "  FAIL soyuz: no launcher part at 7,-60,7"; FAIL=$((FAIL+1))
fi

BE="$(get "data get block 4 -56 4 behavior" | tee -a "$RCON_OUT")"
if echo "$BE" | grep -q 'Size: 27' && echo "$BE" | grep -q 'kerosene'; then
  echo "  PASS soyuz: launcher has 27 slots + kerosene tank"
else
  echo "  FAIL soyuz: launcher behaviour missing: $BE"; FAIL=$((FAIL+1))
fi

echo "===== soyuz core smoke: $FAIL failure(s) ====="
exit $FAIL
