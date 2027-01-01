#!/usr/bin/env bash
# Core api.hazard + nuclear hazard table:
#   - server boots with the hazard sink/table installed at common setup;
#   - tag-driven levels match the old constants (uranium shapes, coal dust, TNT);
#   - the old uranium-ore blacklist still yields no radiation;
#   - hazmat attenuation uses 10^-resistance.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/hazard-$STAMP.log"
RCON_OUT="$LOG_DIR/hazard-$STAMP.rcon.txt"
UNIVERSE="$RUN/hazard-universe"
RCON_PORT="${RCON_PORT:-25626}"
RCON_PASS="${RCON_PASS:-hbmhazard}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.hazard-bak"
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
get() { timeout 40 node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe hazard-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -30 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -30 "$LOG"; exit 1; }
sleep 3

FAIL=0
OUT="$(get "hbm hazard debug selftest" | tee -a "$RCON_OUT")"
echo "$OUT" | sed 's/^/  /'
if echo "$OUT" | grep -q '\[hazard\] PASS checks='; then
  echo "  PASS hazard: table + hazmat selftest"
else
  echo "  FAIL hazard: selftest"; FAIL=$((FAIL+1))
fi

RAD="$(get "hbm radiation debug selftest" | tee -a "$RCON_OUT")"
echo "$RAD" | sed 's/^/  /'
if echo "$RAD" | grep -q '\[radiation\] PASS checks='; then
  echo "  PASS radiation: sickness stage thresholds"
else
  echo "  FAIL radiation: selftest"; FAIL=$((FAIL+1))
fi

POL="$(get "hbm pollution debug selftest" | tee -a "$RCON_OUT")"
echo "$POL" | sed 's/^/  /'
if echo "$POL" | grep -q '\[pollution\] PASS checks='; then
  echo "  PASS pollution: grid set/get/cap/clear + destruction sample"
else
  echo "  FAIL pollution: selftest"; FAIL=$((FAIL+1))
fi

CELL="$(get "hbm pollution cell 5 100 5" | tee -a "$RCON_OUT")"
echo "$CELL" | sed 's/^/  /'
if echo "$CELL" | grep -q '\[pollution\] cell=(0, 0) blocks=\[0\.\.63, 0\.\.63\]'; then
  echo "  PASS pollution: cell command reports the 64x64 unit"
else
  echo "  FAIL pollution: cell command"; FAIL=$((FAIL+1))
fi

# The RBMK meltdown selftest queries debris entities at x/z 2070. On a player-less dedicated
# server that chunk is not entity-ticking, so its entity section can stay inaccessible and the
# query intermittently returns 0. Force-load the chunk so the check is deterministic.
get "forceload add 2064 2064 2079 2079" >/dev/null

EXP="$(get "hbm explosion debug test" | tee -a "$RCON_OUT")"
echo "$EXP" | sed 's/^/  /'
if echo "$EXP" | grep -q '\[explosion\] PASS checks='; then
  echo "  PASS explosion: spec defaults + crater + fallout"
else
  echo "  FAIL explosion: selftest"; FAIL=$((FAIL+1))
fi

# Scheduled nuke (2026-11-14): nuclear blasts are paced over ticks and always use the
# ExplosionBalefire column/ring engine (2026-11-17). Radius 32 in the flat smoke world must still
# carve the ground column, answer RCON while it runs (no tick freeze) and deposit fallout.
# Use (32,32), away from the selftest platforms at (0,280)/(0,300): the column engine starts at
# the heightmap top, so a blast below an artificial platform would dig the platform instead.
GROUND="$(get 'execute unless block 32 -61 32 minecraft:air')"
# Ore inside the crater: the old engine digs through mod ores (no resistance budget).
get "setblock 34 -61 32 hbm1201resource:ore_uranium" >/dev/null
get "hbm explosion debug nuke 32 -59 32 32" >/dev/null
QUEUED="$(get "hbm explosion debug pending" | tee -a "$RCON_OUT")"
NUKED=0
for _ in $(seq 1 45); do
  PEND="$(get "hbm explosion debug pending")"
  if echo "$PEND" | grep -q 'pending=0'; then NUKED=1; break; fi
  sleep 2
