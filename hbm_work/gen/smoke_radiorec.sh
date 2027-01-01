#!/usr/bin/env bash
# Radio batch A2 smoke: FM Radio (radiorec) + RTTY test channel.
#   - built-in channel 2012-08-06 publishes Song of Storms; the receiver plays notes
#     (cumulative counter in the status line) and keeps channel/isOn in NBT;
#   - the custom RadioRecMenu builds server-side (/hbm gui probe);
#   - switching isOn off stops the counter.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/radiorec-$STAMP.log"
RCON_OUT="$LOG_DIR/radiorec-$STAMP.rcon.txt"
UNIVERSE="$RUN/radiorec-universe"
RCON_PORT="${RCON_PORT:-25629}"
RCON_PASS="${RCON_PASS:-hbmradio}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.radio-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe radiorec-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 64 64" >/dev/null

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }
notes() { echo "$1" | grep -oE '\([0-9]+ notes\)' | grep -oE '[0-9]+' | head -1; }

rcon "setblock 8 60 8 hbm1201machine:radiorec[facing=south]" >/dev/null
rcon 'data merge block 8 60 8 {behavior:{channel:"2012-08-06",isOn:1b}}' >/dev/null
sleep 1

probe=$(get "hbm machine probe 8 60 8" | tee -a "$RCON_OUT")
check "radiorec behaviour registered" 'behavior=RadioRecBehavior' "$probe"
check "test channel is shown as ON" '2012-08-06.*ON' "$probe"

stored=$(get 'data get block 8 60 8 behavior.channel' | tee -a "$RCON_OUT")
check "channel persisted in NBT" '2012-08-06' "$stored"
storedon=$(get 'data get block 8 60 8 behavior.isOn' | tee -a "$RCON_OUT")
check "isOn persisted in NBT" '1b' "$storedon"

# The counter is cumulative; poll until the test song produces at least one note.
played=0
for attempt in $(seq 1 20); do
  p=$(get "hbm machine probe 8 60 8")
  n=$(notes "$p")
  if [ -n "$n" ] && [ "$n" -gt 0 ]; then played=$n; break; fi
  sleep 0.25
done
if [ "$played" -gt 0 ]; then
  echo "  PASS RTTY notes played (counter $played)"
else
  echo "  FAIL no notes were played"; fail=$((fail+1))
fi

menu=$(get "hbm gui probe 8 60 8" | tee -a "$RCON_OUT")
check "custom RadioRecMenu builds" 'custom menu RadioRecMenu' "$menu"

# Turning it off must freeze the counter.
rcon 'data merge block 8 60 8 {behavior:{isOn:0b}}' >/dev/null
sleep 1
before=$(notes "$(get "hbm machine probe 8 60 8")")
sleep 1
after=$(notes "$(get "hbm machine probe 8 60 8")")
if [ -n "$before" ] && [ -n "$after" ] && [ "$before" = "$after" ]; then
  echo "  PASS notes stop while OFF (counter $after)"
else
  echo "  FAIL counter kept moving while OFF: before='$before' after='$after'"; fail=$((fail+1))
fi

echo "===== radiorec smoke: $fail failure(s) ====="
exit $fail
