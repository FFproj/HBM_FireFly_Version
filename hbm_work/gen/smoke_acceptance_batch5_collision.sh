#!/usr/bin/env bash
# Batch 1048: collision shells for the four 1047 machines.
#   supercomputer / bigasstank / annihilator / soldering station -> per-cell full-cube shell parts
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/acceptance-b5-$STAMP.log"
RCON_OUT="$LOG_DIR/acceptance-b5-$STAMP.rcon.txt"
UNIVERSE="$RUN/acceptance-b5-universe"
RCON_PORT="${RCON_PORT:-25802}"
RCON_PASS="${RCON_PASS:-hbmacceptb5}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.accb5-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe acceptance-b5-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -32 -16 128 48" >/dev/null

FAIL=0
check() { # label, x, y, z, block
  local label="$1" x="$2" y="$3" z="$4" block="$5"
  local out; out=$(get "execute if block $x $y $z $block" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q 'Test passed'; then echo "  PASS $label"; else echo "  FAIL $label: $out"; FAIL=1; fi
}
check_air() {
  local label="$1" x="$2" y="$3" z="$4"
  local out; out=$(get "execute if block $x $y $z minecraft:air" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q 'Test passed'; then echo "  PASS $label"; else echo "  FAIL $label: $out"; FAIL=1; fi
}
check_shape() { # label, x, y, z, expected
  local label="$1" x="$2" y="$3" z="$4" expected="$5"
  local out; out=$(get "hbm machine shape $x $y $z" | tee -a "$RCON_OUT")
  if echo "$out" | grep -qF "$expected"; then echo "  PASS $label"; else echo "  FAIL $label: $out"; FAIL=1; fi
}

SC="hbm1201machine:machine_part_machine_supercomputer"
BT="hbm1201machine:machine_part_machine_bigasstank"
AN="hbm1201machine:machine_part_machine_annihilator"
SO="hbm1201machine:machine_part_machine_soldering_station"
FULL='0.000,0.000,0.000..1.000,1.000,1.000'

# supercomputer at (0,-60,8) facing south: cells x -3..3, z -3..8, y 0..7 + cable run z 3..8
rcon "setblock 0 -60 8 hbm1201machine:machine_supercomputer[facing=south]" >/dev/null
# bigasstank at (20,-60,8) facing south
rcon "setblock 20 -60 8 hbm1201machine:machine_bigasstank[facing=south]" >/dev/null
# annihilator at (40,-60,8) facing south
rcon "setblock 40 -60 8 hbm1201machine:machine_annihilator[facing=south]" >/dev/null
# soldering station at (60,-60,8) facing south
rcon "setblock 60 -60 8 hbm1201machine:machine_soldering_station[facing=south]" >/dev/null
# break-shell test annihilator at (80,-60,8)
rcon "setblock 80 -60 8 hbm1201machine:machine_annihilator[facing=south]" >/dev/null
sleep 5

check "supercomputer master" 0 -60 8 hbm1201machine:machine_supercomputer
check "supercomputer main corner part" -3 -60 5 "$SC"
check "supercomputer main top corner part" 3 -55 11 "$SC"
check "supercomputer crown y6 slab A" 1 -54 5 "$SC"
check "supercomputer crown y6 slab B" -3 -54 9 "$SC"
check "supercomputer crown y7 cap" 1 -53 9 "$SC"
check "supercomputer cable front bottom" 0 -60 16 "$SC"
check "supercomputer cable front top" 1 -58 16 "$SC"
check_shape "supercomputer shape master" 0 -60 8 "$FULL"
check_shape "supercomputer shape shell part" -3 -60 5 "$FULL"

check "bigasstank master" 20 -60 8 hbm1201machine:machine_bigasstank
check "bigasstank body corner part" 16 -60 4 "$BT"
check "bigasstank body top corner part" 24 -55 12 "$BT"
check "bigasstank arm +z part" 22 -56 13 "$BT"
check "bigasstank arm -z part" 18 -60 3 "$BT"
check "bigasstank arm +x part" 25 -56 10 "$BT"
check "bigasstank arm -x part" 15 -60 6 "$BT"
check "bigasstank tip +z top" 20 -57 14 "$BT"
check "bigasstank tip -z bottom" 20 -60 2 "$BT"
check_shape "bigasstank shape master" 20 -60 8 "$FULL"
check_shape "bigasstank shape shell part" 25 -56 10 "$FULL"

check "annihilator master" 40 -60 8 hbm1201machine:machine_annihilator
check "annihilator body front part" 41 -60 12 "$AN"
check "annihilator body top front part" 40 -58 12 "$AN"
check "annihilator chimney top part" 40 -52 5 "$AN"
check "annihilator chimney rear part" 39 -58 4 "$AN"
check "annihilator chimney front top" 41 -52 6 "$AN"
check_shape "annihilator shape master" 40 -60 8 "$FULL"
check_shape "annihilator shape chimney part" 40 -52 5 "$FULL"

check "soldering master" 60 -60 8 hbm1201machine:machine_soldering_station
check "soldering part (-1,0,-1)" 59 -60 7 "$SO"
check "soldering part (0,0,-1)" 60 -60 7 "$SO"
check "soldering part (-1,0,0)" 59 -60 8 "$SO"
check_shape "soldering shape master" 60 -60 8 "$FULL"
check_shape "soldering shape shell part" 59 -60 7 "$FULL"

# breaking a shell part dismantles the master and the remaining shell
rcon "setblock 81 -60 12 minecraft:air" >/dev/null
sleep 1
check_air "annihilator master removed after part break" 80 -60 8
check_air "annihilator chimney removed after part break" 80 -52 5

if grep -qE 'Parsing error loading recipe|Failed to parse recipe|Unknown block|Couldn.t load loot table|Exception ticking|IllegalArgumentException' "$LOG"; then
  echo "  FAIL server parse/tick errors"
  grep -E 'Parsing error loading recipe|Failed to parse recipe|Unknown block|Couldn.t load loot table|Exception ticking|IllegalArgumentException' "$LOG" | head -8
  FAIL=1
else
  echo "  PASS no server parse/tick errors"
fi

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[acceptance-b5] PASS" || echo "[acceptance-b5] FAIL"
exit "$FAIL"
