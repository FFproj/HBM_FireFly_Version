#!/usr/bin/env bash
# 868a ecology succession skeleton: stage command, forced conversion, pollution-driven stage.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/ecology-stage-$STAMP.log"
RCON_OUT="$LOG_DIR/ecology-stage-$STAMP.rcon.txt"
UNIVERSE="$RUN/ecology-stage-universe"
RCON_PORT="${RCON_PORT:-25711}"
RCON_PASS="${RCON_PASS:-hbmstage}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.stage-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe ecology-stage-universe --world smoke" ) > "$LOG" 2>&1 &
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
rcon "setblock 4 -60 4 minecraft:grass_block" >/dev/null
rcon "setblock 5 -60 4 minecraft:dirt" >/dev/null
rcon "hbm ecology advance 1 4 -60 4" >/dev/null
rcon "hbm ecology convert 4 -60 4" >/dev/null
out=$(get "execute if block 4 -60 4 hbm1201nuclear:dirt_dead")
if echo "$out" | grep -q 'Test passed'; then echo "  PASS wither grass -> dirt_dead"; else echo "  FAIL wither grass: $out"; FAIL=1; fi

rcon "hbm ecology advance 2 5 -60 4" >/dev/null
rcon "hbm ecology convert 5 -60 4" >/dev/null
out=$(get "execute unless block 5 -60 4 minecraft:dirt")
if echo "$out" | grep -q 'Test passed'; then echo "  PASS mycelium dirt changed"; else echo "  FAIL mycelium dirt: $out"; FAIL=1; fi

out=$(get "hbm ecology debug selftest")
if echo "$out" | grep -q 'selftest PASS'; then echo "  PASS stage selftest"; else echo "  FAIL stage selftest: $out"; FAIL=1; fi

rcon "hbm pollution set poison 40 4 -60 4" >/dev/null
sleep 7
out=$(get "hbm ecology stage 4 -60 4")
if echo "$out" | grep -q 'stage=FUNGUS'; then echo "  PASS pollution -> FUNGUS"; else echo "  FAIL pollution stage: $out"; FAIL=1; fi
rcon "hbm pollution clear" >/dev/null

if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG"; then
  echo "  FAIL server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[ecology-stage] PASS" || echo "[ecology-stage] FAIL"
exit "$FAIL"
