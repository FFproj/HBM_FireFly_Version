#!/usr/bin/env bash
# Gas flare smoke (采矿/石油批次, 分析/236).
#   A: gas + valve on + ignition on -> tank drained, FE buffer filled
#   B: gas + valve on + ignition off -> tank vented, no FE
#   C: static checks (behaviour, menu/screen, GUI texture, registration)
#   D: no server exceptions
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/flare-$STAMP.log"
RCON_OUT="$LOG_DIR/flare-$STAMP.rcon.txt"
UNIVERSE="$RUN/flare-universe"
RCON_PORT="${RCON_PORT:-25625}"
RCON_PASS="${RCON_PASS:-hbmflare}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

FAIL=0
A="$MACH/src/main/resources/assets/hbm1201machine"
SRC="$MACH/src/main/java/org/ffp/hbm1201machine"
for f in \
  "$SRC/common/machine/behavior/GasFlareBehavior.java" \
  "$SRC/common/menu/GasFlareMenu.java" \
  "$SRC/client/screen/GasFlareScreen.java" \
  "$A/textures/gui/generators/gui_flare_stack.png"; do
  if [ -f "$f" ]; then echo "  PASS $(basename "$f") present"; else echo "  FAIL missing $f"; FAIL=1; fi
done
grep -q "GasFlareBehavior.MACHINE" "$SRC/common/event/CommonSetupEvents.java" \
  && echo "  PASS behavior registered" || { echo "  FAIL behavior not registered"; FAIL=1; }
grep -q "ModMenus.GAS_FLARE" "$SRC/client/ClientSetupEvents.java" \
  && echo "  PASS screen registered" || { echo "  FAIL screen not registered"; FAIL=1; }

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.flare-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe flare-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 24 8" >/dev/null

# A: burn mode.
rcon "setblock 0 40 0 hbm1201machine:machine_flare" >/dev/null
rcon 'data merge block 0 40 0 {behavior:{tank:{FluidName:"hbm1201resource:gas",Amount:4000},tank_type:"hbm1201resource:gas",isOn:1,doesBurn:1}}' >/dev/null

# B: vent mode (ignition off).
rcon "setblock 8 40 0 hbm1201machine:machine_flare" >/dev/null
rcon 'data merge block 8 40 0 {behavior:{tank:{FluidName:"hbm1201resource:gas",Amount:1000},tank_type:"hbm1201resource:gas",isOn:1,doesBurn:0}}' >/dev/null

sleep 5
burn_energy=$(get "data get block 0 40 0 energy" | tee -a "$RCON_OUT")
burn_tank=$(get "data get block 0 40 0 behavior.tank" | tee -a "$RCON_OUT")
vent_energy=$(get "data get block 8 40 0 energy" | tee -a "$RCON_OUT")
vent_tank=$(get "data get block 8 40 0 behavior.tank" | tee -a "$RCON_OUT")
burn_menu=$(get "hbm gui probe 0 40 0" | tee -a "$RCON_OUT")

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Couldn.t parse ingredient' "$LOG"; then
  echo "  FAIL server/recipe exceptions"
  grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Couldn.t parse ingredient' "$LOG" | head -5
  FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
if echo "$burn_energy" | grep -qE 'has the following block data: [1-9][0-9]*'; then
  echo "  PASS burning gas generated FE: $(echo "$burn_energy" | tail -1)"
else
  echo "  FAIL burning produced no FE: $(echo "$burn_energy" | tail -1) [tank: $(echo "$burn_tank" | tail -1)]"; FAIL=1
fi
burn_amount=$(echo "$burn_tank" | grep -oE 'Amount: [0-9]+' | head -1 | grep -oE '[0-9]+')
if [ -n "$burn_amount" ] && [ "$burn_amount" -lt 4000 ]; then
  echo "  PASS burn mode drained gas to $burn_amount mB"
elif [ -z "$burn_amount" ]; then
  echo "  PASS burn mode consumed all gas"
else
  echo "  FAIL burn mode left gas unchanged: $(echo "$burn_tank" | tail -1)"; FAIL=1
fi
vent_amount=$(echo "$vent_tank" | grep -oE 'Amount: [0-9]+' | head -1 | grep -oE '[0-9]+')
if [ -z "$vent_amount" ] || [ "$vent_amount" -lt 1000 ]; then
  echo "  PASS vent mode drained gas (${vent_amount:-0} mB left)"
else
  echo "  FAIL vent mode left gas unchanged: $(echo "$vent_tank" | tail -1)"; FAIL=1
fi
if echo "$vent_energy" | grep -qE 'has the following block data: 0L?$'; then
  echo "  PASS vent mode generated no FE"
else
  echo "  FAIL vent mode generated FE: $(echo "$vent_energy" | tail -1)"; FAIL=1
fi
menu_data=$(echo "$burn_menu" | grep -oE 'data=7:[0-9,-]+' | head -1)
menu_vals="${menu_data#*:}"
IFS=',' read -r _ _ alo ahi _ m_on m_burn <<< "$menu_vals"
menu_amount=$(( ${alo:-0} + ${ahi:-0} * 65536 ))
if echo "$burn_menu" | grep -q 'custom menu GasFlareMenu' && [ -n "$menu_data" ] \
    && [ "${m_on:-0}" -eq 1 ] && [ "${m_burn:-0}" -eq 1 ] && [ "$menu_amount" -gt 0 ]; then
  echo "  PASS flare menu uses MenuDataBuilder (amount=$menu_amount, on/burn=1)"
else
  echo "  FAIL flare menu probe: $burn_menu"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[flare] PASS" || echo "[flare] FAIL"
exit "$FAIL"
