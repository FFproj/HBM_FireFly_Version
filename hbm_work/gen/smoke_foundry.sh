#!/usr/bin/env bash
# Foundry smoke (加工 2f + A9 铸造家族).
#   A: crucible melts an iron ingot into its waste stack (nothing in front)
#   B: second crucible pours through a channel into a tank
#   C: strand caster casts 9 ingots from a molten buffer + ingot mold (water -> steam)
#   D: a channel pushes into a foundry outlet, which pours down into a basin
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/foundry-$STAMP.log"
RCON_OUT="$LOG_DIR/foundry-$STAMP.rcon.txt"
UNIVERSE="$RUN/foundry-universe"
RCON_PORT="${RCON_PORT:-25619}"
RCON_PASS="${RCON_PASS:-hbmfoundry}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

for tex in processing/gui_crucible.png processing/gui_strand_caster.png; do
  f="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/$tex"
  if [ ! -f "$f" ]; then echo "  FAIL missing GUI texture: $tex"; exit 1; fi
  echo "  PASS GUI texture present: $tex"
done
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.foundry-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe foundry-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 40 40" >/dev/null

# A: melting only (nothing in front, so the waste stack stays).
rcon "setblock 4 -60 4 hbm1201machine:machine_crucible[facing=south]" >/dev/null
# B: pour test: crucible -> channel below the pour point -> tank.
rcon "setblock 10 -60 4 hbm1201machine:machine_crucible[facing=south]" >/dev/null
rcon "setblock 10 -61 2 hbm1201machine:foundry_channel[facing=south]" >/dev/null
rcon "setblock 11 -61 2 hbm1201machine:foundry_tank[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{heat:100000,inventory:{Size:10,Items:[{Slot:1b,id:"minecraft:iron_ingot",Count:1b}]}}}' >/dev/null
rcon 'data merge block 10 -60 4 {behavior:{heat:100000,inventory:{Size:10,Items:[{Slot:1b,id:"minecraft:iron_ingot",Count:1b}]}}}' >/dev/null

# C: strand caster with an ingot mold and 9 ingots of molten iron.
rcon "setblock 12 -62 4 hbm1201machine:machine_strand_caster[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 12 -62 4 {behavior:{waterAmount:64000,steamAmount:0,type:"hbm1201resource:iron",amount:648,inventory:{Size:7,Items:[{Slot:0b,id:"hbm1201resource:mold_ingot",Count:1b}]}}}' >/dev/null
# F5: overfill is clamped to capacity and spat out as scrap above the caster.
rcon "setblock 14 -62 4 hbm1201machine:machine_strand_caster[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 14 -62 4 {behavior:{waterAmount:64000,steamAmount:0,type:"hbm1201resource:iron",amount:1000,inventory:{Size:7,Items:[{Slot:0b,id:"hbm1201resource:mold_ingot",Count:1b},{Slot:1b,id:"minecraft:stone",Count:64b},{Slot:2b,id:"minecraft:stone",Count:64b},{Slot:3b,id:"minecraft:stone",Count:64b},{Slot:4b,id:"minecraft:stone",Count:64b},{Slot:5b,id:"minecraft:stone",Count:64b},{Slot:6b,id:"minecraft:stone",Count:64b}]}}}' >/dev/null

# D: channel -> outlet -> basin (outlet facing south, so its back is the north side).
rcon "setblock 20 -61 4 hbm1201machine:foundry_outlet[facing=south]" >/dev/null
rcon "setblock 20 -61 3 hbm1201machine:foundry_channel[facing=south]" >/dev/null
rcon "setblock 20 -62 4 hbm1201machine:foundry_basin[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 20 -62 4 {behavior:{inventory:{Size:2,Items:[{Slot:0b,id:"hbm1201resource:mold_ingots",Count:1b}]}}}' >/dev/null
rcon 'data merge block 20 -61 3 {behavior:{amount:144,type:"hbm1201resource:iron"}}' >/dev/null

