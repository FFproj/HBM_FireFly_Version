#!/usr/bin/env bash
# Machine Kit server smoke (分析/241 P1): load the addon template on a dedicated server, place the
# kit-registered machine, verify its shared block entity ticks, verify the loot table, then remove
# the block and check the log for exceptions.
#
#   bash hbm_work/gen/smoke_machine_kit_server.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
ADDON="$ROOT/hbm1.20.1_addon_template/hbmaddontemplate"
RUN="$ADDON/run"
LOG_DIR="$ROOT/hbm_work/logs/p1"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/machine-kit-server-$STAMP.log"
UNIVERSE="$RUN/machine-kit-universe"
RCON_PORT="${RCON_PORT:-25581}"
RCON_PASS="${RCON_PASS:-hbmmachinekit}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR" "$RUN"; rm -rf "$UNIVERSE" "$RUN/machine-kit-universe"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.machine-kit-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false
grep -q '^eula=true' "$RUN/eula.txt" 2>/dev/null || printf 'eula=true\n' > "$RUN/eula.txt"
cleanup() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; if [ -n "${GRADLE_PID:-}" ]; then kill "$GRADLE_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*"; }

echo "[machine-kit] starting addon server (log: $LOG)"
( cd "$ADDON" && ./gradlew runServer --args="--universe machine-kit-universe --world smoke" ) > "$LOG" 2>&1 &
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
rcon "setblock 20 150 20 hbmaddontemplate:demo_machine[facing=north]" >/dev/null
sleep 3
PLACED="$(rcon "data get block 20 150 20")"
sleep 2
LATER="$(rcon "data get block 20 150 20")"
echo "PLACED: $PLACED"
echo "LATER:  $LATER"

rcon "loot spawn 20 150 20 loot hbmaddontemplate:blocks/demo_machine" >/dev/null
sleep 1
LOOT="$(rcon 'execute if entity @e[type=item,nbt={Item:{id:"hbmaddontemplate:demo_machine"}}] run data get entity @e[type=item,nbt={Item:{id:"hbmaddontemplate:demo_machine"}},limit=1] Item')"
echo "LOOT:   $LOOT"

rcon "setblock 20 150 20 minecraft:air" >/dev/null
sleep 1
GONE="$(rcon "execute if block 20 150 20 minecraft:air run setblock 20 150 20 minecraft:stone")"
echo "GONE:   $GONE"

rcon "save-all" >/dev/null; rcon "stop" >/dev/null; sleep 5
kill "$GRADLE_PID" 2>/dev/null || true; wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
check() { local n="$1" ok="$2"; if [ "$ok" = "1" ]; then echo "  PASS  $n"; else echo "  FAIL  $n"; FAIL=$((FAIL + 1)); fi; }
check "machine placed with block entity" "$(echo "$PLACED" | grep -q 'id: "hbmaddontemplate:machine"' && echo 1 || echo 0)"
check "behaviour ticked" "$(echo "$LATER" | grep -qE 'ticks: *[1-9]' && echo 1 || echo 0)"
check "loot table drops the machine item" "$(echo "$LOOT" | grep -q 'hbmaddontemplate:demo_machine' && echo 1 || echo 0)"
check "block removed" "$(echo "$GONE" | grep -q 'Changed the block' && echo 1 || echo 0)"
check "no tick/class errors" "$(! grep -qE 'Exception ticking|VerifyError|Failed to create|Cannot load class' "$LOG" && echo 1 || echo 0)"
echo "[machine-kit] log: $LOG"
if [ "$FAIL" -eq 0 ]; then echo "[machine-kit] PASS"; exit 0; fi
echo "[machine-kit] FAIL=$FAIL"; exit 1
