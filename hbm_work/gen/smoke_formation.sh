#!/usr/bin/env bash
# S1 formation smoke (two server phases):
#   phase 1 - soft-block replacement, hard-block rejection (formed=false), partial-shell cleanup.
#   phase 2 - remove the obstruction, force chunk unload/reload, verify the machine completes.
#
#   bash hbm_work/gen/smoke_formation.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG1="$LOG_DIR/s1-formation-1-$STAMP.log"
LOG2="$LOG_DIR/s1-formation-2-$STAMP.log"
UNIVERSE="$RUN/s1-formation-universe"
RCON_PORT="${RCON_PORT:-25580}"
RCON_PASS="${RCON_PASS:-hbms1formation}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE" "$RUN/s1-formation-universe"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.s1-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
GRADLE_PID=""
cleanup() { if [ -n "$GRADLE_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$GRADLE_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*"; }
start_server() {
  local log="$1"; ( cd "$MACH" && ./gradlew runServer --args="--universe s1-formation-universe --world smoke" ) > "$log" 2>&1 &
  GRADLE_PID=$!; local e=0
  while [ "$e" -lt 300 ]; do
    grep -q 'Done (' "$log" 2>/dev/null && { sleep 3; return 0; }
    kill -0 "$GRADLE_PID" 2>/dev/null || return 1
    sleep 2; e=$((e+2))
  done; return 1
}
stop_server() { rcon "save-all" >/dev/null 2>&1 || true; rcon "stop" >/dev/null 2>&1 || true; sleep 6; kill "$GRADLE_PID" 2>/dev/null || true; wait "$GRADLE_PID" 2>/dev/null || true; GRADLE_PID=""; }
FAIL=0
check() { local n="$1" ok="$2"; if [ "$ok" = "1" ]; then echo "  PASS  $n"; else echo "  FAIL  $n"; FAIL=$((FAIL+1)); fi; }

echo "[s1] phase 1"
start_server "$LOG1" || { echo "server 1 failed"; tail -20 "$LOG1"; exit 1; }
rcon "forceload add 0 0 3 3" >/dev/null
rcon "forceload add 960 960 1055 1055" >/dev/null

# Soft block: grass with support below; machine should replace it and form.
rcon "setblock 20 149 19 minecraft:stone" >/dev/null
rcon "setblock 20 150 19 minecraft:grass" >/dev/null
rcon "setblock 20 150 20 hbm1201machine:machine_electrolyser[facing=north]" >/dev/null
# Hard block: stone on an axial part cell at the far site.
rcon "setblock 1000 150 999 minecraft:stone" >/dev/null
rcon "setblock 1000 150 1000 hbm1201machine:machine_electrolyser[facing=north]" >/dev/null
# Partial shell cleanup site.
rcon "setblock 20 150 39 minecraft:stone" >/dev/null
rcon "setblock 20 150 40 hbm1201machine:machine_electrolyser[facing=north]" >/dev/null
sleep 3
SOFT="$(rcon "data get block 20 150 20")"
SOFT_PART="$(rcon "data get block 20 150 19")"
HARD="$(rcon "data get block 1000 150 1000")"
# Break the partial master; its placed shell cells must disappear.
rcon "setblock 20 150 40 minecraft:air" >/dev/null
sleep 2
CLEAN_AIR="$(rcon "execute if block 20 150 41 minecraft:air run data get block 20 150 20")"
echo "HARD before: $(echo "$HARD" | grep -o 'formed: [01]b')"
stop_server

echo "[s1] phase 2"
start_server "$LOG2" || { echo "server 2 failed"; tail -20 "$LOG2"; exit 1; }
rcon "forceload add 0 0 3 3" >/dev/null
rcon "forceload add 960 960 1055 1055" >/dev/null
sleep 3
# Clear the hard block, force the far chunk to unload and reload.
SET_OUT="$(rcon "setblock 1000 150 999 minecraft:air")"
echo "clear obstruction: $SET_OUT"
rcon "forceload remove 960 960 1055 1055" >/dev/null
sleep 6
rcon "forceload add 960 960 1055 1055" >/dev/null
sleep 6
HARD_AFTER="$(rcon "data get block 1000 150 1000")"
HARD_PART="$(rcon "data get block 1000 150 999")"
echo "HARD after: $HARD_AFTER"
echo "HARD part: $HARD_PART"
stop_server

echo "[s1] checks"
check "soft block replaced + formed" "$(echo "$SOFT" | grep -q 'formed: 1b' && echo 1 || echo 0)"
check "soft cell became a part" "$(echo "$SOFT_PART" | grep -q 'sliced_machine_part' && echo 1 || echo 0)"
check "hard block -> formed=false" "$(echo "$HARD" | grep -q 'formed: 0b' && echo 1 || echo 0)"
check "partial shell removed with master" "$(echo "$CLEAN_AIR" | grep -q 'behavior' && echo 1 || echo 0)"
check "obstruction cleared -> machine completes" "$(echo "$HARD_AFTER" | grep -q 'formed: 1b' && echo 1 || echo 0)"
check "retried cell became a part" "$(echo "$HARD_PART" | grep -q 'sliced_machine_part' && echo 1 || echo 0)"
check "no tick exceptions" "$(! grep -qE 'Exception ticking|VerifyError' "$LOG1" && ! grep -qE 'Exception ticking|VerifyError' "$LOG2" && echo 1 || echo 0)"
echo "[s1] logs: $LOG1 $LOG2"
if [ "$FAIL" -eq 0 ]; then echo "[s1] PASS"; exit 0; fi
echo "[s1] FAIL=$FAIL"; exit 1
