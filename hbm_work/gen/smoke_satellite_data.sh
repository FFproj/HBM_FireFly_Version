#!/usr/bin/env bash
# P1h satellite drive data + tape drive fill (分析/798).
#   A: science satellite with queued data + connected ground station -> empty disk becomes flight data
#   B: no queued data -> the empty disk stays empty
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/satdata-$STAMP.log"
RCON_OUT="$LOG_DIR/satdata-$STAMP.rcon.txt"
UNIVERSE="$RUN/satdata-universe"
RCON_PORT="${RCON_PORT:-25670}"
RCON_PASS="${RCON_PASS:-hbmsatdata}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.satdata-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe satdata-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -16 -16 96 32" >/dev/null

# A: satellite 7 has queued data; tape drive behind its ground station.
rcon "hbm satellite debug launch hbm1201machine:science 7" >/dev/null
rcon "hbm satellite debug data 7 disk_empty disk_flightdata" >/dev/null
rcon "setblock 4 100 5 hbm1201machine:machine_satlink[facing=north]" >/dev/null
rcon "setblock 4 100 4 hbm1201machine:machine_tape_drive[facing=north]" >/dev/null
sleep 1
rcon "hbm satellite debug linkfreq 4 100 5 7" >/dev/null
rcon 'data merge block 4 100 4 {behavior:{inventory:{Size:12,Items:[{Slot:0b,id:"hbm1201machine:drive_disk_empty",Count:1b}]}}}' >/dev/null

# B: satellite 8 has no queued data.
rcon "hbm satellite debug launch hbm1201machine:science 8" >/dev/null
rcon "setblock 14 100 5 hbm1201machine:machine_satlink[facing=north]" >/dev/null
rcon "setblock 14 100 4 hbm1201machine:machine_tape_drive[facing=north]" >/dev/null
sleep 1
rcon "hbm satellite debug linkfreq 14 100 5 8" >/dev/null
rcon 'data merge block 14 100 4 {behavior:{inventory:{Size:12,Items:[{Slot:0b,id:"hbm1201machine:drive_disk_empty",Count:1b}]}}}' >/dev/null

sleep 4
be_a=$(get "data get block 4 100 4 behavior" | tee -a "$RCON_OUT")
be_b=$(get "data get block 14 100 4 behavior" | tee -a "$RCON_OUT")
sat_list=$(get "hbm satellite list" | tee -a "$RCON_OUT")

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG"; then
  echo "  FAIL server/recipe exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
if echo "$be_a" | grep -qE 'id: "hbm1201machine:drive_disk_flightdata".*Count: 1b' \
  && ! echo "$be_a" | grep -q 'drive_disk_empty'; then
  echo "  PASS empty disk filled with satellite flight data"
else
  echo "  FAIL tape drive output: $(echo "$be_a" | tail -3)"; FAIL=1
fi
if echo "$be_b" | grep -q 'drive_disk_empty' && ! echo "$be_b" | grep -q 'drive_disk_flightdata'; then
  echo "  PASS no-data satellite left the disk empty"
else
  echo "  FAIL no-data case: $(echo "$be_b" | tail -3)"; FAIL=1
fi
if echo "$sat_list" | grep -q 'science'; then
  echo "  PASS science satellite is registered in the level"
else
  echo "  FAIL satellite list: $sat_list"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[satdata] PASS" || echo "[satdata] FAIL"
exit "$FAIL"
