#!/usr/bin/env bash
# P0-G smoke: host-stone ordering, oil deposits, legacy fuel burn times.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/p0g-$STAMP.log"
RCON_OUT="$LOG_DIR/p0g-$STAMP.rcon.txt"
RCON_PORT="${RCON_PORT:-25793}"
RCON_PASS="${RCON_PASS:-hbmp0g}"
UNIVERSE="p0g-universe"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.p0g-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:flat
set_prop generator-settings '{"layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:stone","height":120},{"block":"minecraft:dirt","height":3},{"block":"minecraft:grass_block","height":1}],"biome":"minecraft:plains"}'
set_prop generate-structures false; set_prop spawn-protection 0; set_prop difficulty peaceful
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
SERVER_PID=""
cleanup() { if [ -n "$SERVER_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$SERVER_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }
rcon() { get "$*" | tee -a "$RCON_OUT" >/dev/null; }

fail=0
check_file() {
  local name="$1" file="$2" pattern="$3"
  if grep -q "$pattern" "$file"; then echo "  PASS $name"; else echo "  FAIL $name"; fail=$((fail+1)); fi
}

# OreFeature offsets/curves its vein; count it by replacing it in the disposable smoke box.
check_fill() {
  local name="$1" block="$2" x1="$3" y1="$4" z1="$5" x2="$6" y2="$7" z2="$8"
  local out
  out=$(get "fill $x1 $y1 $z1 $x2 $y2 $z2 minecraft:stone replace $block")
  if echo "$out" | grep -qE 'Successfully filled [1-9]'; then
    echo "  PASS $name ($out)"
  else
    echo "  FAIL $name: $out"
    fail=$((fail+1))
  fi
}

# Static worldgen ordering: host stones must run before the ore features.
check_file "gneiss host step" "$MACH/src/main/resources/data/hbm1201resource/forge/biome_modifier/add_stone_gneiss.json" '"step": "local_modifications"'
check_file "depth host step" "$MACH/src/main/resources/data/hbm1201resource/forge/biome_modifier/add_stone_depth.json" '"step": "local_modifications"'
check_file "nether depth host step" "$MACH/src/main/resources/data/hbm1201resource/forge/biome_modifier/add_stone_depth_nether.json" '"step": "local_modifications"'

( cd "$MACH" && ./gradlew runServer --offline --args="--universe $UNIVERSE --world smoke" ) > "$LOG" 2>&1 &
SERVER_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$SERVER_PID" 2>/dev/null || { echo "server exited"; tail -30 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -30 "$LOG"; exit 1; }
sleep 2
rcon "forceload add -8 -8 8 8"

# Capability views must survive an explicit invalidate (third-party pipes cache them).
rcon "setblock 8 -60 8 hbm1201machine:machine_fensu[facing=south]"
sleep 1
caps=$(get "hbm machine caps 8 -60 8")
if echo "$caps" | grep -q 'after=true'; then
  echo "  PASS capability views rebuild"
else
  echo "  FAIL capability views: $caps"
  fail=$((fail+1))
fi

# --- legacy fuel event ---
fuel_solid=$(get "hbm fuel hbm1201machine:solid_fuel")
fuel_lignite=$(get "hbm fuel hbm1201resource:lignite")
fuel_coal=$(get "hbm fuel minecraft:coal")
for pair in "solid_fuel:3200:$fuel_solid" "lignite:1200:$fuel_lignite" "vanilla_coal:1600:$fuel_coal"; do
  name="${pair%%:*}"; rest="${pair#*:}"; want="${rest%%:*}"; got="${rest#*:}"
  if echo "$got" | grep -q "burn=$want"; then echo "  PASS fuel $name"; else echo "  FAIL fuel $name: $got"; fail=$((fail+1)); fi
done

# --- ore_oil: stone pocket, place configured feature ---
rcon "fill 0 -59 0 8 -55 8 stone"
rcon "place feature hbm1201resource:ore_oil 4 -57 4"
check_fill "ore_oil placed" "hbm1201resource:ore_oil" 0 -59 0 8 -55 8

# --- ore_oil_sand: sand pocket ---
# size 6 -> sphere radius 0.75; a random centre can land farther than that from every
# block centre, so a single placement legitimately places 0 blocks. Retry until one sticks.
sand_ok=0; sand_out=""
for attempt in $(seq 1 8); do
  rcon "fill 12 -59 0 20 -55 8 sand"
  rcon "place feature hbm1201resource:ore_oil_sand 16 -57 4"
  sand_out=$(get "fill 12 -59 0 20 -55 8 minecraft:air replace hbm1201resource:ore_oil_sand")
  if echo "$sand_out" | grep -qE 'Successfully filled [1-9]'; then sand_ok=1; break; fi
done
if [ "$sand_ok" -eq 1 ]; then
  echo "  PASS ore_oil_sand placed ($sand_out)"
else
  echo "  FAIL ore_oil_sand placed: $sand_out"
  fail=$((fail+1))
fi

# --- ore_bedrock_oil: custom diamond at min build height ---
rcon "fill 24 -64 0 32 -60 8 bedrock"
rcon "place feature hbm1201resource:ore_bedrock_oil 28 -64 4"
check_fill "ore_bedrock_oil placed" "hbm1201resource:ore_bedrock_oil" 24 -64 0 32 -60 8

echo "===== p0g smoke: $fail failure(s) ====="
echo "log: $LOG"
exit $fail