done
CRATER="$(get 'execute if block 32 -61 32 minecraft:air' | tee -a "$RCON_OUT")"
ORE="$(get 'execute if block 34 -61 32 minecraft:air' | tee -a "$RCON_OUT")"
RAD_AT="$(get "hbm radiation debug at 32 -60 32" | tee -a "$RCON_OUT")"
RAD_VAL="$(echo "$RAD_AT" | sed -n 's/.*= \([0-9.]*\) RAD.*/\1/p' | head -1)"
# With the old 50 ms/tick budget a radius-32 blast can finish inside the scheduling tick, so
# pending is not required to be non-zero here; Q1 covers the queued case at a larger radius.
if echo "$GROUND" | grep -q 'Test passed' \
   && [ "$NUKED" -eq 1 ] \
   && echo "$CRATER" | grep -q 'Test passed' \
   && echo "$ORE" | grep -q 'Test passed'; then
  # Old MK5 wrote no chunk radiation; the field is 0 unless nuke.chunkFallout is enabled.
  echo "  PASS explosion: scheduled nuke carved the crater and the ore (field=${RAD_VAL:-0}, queued=$QUEUED)"
else
  echo "  FAIL explosion: scheduled nuke (ground=$GROUND queued=$QUEUED nuked=$NUKED crater=$CRATER ore=$ORE rad=${RAD_VAL:-none})"
  FAIL=$((FAIL+1))
fi

# Old EntityFalloutRain: spawned after the crater finishes, walks chunks and leaves ash layers.
# Query right away (it may take a few seconds to finish its chunk list).
FALLOUT=""
for _ in $(seq 1 10); do
  FALLOUT="$(get 'execute if entity @e[type=hbm1201nuclear:fallout_rain]' 2>&1)"
  if echo "$FALLOUT" | grep -q 'count: [1-9]'; then break; fi
  sleep 1
done
if echo "$FALLOUT" | grep -q 'count: [1-9]'; then
  echo "  PASS explosion: fallout rain entity spawned ($FALLOUT)"
else
  echo "  FAIL explosion: no fallout rain entity ($FALLOUT)"
  FAIL=$((FAIL+1))
fi

# Little Boy (2026-11-14): five exact components + a redstone pulse. A bomb without components
# must stay armed-off; with all five it disappears and queues a scheduled nuke (cleared at once so
# the 120 radius blast does not carve the rest of the smoke world).
get "setblock 60 -60 4 hbm1201nuclear:nuke_boy" >/dev/null
get "setblock 61 -60 4 minecraft:redstone_block" >/dev/null
NOTREADY="$(get 'execute if block 60 -60 4 hbm1201nuclear:nuke_boy')"
get "setblock 61 -60 4 air" >/dev/null

get "setblock 64 -60 4 hbm1201nuclear:nuke_boy" >/dev/null
get 'data merge block 64 -60 4 {Items:[{Slot:0b,id:"hbm1201nuclear:boy_shielding",Count:1b},{Slot:1b,id:"hbm1201nuclear:boy_target",Count:1b},{Slot:2b,id:"hbm1201nuclear:boy_bullet",Count:1b},{Slot:3b,id:"hbm1201nuclear:boy_propellant",Count:1b},{Slot:4b,id:"hbm1201nuclear:boy_igniter",Count:1b}]}' >/dev/null
get "setblock 65 -60 4 minecraft:redstone_block" >/dev/null
READY="$(get 'execute if block 64 -60 4 minecraft:air')"
BLAST="$(get "hbm explosion debug pending" | tee -a "$RCON_OUT")"
get "hbm explosion debug clear" >/dev/null
if echo "$NOTREADY" | grep -q 'Test passed' \
   && echo "$READY" | grep -q 'Test passed' \
   && echo "$BLAST" | grep -q 'pending=[1-9]'; then
  echo "  PASS explosion: little boy arms with five components and detonates"
else
  echo "  FAIL explosion: little boy (notready=$NOTREADY ready=$READY pending=$BLAST)"
  FAIL=$((FAIL+1))
fi

# Old BlockHazard source: a material block emits item-radiation * 0.1 into its chunk every 20t.
get "setblock 96 200 96 hbm1201resource:block_uranium" >/dev/null
sleep 3
SRC="$(get "hbm radiation debug at 96 200 96" | tee -a "$RCON_OUT")"
echo "$SRC" | sed 's/^/  /'
SRC_VAL="$(echo "$SRC" | sed -n 's/.*= \([0-9.]*\) RAD.*/\1/p' | head -1)"
if [ -n "$SRC_VAL" ] && awk -v v="$SRC_VAL" 'BEGIN{exit !(v > 0.05)}'; then
  echo "  PASS radiation: uranium block contaminates its chunk ($SRC_VAL RAD/s)"
