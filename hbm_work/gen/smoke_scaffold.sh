#!/usr/bin/env bash
# P2q steel scaffolds and poles (分析/828).
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/scaffold-$STAMP.log"
RCON_OUT="$LOG_DIR/scaffold-$STAMP.rcon.txt"
UNIVERSE="$RUN/scaffold-universe"
RCON_PORT="${RCON_PORT:-25700}"
RCON_PASS="${RCON_PASS:-hbmscaffold}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.scaffold-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe scaffold-universe --world smoke" ) > "$LOG" 2>&1 &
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
i=0
for color in steel red white yellow; do
  x=$((2 + i * 5))
  rcon "setblock $x -60 4 hbm1201machine:steel_scaffold_${color}[facing=north,vertical=true]" >/dev/null
  out=$(get "execute if block $x -60 4 hbm1201machine:steel_scaffold_${color}[facing=north,vertical=true]" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q 'Test passed'; then echo "  PASS steel_scaffold_$color"; else echo "  FAIL steel_scaffold_$color: $out"; FAIL=1; fi
  i=$((i+1))
done
rcon "setblock 30 -60 4 hbm1201machine:steel_scaffold_steel[facing=east,vertical=false]" >/dev/null
h=$(get "execute if block 30 -60 4 hbm1201machine:steel_scaffold_steel[facing=east,vertical=false]" | tee -a "$RCON_OUT")
if echo "$h" | grep -q 'Test passed'; then echo "  PASS scaffold horizontal state"; else echo "  FAIL scaffold horizontal: $h"; FAIL=1; fi
rcon "setblock 40 -60 4 hbm1201machine:steel_poles[facing=north]" >/dev/null
p=$(get "execute if block 40 -60 4 hbm1201machine:steel_poles[facing=north]" | tee -a "$RCON_OUT")
if echo "$p" | grep -q 'Test passed'; then echo "  PASS steel_poles"; else echo "  FAIL steel_poles: $p"; FAIL=1; fi

if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG"; then
  echo "  FAIL server/recipe exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[scaffold] PASS" || echo "[scaffold] FAIL"
exit "$FAIL"
