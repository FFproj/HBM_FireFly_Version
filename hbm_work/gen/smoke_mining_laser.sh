#!/usr/bin/env bash
# Mining laser smoke (采矿/资源批次, 分析/240).
#   A: with FE and the laser switched on, a stone block below the machine is drilled
#   B: the drop is pulled into the output slots (9-29)
#   C: no server exceptions
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/mining-laser-$STAMP.log"
RCON_OUT="$LOG_DIR/mining-laser-$STAMP.rcon.txt"
UNIVERSE="$RUN/mining-laser-universe"
RCON_PORT="${RCON_PORT:-25631}"
RCON_PASS="${RCON_PASS:-hbmmininglaser}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.mining-laser-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe mining-laser-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 40 12 56" >/dev/null

# Flat world surface is around y=-60; place the machine high enough that its own shell
# (slice cells y -1..2, emitter rod y -2..-3) does not overlap the target column.
rcon "setblock 4 50 4 hbm1201machine:machine_mining_laser" >/dev/null
rcon "setblock 4 46 4 minecraft:stone" >/dev/null
rcon "data merge block 4 50 4 {energy:100000000L,behavior:{on:1b}}" >/dev/null
sleep 8

target=$(rcon "execute if block 4 46 4 minecraft:air")
state=$(rcon "data get block 4 50 4 behavior")
echo "$target"
echo "$state"
MENU_PROBE="$(rcon "hbm gui probe 4 50 4")"
echo "$MENU_PROBE"

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi
if echo "$target" | grep -qi 'test passed'; then
  echo "  PASS stone below the laser was broken"
else
  echo "  FAIL stone still there: $(echo "$target" | tail -1)"; FAIL=1
fi
if echo "$state" | grep -q 'minecraft:cobblestone'; then
  echo "  PASS drop collected into the output slots"
else
  echo "  FAIL drop not collected: $(echo "$state" | tail -1)"; FAIL=1
fi
ml_data=$(echo "$MENU_PROBE" | grep -oE 'data=7:[0-9,-]+' | head -1)
ml_vals="${ml_data#*:}"
IFS=',' read -r e_lo e_hi _ on _ _ range <<< "$ml_vals"
ml_power=$(( ${e_lo:-0} + ${e_hi:-0} * 65536 ))
if echo "$MENU_PROBE" | grep -q 'custom menu MiningLaserMenu' && [ -n "$ml_data" ] \
   && [ "$ml_power" -gt 0 ] && [ "${on:-0}" -eq 1 ] && [ "${range:-0}" -gt 0 ]; then
  echo "  PASS mining laser menu uses MenuDataBuilder (power=$ml_power, range=$range, on=1)"
else
  echo "  FAIL mining laser menu probe: $(echo "$MENU_PROBE" | tail -1)"; FAIL=1
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[mining-laser] PASS" || echo "[mining-laser] FAIL=$FAIL"
exit "$FAIL"