else
  echo "  FAIL radiation: uranium block source (${SRC_VAL:-none})"; FAIL=$((FAIL+1))
fi
get "setblock 96 200 96 air" >/dev/null

# The explosion selftests now write their initial field at detonation. Clear the world field
# first so the radiation checks below start from a known state (the scheduled-nuke test used to
# leave contamination in chunk 6,6 and kill the radbuf sheep before the data get).
get "hbm radiation field clear" >/dev/null

# radBuf (2026-11-13 geiger fix): a mob inside a hot chunk must publish the last second's raw
# exposure in its ForgeData, the value the geiger counter / dosimeter / HUD read. Sheep are used
# because cows now transform into (immune) mushroom cows at 50 rads, which would drop the tag.
# Keep this far from every explosion selftest position (0..600): the new detonation-time field
# diffuses across chunk borders and would otherwise add to the 200 RAD/s test field.
get "forceload add 800 800" >/dev/null
get 'summon minecraft:sheep 800 200 800 {Tags:["radbuf"],NoAI:1b,PersistenceRequired:1b}' >/dev/null
get "hbm radiation debug field 50 50 200" >/dev/null
sleep 3
BUF="$(get 'data get entity @e[tag=radbuf,limit=1]' | tee -a "$RCON_OUT")"
BUF_VAL="$(echo "$BUF" | sed -n 's/.*hbm1201nuclear_rad_buf: \([0-9.]*\)f.*/\1/p' | head -1)"
if [ -n "$BUF_VAL" ] && awk -v v="$BUF_VAL" 'BEGIN{exit !(v > 0.5)}'; then
  echo "  PASS radiation: environmental buffer published ($BUF_VAL RAD/s)"
else
  echo "  FAIL radiation: environmental buffer (${BUF_VAL:-none})"; FAIL=$((FAIL+1))
fi
get 'kill @e[tag=radbuf]' >/dev/null

# Stack scaling (分析/376 P1-2): old HazardTypeRadiation multiplied the level by stack size.
# A sheep holding 64 uranium ingots must report far more than one holding a single ingot. The old
# field is zeroed first so both see the same (mostly empty) chunk. Sheep, not cows: at 50 rads a
# cow turns into an immune mushroom cow and stops accumulating.
get "hbm radiation debug field 50 50 0" >/dev/null
get 'summon minecraft:sheep 800 200 800 {NoAI:1b,PersistenceRequired:1b,Tags:["radstack64"],HandItems:[{id:"hbm1201resource:ingot_uranium",Count:64b},{}]}' >/dev/null
get 'summon minecraft:sheep 803 200 803 {NoAI:1b,PersistenceRequired:1b,Tags:["radstack1"],HandItems:[{id:"hbm1201resource:ingot_uranium",Count:1b},{}]}' >/dev/null
sleep 3
S64="$(get 'data get entity @e[tag=radstack64,limit=1]' | tee -a "$RCON_OUT")"
S1="$(get 'data get entity @e[tag=radstack1,limit=1]' | tee -a "$RCON_OUT")"
S64_VAL="$(echo "$S64" | sed -n 's/.*hbm1201nuclear_rad_buf: \([0-9.]*\)f.*/\1/p' | head -1)"
S1_VAL="$(echo "$S1" | sed -n 's/.*hbm1201nuclear_rad_buf: \([0-9.]*\)f.*/\1/p' | head -1)"
if [ -n "$S64_VAL" ] && [ -n "$S1_VAL" ] \
    && awk -v a="$S64_VAL" -v b="$S1_VAL" 'BEGIN{exit !(a > 5 && a - b > 5)}'; then
  echo "  PASS radiation: item radiation scales with stack size ($S64_VAL vs $S1_VAL RAD/s)"
else
  echo "  FAIL radiation: stack scaling (64=$S64_VAL, 1=$S1_VAL)"; FAIL=$((FAIL+1))
fi
get 'kill @e[tag=radstack64]' >/dev/null
get 'kill @e[tag=radstack1]' >/dev/null

