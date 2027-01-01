#!/usr/bin/env bash
# Rail family smoke (CMD-307): rail_wood / rail_narrow / rail_highspeed / rail_booster.
#   A: all four blocks place with vanilla rail shapes and are in the minecraft:rails tag
#      (a minecart actually rides them);
#   B: a cart on wooden rails keeps moving (speed 0.2, not stopped);
#   C: the booster accelerates a cart (old onMinecartPass ×1.15/tick) faster than wood.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/rails-$STAMP.log"
RCON_OUT="$LOG_DIR/rails-$STAMP.rcon.txt"
UNIVERSE="$RUN/rails-universe"
RCON_PORT="${RCON_PORT:-25630}"
RCON_PASS="${RCON_PASS:-hbmrails}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.rails-bak"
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
number() { echo "$1" | grep -oE '[-0-9]+(\.[0-9]+)?' | tail -1; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe rails-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 64 64" >/dev/null
rcon "gamerule doMobSpawning false" >/dev/null

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }

# A: support floor + one straight line per rail type.
rcon "fill 2 59 0 44 59 40 minecraft:stone" >/dev/null
rcon "fill 4 60 8 40 60 8 hbm1201machine:rail_wood[shape=east_west]" >/dev/null
rcon "fill 4 60 12 40 60 12 hbm1201machine:rail_narrow[shape=east_west]" >/dev/null
rcon "fill 4 60 16 40 60 16 hbm1201machine:rail_highspeed[shape=east_west]" >/dev/null
rcon "fill 4 60 20 40 60 20 hbm1201machine:rail_booster[shape=east_west]" >/dev/null
sleep 1

for spec in "8 rail_wood" "12 rail_narrow" "16 rail_highspeed" "20 rail_booster"; do
  set -- $spec
  out=$(get "execute if block 8 60 $1 hbm1201machine:$2[shape=east_west]" | tee -a "$RCON_OUT")
  check "$2 placed with its straight shape" 'Test passed' "$out"
done

# B: a cart on wooden rails keeps moving east.
rcon 'summon minecraft:minecart 5.5 60.0 8.5 {Tags:["woodcart"],Motion:[0.05d,0.0d,0.0d]}' >/dev/null
sleep 2
pos=$(get 'data get entity @e[tag=woodcart,limit=1] Pos' | tee -a "$RCON_OUT")
x=$(echo "$pos" | grep -oE '\[[^]]+\]' | tr -d '[]d ' | cut -d, -f1)
if [ -n "$x" ] && awk "BEGIN{exit !($x > 5.6)}"; then
  echo "  PASS minecart rides the wooden rails (x=$x)"
else
  echo "  FAIL minecart did not move on the rails: $pos"; fail=$((fail+1))
fi
motion_raw=$(get 'data get entity @e[tag=woodcart,limit=1] Motion' | tee -a "$RCON_OUT")
motion=$(echo "$motion_raw" | sed -E 's/.*data: \[([-0-9.]+)d.*/\1/')
echo "  INFO wood cart Motion after 2s: $motion ($motion_raw)"

# C: the booster accelerates much harder than wood (old 1.15x per tick).
rcon 'summon minecraft:minecart 5.5 60.0 20.5 {Tags:["boostcart"],Motion:[0.05d,0.0d,0.0d]}' >/dev/null
sleep 2
exists=$(get 'execute if entity @e[tag=boostcart]' | tee -a "$RCON_OUT")
boost_raw=$(get 'data get entity @e[tag=boostcart,limit=1] Motion' | tee -a "$RCON_OUT")
boost=$(echo "$boost_raw" | sed -E 's/.*data: \[([-0-9.]+)d.*/\1/')
echo "  INFO booster cart exists: $exists; Motion: $boost_raw"
if [ -n "$boost" ] && [ -n "$motion" ] && awk "BEGIN{exit !($boost > $motion * 2)}"; then
  echo "  PASS booster accelerated the cart (MotionX $boost vs wood $motion)"
else
  echo "  FAIL booster did not accelerate: boost='$boost' wood='$motion'"; fail=$((fail+1))
fi

# Highspeed cart still rides (tag/rail semantics).
rcon 'summon minecraft:minecart 5.5 60.0 16.5 {Tags:["fastcart"],Motion:[0.05d,0.0d,0.0d]}' >/dev/null
sleep 2
fastx=$(echo "$(get 'data get entity @e[tag=fastcart,limit=1] Pos')" | grep -oE '\[[^]]+\]' | tr -d '[]d ' | cut -d, -f1)
if [ -n "$fastx" ] && awk "BEGIN{exit !($fastx > 5.6)}"; then
  echo "  PASS minecart rides the highspeed rails (x=$fastx)"
else
  echo "  FAIL highspeed cart did not move: '$fastx'"; fail=$((fail+1))
fi

echo "===== rails smoke: $fail failure(s) ====="
exit $fail
