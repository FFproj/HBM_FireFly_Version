#!/usr/bin/env bash
# Foundry crafting recipe smoke (分析/285 §4).
#   Static: the six recipe JSONs parse and produce the expected block ids.
#   Server: each recipe is crafted by a machine_autocrafter, then a hopper below moves the
#           output slot into a chest (the preview slot also holds the result, so reading the
#           autocrafter inventory directly would false-positive).
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/foundry-recipes-$STAMP.log"
RCON_OUT="$LOG_DIR/foundry-recipes-$STAMP.rcon.txt"
UNIVERSE="$RUN/foundry-recipes-universe"
RCON_PORT="${RCON_PORT:-25619}"
RCON_PASS="${RCON_PASS:-hbmfoundryrecipes}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

RECIPES="$MACH/src/main/resources/data/hbm1201machine/recipes"
FAIL=0

# ---- static preflight -------------------------------------------------------
for name in foundry_basin foundry_mold foundry_channel foundry_tank foundry_outlet foundry_slagtap; do
  f="$RECIPES/$name.json"
  if [ ! -f "$f" ]; then echo "  FAIL missing $name.json"; FAIL=1; continue; fi
  if RECIPE_FILE="$f" RECIPE_NAME="$name" node -e "
    const j = JSON.parse(require('fs').readFileSync(process.env.RECIPE_FILE, 'utf8'));
    if (!j.result || j.result.item !== 'hbm1201machine:' + process.env.RECIPE_NAME) process.exit(1);
    if (!j.type || !j.type.startsWith('minecraft:crafting_')) process.exit(2);
  " 2>/dev/null; then
    echo "  PASS recipe $name.json -> hbm1201machine:$name"
  else
    echo "  FAIL recipe $name.json result/type"; FAIL=1
  fi
done

# F7 survival-chain recipes: static result checks.
check_recipe() {
  local file="$1" result="$2"
  if RECIPE_FILE="$RECIPES/$file" RECIPE_RESULT="$result" node -e "
    const j=JSON.parse(require('fs').readFileSync(process.env.RECIPE_FILE,'utf8'));
    const r=j.result&&j.result.item ? j.result.item : null;
    if (!r || r !== process.env.RECIPE_RESULT) process.exit(1);
  " 2>/dev/null; then
    echo "  PASS recipe $file -> $result"
  else
    echo "  FAIL recipe $file -> $result"; FAIL=1
  fi
}
check_recipe fireclay_ball.json hbm1201resource:ball_fireclay
check_recipe smelt_firebrick.json hbm1201resource:ingot_firebrick
check_recipe mold_base.json hbm1201resource:mold_base
check_recipe craft_mold_ingot.json hbm1201resource:mold_ingot
check_recipe machine_crucible.json hbm1201machine:machine_crucible
check_recipe machine_strand_caster.json hbm1201machine:machine_strand_caster

# ---- server -----------------------------------------------------------------
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.foundry-recipes-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe foundry-recipes-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 32 0 96 16" >/dev/null

B='"hbm1201resource:ingot_firebrick"'
S='"minecraft:stone_slab"'
I='"hbm1201resource:ingot_steel"'
P='"hbm1201resource:plate_steel"'
C='"hbm1201machine:foundry_channel"'
SB='"minecraft:stone_bricks"'

# craft <x> <template pairs> <grid pairs> ; pairs are "slot:id,slot:id,..." with the same
# ids in both grids (the template only selects the recipe, the grid is consumed).
craft() {
  local x="$1" pairs="$2"
  local template="" grid="" pair slot id
  IFS=',' read -ra list <<< "$pairs"
  for pair in "${list[@]}"; do
    slot="${pair%%:*}"; id="${pair#*:}"
    template+="{Slot:${slot}b,id:${id},Count:1b},"
    grid+="{Slot:$((slot + 10))b,id:${id},Count:1b},"
  done
  rcon "setblock $x -60 0 hbm1201machine:machine_autocrafter[facing=south]" >/dev/null
  rcon "setblock $x -61 0 minecraft:hopper[facing=down]" >/dev/null
  rcon "setblock $x -62 0 minecraft:chest[facing=south]" >/dev/null
  rcon "data merge block $x -60 0 {behavior:{inventory:{Size:21,Items:[${template}${grid%,}]}},energy:100000}" >/dev/null
}

