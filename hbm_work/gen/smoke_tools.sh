#!/usr/bin/env bash
# T1 tool-set recipes: all 20 shaped recipes resolve to the matching tool with count 1.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/t1"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/tools-$STAMP.log"
RCON_OUT="$LOG_DIR/tools-$STAMP.rcon.txt"
UNIVERSE="$RUN/tools-universe"
RCON_PORT="${RCON_PORT:-25662}"
RCON_PASS="${RCON_PASS:-hbmtools}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.tools-bak"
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
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe tools-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }

check_recipe() {
  local id="$1" item="$2" count="$3"
  local out
  out=$(get "hbm radar recipe $id" | tee -a "$RCON_OUT")
  check "recipe $id = $item x$count" "result=$item count=$count" "$out"
}

check_line() {
  local label="$1" pattern="$2" command="$3"
  local out
  out=$(get "$command" | tee -a "$RCON_OUT")
  check "$label" "$pattern" "$out"
}

# 5 materials x 4 tools, old ToolRecipes patterns.
for mat in steel titanium cmb desh schrabidium; do
  for tool in pickaxe axe shovel hoe; do
    check_recipe "hbm1201machine:tools_${mat}_${tool}" "hbm1201machine:${mat}_${tool}" 1
  done
done

# T2a: cobalt / decorated cobalt / starmetal (old ToolRecipes 173-182).
for mat in cobalt cobalt_decorated starmetal; do
  for tool in pickaxe axe shovel hoe; do
    check_recipe "hbm1201machine:tools_${mat}_${tool}" "hbm1201machine:${mat}_${tool}" 1
  done
done

# T2a ability presets: cobalt = none/recursion/silk/luck.
check_line "cobalt preset 1 = recursion" \
  "preset=1 area=RECURSION harvest=none silk=0 fortune=0" \
  "hbm radar tool preset hbm1201machine:cobalt_pickaxe 1"
check_line "cobalt preset 2 = silk" \
  "preset=2 area=none harvest=SILK silk=1 fortune=0" \
  "hbm radar tool preset hbm1201machine:cobalt_pickaxe 2"
check_line "cobalt preset 3 = fortune 1" \
  "preset=3 area=none harvest=LUCK silk=0 fortune=1" \
  "hbm radar tool preset hbm1201machine:cobalt_pickaxe 3"
check_line "starmetal preset 5 = fortune 5" \
  "preset=5 area=none harvest=LUCK silk=0 fortune=5" \
  "hbm radar tool preset hbm1201machine:starmetal_pickaxe 5"
check_line "cobalt right-click cycle x2" \
  "cycle count=2 preset=2 silk=1 fortune=0" \
  "hbm radar tool cycle hbm1201machine:cobalt_pickaxe 2"

# T2a area mining: recursion radius 4 breaks the 250 stone cells within Euclidean range
# inside a 7^3 cube; hammer range 2 breaks 5^3-1 regardless of the cube corners.
check_line "cobalt recursion radius 4" \
  "preset=1 half=3 broken=250 expected=342 durability=499" \
  "hbm radar tool area hbm1201machine:cobalt_pickaxe 1 3"
check_line "starmetal hammer range 2" \
  "preset=2 half=3 broken=124 expected=342 durability=2875" \
  "hbm radar tool area hbm1201machine:starmetal_pickaxe 2 3"

# T2a weapon modifiers: starmetal STUN 1 (3 s), cobalt axe BEHEADER.
check_line "starmetal stun" \
  "mode=stun heads=0 stunned=true duration=60" \
  "hbm radar tool hit hbm1201machine:starmetal_pickaxe stun"
check_line "cobalt axe beheader" \
  "mode=behead heads=1 stunned=false duration=0" \
  "hbm radar tool hit hbm1201machine:cobalt_axe behead"

# T2b: bismuth / molten / chlorophyte / mese (old special shaped recipes).
for mat in bismuth volcanic chlorophyte mese; do
  for tool in pickaxe axe; do
    check_recipe "hbm1201machine:tools_${mat}_${tool}" "hbm1201machine:${mat}_${tool}" 1
  done
done

check_line "volcanic preset 4 = smelter" \
  "preset=4 area=none harvest=SMELTER silk=0 fortune=0" \
  "hbm radar tool preset hbm1201machine:volcanic_pickaxe 4"
check_line "mese preset 7 = fortune 9" \
  "preset=7 area=none harvest=LUCK silk=0 fortune=9" \
  "hbm radar tool preset hbm1201machine:mese_pickaxe 7"
