#!/usr/bin/env bash
# P0h quirky foods + recipes (分析/809).
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/special-food-$STAMP.log"
RCON_OUT="$LOG_DIR/special-food-$STAMP.rcon.txt"
UNIVERSE="$RUN/special-food-universe"
RCON_PORT="${RCON_PORT:-25681}"
RCON_PASS="${RCON_PASS:-hbmsfood}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.sfood-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe special-food-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

cotton=$(get "hbm radar food hbm1201resource:cotton_candy" | tee -a "$RCON_OUT")
tem=$(get "hbm radar food hbm1201resource:tem_flakes" | tee -a "$RCON_OUT")
pancake=$(get "hbm radar food hbm1201resource:pancake" | tee -a "$RCON_OUT")
stew=$(get "hbm radar food hbm1201resource:loop_stew" | tee -a "$RCON_OUT")
schnitzel=$(get "hbm radar food hbm1201resource:schnitzel_vegan" | tee -a "$RCON_OUT")
marsh=$(get "hbm radar food hbm1201resource:marshmallow" | tee -a "$RCON_OUT")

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
if echo "$cotton" | grep -q 'nutrition=5 saturation=0.25 alwaysEat=true'; then echo "  PASS cotton candy"; else echo "  FAIL cotton: $cotton"; FAIL=1; fi
if echo "$tem" | grep -q 'nutrition=0 saturation=0.0 alwaysEat=true'; then echo "  PASS tem flakes"; else echo "  FAIL tem: $tem"; FAIL=1; fi
if echo "$pancake" | grep -q 'nutrition=20 saturation=1.0 alwaysEat=true'; then echo "  PASS pancake"; else echo "  FAIL pancake: $pancake"; FAIL=1; fi
if echo "$stew" | grep -q 'nutrition=10 saturation=0.5'; then echo "  PASS loop stew"; else echo "  FAIL stew: $stew"; FAIL=1; fi
if echo "$schnitzel" | grep -q 'nutrition=0'; then echo "  PASS vegan schnitzel"; else echo "  FAIL schnitzel: $schnitzel"; FAIL=1; fi
if echo "$marsh" | grep -q 'is not food'; then echo "  PASS marshmallow is a plain item"; else echo "  FAIL marshmallow: $marsh"; FAIL=1; fi

check_recipe "hbm1201machine:food/cotton_candy" "hbm1201resource:cotton_candy" 2
check_recipe "hbm1201machine:food/pancake" "hbm1201resource:pancake" 1
check_recipe "hbm1201machine:food/loop_stew" "hbm1201resource:loop_stew" 1
check_recipe "hbm1201machine:food/marshmallow" "hbm1201resource:marshmallow" 1

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[special-food] PASS" || echo "[special-food] FAIL"
exit "$FAIL"
