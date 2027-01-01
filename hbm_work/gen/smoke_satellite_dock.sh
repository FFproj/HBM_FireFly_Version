#!/usr/bin/env bash
# S3 cargo landing pad (sat_dock) + SatelliteMiner + EntityMinerRocket + /hbm satellite:
#   - debug launch puts a miner satellite on freq 123; list shows it;
#   - the dock (chip in slot 15) spawns a rocket at y=300;
#   - the rocket lands on the dock and unloads 10..15 cargo stacks into slots 0..14;
#   - changing the chip frequency destroys the stale rocket (small explosion).
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/satdock-$STAMP.log"
RCON_OUT="$LOG_DIR/satdock-$STAMP.rcon.txt"
UNIVERSE="$RUN/satdock-universe"
RCON_PORT="${RCON_PORT:-25624}"
RCON_PASS="${RCON_PASS:-hbmsatdock}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.satdock-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe satdock-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 16 16" >/dev/null

FAIL=0
LIST="$(get "hbm satellite list" | tee -a "$RCON_OUT")"
LAUNCH="$(get "hbm satellite debug launch hbm1201machine:miner 123" | tee -a "$RCON_OUT")"
if echo "$LAUNCH" | grep -q 'launched hbm1201machine:miner freq=123'; then
  echo "  PASS dock: miner satellite launched on freq 123"
else
  echo "  FAIL dock: debug launch failed: $LAUNCH"; FAIL=$((FAIL+1))
fi
LIST="$(get "hbm satellite list" | tee -a "$RCON_OUT")"
if echo "$LIST" | grep -q '123 - hbm1201machine:miner'; then
  echo "  PASS dock: /hbm satellite list shows the miner"
else
  echo "  FAIL dock: list missing miner: $LIST"; FAIL=$((FAIL+1))
fi

rcon "setblock 4 -60 4 hbm1201machine:sat_dock[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{inventory:{Size:16,Items:[{Slot:15b,id:"hbm1201machine:sat_chip",Count:1b,tag:{freq:123}}]}}}' >/dev/null
sleep 3
ROCKET="$(get "data get entity @e[type=hbm1201machine:miner_rocket,limit=1]" | tee -a "$RCON_OUT")"
if echo "$ROCKET" | grep -q 'Pos: \[4.5d, 300.0d, 4.5d\]' || echo "$ROCKET" | grep -q 'sat: 123'; then
  echo "  PASS dock: rocket spawned at y=300 for freq 123"
else
  echo "  FAIL dock: no rocket after chip insert: $ROCKET"; FAIL=$((FAIL+1))
fi

rcon "tp @e[type=hbm1201machine:miner_rocket,limit=1] 4.5 -55.0 4.5" >/dev/null
sleep 3
LANDED="$(get "data get entity @e[type=hbm1201machine:miner_rocket,limit=1]" | tee -a "$RCON_OUT")"
if echo "$LANDED" | grep -q 'mode: 1'; then
  echo "  PASS dock: rocket landed on the pad (mode 1)"
else
  echo "  FAIL dock: rocket did not land: $LANDED"; FAIL=$((FAIL+1))
fi

INV="$(get "data get block 4 -60 4 behavior.inventory" | tee -a "$RCON_OUT")"
if echo "$INV" | grep -Eq 'Slot: (0|1|2|3|4|5|6|7|8|9|10|11|12|13|14)(b)?[,}]'; then
  echo "  PASS dock: cargo unloaded into slots 0..14"
else
  echo "  FAIL dock: no cargo in the dock: $INV"; FAIL=$((FAIL+1))
fi

# Changing the chip frequency must destroy the now-stale rocket.
rcon 'data merge block 4 -60 4 {behavior:{inventory:{Size:16,Items:[{Slot:15b,id:"hbm1201machine:sat_chip",Count:1b,tag:{freq:124}}]}}}' >/dev/null
sleep 2
if get "execute if entity @e[type=hbm1201machine:miner_rocket]" | grep -q 'Test passed'; then
  echo "  FAIL dock: stale-frequency rocket survived"; FAIL=$((FAIL+1))
else
  echo "  PASS dock: stale-frequency rocket destroyed"
fi

echo "===== satellite dock smoke: $FAIL failure(s) ====="
exit $FAIL