check_line "volcanic smelt iron ore" \
  "preset=4 removed=true ingots=1 raw=0" \
  "hbm radar tool smelt hbm1201machine:volcanic_pickaxe 4"
check_line "bismuth shredder iron block" \
  "preset=4 block=minecraft:iron_block removed=true drops=hbm1201resource:powder_iron=9" \
  "hbm radar tool convert hbm1201machine:bismuth_pickaxe 4 minecraft:iron_block"
check_line "chlorophyte centrifuge iron ore" \
  "preset=5 block=minecraft:iron_ore removed=true drops=hbm1201resource:powder_iron=3,minecraft:gravel=1" \
  "hbm radar tool convert hbm1201machine:chlorophyte_pickaxe 5 minecraft:iron_ore"
check_line "mese crystallizer iron ore" \
  "preset=5 block=minecraft:iron_ore removed=true drops=hbm1201resource:crystal_iron=1" \
  "hbm radar tool convert hbm1201machine:mese_pickaxe 5 minecraft:iron_ore"
check_line "mese hammer range 3" \
  "preset=2 half=4 broken=342 expected=728 durability=0" \
  "hbm radar tool area hbm1201machine:mese_pickaxe 2 4"
check_line "volcanic axe vampire" \
  "mode=vampire heads=0 stunned=false duration=0 fireTicks=200 health=13.0" \
  "hbm radar tool hit hbm1201machine:volcanic_axe vampire"
check_line "volcanic axe fire" \
  "mode=fire heads=0 stunned=false duration=0 fireTicks=200 health=20.0" \
  "hbm radar tool hit hbm1201machine:volcanic_axe fire"
check_line "mese phosphorus" \
  "mode=phosphorus heads=0 stunned=true duration=200 fireTicks=1200 health=20.0" \
  "hbm radar tool hit hbm1201machine:mese_pickaxe phosphorus"

# T2c: electric trio + dwarven pickaxe / centrifuge stick / smashing hammer.
for tool in elec_pickaxe elec_axe elec_shovel dwarven_pickaxe smashing_hammer; do
  check_recipe "hbm1201machine:tools_${tool}" "hbm1201machine:${tool}" 1
done

check_line "elec tool uncharged" \
  "power powered=true energy=50 canOperate=false" \
  "hbm radar tool power hbm1201machine:elec_pickaxe 50"
check_line "elec tool charged" \
  "power powered=true energy=500000 canOperate=true" \
  "hbm radar tool power hbm1201machine:elec_pickaxe 500000"
check_line "regular tool not powered" \
  "power powered=false energy=0 canOperate=true" \
  "hbm radar tool power hbm1201machine:cobalt_pickaxe 0"
check_line "elec recursion burns FE" \
  "preset=3 half=3 broken=334 expected=342 durability=0 energy=466500" \
  "hbm radar tool area hbm1201machine:elec_pickaxe 3 3"
check_line "dwarven hammer range 1" \
  "preset=1 half=2 broken=26 expected=124 durability=223 energy=0" \
  "hbm radar tool area hbm1201machine:dwarven_pickaxe 1 2"
check_line "centrifuge stick iron ore" \
  "preset=1 block=minecraft:iron_ore removed=true drops=hbm1201resource:powder_iron=3,minecraft:gravel=1" \
  "hbm radar tool convert hbm1201machine:centri_stick 1 minecraft:iron_ore"
check_line "smashing hammer iron block" \
  "preset=1 block=minecraft:iron_block removed=true drops=hbm1201resource:powder_iron=9" \
  "hbm radar tool convert hbm1201machine:smashing_hammer 1 minecraft:iron_block"

# T2d: the fueled chainsaw closes the old tool line.
check_recipe "hbm1201machine:tools_chainsaw" "hbm1201machine:chainsaw" 1
check_line "chainsaw empty tank" \
  "fuel fueled=true fuel=0 canOperate=false" \
  "hbm radar tool fuel hbm1201machine:chainsaw 0"
check_line "chainsaw full tank" \
  "fuel fueled=true fuel=5000 canOperate=true" \
  "hbm radar tool fuel hbm1201machine:chainsaw 5000"
check_line "chainsaw recursion burns fuel" \
  "preset=1 half=3 broken=334 expected=342 durability=0 energy=0 fuel=4665" \
  "hbm radar tool area hbm1201machine:chainsaw 1 3 minecraft:oak_planks"
check_line "chainsaw beheader" \
  "mode=behead heads=1" \
  "hbm radar tool hit hbm1201machine:chainsaw behead"

echo "===== tools smoke: $fail failure(s) ====="
exit $([ "$fail" -eq 0 ] && echo 0 || echo 1)
