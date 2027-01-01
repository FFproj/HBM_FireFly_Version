#!/usr/bin/env bash
# Scheduled-nuke persistence: queue a blast, stop the server before it finishes, restart, and the
# blast must still be pending (old EntityNukeExplosionMK5 was a saved entity). Clears it afterwards.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/nuke-persist-$STAMP.log"
RCON_OUT="$LOG_DIR/nuke-persist-$STAMP.rcon.txt"
UNIVERSE="$RUN/nuke-persist-universe"
RCON_PORT="${RCON_PORT:-25628}"
RCON_PASS="${RCON_PASS:-hbmnuke}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.nukebak"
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
get() { timeout 40 node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }

launch() {
  ( cd "$MACH" && ./gradlew runServer --offline --args="--universe nuke-persist-universe --world smoke" ) > "$LOG" 2>&1 &
  GRADLE_PID=$!
  local e=0
  while [ "$e" -lt 300 ]; do
    grep -q 'Done (' "$LOG" 2>/dev/null && break
    kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -30 "$LOG"; exit 1; }
    sleep 2; e=$((e+2))
  done
  [ "$e" -lt 300 ] || { echo "server timeout"; tail -30 "$LOG"; exit 1; }
  sleep 3
}

echo "== first launch: queue and stop"
launch
QUEUED="$(get "hbm explosion debug nuke 0 -59 0 80" | tee -a "$RCON_OUT")"
echo "  $QUEUED"
BEFORE="$(get "hbm explosion debug pending" | tee -a "$RCON_OUT")"
echo "  $BEFORE"
get "stop" >/dev/null 2>&1 || true
sleep 12
kill "$GRADLE_PID" 2>/dev/null || true
sleep 2
GRADLE_PID=""

echo "== second launch: the blast must still be pending"
launch
AFTER="$(get "hbm explosion debug pending" | tee -a "$RCON_OUT")"
echo "  $AFTER"
CLEAR="$(get "hbm explosion debug clear" | tee -a "$RCON_OUT")"
echo "  $CLEAR"
get "stop" >/dev/null 2>&1 || true
sleep 8
kill "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

if echo "$BEFORE" | grep -q 'pending=[1-9]' && echo "$AFTER" | grep -q 'pending=[1-9]'; then
  echo "smoke_nuke_persist: PASS (pending before/after restart)"
  exit 0
fi
echo "smoke_nuke_persist: FAIL before=$BEFORE after=$AFTER log=$LOG"
exit 1