craft 40 "0:$B,2:$B,3:$B,5:$B,6:$B,7:$S,8:$B"            # basin
craft 44 "0:$B,2:$B,3:$B,4:$S,5:$B"                       # mold
craft 48 "0:$B,2:$B,4:$S"                                  # channel x4
craft 52 "0:$B,2:$B,3:$I,5:$I,6:$B,7:$S,8:$B"            # tank
craft 56 "0:$C,1:$P"                                       # outlet (shapeless)
craft 60 "0:$C,1:$SB"                                      # slagtap (shapeless)

CL='"minecraft:clay_ball"'
AL='"hbm1201resource:powder_aluminium"'
MB='"hbm1201resource:mold_base"'
FB='"hbm1201resource:ingot_firebrick"'
IR='"minecraft:iron_ingot"'
PS='"hbm1201resource:plate_steel"'
craft 64 "0:$CL,1:$CL,2:$CL,3:$CL,4:$AL"                                # fireclay balls x4
craft 68 "1:$FB,3:$FB,4:$IR,5:$FB,7:$FB"                              # mold_base
craft 72 "0:$MB,1:$IR"                                                  # mold_ingot
craft 76 "0:$FB,1:$PS,2:$FB,3:$PS,4:$IR,5:$PS,6:$FB,7:$PS,8:$FB"  # crucible
craft 80 "0:$PS,1:$PS,2:$PS,3:$FB,4:$IR,5:$FB,6:$PS,7:$PS,8:$PS" # strand caster
craft 88 "0:$FB,1:$FB,3:$FB,4:$FB"                                    # brick_fire block
rcon "setblock 84 -60 2 minecraft:furnace[facing=south]" >/dev/null
rcon 'data merge block 84 -60 2 {CookTime:0s,CookTimeTotal:200s,Items:[{Slot:0b,id:"hbm1201resource:ball_fireclay",Count:4b},{Slot:1b,id:"minecraft:coal",Count:8b}]}' >/dev/null

# Hopper transfer runs every 8 ticks; the channel output is 4 items.
sleep 25

declare -A CHESTS=(
  [foundry_basin]=40 [foundry_mold]=44 [foundry_channel]=48
  [foundry_tank]=52 [foundry_outlet]=56 [foundry_slagtap]=60
)
for name in foundry_basin foundry_mold foundry_channel foundry_tank foundry_outlet foundry_slagtap; do
  x="${CHESTS[$name]}"
  items=$(get "data get block $x -62 0 Items" | tee -a "$RCON_OUT")
  if echo "$items" | grep -q "hbm1201machine:$name"; then
    echo "  PASS crafted $name"
  else
    echo "  FAIL crafted $name: $items"; FAIL=1
  fi
done

# Channel recipe result count must be 4 (one per chest entry count).
channel_chest=$(get "data get block 48 -62 0 Items")
if echo "$channel_chest" | grep -Eq 'Count: 4(b)?[,}]'; then
  echo "  PASS channel recipe crafted 4 items"
else
  echo "  FAIL channel recipe count: $channel_chest"; FAIL=1
fi

# F7 survival chain outputs.
declare -A SURVIVAL=(
  [ball_fireclay]=64 [mold_base]=68 [mold_ingot]=72
  [machine_crucible]=76 [machine_strand_caster]=80 [brick_fire]=88
)
for name in ball_fireclay mold_base mold_ingot machine_crucible machine_strand_caster brick_fire; do
  x="${SURVIVAL[$name]}"
  items=$(get "data get block $x -62 0 Items" | tee -a "$RCON_OUT")
  if echo "$items" | grep -q "$name"; then
    echo "  PASS survival crafted $name"
  else
    echo "  FAIL survival crafted $name: $items"; FAIL=1
  fi
done
furnace_items=$(get "data get block 84 -60 2 Items" | tee -a "$RCON_OUT")
if echo "$furnace_items" | grep -q "hbm1201resource:ingot_firebrick"; then
  echo "  PASS furnace smelted fireclay into firebrick"
else
  echo "  FAIL furnace smelt: $furnace_items"; FAIL=1
fi

# Recipe parse/ticking errors must not appear in the server log.
if grep -E "Parsing error loading recipe|Couldn't parse recipe|Failed to parse recipe|Recipe .* threw" "$LOG" | head -5 | grep -q .; then
  echo "  FAIL recipe parse error in server log"; FAIL=1
else
  echo "  PASS no recipe parse errors"
fi

echo "===== foundry recipe smoke: $FAIL failure(s) ====="
exit $FAIL
