#!/usr/bin/env bash
# P1c automatic thresher (分析/793).
#   A: wood-oil-fueled thresher harvests mature wheat in its sweep and replants it
#   B: no fuel -> crops stay mature, tank stays empty
#   C: the fuel tank only accepts the old autosaw fuel list (water is rejected)
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/thresher-$STAMP.log"
RCON_OUT="$LOG_DIR/thresher-$STAMP.rcon.txt"
UNIVERSE="$RUN/thresher-universe"
RCON_PORT="${RCON_PORT:-25665}"
RCON_PASS="${RCON_PASS:-hbmthresher}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.thresher-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe thresher-universe --world smoke" ) > "$LOG" 2>&1 &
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

# Mature wheat on farmland across the sweep: distances 4/7/8/11, x offsets -3/0/+3.
place_wheat() {
  local x="$1" z="$2"
  rcon "setblock $x -61 $z minecraft:farmland[moisture=7]" >/dev/null
  rcon "setblock $x -60 $z minecraft:wheat[age=7]" >/dev/null
}

rcon "setblock 4 -60 4 hbm1201machine:machine_thresher[facing=north]" >/dev/null
for pos in "4 0" "4 -3" "4 -7" "1 -4" "7 -4" "1 -1" "7 -7"; do place_wheat $pos; done
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{tank_type:"hbm1201resource:woodoil",tank:{FluidName:"hbm1201resource:woodoil",Amount:100}}}' >/dev/null

# B: no fuel, same crop layout further away.
rcon "setblock 24 -60 4 hbm1201machine:machine_thresher[facing=north]" >/dev/null
for pos in "24 -3" "24 -7"; do place_wheat $pos; done

# C: water is not an accepted fuel; the tank may hold it only via direct NBT injection, and the
# behaviour must refuse to run on it.
rcon "setblock 44 -60 4 hbm1201machine:machine_thresher[facing=north]" >/dev/null
place_wheat 44 -3
sleep 1
rcon 'data merge block 44 -60 4 {behavior:{tank_type:"minecraft:water",tank:{FluidName:"minecraft:water",Amount:50}}}' >/dev/null

sleep 12
a1=$(get "execute if block 4 -60 0 minecraft:wheat[age=0]" | tee -a "$RCON_OUT")
a2=$(get "execute if block 4 -60 -7 minecraft:wheat[age=0]" | tee -a "$RCON_OUT")
a3=$(get "execute if block 1 -60 -4 minecraft:wheat[age=0]" | tee -a "$RCON_OUT")
b1=$(get "execute if block 24 -60 -3 minecraft:wheat[age=7]" | tee -a "$RCON_OUT")
c1=$(get "execute if block 44 -60 -3 minecraft:wheat[age=7]" | tee -a "$RCON_OUT")
be_a=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
be_b=$(get "data get block 24 -60 4 behavior" | tee -a "$RCON_OUT")
be_c=$(get "data get block 44 -60 4 behavior" | tee -a "$RCON_OUT")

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
if echo "$a1" | grep -q 'Test passed' && echo "$a2" | grep -q 'Test passed' \
  && echo "$a3" | grep -q 'Test passed'; then
  echo "  PASS thresher harvested and replanted all sampled wheat"
else
  echo "  FAIL sampled crops: a1=$(echo "$a1" | tail -2) a2=$(echo "$a2" | tail -2) a3=$(echo "$a3" | tail -2)"; FAIL=1
fi
if echo "$be_a" | grep -qE 'Amount: [0-9]+' && ! echo "$be_a" | grep -qE 'Amount: 100'; then
  echo "  PASS thresher consumed wood oil"
else
  echo "  FAIL thresher fuel: $(echo "$be_a" | tail -3)"; FAIL=1
fi
if echo "$b1" | grep -q 'Test passed'; then
  echo "  PASS unfueled thresher left the crop mature"
else
  echo "  FAIL unfueled crop: $(echo "$b1" | tail -2)"; FAIL=1
fi
if echo "$c1" | grep -q 'Test passed' && echo "$be_c" | grep -qE 'Amount: 50'; then
  echo "  PASS water rejected by the fuel-only tank (tank held 50 mB, machine stayed idle)"
else
  echo "  FAIL water fuel case: crop=$(echo "$c1" | tail -2) tank=$(echo "$be_c" | tail -2)"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[thresher] PASS" || echo "[thresher] FAIL"
exit "$FAIL"
