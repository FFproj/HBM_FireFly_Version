#!/usr/bin/env bash
# F8 golden foundry flow: fixed input state -> fixed output.
#   crucible with 648 steel (recipeStack) + basin with mold_plates_cast (cost 648)
#   -> the crucible pours 24/t, the basin casts 3 plate_cast_steel, cooloff resets to 200.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/foundry-golden-$STAMP.log"
RCON_OUT="$LOG_DIR/foundry-golden-$STAMP.rcon.txt"
UNIVERSE="$RUN/foundry-golden-universe"
RCON_PORT="${RCON_PORT:-25621}"
RCON_PASS="${RCON_PASS:-hbmfoundrygolden}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.foundry-golden-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe foundry-golden-universe --world smoke" ) > "$LOG" 2>&1 &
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

rcon "setblock 4 -60 4 hbm1201machine:machine_crucible[facing=south]" >/dev/null
rcon "setblock 4 -61 6 hbm1201machine:foundry_basin[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 4 -61 6 {behavior:{inventory:{Size:2,Items:[{Slot:0b,id:"hbm1201resource:mold_plates_cast",Count:1b}]}}}' >/dev/null
rcon 'data merge block 4 -60 4 {behavior:{heat:1000000,recipeStack:{Count:1,S0:{Amount:648,Material:"hbm1201resource:steel"}}}}' >/dev/null

sleep 20
crucible_behavior=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
basin_inventory=$(get "data get block 4 -61 6 behavior.inventory" | tee -a "$RCON_OUT")
basin_behavior=$(get "data get block 4 -61 6 behavior" | tee -a "$RCON_OUT")

FAIL=0
cast_probe=$(get "hbm radar foundry_cast_probe" | tee -a "$RCON_OUT")
echo "$cast_probe"
if echo "$cast_probe" | grep -q '\[foundry_cast_probe\] PASS'; then
  echo "  PASS foundry casting listing includes 1x/3x plate_cast_steel"
else
  echo "  FAIL foundry casting listing: $(echo "$cast_probe" | tail -1)"; FAIL=1
fi
if echo "$crucible_behavior" | grep -Eq 'recipeStack: \{Count: 0\}'; then
  echo "  PASS golden: crucible drained its 648 steel"
else
  echo "  FAIL golden: crucible still holds material: $crucible_behavior"; FAIL=1
fi
if echo "$basin_inventory" | grep -q 'plate_cast_steel' \
   && echo "$basin_inventory" | grep -Eq 'Count: 3(b)?[,}]'; then
  echo "  PASS golden: basin cast exactly 3 plate_cast_steel"
else
  echo "  FAIL golden: basin inventory: $basin_inventory"; FAIL=1
fi
if echo "$basin_behavior" | grep -q 'amount: 0' && echo "$basin_behavior" | grep -q 'cooloff: 200'; then
  echo "  PASS golden: basin buffer empty and cooloff reset to 200"
else
  echo "  FAIL golden: basin buffer/cooloff: $basin_behavior"; FAIL=1
fi

echo "===== foundry golden smoke: $FAIL failure(s) ====="
exit $FAIL
