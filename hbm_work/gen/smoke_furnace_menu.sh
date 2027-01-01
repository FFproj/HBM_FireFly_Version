#!/usr/bin/env bash
# MenuDataBuilder pilot smoke (CMD-250): the first-party iron furnace menu now builds its six data
# slots through MenuDataBuilder. The dev-only /hbm gui probe reports the menu class and every data
# slot value server-side, so this checks that the migrated suppliers still expose progress,
# process time, burn/burn-max, smelting flag and speed level.
#
#   bash hbm_work/gen/smoke_furnace_menu.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/align"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/furnace-menu-$STAMP.log"
RCON_OUT="$LOG_DIR/furnace-menu-$STAMP.rcon.txt"
UNIVERSE="$RUN/furnace-menu-universe"
RCON_PORT="${RCON_PORT:-25640}"
RCON_PASS="${RCON_PASS:-hbmfurnacemenu}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.furnace-menu-bak"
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
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1" | tee -a "$RCON_OUT"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe furnace-menu-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -25 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -25 "$LOG"; exit 1; }
sleep 3

rcon "forceload add 0 0 16 16" >/dev/null
rcon "setblock 4 -60 4 hbm1201machine:furnace_iron[facing=north]" >/dev/null
sleep 1
# input=iron_ore, fuel=coal; 160-tick base processing and 1600-tick coal burn.
rcon 'data merge block 4 -60 4 {behavior:{inventory:{Size:5,Items:[{Slot:0b,id:"minecraft:iron_ore",Count:3b},{Slot:1b,id:"minecraft:coal",Count:3b}]}}}' >/dev/null
sleep 3
PROBE="$(get 'hbm gui probe 4 -60 4')"

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 5
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
check() { local n="$1" ok="$2"; if [ "$ok" = "1" ]; then echo "  PASS  $n"; else echo "  FAIL  $n"; FAIL=$((FAIL + 1)); fi; }

if grep -qE 'Exception ticking|VerifyError|NoClassDefFoundError|Invalid packet' "$LOG"; then
  echo "  FAIL  no server exceptions"
  grep -E 'Exception ticking|VerifyError|NoClassDefFoundError|Invalid packet' "$LOG" | head -5
  FAIL=$((FAIL + 1))
else
  echo "  PASS  no server exceptions"
fi

DATA="$(echo "$PROBE" | grep -oE 'data=[0-9]+:[0-9,]+' | head -1)"
VALUES="${DATA#*:}"
IFS=',' read -r P PT B MB SM SP <<< "$VALUES"

check "menu is FurnaceIronMenu" "$(echo "$PROBE" | grep -q 'custom menu FurnaceIronMenu' && echo 1 || echo 0)"
check "six data slots registered" "$(echo "$PROBE" | grep -q 'data=6:' && echo 1 || echo 0)"
check "progress advanced" "$([ -n "${P:-}" ] && [ "$P" -gt 0 ] && echo 1 || echo 0)"
check "process time is 160" "$([ -n "${PT:-}" ] && [ "$PT" -eq 160 ] && echo 1 || echo 0)"
check "fuel is burning" "$([ -n "${B:-}" ] && [ "$B" -gt 0 ] && echo 1 || echo 0)"
check "max burn time is positive" "$([ -n "${MB:-}" ] && [ "$MB" -gt 0 ] && echo 1 || echo 0)"
check "smelting flag set" "$([ -n "${SM:-}" ] && [ "$SM" -eq 1 ] && echo 1 || echo 0)"
check "speed level is 0" "$([ -n "${SP:-}" ] && [ "$SP" -eq 0 ] && echo 1 || echo 0)"
echo "probe: $PROBE"
echo "log: $LOG"; echo "rcon: $RCON_OUT"
if [ "$FAIL" -eq 0 ]; then echo "[furnace-menu] PASS"; exit 0; fi
echo "[furnace-menu] FAIL=$FAIL"; exit 1
