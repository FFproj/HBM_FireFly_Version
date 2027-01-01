#!/usr/bin/env bash
# Power batch smoke.
#   A: FEnSU forms its 3x5x5 sliced shell and stores long-range energy
#   B: industrial generator memorial has a block entity (no function)
#   C: old boiler decoration has a block entity
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/power-$STAMP.log"
RCON_OUT="$LOG_DIR/power-$STAMP.rcon.txt"
UNIVERSE="$RUN/power-universe"
RCON_PORT="${RCON_PORT:-25623}"
RCON_PASS="${RCON_PASS:-hbmpower}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.power-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe power-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 40 40" >/dev/null

rcon "setblock 8 -60 8 hbm1201machine:machine_fensu[facing=south]" >/dev/null
rcon "setblock 16 -60 8 hbm1201machine:machine_industrial_generator[facing=south]" >/dev/null
rcon "setblock 20 -60 8 hbm1201machine:old_boiler[facing=south]" >/dev/null
sleep 2
rcon 'data merge block 8 -60 8 {energy:123456789}' >/dev/null
sleep 2

energy=$(get "data get block 8 -60 8 energy" | tee -a "$RCON_OUT")
part=$(get "execute if block 8 -56 8 hbm1201machine:machine_part_machine_fensu" | tee -a "$RCON_OUT")
igen_be=$(get "data get block 16 -60 8" | tee -a "$RCON_OUT")
boiler_be=$(get "data get block 20 -60 8" | tee -a "$RCON_OUT")

fail=0
if echo "$part" | grep -q 'Test passed'; then echo "  PASS FEnSU formed its sliced shell"; else echo "  FAIL FEnSU part missing: $part"; fail=$((fail+1)); fi
if echo "$energy" | grep -q '123456789'; then echo "  PASS FEnSU stores energy"; else echo "  FAIL FEnSU energy: $energy"; fail=$((fail+1)); fi
if echo "$igen_be" | grep -qi 'no block entity\|does not have'; then echo "  FAIL industrial generator missing BE: $igen_be"; fail=$((fail+1)); else echo "  PASS industrial generator memorial has a BE"; fi
if echo "$boiler_be" | grep -qi 'no block entity\|does not have'; then echo "  FAIL old boiler missing BE: $boiler_be"; fail=$((fail+1)); else echo "  PASS old boiler has a BE"; fi

echo "===== power smoke: $fail failure(s) ====="
exit $fail
