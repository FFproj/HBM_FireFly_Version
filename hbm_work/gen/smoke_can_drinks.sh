#!/usr/bin/env bash
# P0f canned drinks (分析/807): registration and can kinds.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/can-drinks-$STAMP.log"
RCON_OUT="$LOG_DIR/can-drinks-$STAMP.rcon.txt"
UNIVERSE="$RUN/can-drinks-universe"
RCON_PORT="${RCON_PORT:-25679}"
RCON_PASS="${RCON_PASS:-hbmcandrinks}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.candrinks-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe can-drinks-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

smart=$(get "hbm radar food hbm1201resource:can_smart" | tee -a "$RCON_OUT")
luna=$(get "hbm radar food hbm1201resource:can_luna" | tee -a "$RCON_OUT")
breen=$(get "hbm radar food hbm1201resource:can_breen" | tee -a "$RCON_OUT")
empty=$(get "hbm radar food hbm1201resource:can_empty" | tee -a "$RCON_OUT")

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
if echo "$smart" | grep -q 'alwaysEat=true.*can=SMART'; then echo "  PASS smart drink registered"; else echo "  FAIL smart: $smart"; FAIL=1; fi
if echo "$luna" | grep -q 'alwaysEat=true.*can=LUNA'; then echo "  PASS luna drink registered"; else echo "  FAIL luna: $luna"; FAIL=1; fi
if echo "$breen" | grep -q 'alwaysEat=true.*can=BREEN'; then echo "  PASS breen drink registered"; else echo "  FAIL breen: $breen"; FAIL=1; fi
if echo "$empty" | grep -q 'is not food'; then echo "  PASS empty can is a plain item"; else echo "  FAIL empty can: $empty"; FAIL=1; fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[can-drinks] PASS" || echo "[can-drinks] FAIL"
exit "$FAIL"
