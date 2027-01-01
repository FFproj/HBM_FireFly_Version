#!/usr/bin/env bash
# Radar batch smoke (CMD-298): machine_radar / machine_radar_large / radar_screen.
#   A: radar above the altitude gate burns 500 FE/t and reports its range
#   B: radar below the altitude gate (Y < 55) does not draw power
#   C: redstone output — near target = 15, distant target = 1..14 (proximity mode)
#   D: large radar keeps the old 3000-block range
#   E: radar pushes its target list to a radar screen within link range
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/radar-$STAMP.log"
RCON_OUT="$LOG_DIR/radar-$STAMP.rcon.txt"
UNIVERSE="$RUN/radar-universe"
RCON_PORT="${RCON_PORT:-25625}"
RCON_PASS="${RCON_PASS:-hbmradar}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.radar-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe radar-universe --world smoke" ) > "$LOG" 2>&1 &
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

# A: above altitude (Y=60). B: below altitude (Y=40). C: far-target redstone. D: large radar.
rcon "setblock 8 60 8 hbm1201machine:machine_radar[facing=south]" >/dev/null
rcon "setblock 16 40 8 hbm1201machine:machine_radar[facing=south]" >/dev/null
rcon "setblock 44 60 8 hbm1201machine:machine_radar[facing=south]" >/dev/null
rcon "setblock 40 60 40 hbm1201machine:machine_radar_large[facing=south]" >/dev/null
# E: explicit slot-8 radar_linker (proximity screen linking was removed with CMD-336).
rcon "setblock 12 60 8 hbm1201machine:radar_screen[facing=south]" >/dev/null
rcon "hbm radar linker 8 60 8 8 12 60 8" >/dev/null
sleep 1
rcon 'data merge block 8 60 8 {energy:50000}' >/dev/null
rcon 'data merge block 16 40 8 {energy:50000}' >/dev/null
rcon 'data merge block 44 60 8 {energy:50000}' >/dev/null
rcon 'data merge block 40 60 40 {energy:50000}' >/dev/null
# Let the radar tick, spend power and push to the screen.
sleep 3

probe_a=$(get "hbm radar probe 8 60 8" | tee -a "$RCON_OUT")
probe_b=$(get "hbm radar probe 16 40 8" | tee -a "$RCON_OUT")
near=$(get "hbm radar target 8 60 8 9 8" | tee -a "$RCON_OUT")
far=$(get "hbm radar target 44 60 8 900 8" | tee -a "$RCON_OUT")
probe_large=$(get "hbm radar probe 40 60 40" | tee -a "$RCON_OUT")
energy_a=$(get "data get block 8 60 8 energy" | tee -a "$RCON_OUT")
energy_b=$(get "data get block 16 40 8 energy" | tee -a "$RCON_OUT")
screen=$(get "data get block 12 60 8 behavior" | tee -a "$RCON_OUT")

energy_a_value=$(echo "$energy_a" | grep -oE '[0-9]+L?$' | tr -d 'L')
energy_b_value=$(echo "$energy_b" | grep -oE '[0-9]+L?$' | tr -d 'L')

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }

check "radar above altitude is powered (range 1000)" 'powered=true range=1000' "$probe_a"
check "radar below altitude is not powered" 'powered=false' "$probe_b"
check "near target drives redstone 15" 'redstone=15$' "$near"
check "distant target drives reduced redstone" 'redstone=(1[0-4]|[1-9])$' "$far"
check "large radar keeps range 3000" 'range=3000' "$probe_large"
if [ -n "$energy_a_value" ] && [ "$energy_a_value" -lt 50000 ]; then
  echo "  PASS radar consumed power ($energy_a_value < 50000)"
else
  echo "  FAIL radar did not consume power: $energy_a"; fail=$((fail+1))
fi
if [ "$energy_b_value" = "50000" ]; then
  echo "  PASS below-altitude radar did not consume power"
else
  echo "  FAIL below-altitude radar consumed power: $energy_b"; fail=$((fail+1))
fi
check "screen linked to the radar" 'linked: ?1b' "$screen"
check "screen kept the radar range" 'range: ?1000' "$screen"

# ---------------------------------------------------------------------------
# Missile-line checks (analysis 720 batch): missiles are radar blips, stealth is
# invisible, smart mode drops ascending redstone, launch-table command and ABM lock.
# Radar M at 24 60 8 starts with no debug targets, so its redstone is missile-only.
# ---------------------------------------------------------------------------
rcon "setblock 24 60 8 hbm1201machine:machine_radar[facing=south]" >/dev/null
rcon 'data merge block 24 60 8 {energy:100000}' >/dev/null
sleep 2

missile_blip=$(get 'hbm radar spawnblip 24 60 8 "hbm1201machine:missile_generic"' | tee -a "$RCON_OUT")
sleep 2
missile_entries=$(get "hbm radar entries 24 60 8" | tee -a "$RCON_OUT")
missile_probe=$(get "hbm radar probe 24 60 8" | tee -a "$RCON_OUT")
check "missile becomes a tier-1 blip" 'entries=1 .*lvl=1,rs=0' "$missile_entries"
check "smart mode suppresses ascending-missile redstone" 'redstone=0 jammed' "$missile_probe"