# E2: slag tap -> dynamic slag pool on the ground (analysis/269 follow-up).
rcon "setblock 24 -60 4 hbm1201machine:foundry_slagtap[facing=south]" >/dev/null
rcon "setblock 24 -60 3 hbm1201machine:foundry_channel[facing=south]" >/dev/null
rcon "setblock 24 -62 4 minecraft:stone" >/dev/null
rcon "setblock 24 -61 4 minecraft:air" >/dev/null
sleep 1
rcon 'data merge block 24 -60 3 {behavior:{amount:144,type:"hbm1201resource:iron"}}' >/dev/null

# F: channel connection states (analysis/284 §3.5, 16-variant blockstate).
# A=(30,-60,4) connects: B channel east, mold south, outlet north (its FACING points back at A).
# The west outlet faces north, so it must NOT connect.
rcon "setblock 30 -60 4 hbm1201machine:foundry_channel[facing=south]" >/dev/null
rcon "setblock 31 -60 4 hbm1201machine:foundry_channel[facing=south]" >/dev/null
rcon "setblock 30 -60 5 hbm1201machine:foundry_mold[facing=south]" >/dev/null
rcon "setblock 30 -60 3 hbm1201machine:foundry_outlet[facing=north]" >/dev/null
rcon "setblock 29 -60 4 hbm1201machine:foundry_outlet[facing=north]" >/dev/null
# C=(34,-60,4, facing=west) has its world-east neighbour D. The local-model north arm maps to
# world east under FACING=west, so C's `north` must be true (and D's `west`).
rcon "setblock 34 -60 4 hbm1201machine:foundry_channel[facing=west]" >/dev/null
rcon "setblock 35 -60 4 hbm1201machine:foundry_channel[facing=south]" >/dev/null
# G: isolated channel for the all-unconnected hitbox probe.
rcon "setblock 40 -60 10 hbm1201machine:foundry_channel[facing=south]" >/dev/null
# H: alloy recipe end-to-end — steel from 1 iron ingot + 1 powder_coal.
# The 1.0.27 jar recipe is iron 16 + carbon 8 -> steel 16 every 2 ticks (no flux; the newer
# GitHub-master recipe with flux was NOT the target version).
rcon "setblock 50 -60 4 hbm1201machine:machine_crucible[facing=south]" >/dev/null
sleep 1
rcon "hbm machine select 50 -60 4 hbm1201machine:crucible/steel" >/dev/null
# 1M TU so both items melt quickly in the static test (in-game a firebox keeps refilling).
rcon 'data merge block 50 -60 4 {behavior:{heat:1000000,inventory:{Size:10,Items:[{Slot:1b,id:"minecraft:iron_ingot",Count:1b},{Slot:2b,id:"hbm1201resource:powder_coal",Count:1b}]}}}' >/dev/null
# I: mold insertion through the real block-use path (fake player probe).
# Basin accepts only large molds; the shallow-mold item must be rejected with feedback.
rcon "setblock 60 -60 4 hbm1201machine:foundry_basin[facing=south]" >/dev/null
rcon "setblock 64 -60 4 hbm1201machine:foundry_basin[facing=south]" >/dev/null
sleep 1
use_basin=$(get "hbm machine use 60 -60 4 hbm1201resource:mold_ingots" | tee -a "$RCON_OUT")
use_bad=$(get "hbm machine use 64 -60 4 hbm1201resource:mold_ingot" | tee -a "$RCON_OUT")
basin_mold=$(get "data get block 60 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
# J: crucible -> basin direct pour + cast (2 in front, 1 below; top face).
rcon "setblock 70 -60 4 hbm1201machine:machine_crucible[facing=south]" >/dev/null
rcon "setblock 70 -61 6 hbm1201machine:foundry_basin[facing=south]" >/dev/null
rcon "hbm machine select 70 -60 4 hbm1201machine:crucible/steel" >/dev/null
rcon 'data merge block 70 -61 6 {behavior:{inventory:{Size:2,Items:[{Slot:0b,id:"hbm1201resource:mold_plates_cast",Count:1b}]}}}' >/dev/null
rcon 'data merge block 70 -60 4 {behavior:{heat:1000000,recipeStack:{Count:1,S0:{Amount:648,Material:"hbm1201resource:steel"}}}}' >/dev/null

sleep 20
crucible=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
crucible_heat=$(get "data get block 4 -60 4 behavior.heat" | tee -a "$RCON_OUT")
tank=$(get "data get block 11 -61 2 behavior.amount" | tee -a "$RCON_OUT")
caster=$(get "data get block 12 -62 4 behavior" | tee -a "$RCON_OUT")
caster_steam=$(get "data get block 12 -62 4 behavior.steamAmount" | tee -a "$RCON_OUT")
caster_overfill=$(get "data get block 14 -62 4 behavior.amount" | tee -a "$RCON_OUT")
caster_scrap=$(get "execute positioned 14.5 -60 4.5 if entity @e[type=item,distance=..2]" | tee -a "$RCON_OUT")
basin=$(get "data get block 20 -62 4 behavior" | tee -a "$RCON_OUT")
slag_block=$(get "execute if block 24 -61 4 hbm1201machine:slag" | tee -a "$RCON_OUT")
slag_amount=$(get "data get block 24 -61 4 amount" | tee -a "$RCON_OUT")
# F2: tank -> outlet -> basin (core FoundryFlow), including the outlet material filter.
rcon "setblock 30 -61 8 hbm1201machine:foundry_outlet[facing=south]" >/dev/null
rcon "setblock 30 -61 7 hbm1201machine:foundry_tank[facing=south]" >/dev/null
rcon "setblock 30 -62 8 hbm1201machine:foundry_basin[facing=south]" >/dev/null
rcon "setblock 32 -61 8 hbm1201machine:foundry_outlet[facing=south]" >/dev/null
rcon "setblock 32 -61 7 hbm1201machine:foundry_tank[facing=south]" >/dev/null
rcon "setblock 32 -62 8 hbm1201machine:foundry_basin[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 30 -62 8 {behavior:{inventory:{Size:2,Items:[{Slot:0b,id:"hbm1201resource:mold_ingots",Count:1b}]}}}' >/dev/null
rcon 'data merge block 32 -62 8 {behavior:{inventory:{Size:2,Items:[{Slot:0b,id:"hbm1201resource:mold_ingots",Count:1b}]}}}' >/dev/null
rcon 'data merge block 32 -61 8 {behavior:{filter:"hbm1201resource:steel"}}' >/dev/null
rcon 'data merge block 30 -61 7 {behavior:{amount:648,type:"hbm1201resource:iron"}}' >/dev/null
rcon 'data merge block 32 -61 7 {behavior:{amount:648,type:"hbm1201resource:iron"}}' >/dev/null
# F3: shovel scoops a casting block's buffer.
rcon "setblock 36 -62 8 hbm1201machine:foundry_basin[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 36 -62 8 {behavior:{amount:648,type:"hbm1201resource:iron",inventory:{Size:2,Items:[{Slot:0b,id:"hbm1201resource:mold_ingots",Count:1b}]}}}' >/dev/null
# F4: crucible parts (3x3 + rim) and waste pouring toward the BACK of the FACING.
rcon "setblock 54 -60 4 hbm1201machine:machine_crucible[facing=south]" >/dev/null
rcon "setblock 54 -61 6 hbm1201machine:foundry_basin[facing=south]" >/dev/null
rcon "setblock 54 -61 2 hbm1201machine:foundry_basin[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 54 -61 6 {behavior:{inventory:{Size:2,Items:[{Slot:0b,id:"hbm1201resource:mold_ingots",Count:1b}]}}}' >/dev/null
rcon 'data merge block 54 -61 2 {behavior:{inventory:{Size:2,Items:[{Slot:0b,id:"hbm1201resource:mold_ingots",Count:1b}]}}}' >/dev/null
rcon 'data merge block 54 -60 4 {behavior:{wasteStack:{Count:1,S0:{Material:"hbm1201resource:iron",Amount:648}}}}' >/dev/null
# F9: gauge/preview data source (same snapshot the menu packet sends).
rcon "setblock 90 -60 4 hbm1201machine:machine_crucible[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 90 -60 4 {behavior:{recipeStack:{Count:1,S0:{Amount:648,Material:"hbm1201resource:steel"}}}}' >/dev/null
# F9b: basin at the SAME level (low ray starts inside it; spout fallback must engage).
rcon "setblock 94 -60 4 hbm1201machine:machine_crucible[facing=south]" >/dev/null
rcon "setblock 94 -60 6 hbm1201machine:foundry_basin[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 94 -60 6 {behavior:{inventory:{Size:2,Items:[{Slot:0b,id:"hbm1201resource:mold_ingots",Count:1b}]}}}' >/dev/null
rcon 'data merge block 94 -60 4 {behavior:{recipeStack:{Count:1,S0:{Amount:648,Material:"hbm1201resource:iron"}}}}' >/dev/null
# F10 audit: shovel scoops a channel buffer (old block right-click).
rcon "setblock 98 -60 4 hbm1201machine:foundry_channel[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 98 -60 4 {behavior:{amount:144,type:"hbm1201resource:iron"}}' >/dev/null
sleep 14

slag_channel=$(get "data get block 24 -60 3 behavior" | tee -a "$RCON_OUT")
slag_target=$(get "execute if block 24 -61 4 minecraft:air" | tee -a "$RCON_OUT")
chan_a=$(get "execute if block 30 -60 4 hbm1201machine:foundry_channel[north=true,east=true,south=true,west=false]" | tee -a "$RCON_OUT")
chan_b=$(get "execute if block 31 -60 4 hbm1201machine:foundry_channel[north=false,east=false,south=false,west=true]" | tee -a "$RCON_OUT")
chan_rot=$(get "execute if block 34 -60 4 hbm1201machine:foundry_channel[facing=west,north=true,east=false,south=false,west=false]" | tee -a "$RCON_OUT")
chan_rot_b=$(get "execute if block 35 -60 4 hbm1201machine:foundry_channel[north=false,east=false,south=false,west=true]" | tee -a "$RCON_OUT")
rcon "setblock 31 -60 4 minecraft:air" >/dev/null
sleep 2
chan_a_after=$(get "execute if block 30 -60 4 hbm1201machine:foundry_channel[north=true,east=false,south=true,west=false]" | tee -a "$RCON_OUT")
shape_crucible=$(get "hbm machine shape 4 -60 4" | tee -a "$RCON_OUT")
shape_outlet=$(get "hbm machine shape 20 -61 4" | tee -a "$RCON_OUT")
shape_channel=$(get "hbm machine shape 40 -60 10" | tee -a "$RCON_OUT")
catalog=$(get "hbm machine catalog 4 -60 4" | tee -a "$RCON_OUT")
alloy=$(get "data get block 50 -60 4 behavior.recipeStack" | tee -a "$RCON_OUT")
basin_cast=$(get "data get block 70 -61 6 behavior.inventory" | tee -a "$RCON_OUT")
gui_probe=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")
select_out=$(get "hbm machine select 4 -60 4 hbm1201machine:crucible/steel" | tee -a "$RCON_OUT")
catalog_lock=$(get "hbm machine catalog 4 -60 4" | tee -a "$RCON_OUT")
select_auto=$(get "hbm machine selectauto 4 -60 4" | tee -a "$RCON_OUT")
catalog_auto=$(get "hbm machine catalog 4 -60 4" | tee -a "$RCON_OUT")
tank_outlet_inv=$(get "data get block 30 -62 8 behavior.inventory" | tee -a "$RCON_OUT")
filter_inv=$(get "data get block 32 -62 8 behavior.inventory" | tee -a "$RCON_OUT")
rcon 'data merge block 32 -61 8 {behavior:{filter:"hbm1201resource:iron"}}' >/dev/null
sleep 12
filter_inv2=$(get "data get block 32 -62 8 behavior.inventory" | tee -a "$RCON_OUT")
filter_state=$(get "data get block 32 -61 8 behavior" | tee -a "$RCON_OUT")
filter_tank=$(get "data get block 32 -61 7 behavior" | tee -a "$RCON_OUT")
filter_basin=$(get "data get block 32 -62 8 behavior" | tee -a "$RCON_OUT")
shovel_use=$(get "hbm machine use 36 -62 8 minecraft:iron_shovel" | tee -a "$RCON_OUT")
gauge_probe=$(get "hbm machine probe 90 -60 4" | tee -a "$RCON_OUT")
same_level_basin=$(get "data get block 94 -60 6 behavior.inventory" | tee -a "$RCON_OUT")
channel_shovel_use=$(get "hbm machine use 98 -60 4 minecraft:iron_shovel" | tee -a "$RCON_OUT")
channel_shovel_amount=$(get "data get block 98 -60 4 behavior.amount" | tee -a "$RCON_OUT")
shovel_amount=$(get "data get block 36 -62 8 behavior" | tee -a "$RCON_OUT")
waste_back=$(get "data get block 54 -61 2 behavior.inventory" | tee -a "$RCON_OUT")
waste_front=$(get "data get block 54 -61 6 behavior.inventory" | tee -a "$RCON_OUT")
part_rim=$(get "execute if block 3 -59 3 hbm1201machine:machine_part_machine_crucible" | tee -a "$RCON_OUT")
part_base=$(get "execute if block 3 -60 3 hbm1201machine:machine_part_machine_crucible" | tee -a "$RCON_OUT")

fail=0
if echo "$crucible" | grep -q 'wasteStack: {Count: [1-9]'; then echo "  PASS crucible melted iron into waste stack"; else echo "  FAIL crucible: $crucible"; fail=$((fail+1)); fi
if echo "$crucible_heat" | grep -q '100000'; then echo "  FAIL heat not consumed: $crucible_heat"; fail=$((fail+1)); else echo "  PASS crucible consumed heat"; fi
if echo "$tank" | grep -Eq ': [1-9][0-9]*$'; then echo "  PASS crucible poured through the channel into the tank"; else echo "  FAIL tank empty: $tank"; fail=$((fail+1)); fi
if echo "$caster" | grep -q 'ingot'; then echo "  PASS strand caster cast iron ingots"; else echo "  FAIL caster: $caster"; fail=$((fail+1)); fi
if echo "$caster_steam" | grep -Eq ': [1-9][0-9]*$'; then echo "  PASS strand caster produced steam"; else echo "  FAIL no steam: $caster_steam"; fail=$((fail+1)); fi
if echo "$caster_overfill" | grep -Eq ': 720$' && echo "$caster_scrap" | grep -q 'Test passed'; then
  echo "  PASS strand caster clamped overfill and dropped scrap above"
else
  echo "  FAIL strand caster overfill: $caster_overfill / $caster_scrap"; fail=$((fail+1));
fi
if echo "$basin" | grep -q 'amount: 144'; then echo "  PASS outlet fed the basin"; else echo "  FAIL basin: $basin"; fail=$((fail+1)); fi
if echo "$slag_block" | grep -q 'Test passed'; then echo "  PASS slag tap created a slag pool"; else echo "  FAIL slag block: $slag_block"; fail=$((fail+1)); fi
if echo "$slag_amount" | grep -Eq ': [1-9][0-9]*$'; then echo "  PASS slag pool holds material"; else echo "  FAIL slag amount: $slag_amount"; fail=$((fail+1)); fi
if echo "$chan_a" | grep -q 'Test passed'; then echo "  PASS channel connections (channel+mold+outlet, wrong-facing outlet ignored)"; else echo "  FAIL channel A state: $chan_a"; fail=$((fail+1)); fi
if echo "$chan_b" | grep -q 'Test passed'; then echo "  PASS neighbour channel mirrored the connection"; else echo "  FAIL channel B state: $chan_b"; fail=$((fail+1)); fi
if echo "$chan_rot" | grep -q 'Test passed'; then echo "  PASS rotated channel maps local north to world east"; else echo "  FAIL rotated channel state: $chan_rot"; fail=$((fail+1)); fi
if echo "$chan_rot_b" | grep -q 'Test passed'; then echo "  PASS rotated channel neighbour sees world west"; else echo "  FAIL rotated neighbour state: $chan_rot_b"; fail=$((fail+1)); fi
if echo "$chan_a_after" | grep -q 'Test passed'; then echo "  PASS removed channel cleared its neighbour connection"; else echo "  FAIL channel A after removal: $chan_a_after"; fail=$((fail+1)); fi
if echo "$shape_crucible" | grep -q '\-1.000,0.000,-1.000\.\.2.000,0.500,2.000'; then
  echo "  PASS crucible collision covers the full 3x3 base"
else
  echo "  FAIL crucible collision: $shape_crucible"; fail=$((fail+1));
fi
if echo "$shape_outlet" | grep -q '0.313,0.000,0.625\.\.0.688,0.500,1.000'; then
  echo "  PASS foundry outlet collision is the 0.375x0.5 chute (not a full cube)"
else
  echo "  FAIL outlet collision: $shape_outlet"; fail=$((fail+1));
fi
if echo "$shape_channel" | grep -q '0.313,0.000,0.313\.\.0.688,0.500,0.688'; then
  echo "  PASS isolated channel collision is the 0.5-high square"
else
  echo "  FAIL channel collision: $shape_channel"; fail=$((fail+1));
fi
if echo "$catalog" | grep -q 'choices=14' && echo "$catalog" | grep -q 'mode=FIRST_MATCH'; then
  echo "  PASS crucible recipe catalog builds (14 alloy recipes, auto selection)"
else
  echo "  FAIL crucible catalog: $catalog"; fail=$((fail+1));
fi
if echo "$gui_probe" | grep -q 'CrucibleMenu'; then
  echo "  PASS crucible menu builds with the new catalog wiring"
else
  echo "  FAIL crucible menu probe: $gui_probe"; fail=$((fail+1));
fi
if echo "$select_out" | grep -q 'accepted=true' \
   && echo "$catalog_lock" | grep -q 'mode=LOCKED' \
   && echo "$catalog_lock" | grep -q 'selected=hbm1201machine:crucible/steel'; then
  echo "  PASS crucible selection locks a recipe by id"
else
  echo "  FAIL crucible select: $select_out / $catalog_lock"; fail=$((fail+1));
fi
if echo "$select_auto" | grep -q 'mode=FIRST_MATCH' \
   && echo "$catalog_auto" | grep -q 'mode=FIRST_MATCH'; then
  echo "  PASS crucible Auto clears the alloy recipe"
else
  echo "  FAIL crucible selectauto: $select_auto / $catalog_auto"; fail=$((fail+1));
fi
if echo "$alloy" | grep -q 'hbm1201resource:steel'; then
  echo "  PASS steel alloy recipe converted iron+carbon into steel"
else
  echo "  FAIL steel alloy: $alloy"; fail=$((fail+1));
fi
if echo "$use_basin" | grep -q 'result=CONSUME' \
   && echo "$use_basin" | grep -q 'hbm1201resource:mold_ingots' \
   && echo "$basin_mold" | grep -q 'hbm1201resource:mold_ingots'; then
  echo "  PASS basin accepts a large mold through the use path"
else
  echo "  FAIL basin mold insert: $use_basin / $basin_mold"; fail=$((fail+1));
fi
if echo "$use_bad" | grep -q 'result=CONSUME' && echo "$use_bad" | grep -q 'inv=empty'; then
  echo "  PASS basin rejects a small mold with feedback (no insert)"
else
  echo "  FAIL basin wrong-size mold: $use_bad"; fail=$((fail+1));
fi
if echo "$basin_cast" | grep -q 'plate_cast_steel' && echo "$basin_cast" | grep -q 'Count: 3'; then
  echo "  PASS crucible poured into the basin and it cast 3 steel cast plates"
else
  echo "  FAIL basin cast: $basin_cast"; fail=$((fail+1));
fi

if echo "$tank_outlet_inv" | grep -q 'minecraft:iron_ingot'; then
  echo "  PASS tank pushed through the outlet into the basin (core FoundryFlow)"
else
  echo "  FAIL tank->outlet->basin: $tank_outlet_inv"; fail=$((fail+1));
fi
if echo "$filter_inv" | grep -q 'minecraft:iron_ingot'; then
  echo "  FAIL outlet filter let a mismatching material through: $filter_inv"; fail=$((fail+1));
else
  echo "  PASS outlet filter blocked a mismatching material"
fi
if echo "$filter_inv2" | grep -q 'minecraft:iron_ingot'; then
  echo "  PASS outlet filter allowed the matching material"
else
  echo "  FAIL outlet filter blocked a matching material: $filter_inv2"; fail=$((fail+1));
fi
if echo "$channel_shovel_use" | grep -q "result=CONSUME" && echo "$channel_shovel_amount" | grep -Eq ": 0$"; then
  echo "  PASS shovel scooped a channel buffer into scrap"
else
  echo "  FAIL channel shovel: $channel_shovel_use / $channel_shovel_amount"; fail=$((fail+1));
fi
if echo "$same_level_basin" | grep -q "minecraft:iron_ingot"; then
  echo "  PASS same-level basin received the pour (spout fallback)"
else
  echo "  FAIL same-level basin: $same_level_basin"; fail=$((fail+1));
fi
if echo "$gauge_probe" | grep -qF '[648q hbm1201resource:steel]' \
   && echo "$gauge_probe" | grep -qF 'craftable=[]'; then
  echo "  PASS gauge contents snapshot (648 steel, no craftable recipe)"
else
  echo "  FAIL gauge contents: $gauge_probe"; fail=$((fail+1));
fi
if echo "$shovel_use" | grep -q 'result=CONSUME' \
   && ! echo "$shovel_amount" | grep -q 'amount: [1-9]'; then
  echo "  PASS shovel scooped the casting buffer into scrap"
else
  echo "  FAIL shovel scoop: $shovel_use / $shovel_amount"; fail=$((fail+1));
fi
if echo "$part_rim" | grep -q 'Test passed' && echo "$part_base" | grep -q 'Test passed'; then
  echo "  PASS crucible parts placed (3x3 base + upper rim)"
else
  echo "  FAIL crucible parts: rim=$part_rim base=$part_base"; fail=$((fail+1));
fi
if echo "$waste_back" | grep -q 'minecraft:iron_ingot'; then
  echo "  PASS crucible waste poured toward the back of FACING"
else
  echo "  FAIL waste direction (back empty): $waste_back"; fail=$((fail+1));
fi
if echo "$waste_front" | grep -q 'minecraft:iron_ingot'; then
  echo "  FAIL waste poured toward FACING: $waste_front"; fail=$((fail+1));
else
  echo "  PASS waste did not pour toward FACING"
fi

echo "  debug slag_channel=$slag_channel"; echo "  debug slag_target=$slag_target"
echo "  debug shape_crucible=$shape_crucible"
echo "  debug shape_outlet=$shape_outlet"
echo "  debug shape_channel=$shape_channel"
echo "  debug catalog=$catalog"
echo "  debug gui_probe=$gui_probe"
echo "  debug alloy=$alloy"
echo "  debug use_basin=$use_basin"
echo "  debug use_bad=$use_bad"
echo "  debug basin_cast=$basin_cast"
echo "===== foundry smoke: $fail failure(s) ====="
exit $fail
