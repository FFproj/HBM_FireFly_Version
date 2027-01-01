#!/usr/bin/env bash
# Batch 1045 acceptance batch 2: precass multiblock, anchors, crate/pole, grates, preheater, endpoint.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/acceptance-b2-$STAMP.log"
RCON_OUT="$LOG_DIR/acceptance-b2-$STAMP.rcon.txt"
UNIVERSE="$RUN/acceptance-b2-universe"
RCON_PORT="${RCON_PORT:-25798}"
RCON_PASS="${RCON_PASS:-hbmacceptb2}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.accb2-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe acceptance-b2-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -48 -32 48 48" >/dev/null

FAIL=0
check() { # label, pos, blockstate-query
  local label="$1" x="$2" y="$3" z="$4" query="$5"
  local out; out=$(get "execute if block $x $y $z $query" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q 'Test passed'; then echo "  PASS $label"; else echo "  FAIL $label: $out"; FAIL=1; fi
}

# machine_precass: 3x3x3 master + slice parts.
rcon "setblock 0 -60 8 hbm1201machine:machine_precass[facing=south]" >/dev/null
check "machine_precass master" 0 -60 8 "hbm1201machine:machine_precass"
check "machine_precass 3x3x3 shell part" 0 -59 8 "hbm1201machine:machine_part_machine_precass"
check "machine_precass corner part" 1 -58 9 "hbm1201machine:machine_part_machine_precass"

# crate_can / pole_top / press_preheater / endpoints.
rcon "setblock 6 -60 8 hbm1201machine:crate_can" >/dev/null
check "crate_can" 6 -60 8 "hbm1201machine:crate_can"
rcon "setblock 10 -60 8 hbm1201machine:pole_top[facing=north]" >/dev/null
check "pole_top" 10 -60 8 "hbm1201machine:pole_top"
rcon "setblock 14 -60 8 hbm1201machine:press_preheater" >/dev/null
check "press_preheater" 14 -60 8 "hbm1201machine:press_preheater"
rcon "setblock 18 -60 8 hbm1201machine:item_endpoint[mode=insert]" >/dev/null
check "item_endpoint insert" 18 -60 8 "hbm1201machine:item_endpoint[mode=insert]"

# pipe anchors: all six facings, fluid + exhaust.
i=0
for f in up down north south east west; do
  x=$((24 + i * 4))
  rcon "setblock $x -60 8 hbm1201machine:pipe_anchor[facing=$f]" >/dev/null
  check "pipe_anchor facing $f" "$x" -60 8 "hbm1201machine:pipe_anchor[facing=$f]"
  rcon "setblock $x -60 4 hbm1201machine:exhaust_pipe_anchor[facing=$f]" >/dev/null
  check "exhaust_pipe_anchor facing $f" "$x" -60 4 "hbm1201machine:exhaust_pipe_anchor[facing=$f]"
  i=$((i+1))
done

# grates: all ten heights + shapes.
for h in 0 3 7 8 9; do
  x=$((0 + h * 4))
  rcon "setblock $x -60 20 hbm1201machine:steel_grate[height=$h]" >/dev/null
  check "steel_grate height $h" "$x" -60 20 "hbm1201machine:steel_grate[height=$h]"
  rcon "setblock $x -60 16 hbm1201machine:steel_grate_wide[height=$h]" >/dev/null
  check "steel_grate_wide height $h" "$x" -60 16 "hbm1201machine:steel_grate_wide[height=$h]"
done
shape=$(get "hbm machine shape 0 -60 20" | tee -a "$RCON_OUT")
if echo "$shape" | grep -qF '0.000,0.000,0.000..1.000,0.125,1.000'; then echo "  PASS grate height 0 shape"; else echo "  FAIL grate height 0 shape: $shape"; FAIL=1; fi
shape=$(get "hbm machine shape 32 -60 20" | tee -a "$RCON_OUT")
if echo "$shape" | grep -qF '0.000,1.000,0.000..1.000,1.125,1.000'; then echo "  PASS grate height 8 overhang shape"; else echo "  FAIL grate height 8 shape: $shape"; FAIL=1; fi
shape=$(get "hbm machine shape 36 -60 20" | tee -a "$RCON_OUT")
if echo "$shape" | grep -qF '0.000,-0.125,0.000..1.000,0.000,1.000'; then echo "  PASS grate height 9 underhang shape"; else echo "  FAIL grate height 9 shape: $shape"; FAIL=1; fi

if grep -qE 'Parsing error loading recipe|Failed to parse recipe|Unknown block|Couldn.t load loot table|Exception ticking|IllegalArgumentException' "$LOG"; then
  echo "  FAIL server parse/tick errors"; grep -E 'Parsing error loading recipe|Failed to parse recipe|Unknown block|Couldn.t load loot table|Exception ticking|IllegalArgumentException' "$LOG" | head -8; FAIL=1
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
[ "$FAIL" -eq 0 ] && echo "[acceptance-b2] PASS" || echo "[acceptance-b2] FAIL"
exit "$FAIL"
