#!/usr/bin/env bash
# P0i metal apples (分析/810): properties and recipes.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/apples-$STAMP.log"
RCON_OUT="$LOG_DIR/apples-$STAMP.rcon.txt"
UNIVERSE="$RUN/apples-universe"
RCON_PORT="${RCON_PORT:-25682}"
RCON_PASS="${RCON_PASS:-hbmapples}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.apples-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe apples-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

lead=$(get "hbm radar food hbm1201resource:apple_lead" | tee -a "$RCON_OUT")
sa=$(get "hbm radar food hbm1201resource:apple_schrabidium_ingot" | tee -a "$RCON_OUT")
eu=$(get "hbm radar food hbm1201resource:apple_euphemium" | tee -a "$RCON_OUT")

FAIL=0
check_recipe() {
  local id="$1" item="$2" count="$3" out
  out=$(get "hbm radar recipe $id" | tee -a "$RCON_OUT")
  if echo "$out" | grep -qE "result=$item count=$count"; then echo "  PASS recipe $id"
  else echo "  FAIL recipe $id: $out"; FAIL=1; fi
}
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG"; then
  echo "  FAIL server/recipe exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
if echo "$lead" | grep -q 'nutrition=5 saturation=0.0 alwaysEat=true'; then echo "  PASS lead apple"; else echo "  FAIL lead: $lead"; FAIL=1; fi
if echo "$sa" | grep -q 'nutrition=20 saturation=100.0 alwaysEat=true'; then echo "  PASS schrabidium ingot apple"; else echo "  FAIL sa: $sa"; FAIL=1; fi
if echo "$eu" | grep -q 'nutrition=20 saturation=100.0 alwaysEat=true'; then echo "  PASS euphemium apple"; else echo "  FAIL eu: $eu"; FAIL=1; fi

for n in apple_lead apple_lead_ingot apple_lead_block apple_schrabidium apple_schrabidium_ingot apple_schrabidium_block apple_euphemium; do
  check_recipe "hbm1201machine:food/$n" "hbm1201resource:$n" 1
done

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[apples] PASS" || echo "[apples] FAIL"
exit "$FAIL"