# Real MobEffect migration (2026-11-14): /effect give must drive the same radiation path.
# Level III = 4 RAD/s into the environmental buffer, and the effect must appear in ActiveEffects.
# The chunk must be entity-ticking for LivingEntity#baseTick to call the effect: a chunk that is
# merely loaded by a command does not tick entities (same reason the ZIRNOX heat test forceloads).
get "forceload add 800 800" >/dev/null
get "hbm radiation debug field 50 50 0" >/dev/null
get 'summon minecraft:sheep 808 200 808 {NoAI:1b,PersistenceRequired:1b,Tags:["radeffect"]}' >/dev/null
get 'effect give @e[tag=radeffect,limit=1] hbm1201nuclear:radiation 30 3' >/dev/null
sleep 3
EFF="$(get 'data get entity @e[tag=radeffect,limit=1]' | tee -a "$RCON_OUT")"
EFF_VAL="$(echo "$EFF" | sed -n 's/.*hbm1201nuclear_rad_buf: \([0-9.]*\)f.*/\1/p' | head -1)"
if echo "$EFF" | grep -q 'hbm1201nuclear:radiation' \
    && [ -n "$EFF_VAL" ] && awk -v v="$EFF_VAL" 'BEGIN{exit !(v > 1)}'; then
  echo "  PASS radiation: /effect give drives the effect + environmental buffer ($EFF_VAL RAD/s)"
else
  echo "  FAIL radiation: effect migration ($EFF_VAL): $EFF"; FAIL=$((FAIL+1))
fi
get 'kill @e[tag=radeffect]' >/dev/null

# Nuclear creeper (分析/382): constant ±5 radiation aura (0.25 RAD/tick = 5 RAD/s) applied to a
# nearby sheep. Both are NoAI so the creeper never swells/detonates during the test. Difficulty
# must be above peaceful: hostile mobs are discarded on their first tick in peaceful, even with
# NoAI/persistence, so the creeper would vanish before the aura runs.
get 'difficulty easy' >/dev/null
get 'summon hbm1201nuclear:nuclear_creeper 806 200 806 {NoAI:1b,PersistenceRequired:1b,Tags:["nukecreeper"]}' >/dev/null
get 'summon minecraft:sheep 808 200 808 {NoAI:1b,PersistenceRequired:1b,Tags:["auravictim"]}' >/dev/null
sleep 2
AURA="$(get 'data get entity @e[tag=auravictim,limit=1]' | tee -a "$RCON_OUT")"
AURA_VAL="$(echo "$AURA" | sed -n 's/.*hbm1201nuclear_rad_buf: \([0-9.]*\)f.*/\1/p' | head -1)"
if echo "$AURA" | grep -q 'hbm1201nuclear_rad_buf' \
    && [ -n "$AURA_VAL" ] && awk -v v="$AURA_VAL" 'BEGIN{exit !(v > 2)}'; then
  echo "  PASS radiation: nuclear creeper aura ($AURA_VAL RAD/s on a nearby sheep)"
else
  echo "  FAIL radiation: nuclear creeper aura (${AURA_VAL:-none})"; FAIL=$((FAIL+1))
fi
get 'kill @e[tag=nukecreeper]' >/dev/null
get 'kill @e[tag=auravictim]' >/dev/null
get 'difficulty peaceful' >/dev/null

# Mob transformations are covered by the radiation selftest (direct entity creation + apply);
# the RCON version depended on chunk-load timing for freshly summoned entities and was flaky.

# ZIRNOX: placeable, has a block entity and serialises its reactor state. Force-load the chunk
# first: a chunk that only exists because of a transient command load is not guaranteed to tick
# its block entity on a player-less dedicated server (the heat test is otherwise seed/timing flaky).
get "forceload add 32 32" >/dev/null
get "setblock 32 200 32 hbm1201machine:machine_zirnox" >/dev/null
ZIR="$(get "data get block 32 200 32" | tee -a "$RCON_OUT")"
if echo "$ZIR" | grep -q "heat:"; then
  echo "  PASS zirnox: placed with reactor state"
else
  echo "  FAIL zirnox: block/entity not present: $ZIR"; FAIL=$((FAIL+1))
fi

# Insert one uranium rod, switch the reactor on and let it burn for ~2 s.
get "data merge block 32 200 32 {behavior:{isOn:1b,inventory:{Size:28,Items:[{Slot:0b,id:\"hbm1201nuclear:rod_zirnox_uranium_fuel\",Count:1b}]}}}" >/dev/null
sleep 3
ZIR2="$(get "data get block 32 200 32" | tee -a "$RCON_OUT")"
if echo "$ZIR2" | grep -qE "heat: [1-9][0-9]{2,}"; then
  echo "  PASS zirnox: burning rod heats the core"
else
  echo "  FAIL zirnox: heat did not rise: $ZIR2"; FAIL=$((FAIL+1))
fi

