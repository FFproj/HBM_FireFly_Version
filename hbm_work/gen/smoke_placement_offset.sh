#!/usr/bin/env bash
# Placement-anchor smoke (CMD-279, 分析/261 §6).
# Slices whose master is not the lowest layer (excavator y=-1, mining laser y=-3) must be raised
# by -minY so the lowest layer lands on the clicked position. A floor one block below the click
# reproduces the in-game failure: without the fix the bottom layer goes into the floor.
#   A: excavator on a floor -> Base on the click (no extra y=-1 layer), floor intact
#   B: mining laser on a floor -> Base body on the click (emitter rod is not shell volume)
#   B2: mining laser under a ceiling (face DOWN) -> master 2 below the click, top part at the click
#   C: ore slopper (minY=0) -> no shift
#   D: ceiling laser with the shifted master blocked -> placement refused, nothing placed
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/placement-offset-$STAMP.log"
RCON_OUT="$LOG_DIR/placement-offset-$STAMP.rcon.txt"
UNIVERSE="$RUN/placement-offset-universe"
RCON_PORT="${RCON_PORT:-25597}"
RCON_PASS="${RCON_PASS:-hbmplace}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.placement-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe placement-offset-universe --world smoke" ) > "$LOG" 2>&1 &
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

# Floating stone floors at y=39; each machine is placed into the air block at y=40.
rcon "fill 0 39 0 8 39 8 minecraft:stone" >/dev/null
rcon "fill 20 39 0 28 39 8 minecraft:stone" >/dev/null
rcon "fill 40 39 0 48 39 8 minecraft:stone" >/dev/null
rcon "fill 60 39 0 68 39 8 minecraft:stone" >/dev/null

a_out=$(rcon "hbm place machine_excavator 4 40 4" | tee -a "$RCON_OUT")
b_out=$(rcon "hbm place machine_mining_laser 24 40 4" | tee -a "$RCON_OUT")
# B2: ceiling mount. Ceiling at y=47, clicked cell y=46 (face DOWN) -> master = 46 - maxY(2) = 44,
# top slice cell at y=46; the machine hangs below the ceiling.
rcon "setblock 34 47 4 minecraft:stone" >/dev/null
b2_out=$(rcon "hbm place machine_mining_laser 34 46 4 down" | tee -a "$RCON_OUT")
c_out=$(rcon "hbm place machine_ore_slopper 44 40 4" | tee -a "$RCON_OUT")

# D: a ceiling laser whose shifted master (54,44,4) is blocked by stone.
rcon "setblock 54 47 4 minecraft:stone" >/dev/null
rcon "setblock 54 44 4 minecraft:stone" >/dev/null
d_out=$(rcon "hbm place machine_mining_laser 54 46 4 down" | tee -a "$RCON_OUT")

sleep 2
a_master=$(get "execute if block 4 40 4 hbm1201machine:machine_excavator")
a_bottom=$(get "execute if block 3 40 4 hbm1201machine:machine_part_machine_excavator")
a_floor=$(get "execute if block 4 39 4 minecraft:stone")
a_formed=$(get "data get block 4 40 4 formed")
b_master=$(get "execute if block 24 40 4 hbm1201machine:machine_mining_laser")
b_bottom=$(get "execute if block 25 40 4 hbm1201machine:machine_part_machine_mining_laser")
b_floor=$(get "execute if block 24 39 4 minecraft:stone")
b2_master=$(get "execute if block 34 44 4 hbm1201machine:machine_mining_laser")
b2_top=$(get "execute if block 34 46 4 hbm1201machine:machine_part_machine_mining_laser")
b2_ceiling=$(get "execute if block 34 47 4 minecraft:stone")
b2_formed=$(get "data get block 34 44 4 formed")
c_master=$(get "execute if block 44 40 4 hbm1201machine:machine_ore_slopper")
c_floor=$(get "execute if block 44 39 4 minecraft:stone")
d_master=$(get "execute if block 54 44 4 minecraft:stone")
d_bottom=$(get "execute if block 54 46 4 minecraft:air")

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Unknown command' "$LOG"; then
  echo "  FAIL server/command exceptions"
  grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Unknown command' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/command exceptions"
fi
if echo "$a_out" | grep -qE 'master=4, 40, 4' && echo "$a_out" | grep -qE 'CONSUME|SUCCESS'; then
  echo "  PASS excavator: base on the clicked cell (4,40,4), no extra layer"
else
  echo "  FAIL excavator placement: $(echo "$a_out" | tail -1)"; FAIL=1
fi
if echo "$a_master" | grep -q 'Test passed' && echo "$a_bottom" | grep -q 'Test passed'; then
  echo "  PASS excavator master at y=40 / bottom part at y=40"
else
  echo "  FAIL excavator cells: master=$(echo "$a_master" | tail -1) bottom=$(echo "$a_bottom" | tail -1)"; FAIL=1
fi
if echo "$a_floor" | grep -q 'Test passed' && echo "$a_formed" | grep -qE 'data: 1b'; then
  echo "  PASS excavator floor untouched and structure formed"
else
  echo "  FAIL excavator floor/formed: floor=$(echo "$a_floor" | tail -1) formed=$(echo "$a_formed" | tail -1)"; FAIL=1
fi
if echo "$b_out" | grep -qE 'master=24, 40, 4' && echo "$b_master" | grep -q 'Test passed' && echo "$b_bottom" | grep -q 'Test passed'; then
  echo "  PASS mining laser: Base body on the clicked cell (24,40,4)"
else
  echo "  FAIL mining laser: out=$(echo "$b_out" | tail -1) master=$(echo "$b_master" | tail -1) bottom=$(echo "$b_bottom" | tail -1)"; FAIL=1
fi
if echo "$b_floor" | grep -q 'Test passed'; then
  echo "  PASS mining laser floor untouched"
else
  echo "  FAIL mining laser floor: $(echo "$b_floor" | tail -1)"; FAIL=1
fi
if echo "$b2_out" | grep -qE 'face=down master=34, 44, 4' \
   && echo "$b2_master" | grep -q 'Test passed' && echo "$b2_top" | grep -q 'Test passed' \
   && echo "$b2_ceiling" | grep -q 'Test passed' && echo "$b2_formed" | grep -qE 'data: 1b'; then
  echo "  PASS mining laser hangs below a ceiling (master y=44, top cell y=46)"
else
  echo "  FAIL mining laser ceiling mount: out=$(echo "$b2_out" | tail -1) master=$(echo "$b2_master" | tail -1) top=$(echo "$b2_top" | tail -1) formed=$(echo "$b2_formed" | tail -1)"; FAIL=1
fi
if echo "$c_out" | grep -qE 'master=44, 40, 4' && echo "$c_master" | grep -q 'Test passed' && echo "$c_floor" | grep -q 'Test passed'; then
  echo "  PASS ore slopper: no shift (master stays at the clicked cell)"
else
  echo "  FAIL ore slopper: out=$(echo "$c_out" | tail -1) master=$(echo "$c_master" | tail -1)"; FAIL=1
fi
if echo "$d_out" | grep -q 'FAIL' && echo "$d_master" | grep -q 'Test passed' && echo "$d_bottom" | grep -q 'Test passed'; then
  echo "  PASS blocked shifted master refused the placement (nothing placed)"
else
  echo "  FAIL blocked master: out=$(echo "$d_out" | tail -1) bottom=$(echo "$d_bottom" | tail -1)"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[placement-offset] PASS" || echo "[placement-offset] FAIL"
exit "$FAIL"
