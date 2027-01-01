#!/usr/bin/env bash
# A5 chungus smoke: 1B mB steam -> 10M mB spent + 1.7B FE in one tick.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/a5-chungus-$STAMP.log"
RCON_OUT="$LOG_DIR/a5-chungus-$STAMP.rcon.txt"
UNIVERSE="$RUN/a5-chungus-universe"
RCON_PORT="${RCON_PORT:-25602}"
RCON_PASS="${RCON_PASS:-hbma5chungus}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.a5-chungus-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe a5-chungus-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -8 -12 14 14" >/dev/null

rcon "setblock 4 -60 4 hbm1201machine:machine_chungus[facing=south]" >/dev/null
sleep 3
rcon "data merge block 4 -60 4 {behavior:{steam:{FluidName:\"hbm1201resource:steam\",Amount:1000000000}}}" >/dev/null
sleep 3
rcon "data get block 4 -60 4 behavior" >/dev/null
rcon "data get block 4 -60 4 energy" >/dev/null
rcon "hbm renderstate 4 -60 4" >/dev/null

for c in "4 -58 8" "6 -60 4" "2 -60 4" "4 -60 -6"; do
  set -- $c
  rcon "execute if block $1 $2 $3 hbm1201machine:machine_part_machine_chungus run data get block 4 -60 4 energy" >/dev/null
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
if grep -q 'FluidName: "hbm1201resource:spentsteam", Amount: [1-9]' "$RCON_OUT"; then
  echo "  PASS steam -> spent steam"; else echo "  FAIL no spent steam"; FAIL=1; fi
if grep -qE 'block data: [1-9][0-9]{6,}L' "$RCON_OUT"; then
  echo "  PASS FE generated"; else echo "  FAIL no FE"; FAIL=1; fi
if grep -q 'machine_chungus.*working=true' "$RCON_OUT"; then
  echo "  PASS working state"; else echo "  WARN working state not observed (one-shot steam dump)"; fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[a5-chungus] PASS" || echo "[a5-chungus] FAIL=$FAIL"
exit "$FAIL"
