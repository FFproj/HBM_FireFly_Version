#!/usr/bin/env bash
# P0a simple foods (分析/802): registered food properties.
#   lemon 3/0.5, fooditem 2/5, mucho_mango 10/0.6 always-eat + speed.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/food-$STAMP.log"
RCON_OUT="$LOG_DIR/food-$STAMP.rcon.txt"
UNIVERSE="$RUN/food-universe"
RCON_PORT="${RCON_PORT:-25674}"
RCON_PASS="${RCON_PASS:-hbmfood}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.food-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe food-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

lemon=$(get "hbm radar food hbm1201resource:lemon" | tee -a "$RCON_OUT")
fooditem=$(get "hbm radar food hbm1201resource:fooditem" | tee -a "$RCON_OUT")
mango=$(get "hbm radar food hbm1201resource:mucho_mango" | tee -a "$RCON_OUT")
sandwich=$(get "hbm radar food hbm1201resource:static_sandwich" | tee -a "$RCON_OUT")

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
if echo "$lemon" | grep -q 'nutrition=3 saturation=0.5 alwaysEat=false'; then
  echo "  PASS lemon food properties"
else
  echo "  FAIL lemon: $lemon"; FAIL=1
fi
if echo "$fooditem" | grep -q 'nutrition=2 saturation=5.0 alwaysEat=false'; then
  echo "  PASS fooditem food properties"
else
  echo "  FAIL fooditem: $fooditem"; FAIL=1
fi
if echo "$mango" | grep -q 'nutrition=10 saturation=0.6 alwaysEat=true effects=1'; then
  echo "  PASS mucho mango is always-edible with one effect"
else
  echo "  FAIL mango: $mango"; FAIL=1
fi
if echo "$sandwich" | grep -q 'nutrition=6 saturation=1.0'; then
  echo "  PASS static sandwich food properties"
else
  echo "  FAIL sandwich: $sandwich"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[food] PASS" || echo "[food] FAIL"
exit "$FAIL"
