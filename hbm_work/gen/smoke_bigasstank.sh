#!/usr/bin/env bash
# P1f big-ass tank (分析/796).
#   A: 1,000,000 mB water stored and exposed through the barrel menu
#   B: a 20,000,000 mB injection is clamped to the 16,000,000 mB capacity
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/bigasstank-$STAMP.log"
RCON_OUT="$LOG_DIR/bigasstank-$STAMP.rcon.txt"
UNIVERSE="$RUN/bigasstank-universe"
RCON_PORT="${RCON_PORT:-25668}"
RCON_PASS="${RCON_PASS:-hbmbattank}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.bigasstank-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe bigasstank-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -16 -16 96 32" >/dev/null

rcon "setblock 4 -60 4 hbm1201machine:machine_bigasstank[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{mode:1,tank_type:"minecraft:water",tank:{FluidName:"minecraft:water",Amount:1000000}}}' >/dev/null

rcon "setblock 24 -60 4 hbm1201machine:machine_bigasstank[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {behavior:{mode:0,tank_type:"minecraft:water",tank:{FluidName:"minecraft:water",Amount:20000000}}}' >/dev/null

sleep 3
be_a=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
be_b=$(get "data get block 24 -60 4 behavior" | tee -a "$RCON_OUT")
menu_a=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG"; then
  echo "  FAIL server/recipe exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
if echo "$be_a" | grep -q 'Amount: 1000000' && echo "$be_a" | grep -q 'mode: 1'; then
  echo "  PASS 1,000,000 mB stored and mode preserved"
else
  echo "  FAIL tank A: $(echo "$be_a" | tail -3)"; FAIL=1
fi
if echo "$be_b" | grep -q 'Amount: 16000000'; then
  echo "  PASS 20,000,000 mB injection clamped to the 16,000,000 capacity"
else
  echo "  FAIL tank B: $(echo "$be_b" | tail -3)"; FAIL=1
fi
if echo "$menu_a" | grep -q 'custom menu BarrelMenu' && echo "$menu_a" | grep -qE 'data=[0-9]+:'; then
  echo "  PASS big tank reuses the barrel menu"
else
  echo "  FAIL barrel menu probe: $menu_a"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[bigasstank] PASS" || echo "[bigasstank] FAIL"
exit "$FAIL"
