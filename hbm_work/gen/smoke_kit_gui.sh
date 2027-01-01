#!/usr/bin/env bash
# Declarative kit GUI smoke (分析/241 P3), on the addon template server.
#
# The dev-only /hbm gui probe command builds the real CoreMachineMenu server-side and reports the
# bound machine slots, tank data, energy, progress, duration, status, button states and spec size.
# /hbm gui button presses a declarative toggle; /hbm gui quickmove checks both shift-click
# directions. A machine with a custom menu reports the addon menu class instead. The client screen
# itself is verified by client startup + in-game acceptance.
#
#   bash hbm_work/gen/smoke_kit_gui.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
ADDON="$ROOT/hbm1.20.1_addon_template/hbmaddontemplate"
RUN="$ADDON/run"
LOG_DIR="$ROOT/hbm_work/logs/p3"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/kit-gui-$STAMP.log"
RCON_OUT="$LOG_DIR/kit-gui-$STAMP.rcon.txt"
UNIVERSE="$RUN/kit-gui-universe"
RCON_PORT="${RCON_PORT:-25618}"
RCON_PASS="${RCON_PASS:-hbmkitgui}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR" "$RUN"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.kit-gui-bak"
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

# The dedicated server does not need client assets; skipping the downloader keeps the smoke
# runnable offline even when the asset task decides to refresh its index.
( cd "$ADDON" && ./gradlew runServer --offline -x downloadAssets -x downloadMCMeta \
    -x downloadMcpConfig --args="--universe kit-gui-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -30 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -30 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 16 16 32 32" >/dev/null

rcon "setblock 20 150 20 hbmaddontemplate:demo_processing_machine[facing=north]" >/dev/null
rcon "setblock 24 150 20 hbmaddontemplate:demo_machine[facing=north]" >/dev/null
sleep 3

EMPTY="$(get 'hbm gui probe 20 150 20')"
CUSTOM_MENU="$(get 'hbm gui probe 24 150 20')"

rcon 'data merge block 20 150 20 {energy:100000L, behavior:{tank:{FluidName:"minecraft:water",Amount:4000},inventory:{Size:4, Items:[{Slot:0b,id:"minecraft:stone",Count:2b}]}}}' >/dev/null
sleep 1
RUNNING="$(get 'hbm gui probe 20 150 20')"
sleep 6
DONE="$(get 'hbm gui probe 20 150 20')"
INVENTORY="$(get 'data get block 20 150 20 behavior.inventory')"

# P3 closing items: toggle button (auto-output) and shift-click routing. Run after the processing
# checks because the quickmove probe clears the machine slots.
TOGGLE="$(get 'hbm gui button 20 150 20 0')"
AFTER_TOGGLE="$(get 'hbm gui probe 20 150 20')"
QUICKMOVE="$(get 'hbm gui quickmove 20 150 20')"

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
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
check "menu binds 4 machine slots" "$(echo "$EMPTY" | grep -q 'slots=4' && echo 1 || echo 0)"
check "spec size is reported" "$(echo "$EMPTY" | grep -q 'spec=176x186' && echo 1 || echo 0)"
check "tank is declared and empty" "$(echo "$EMPTY" | grep -q 'tanks=1 tank0=0/8000' && echo 1 || echo 0)"
check "progress bar duration is synced" "$(echo "$EMPTY" | grep -q 'duration=100' && echo 1 || echo 0)"
check "idle state reports NO_INPUT" "$(echo "$EMPTY" | grep -q 'status=NO_INPUT' && echo 1 || echo 0)"
check "energy is mirrored from the host" "$(echo "$EMPTY" | grep -q 'energy=0/100000' && echo 1 || echo 0)"
check "running state reports WORKING" "$(echo "$RUNNING" | grep -q 'status=WORKING' && echo 1 || echo 0)"
check "energy decreases while running" "$(echo "$RUNNING" | grep -q 'energy=' && ! echo "$RUNNING" | grep -q 'energy=0/100000' && echo 1 || echo 0)"
check "tank data is mirrored (water 4000)" "$(echo "$RUNNING" | grep -q 'tank0=4000/8000:minecraft:water' && echo 1 || echo 0)"
check "progress advanced" "$(echo "$RUNNING" | grep -qE 'progress=[1-9]' && echo 1 || echo 0)"
check "input consumed and product produced" "$(echo "$INVENTORY" | grep -q 'Slot: 1,' && echo 1 || echo 0)"
check "declarative toggle starts on" "$(echo "$EMPTY" | grep -q 'buttons=1 button0=1' && echo 1 || echo 0)"
check "button press handled and state flips" "$(echo "$TOGGLE" | grep -q 'handled=true' && echo "$AFTER_TOGGLE" | grep -q 'button0=0' && echo 1 || echo 0)"
check "shift-click both directions" "$(echo "$QUICKMOVE" | grep -q 'player_to_machine=true machine_to_player=true' && echo 1 || echo 0)"
check "custom-menu machine reports its menu" "$(echo "$CUSTOM_MENU" | grep -q '\[gui\] custom menu DemoMachineMenu' && echo 1 || echo 0)"
echo "log: $LOG"; echo "rcon: $RCON_OUT"
if [ "$FAIL" -eq 0 ]; then echo "[kit-gui] PASS"; exit 0; fi
echo "[kit-gui] FAIL=$FAIL"; exit 1
