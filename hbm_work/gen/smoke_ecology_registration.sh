#!/usr/bin/env bash
# Ecology registration batch 851: every new block can be placed and every new plain item can be
# instantiated. This is a registration/runtime smoke only; growth, conversion and worldgen are
# covered by the ecology line batches.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/ecology-reg-$STAMP.log"
RCON_OUT="$LOG_DIR/ecology-reg-$STAMP.rcon.txt"
UNIVERSE="$RUN/ecology-reg-universe"
RCON_PORT="${RCON_PORT:-25710}"
RCON_PASS="${RCON_PASS:-hbmeco}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.eco-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:flat
set_prop generate-structures false; set_prop spawn-protection 0; set_prop difficulty easy
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
GRADLE_PID=""
cleanup() { if [ -n "$GRADLE_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$GRADLE_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*" | tee -a "$RCON_OUT"; }
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe ecology-reg-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

FAIL=0
BLOCKS=(
  hbm1201nuclear:dirt_dead
  hbm1201nuclear:dirt_oily
  hbm1201nuclear:plant_dead
  hbm1201nuclear:plant_flower
  hbm1201nuclear:plant_tall
  hbm1201nuclear:plant_reeds
  hbm1201nuclear:scorched_amethyst_block
  hbm1201nuclear:waste_amethyst_block
  hbm1201nuclear:radiant_amethyst_block
  hbm1201nuclear:budding_waste_amethyst
  hbm1201nuclear:budding_radiant_amethyst
  hbm1201nuclear:waste_amethyst_cluster
  hbm1201nuclear:radiant_amethyst_cluster
  hbm1201nuclear:scorched_calcite
  hbm1201nuclear:waste_calcite
  hbm1201nuclear:scorched_limestone
  hbm1201nuclear:waste_limestone
  hbm1201nuclear:irradiated_sculk
  hbm1201nuclear:irradiated_sculk_vein
  hbm1201nuclear:irradiated_sculk_catalyst
  hbm1201nuclear:molten_amethyst
  hbm1201nuclear:molten_sculk
  hbm1201nuclear:giant_apple
  hbm1201nuclear:giant_apple_schrabidium
  hbm1201nuclear:golden_melon
  hbm1201nuclear:wildfire_melon
  hbm1201nuclear:giant_melon_schrabidium
  hbm1201nuclear:irradiated_bamboo
  hbm1201nuclear:irradiated_kelp
  hbm1201nuclear:giant_pumpkin
  hbm1201nuclear:giant_carved_pumpkin
  hbm1201nuclear:sa_flame
  hbm1201nuclear:explosion_cake
  hbm1201resource:limestone
)

for species in oak birch spruce jungle acacia dark_oak mangrove cherry; do
  BLOCKS+=("hbm1201nuclear:frozen_${species}_log"
           "hbm1201nuclear:frozen_${species}_leaves"
           "hbm1201nuclear:frozen_${species}_planks")
done

i=0
for id in "${BLOCKS[@]}"; do
  x=$((4 + i % 8)); z=$((4 + i / 8))
  rcon "setblock $x -60 $z $id" >/dev/null
  out=$(get "execute if block $x -60 $z $id")
  if echo "$out" | grep -q 'Test passed'; then
    echo "  PASS block $id"
  else
    echo "  FAIL block $id: $out"; FAIL=1
  fi
  i=$((i+1))
done

ITEMS=(
  hbm1201nuclear:radiant_amethyst_shard
  hbm1201nuclear:waste_amethyst_shard
  hbm1201nuclear:radiant_lens
  hbm1201nuclear:resonance_crystal
  hbm1201nuclear:resonant_sculk_cell
  hbm1201nuclear:sculk_filter
  hbm1201nuclear:plant_tobacco
  hbm1201nuclear:plant_rope
  hbm1201nuclear:plant_mustardwillow
  hbm1201nuclear:apple_wildfire
  hbm1201nuclear:melon_golden
  hbm1201nuclear:melon_wildfire
  hbm1201nuclear:melon_schrabidium
  hbm1201nuclear:melon_schrabidium_ingot
  hbm1201nuclear:melon_schrabidium_block
  hbm1201nuclear:egg_sa328
  hbm1201nuclear:wildfire_chicken_spawn_egg
  hbm1201nuclear:wildfire_phantom_spawn_egg
  hbm1201nuclear:sa328_chicken_spawn_egg
  hbm1201nuclear:sa328_phantom_spawn_egg
)
i=0
for id in "${ITEMS[@]}"; do
  x=$((20 + i % 5)); z=$((4 + i / 5))
  rcon "summon item $x -59 $z {Item:{id:\"$id\",Count:1b}}" >/dev/null
  i=$((i+1))
done
sleep 2
if grep -qE 'Unknown item|Failed to parse item|Invalid item' "$LOG"; then
  echo "  FAIL item instantiation"; grep -E 'Unknown item|Failed to parse item|Invalid item' "$LOG" | head -5; FAIL=1
else
  echo "  PASS item instantiation"
fi

ENTITIES=(
  hbm1201nuclear:wildfire_chicken
  hbm1201nuclear:wildfire_phantom
  hbm1201nuclear:sa328_chicken
  hbm1201nuclear:sa328_phantom
)
for id in "${ENTITIES[@]}"; do
  rcon "summon $id 0 -59 0 {PersistenceRequired:1b,NoAI:1b}" >/dev/null
  out=$(get "execute if entity @e[type=$id]")
  if echo "$out" | grep -q 'Test passed'; then
    echo "  PASS entity $id"
  else
    echo "  FAIL entity $id: $out"; FAIL=1
  fi
done
rcon "kill @e[type=!player]" >/dev/null 2>&1 || true

if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG"; then
  echo "  FAIL server/recipe exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[ecology-reg] PASS" || echo "[ecology-reg] FAIL"
exit "$FAIL"
