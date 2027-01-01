#!/usr/bin/env bash
# 1037 L19: chainlink fence, meteor pillar and meteor battery.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/l19-deco-$STAMP.log"
RCON_OUT="$LOG_DIR/l19-deco-$STAMP.rcon.txt"
UNIVERSE="$RUN/l19-deco-universe"
RCON_PORT="${RCON_PORT:-25729}"
RCON_PASS="${RCON_PASS:-hbml19}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.l19-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe l19-deco-universe --world smoke" ) > "$LOG" 2>&1 &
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
check_block() { # blockstate pos
  rcon "setblock $2 $1" >/dev/null
  local out
  out=$(get "execute if block $2 $1" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q 'Test passed'; then echo "  PASS $1"; else echo "  FAIL $1: $out"; FAIL=1; fi
}
check_block "hbm1201machine:meteor_pillar[axis=y]" "0 -60 4"
check_block "hbm1201machine:meteor_pillar[axis=x]" "4 -60 4"
check_block "hbm1201machine:meteor_battery" "8 -60 4"

# Fence connection: two adjacent fences must connect east/west.
rcon "setblock 12 -60 4 hbm1201machine:fence_metal" >/dev/null
rcon "setblock 13 -60 4 hbm1201machine:fence_metal" >/dev/null
sleep 1
out=$(get "execute if block 12 -60 4 hbm1201machine:fence_metal[east=true]" | tee -a "$RCON_OUT")
if echo "$out" | grep -q 'Test passed'; then
  echo "  PASS fence connects east"
else
  echo "  FAIL fence connection: $out"; FAIL=1
fi

out=$(get "hbm features recipe hbm1201machine:crafting_deco/fence_metal" | tee -a "$RCON_OUT")
if echo "$out" | grep -q 'present=true'; then
  echo "  PASS fence recipe"
else
  echo "  FAIL fence recipe: $out"; FAIL=1
fi

for id in hbm1201machine:fence_metal hbm1201machine:meteor_pillar hbm1201machine:meteor_battery; do
  out=$(get "hbm features item $id" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q 'visible=true'; then echo "  PASS visible $id"; else echo "  FAIL visible $id: $out"; FAIL=1; fi
done

if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Unable to load model' "$LOG"; then
  echo "  FAIL server/resource exceptions"
  grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Unable to load model' "$LOG" | head -5
  FAIL=1
else
  echo "  PASS no server/resource exceptions"
fi
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[l19-deco] PASS" || echo "[l19-deco] FAIL"
exit "$FAIL"
