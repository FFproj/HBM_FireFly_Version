#!/usr/bin/env bash
# U3 client UI smoke: quick-play a saved world with a battery, reactor controller, fluid tank and
# iron furnace and the newer machine panels, then let UiSmokeProbe open/close the representative
# screens and grab screenshots.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
SERVER_LOG="$LOG_DIR/ui-smoke-$STAMP.server.log"
CLIENT_LOG="$LOG_DIR/ui-smoke-$STAMP.client.log"
RCON_PORT="${RCON_PORT:-25831}"
RCON_PASS="${RCON_PASS:-hbmui}"
UNIVERSE="ui-smoke-universe"
SAVE="UiSmoke"
FLAG="$RUN/ui-smoke.flag"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE" "$RUN/saves/$SAVE"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.ui-smoke-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:flat
set_prop generate-structures false; set_prop spawn-protection 0; set_prop difficulty peaceful
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
SERVER_PID=""
CLIENT_PID=""
cleanup() {
  if [ -n "$SERVER_PID" ]; then
    node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true
    sleep 5; kill "$SERVER_PID" 2>/dev/null || true
  fi
  if [ -n "$CLIENT_PID" ]; then
    kill "$CLIENT_PID" 2>/dev/null || true
    taskkill //T //F //PID "$CLIENT_PID" >/dev/null 2>&1 || true
  fi
  restore_props
  rm -f "$FLAG"
}
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe $UNIVERSE --world smoke" ) > "$SERVER_LOG" 2>&1 &
SERVER_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$SERVER_LOG" 2>/dev/null && break
  kill -0 "$SERVER_PID" 2>/dev/null || { echo "server exited"; tail -20 "$SERVER_LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$SERVER_LOG"; exit 1; }
sleep 3
rcon "gamerule doDaylightCycle false" >/dev/null
rcon "gamerule spawnRadius 0" >/dev/null
rcon "time set day" >/dev/null
rcon "weather clear" >/dev/null
rcon "forceload add -2 -2 90 20" >/dev/null
sleep 1
rcon "setblock 2 -60 4 hbm1201machine:machine_battery[facing=north]" >/dev/null
rcon "setblock 6 -60 4 hbm1201machine:machine_controller[facing=north]" >/dev/null
rcon "setblock 10 -60 4 hbm1201machine:machine_fluidtank[facing=north]" >/dev/null
rcon "setblock 14 -60 4 hbm1201machine:furnace_iron[facing=north]" >/dev/null
rcon "setblock 18 -60 4 hbm1201machine:flow_control_pump[facing=north]" >/dev/null
rcon "setblock 22 -60 4 hbm1201machine:machine_blast_furnace[facing=north]" >/dev/null
rcon "setblock 30 -60 4 hbm1201machine:machine_crystallizer[facing=north]" >/dev/null
rcon "setblock 40 -60 4 hbm1201machine:machine_refinery[facing=north]" >/dev/null
rcon "setblock 60 -60 4 hbm1201machine:machine_supercomputer[facing=north]" >/dev/null
rcon "setblock 72 -60 4 hbm1201machine:machine_rockmill[facing=north]" >/dev/null
rcon "setworldspawn 0 -60 0" >/dev/null
sleep 4
rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$SERVER_PID" 2>/dev/null || true
wait "$SERVER_PID" 2>/dev/null || true
SERVER_PID=""
cp -r "$RUN/$UNIVERSE/smoke" "$RUN/saves/$SAVE"
: > "$FLAG"

( cd "$MACH" && ./gradlew runClient --offline --args="--quickPlaySingleplayer $SAVE" ) > "$CLIENT_LOG" 2>&1 &
CLIENT_PID=$!
e=0
while [ "$e" -lt 240 ]; do
  grep -q '\[hbm-ui-smoke\] done' "$CLIENT_LOG" 2>/dev/null && break
  if grep -q '\[hbm-ui-smoke\] FAIL' "$CLIENT_LOG" 2>/dev/null; then break; fi
  kill -0 "$CLIENT_PID" 2>/dev/null || { echo "client exited"; tail -30 "$CLIENT_LOG"; exit 1; }
  sleep 3; e=$((e+3))
done
sleep 3
kill "$CLIENT_PID" 2>/dev/null || true
taskkill //T //F //PID "$CLIENT_PID" >/dev/null 2>&1 || true
wait "$CLIENT_PID" 2>/dev/null || true
CLIENT_PID=""
rm -f "$FLAG"
rm -rf "$RUN/saves/$SAVE"

FAIL=0
if grep -q '\[hbm-ui-smoke\] done count=12' "$CLIENT_LOG"; then
  echo "  PASS opened and rendered 12 representative screens"
else
  echo "  FAIL ui smoke did not complete"; grep -E '\[hbm-ui-smoke\]' "$CLIENT_LOG" | tail -20; FAIL=1
fi
if grep -qE '\[hbm-ui-smoke\] FAIL' "$CLIENT_LOG"; then
  echo "  FAIL ui smoke reported an error"; grep -E '\[hbm-ui-smoke\] FAIL' "$CLIENT_LOG" | tail -10; FAIL=1
fi
if grep -E 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException|Crash report|Exception in thread "Render thread"' "$CLIENT_LOG" | grep -vq test_energy_block_item; then
  echo "  FAIL client render exception"
  grep -E 'Exception rendering|NoSuchMethodError|NoSuchFieldError|ClassCastException|Crash report|Exception in thread "Render thread"' "$CLIENT_LOG" | head -10
  FAIL=1
else
  echo "  PASS no client render exceptions"
fi
grep -E '\[hbm-ui-smoke\]' "$CLIENT_LOG" | tail -20 || true
echo "client log: $CLIENT_LOG"
[ "$FAIL" -eq 0 ] && echo "[ui-client] PASS" || echo "[ui-client] FAIL"
exit "$FAIL"