# Z3 selftest: menu wiring, redstone kill-switch, container slots and meltdown cleanup.
ZIRST="$(get "hbm zirnox debug selftest" | tee -a "$RCON_OUT")"
echo "$ZIRST" | sed 's/^/  /'
if echo "$ZIRST" | grep -q '\[zirnox\] PASS checks='; then
  echo "  PASS zirnox: GUI / redstone / containers / meltdown selftest"
else
  echo "  FAIL zirnox: Z3 selftest"; FAIL=$((FAIL+1))
fi

# Behavior cover for the 2026-11-13 hang (分析/368): the per-second pass must snapshot the entity
# lookup before killing things. Sheep in a 2500 RAD/s chunk reach stage 5 inside one pass and
# spawn their drops there; burning TNT items are discarded (and detonate) inside the same pass, so
# both the insert and the remove side of the mutation are exercised. Sheep, not cows: cows turn
# into immune mushroom cows at 50 rads and would never die. The dedicated server did not
# reproduce the original infinite iterator spin (it needs the integrated server / a player), so
# this is a smoke of the code path, not a proven regression guard.
# Clear the fallout left by the scheduled-nuke test first: it was killing sheep between the
# summon and the count. Observed 19/60 on 2026-11-14, which made this check flaky.
get "hbm radiation field clear" >/dev/null
# The sheep are summoned with commands only; without a forceload the chunk is loaded but not
# entity-ticking on a player-less server, so the count and the radiation pass flake out.
# Use a negative-coordinate corner far from every explosion selftest and from the early
# detonation field, so stale chunk radiation cannot kill the sheep before the count.
get "forceload add -1600 -1600" >/dev/null
sleep 2
for i in $(seq 0 59); do
  cx=$((i % 14 - 1600)); cz=$((i / 14 - 1600))
  get "summon minecraft:sheep $cx.5 -60 $cz.5 {NoAI:1b,PersistenceRequired:1b,Tags:[\"radhang\"]}" >/dev/null 2>&1
done
for i in $(seq 1 20); do
  get 'summon minecraft:item -1594.5 -60 -1590.5 {Item:{id:"minecraft:tnt",Count:1b},Fire:32767s}' >/dev/null 2>&1
done
BEFORE="$(get 'execute if entity @e[tag=radhang]' 2>&1)"
if ! echo "$BEFORE" | grep -qE 'count: ([2-9][0-9]|[1-9][0-9]{2,})'; then
  echo "  FAIL radiation: mobs missing before the field test: $BEFORE"
  FAIL=$((FAIL+1))
else
  get "hbm radiation debug field -100 -100 2500" >/dev/null
  sleep 5
  ALIVE="$(get 'execute if entity @e[tag=radhang]' 2>&1)"; ARC=$?
  DROPS="$(get 'execute if entity @e[type=minecraft:item]' 2>&1)"
  if [ "$ARC" -ne 0 ]; then
    echo "  FAIL radiation: server hung after in-pass radiation deaths (rc=$ARC)"
    FAIL=$((FAIL+1))
  elif ! echo "$DROPS" | grep -qE 'count: [1-9]'; then
    echo "  FAIL radiation: mobs died without spawning drops: $ALIVE | $DROPS"
    FAIL=$((FAIL+1))
  else
    echo "  PASS radiation: in-pass deaths + drops do not hang the tick ($DROPS)"
  fi
fi

if grep -nE 'Failed to parse recipe|ParsingException' "$LOG" >/dev/null; then
  echo "  FAIL recipes: datapack recipe errors in server log"
  grep -nE 'Failed to parse recipe|ParsingException' "$LOG" | head -5
  FAIL=$((FAIL+1))
else
  echo "  PASS recipes: no datapack parse errors"
fi

# Only our own frames count: vanilla/netty/Forge startup noise (Unsafe, DedicatedServerProperties)
# is expected in dev runs.
if grep -nE '^\s+at org\.ffp\.|Exception.*org\.ffp\.' "$LOG" >/dev/null; then
  echo "  FAIL hazard: exception with hbm frames in server log"
  grep -nE '^\s+at org\.ffp\.' "$LOG" | tail -10
  FAIL=$((FAIL+1))
else
  echo "  PASS hazard: no hbm exceptions in server log"
fi

if [ "$FAIL" -eq 0 ]; then
  echo "smoke_hazard: PASS (0 failures)"
  exit 0
fi
echo "smoke_hazard: FAIL ($FAIL failures) log=$LOG"
exit 1
