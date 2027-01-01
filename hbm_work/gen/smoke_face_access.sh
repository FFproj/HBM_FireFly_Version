#!/usr/bin/env bash
# Per-face connectivity smoke (分析/243 P2a): the addon demo machine denies ITEM on its vertical
# faces (DOWN and UP). Two vanilla hoppers try to insert the same stone: the east one (allowed face)
# succeeds, the one above (denied UP face) keeps its item. Vanilla hoppers cannot face up, so the
# denied side under test is UP. The hoppers are vanilla, which proves the capability is really
# absent rather than filtered inside a behaviour.
#
#   bash hbm_work/gen/smoke_face_access.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
ADDON="$ROOT/hbm1.20.1_addon_template/hbmaddontemplate"
RUN="$ADDON/run"
LOG_DIR="$ROOT/hbm_work/logs/p2a"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/face-access-$STAMP.log"
UNIVERSE="$RUN/face-access-universe"
RCON_PORT="${RCON_PORT:-25582}"
RCON_PASS="${RCON_PASS:-hbmfaceaccess}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR" "$RUN"; rm -rf "$UNIVERSE" "$RUN/face-access-universe"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.face-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false
grep -q '^eula=true' "$RUN/eula.txt" 2>/dev/null || printf 'eula=true\n' > "$RUN/eula.txt"
cleanup() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; if [ -n "${GRADLE_PID:-}" ]; then kill "$GRADLE_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*"; }

echo "[face-access] starting addon server (log: $LOG)"
( cd "$ADDON" && ./gradlew runServer --args="--universe face-access-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
elapsed=0
while [ "$elapsed" -lt 300 ]; do
  if grep -q 'Done (' "$LOG" 2>/dev/null; then break; fi
  if ! kill -0 "$GRADLE_PID" 2>/dev/null; then echo "server exited"; tail -40 "$LOG"; exit 1; fi
  sleep 2; elapsed=$((elapsed + 2))
done
[ "$elapsed" -lt 300 ] || { echo "server did not start"; tail -40 "$LOG"; exit 1; }
sleep 3

rcon "forceload add 0 0 3 3" >/dev/null
# Machine at 20,150,20; hopper EAST (allowed) and hopper ABOVE (denied UP, faces down).
rcon "setblock 20 150 20 hbmaddontemplate:demo_machine[facing=north]" >/dev/null
rcon "setblock 21 150 20 minecraft:hopper[facing=west]" >/dev/null
rcon "setblock 20 151 20 minecraft:hopper[facing=down]" >/dev/null
rcon 'data merge block 21 150 20 {Items:[{Slot:0b,id:"minecraft:stone",Count:1b}]}' >/dev/null
rcon 'data merge block 20 151 20 {Items:[{Slot:0b,id:"minecraft:stone",Count:1b}]}' >/dev/null
sleep 5

EAST="$(rcon "data get block 21 150 20 Items")"
ABOVE="$(rcon "data get block 20 151 20 Items")"
MACHINE="$(rcon "data get block 20 150 20")"
echo "EAST:    $EAST"
echo "ABOVE:   $ABOVE"
echo "MACHINE: $MACHINE"

rcon "save-all" >/dev/null; rcon "stop" >/dev/null; sleep 5
kill "$GRADLE_PID" 2>/dev/null || true; wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
check() { local n="$1" ok="$2"; if [ "$ok" = "1" ]; then echo "  PASS  $n"; else echo "  FAIL  $n"; FAIL=$((FAIL + 1)); fi; }
check "machine placed with shared block entity" "$(echo "$MACHINE" | grep -q 'id: "hbmaddontemplate:machine"' && echo 1 || echo 0)"
check "allowed EAST face accepts the hopper" "$(! echo "$EAST" | grep -q 'minecraft:stone' && echo 1 || echo 0)"
check "denied UP face keeps the hopper item" "$(echo "$ABOVE" | grep -q 'minecraft:stone' && echo 1 || echo 0)"
check "machine received exactly one stone" "$([ "$(echo "$MACHINE" | grep -o 'minecraft:stone' | wc -l)" -eq 1 ] && echo 1 || echo 0)"
check "no tick/class errors" "$(! grep -qE 'Exception ticking|VerifyError|Failed to create|Cannot load class' "$LOG" && echo 1 || echo 0)"
echo "[face-access] log: $LOG"
if [ "$FAIL" -eq 0 ]; then echo "[face-access] PASS"; exit 0; fi
echo "[face-access] FAIL=$FAIL"; exit 1