rcon 'data merge block 24 60 8 {behavior:{smartMode:0b,redMode:0b}}' >/dev/null
sleep 2
smart_off=$(get "hbm radar probe 24 60 8" | tee -a "$RCON_OUT")
check "smart off restores tier-mode redstone 2" 'redstone=2 jammed' "$smart_off"
rcon 'data merge block 24 60 8 {behavior:{smartMode:1b,redMode:1b}}' >/dev/null

rcon "kill @e[type=hbm1201machine:missile_prebuilt]" >/dev/null
rcon 'data merge block 24 60 8 {energy:100000}' >/dev/null
sleep 2
rcon 'hbm radar spawnblip 24 60 8 "hbm1201machine:missile_stealth"' >/dev/null
sleep 2
stealth_entries=$(get "hbm radar entries 24 60 8" | tee -a "$RCON_OUT")
check "stealth missile is invisible to radar" 'entries=0' "$stealth_entries"

rcon "kill @e[type=hbm1201machine:missile_prebuilt]" >/dev/null
rcon 'data merge block 24 60 8 {energy:100000}' >/dev/null
sleep 2
rcon 'hbm radar spawnblip 24 60 8 "hbm1201machine:missile_anti_ballistic"' >/dev/null
sleep 2
abm_entries=$(get "hbm radar entries 24 60 8" | tee -a "$RCON_OUT")
check "ABM is a level-10 blip with no redstone" 'entries=1 .*lvl=10,rs=0' "$abm_entries"
rcon 'data merge block 24 60 8 {behavior:{scanMissiles:0b}}' >/dev/null
sleep 2
filtered=$(get "hbm radar entries 24 60 8" | tee -a "$RCON_OUT")
check "missile filter hides the ABM" 'entries=0' "$filtered"
rcon 'data merge block 24 60 8 {behavior:{scanMissiles:1b}}' >/dev/null

# Launch table: auto push must be inert, manual command fires exactly once.
rcon "kill @e[type=hbm1201machine:missile_prebuilt]" >/dev/null
rcon "setblock 8 60 24 hbm1201machine:launch_table[facing=south]" >/dev/null
rcon 'data merge block 8 60 24 {energy:100000}' >/dev/null
rcon 'data merge block 8 60 24 {inventory:{Size:8,Items:[{Slot:0b,id:"hbm1201machine:missile_test",Count:1b}]}}' >/dev/null
rcon "hbm radar linker 24 60 8 0 8 60 24" >/dev/null
rcon 'data merge block 24 60 8 {energy:100000}' >/dev/null
rcon 'hbm radar spawnblip 24 60 8 "hbm1201machine:missile_generic"' >/dev/null
sleep 3
table_inv=$(get "data get block 8 60 24 inventory" | tee -a "$RCON_OUT")
check "automatic radar push does not fire the launch table" 'missile_test' "$table_inv"
manual=$(get "hbm radar command 24 60 8 0" | tee -a "$RCON_OUT")
check "manual radar command fires the launch table" 'fired=true' "$manual"
launched=$(get "execute if entity @e[type=hbm1201machine:missile_prebuilt,nbt={targetX:40,targetZ:32}]" | tee -a "$RCON_OUT")
check "commanded missile targets the blip column" 'Test passed' "$launched"

# Deck-cell link: a non-core launch-table cell must forward radar commands to the mast.
rcon "kill @e[type=hbm1201machine:missile_prebuilt]" >/dev/null
rcon 'data merge block 8 60 24 {energy:100000,inventory:{Size:8,Items:[{Slot:0b,id:"hbm1201machine:missile_test",Count:1b}]}}' >/dev/null
rcon 'data merge block 24 60 8 {energy:100000}' >/dev/null
rcon "hbm radar linker 24 60 8 1 7 60 24" >/dev/null
rcon 'hbm radar spawnblip 24 60 8 "hbm1201machine:missile_generic"' >/dev/null
sleep 3
deck_fire=$(get "hbm radar command 24 60 8 1" | tee -a "$RCON_OUT")
check "manual command through a deck cell" 'fired=true' "$deck_fire"

# ABM radar lock: command an ABM at a live blip and check its tracking id.
rcon "kill @e[type=hbm1201machine:missile_prebuilt]" >/dev/null
rcon 'data merge block 8 60 24 {energy:100000}' >/dev/null
rcon 'data merge block 8 60 24 {inventory:{Size:8,Items:[{Slot:0b,id:"hbm1201machine:missile_anti_ballistic",Count:1b}]}}' >/dev/null
rcon 'data merge block 24 60 8 {energy:100000}' >/dev/null
abm_blip=$(get 'hbm radar spawnblip 24 60 8 "hbm1201machine:missile_generic"' | tee -a "$RCON_OUT")
blip_id=$(echo "$abm_blip" | grep -oE 'id=[0-9]+' | head -1 | cut -d= -f2)
sleep 1
get "hbm radar command 24 60 8 0" >/dev/null
sleep 1
abm_probe=$(get "hbm radar abmprobe 24 60 8" | tee -a "$RCON_OUT")
if [ -n "$blip_id" ]; then
  check "radar-commanded ABM locks the clicked blip" "tracking=$blip_id" "$abm_probe"
else
  echo "  FAIL could not read spawned blip id: $abm_blip"; fail=$((fail+1))
fi

echo "===== radar smoke: $fail failure(s) ====="
exit $fail
