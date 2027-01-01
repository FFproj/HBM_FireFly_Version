#!/usr/bin/env bash
# Forcefield smoke (CMD-309):
#   A: on + 1M FE -> power drains; an entity crossing the boundary is pushed out and
#      damages the field HP;
#   B: off -> no drain;
#   C: radius/health upgrade slots raise radius/maxHealth;
#   D: the custom ForceFieldMenu builds.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/forcefield-$STAMP.log"
RCON_OUT="$LOG_DIR/forcefield-$STAMP.rcon.txt"
UNIVERSE="$RUN/forcefield-universe"
RCON_PORT="${RCON_PORT:-25632}"
RCON_PASS="${RCON_PASS:-hbmfield}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.field-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:flat
set_prop generate-structures false; set_prop spawn-protection 0; set_prop difficulty normal
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
GRADLE_PID=""
cleanup() { if [ -n "$GRADLE_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$GRADLE_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*" | tee -a "$RCON_OUT"; }
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }
number() { echo "$1" | grep -oE '[-0-9]+(\.[0-9]+)?' | tail -1; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe forcefield-universe --world smoke" ) > "$LOG" 2>&1 &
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
rcon "time set midnight" >/dev/null

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }

rcon "fill 4 59 4 44 59 12 minecraft:stone" >/dev/null
rcon "setblock 8 60 8 hbm1201machine:machine_forcefield[facing=south]" >/dev/null
rcon 'data merge block 8 60 8 {energy:1000000L,behavior:{isOn:1b}}' >/dev/null
sleep 1
probe=$(get "hbm machine probe 8 60 8" | tee -a "$RCON_OUT")
check "forcefield behaviour registered" 'behavior=ForceFieldBehavior' "$probe"
check "field reports ON" 'ON' "$probe"

energy0=$(number "$(get 'data get block 8 60 8 energy')")
sleep 1
energy1=$(number "$(get 'data get block 8 60 8 energy')")
if [ -n "$energy0" ] && [ -n "$energy1" ] && [ "$energy1" -lt "$energy0" ]; then
  echo "  PASS field drains FE ($energy0 -> $energy1)"
else
  echo "  FAIL no drain: $energy0 -> $energy1"; fail=$((fail+1))
fi

# Put an entity outside (distance 20), let the field classify it, then teleport it across the
# boundary: the next field tick pushes it back out and damages the field HP.
rcon 'summon minecraft:zombie 28.5 60 8.5 {Tags:["fieldZ"],NoAI:1b,NoGravity:1b,PersistenceRequired:1b,Silent:1b}' >/dev/null
sleep 1
rcon 'tp @e[tag=fieldZ,limit=1] 8.5 60 8.5' >/dev/null
sleep 2
pos=$(get 'data get entity @e[tag=fieldZ,limit=1] Pos' | tee -a "$RCON_OUT")
xyz=$(echo "$pos" | grep -oE '\[[^]]+\]' | tr -d '[]d ')
x=$(echo "$xyz" | cut -d, -f1)
y=$(echo "$xyz" | cut -d, -f2)
z=$(echo "$xyz" | cut -d, -f3)
# The push direction is radial, so assert the distance from the block centre is >= radius.
if [ -n "$x" ] && awk "BEGIN{exit !(sqrt(($x-8.5)^2 + ($y-60.5)^2 + ($z-8.5)^2) >= 16)}"; then
  echo "  PASS entity was pushed back outside the field ($xyz)"
else
  echo "  FAIL entity stayed inside the field: $pos"; fail=$((fail+1))
fi
health=$(number "$(get 'data get block 8 60 8 behavior.health')")
if [ -n "$health" ] && [ "$health" -lt 100 ]; then
  echo "  PASS impact damaged the field (health=$health)"
else
  echo "  FAIL field health unchanged: $health"; fail=$((fail+1))
fi

# Off: no drain.
rcon 'data merge block 8 60 8 {energy:1000000L,behavior:{isOn:0b}}' >/dev/null
sleep 1
off0=$(number "$(get 'data get block 8 60 8 energy')")
sleep 1
off1=$(number "$(get 'data get block 8 60 8 energy')")
if [ "$off0" = "$off1" ]; then
  echo "  PASS field off does not drain ($off1)"
else
  echo "  FAIL field still drains while off: $off0 -> $off1"; fail=$((fail+1))
fi

# Upgrades: 2 radius + 2 health -> radius 48, maxHealth 200.
rcon "setblock 24 60 8 hbm1201machine:machine_forcefield[facing=south]" >/dev/null
rcon 'data merge block 24 60 8 {energy:1000000L,behavior:{inventory:{Size:3,Items:[{Slot:1b,id:"hbm1201resource:upgrade_radius",Count:2b},{Slot:2b,id:"hbm1201resource:upgrade_health",Count:2b}]}}}' >/dev/null
sleep 1
probe2=$(get "hbm machine probe 24 60 8" | tee -a "$RCON_OUT")
check "radius upgrades applied (48)" 'radius 48' "$probe2"

menu=$(get "hbm gui probe 8 60 8" | tee -a "$RCON_OUT")
check "custom ForceFieldMenu builds" 'custom menu ForceFieldMenu' "$menu"

echo "===== forcefield smoke: $fail failure(s) ====="
exit $fail
