#!/usr/bin/env bash
# Slice-manifest migration smoke (two server phases):
#   phase 1 - place electrolyser + fluid tank, plus stale parts on cells that the trimmed
#             manifest no longer contains; save and stop.
#   phase 2 - restart the same world, force-load the chunks, and verify the stale parts were
#             deleted by MachineBlockEntity.onLoad while normal parts survived.
#
#   bash hbm_work/gen/smoke_slice_migration.sh
set -uo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG1="$LOG_DIR/slice-migration-1-$STAMP.log"
LOG2="$LOG_DIR/slice-migration-2-$STAMP.log"
UNIVERSE="$RUN/slice-migration-universe"
RCON_PORT="${RCON_PORT:-25578}"
RCON_PASS="${RCON_PASS:-hbmslice}"

export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"
rm -rf "$UNIVERSE" "$RUN/slice-migration-universe"

PROPS="$RUN/server.properties"
PROPS_BAK="$RUN/server.properties.slice-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() {
  local key="$1" value="$2"
  if grep -q "^${key}=" "$PROPS" 2>/dev/null; then sed -i "s/^${key}=.*/${key}=${value}/" "$PROPS";
  else printf '%s=%s\n' "$key" "$value" >> "$PROPS"; fi
}
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"

GRADLE_PID=""
cleanup() {
  if [ -n "$GRADLE_PID" ]; then
    node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true
    sleep 5; kill "$GRADLE_PID" 2>/dev/null || true
  fi
  restore_props
}
trap cleanup EXIT

rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*"; }
start_server() {
  local log="$1"
  ( cd "$MACH" && ./gradlew runServer --args="--universe slice-migration-universe --world smoke" ) > "$log" 2>&1 &
  GRADLE_PID=$!
  local elapsed=0
  while [ "$elapsed" -lt 300 ]; do
    if grep -q 'Done (' "$log" 2>/dev/null; then sleep 3; return 0; fi
    if ! kill -0 "$GRADLE_PID" 2>/dev/null; then return 1; fi
    sleep 2; elapsed=$((elapsed + 2))
  done
  return 1
}
stop_server() {
  rcon "save-all" >/dev/null 2>&1 || true
  rcon "stop" >/dev/null 2>&1 || true
  sleep 6
  kill "$GRADLE_PID" 2>/dev/null || true
  wait "$GRADLE_PID" 2>/dev/null || true
  GRADLE_PID=""
}

FAIL=0
check() { local name="$1" ok="$2"; if [ "$ok" = "1" ]; then echo "  PASS  $name"; else echo "  FAIL  $name"; FAIL=$((FAIL + 1)); fi; }

echo "[slice-migration] phase 1"
if ! start_server "$LOG1"; then echo "server 1 failed"; tail -20 "$LOG1"; exit 1; fi
rcon "forceload add 960 960 1055 1055" >/dev/null
rcon "setblock 1000 150 1000 hbm1201machine:machine_electrolyser[facing=north]" >/dev/null
rcon "setblock 1040 150 1000 hbm1201machine:machine_fluidtank[facing=north]" >/dev/null
sleep 2
# Stale parts on removed overhang cells (axial cells so facing does not matter).
rcon 'setblock 1000 154 1000 hbm1201machine:machine_part_machine_electrolyser[facing=north]' >/dev/null
rcon 'data merge block 1000 154 1000 {masterX:1000,masterY:150,masterZ:1000,offsetX:0,offsetY:4,offsetZ:0}' >/dev/null
rcon 'setblock 1040 153 1000 hbm1201machine:machine_part_machine_fluidtank[facing=north]' >/dev/null
rcon 'data merge block 1040 153 1000 {masterX:1040,masterY:150,masterZ:1000,offsetX:0,offsetY:3,offsetZ:0}' >/dev/null
sleep 2
BEFORE1="$(rcon "data get block 1000 154 1000")"
BEFORE2="$(rcon "data get block 1040 153 1000")"
echo "$BEFORE1"; echo "$BEFORE2"
stop_server

echo "[slice-migration] phase 2"
if ! start_server "$LOG2"; then echo "server 2 failed"; tail -20 "$LOG2"; exit 1; fi
rcon "forceload add 960 960 1055 1055" >/dev/null
sleep 5
GONE1="$(rcon "data get block 1000 154 1000")"
GONE2="$(rcon "data get block 1040 153 1000")"
KEPT_A="$(rcon "data get block 999 150 1000")"
KEPT_B="$(rcon "data get block 1001 150 1000")"
MASTER1="$(rcon "data get block 1000 150 1000")"
MASTER2="$(rcon "data get block 1040 150 1000")"
echo "GONE1: $GONE1"; echo "GONE2: $GONE2"; echo "KEPT_A: $KEPT_A"; echo "KEPT_B: $KEPT_B"
stop_server

echo "[slice-migration] checks"
check "stale electrolyser part removed" "$(! echo "$GONE1" | grep -q 'offsetY: 4' && echo 1 || echo 0)"
check "stale fluidtank part removed" "$(! echo "$GONE2" | grep -q 'offsetY: 3' && echo 1 || echo 0)"
check "kept electrolyser part survived" "$(echo "$KEPT_A$KEPT_B" | grep -q 'offsetX: 1' && echo 1 || echo 0)"
check "electrolyser still formed" "$(echo "$MASTER1" | grep -q 'formed: 1b' && echo 1 || echo 0)"
check "fluidtank still formed" "$(echo "$MASTER2" | grep -q 'formed: 1b' && echo 1 || echo 0)"
check "no tick exceptions" "$(! grep -qE 'Exception ticking|VerifyError' "$LOG1" && ! grep -qE 'Exception ticking|VerifyError' "$LOG2" && echo 1 || echo 0)"

echo "[slice-migration] logs: $LOG1 $LOG2"
if [ "$FAIL" -eq 0 ]; then echo "[slice-migration] PASS"; exit 0; fi
echo "[slice-migration] FAIL=$FAIL"; exit 1
