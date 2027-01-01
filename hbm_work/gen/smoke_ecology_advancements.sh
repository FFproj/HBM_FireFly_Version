#!/usr/bin/env bash
# 876: ecology advancement JSON files load without parse errors.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/ecology-adv-$STAMP.log"
UNIVERSE="$RUN/ecology-adv-universe"
RCON_PORT="${RCON_PORT:-25721}"
RCON_PASS="${RCON_PASS:-hbmadv}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.adv-bak"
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
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*" >/dev/null; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe ecology-adv-universe --world smoke" ) > "$LOG" 2>&1 &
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
count=$(find "$MACH/src/main/resources/data/hbm1201nuclear/advancements/ecology" -name '*.json' | wc -l)
if [ "$count" -eq 8 ]; then echo "  PASS 8 advancement files"; else echo "  FAIL advancement count=$count"; FAIL=1; fi
if grep -qE 'Failed to parse advancement|Couldn.t parse advancement|Unknown advancement|Error while parsing advancement' "$LOG"; then
  echo "  FAIL advancement parse errors"; grep -E 'Failed to parse advancement|Couldn.t parse advancement|Unknown advancement|Error while parsing advancement' "$LOG" | head -8; FAIL=1
else
  echo "  PASS no advancement parse errors"
fi

rcon "stop"
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
[ "$FAIL" -eq 0 ] && echo "[ecology-adv] PASS" || echo "[ecology-adv] FAIL"
exit "$FAIL"
