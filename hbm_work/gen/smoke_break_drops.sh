#!/usr/bin/env bash
# Break-drops smoke: place an electrolyser with a diamond in its behaviour inventory, break one
# shell cell, then verify the master item and the inventory contents were dropped.
#
#   bash hbm_work/gen/smoke_break_drops.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/break-drops-smoke-$STAMP.log"
UNIVERSE="$RUN/break-drops-universe"
RCON_PORT="${RCON_PORT:-25579}"
RCON_PASS="${RCON_PASS:-hbmbreakdrops}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE" "$RUN/break-drops-universe"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.break-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
cleanup() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "${GRADLE_PID:-0}" 2>/dev/null || true; restore_props; }
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*"; }
echo "[break-drops] starting server (log: $LOG)"
( cd "$MACH" && ./gradlew runServer --args="--universe break-drops-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
elapsed=0; while [ "$elapsed" -lt 300 ]; do
  if grep -q 'Done (' "$LOG" 2>/dev/null; then break; fi
  if ! kill -0 "$GRADLE_PID" 2>/dev/null; then echo "server exited"; tail -20 "$LOG"; exit 1; fi
  sleep 2; elapsed=$((elapsed + 2))
done
[ "$elapsed" -lt 300 ] || { echo "server did not start"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 3 3" >/dev/null
rcon "setblock 20 150 20 hbm1201machine:machine_electrolyser[facing=north]" >/dev/null
sleep 2
rcon 'data merge block 20 150 20 {behavior:{inventory:{Size:14,Items:[{Slot:0,id:"minecraft:diamond",Count:1b}]}}}' >/dev/null
sleep 1
echo "MASTER before: $(rcon "data get block 20 150 20")"
echo "PART19: $(rcon "data get block 20 150 19")"
echo "PART21: $(rcon "data get block 20 150 21")"
# Break one axial shell cell (cell 0,0,1 / 0,0,-1 for north facing).
rcon "execute if block 20 150 19 hbm1201machine:machine_part_machine_electrolyser run setblock 20 150 19 minecraft:air" >/dev/null
rcon "execute if block 20 150 21 hbm1201machine:machine_part_machine_electrolyser run setblock 20 150 21 minecraft:air" >/dev/null
sleep 2
DIAMOND="$(rcon 'execute if entity @e[type=item,nbt={Item:{id:"minecraft:diamond"}}] run data get entity @e[type=item,nbt={Item:{id:"minecraft:diamond"}},limit=1] Item')"
MASTER="$(rcon 'execute if entity @e[type=item,nbt={Item:{id:"hbm1201machine:machine_electrolyser"}}] run data get entity @e[type=item,nbt={Item:{id:"hbm1201machine:machine_electrolyser"}},limit=1] Item')"
echo "DIAMOND: $DIAMOND"; echo "MASTER: $MASTER"
rcon "save-all" >/dev/null; rcon "stop" >/dev/null; sleep 5; kill "$GRADLE_PID" 2>/dev/null || true; wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
FAIL=0
check() { local n="$1" ok="$2"; if [ "$ok" = "1" ]; then echo "  PASS  $n"; else echo "  FAIL  $n"; FAIL=$((FAIL+1)); fi; }
check "master item dropped" "$(echo "$MASTER" | grep -q 'machine_electrolyser' && echo 1 || echo 0)"
check "inventory contents dropped" "$(echo "$DIAMOND" | grep -q 'minecraft:diamond' && echo 1 || echo 0)"
check "no tick exceptions" "$(! grep -qE 'Exception ticking|VerifyError' "$LOG" && echo 1 || echo 0)"
echo "[break-drops] log: $LOG"
if [ "$FAIL" -eq 0 ]; then echo "[break-drops] PASS"; exit 0; fi
echo "[break-drops] FAIL=$FAIL"; exit 1
