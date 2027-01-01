#!/usr/bin/env bash
# Radio batch A1 smoke: Rosenberg Pest Control Box (radiobox).
#   - active + 500k FE: 25k FE/t drains and 20 enervation/t hits a zombie within 15 blocks;
#   - 0 FE: no damage;
#   - infinite (battery_spark flag): damage without energy;
#   - breaking an infinite box refunds a battery_spark.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/pest-control-$STAMP.log"
RCON_OUT="$LOG_DIR/pest-control-$STAMP.rcon.txt"
UNIVERSE="$RUN/pest-control-universe"
RCON_PORT="${RCON_PORT:-25627}"
RCON_PASS="${RCON_PASS:-hbmpest}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.pest-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe pest-control-universe --world smoke" ) > "$LOG" 2>&1 &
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
zombie() { # tag x y z
  rcon "summon minecraft:zombie $2 $3 $4 {Tags:[\"$1\"],NoAI:1b,NoGravity:1b,PersistenceRequired:1b,Silent:1b,Health:1000f,Attributes:[{Name:\"minecraft:generic.max_health\",Base:1000d}]}" >/dev/null
}
health() { number "$(get "data get entity @e[tag=$1,limit=1] Health")"; }

# A: active box drains 25k/t and kills with enervation.
rcon "setblock 8 60 8 hbm1201machine:radiobox[facing=south,active=true]" >/dev/null
rcon "data merge block 8 60 8 {energy:500000L}" >/dev/null
zombie pestA 8.5 60 8.5
sleep 2
hpA=$(health pestA)
if [ -n "$hpA" ] && awk "BEGIN{exit !($hpA < 1000)}"; then
  echo "  PASS enervation damaged the zombie (health $hpA)"
else
  echo "  FAIL zombie health unchanged: '$hpA'"; fail=$((fail+1))
fi
probe=$(get "hbm machine probe 8 60 8" | tee -a "$RCON_OUT")
check "radiobox behaviour registered" 'behavior=PestControlBehavior' "$probe"
energy=$(number "$(echo "$probe" | grep -oE 'energy=[0-9]+' | head -1)")
if [ -n "$energy" ] && [ "$energy" -lt 500000 ]; then
  echo "  PASS energy drained ($energy/500000)"
else
  echo "  FAIL energy not drained: '$energy'"; fail=$((fail+1))
fi

# B: switched off + full buffer = no damage.
rcon "setblock 16 60 16 hbm1201machine:radiobox[facing=south,active=false]" >/dev/null
rcon "data merge block 16 60 16 {energy:500000L}" >/dev/null
zombie pestB 16.5 60 16.5
sleep 2
hpB=$(health pestB)
if [ -n "$hpB" ] && awk "BEGIN{exit !($hpB >= 1000)}"; then
  echo "  PASS inactive box dealt no damage (health $hpB)"
else
  echo "  FAIL inactive box damaged the zombie: '$hpB'"; fail=$((fail+1))
fi

# C: infinite flag damages with an empty buffer.
rcon "setblock 24 60 24 hbm1201machine:radiobox[facing=south,active=true]" >/dev/null
rcon "data merge block 24 60 24 {energy:0L,behavior:{infinite:1b}}" >/dev/null
zombie pestC 24.5 60 24.5
sleep 2
hpC=$(health pestC)
if [ -n "$hpC" ] && awk "BEGIN{exit !($hpC < 1000)}"; then
  echo "  PASS infinite mode damaged the zombie without FE (health $hpC)"
else
  echo "  FAIL infinite mode did not damage: '$hpC'"; fail=$((fail+1))
fi

# D: breaking an infinite box refunds the battery_spark (old breakBlock).
rcon "setblock 24 60 24 minecraft:air" >/dev/null
sleep 1
refund=$(get "execute if entity @e[type=minecraft:item,nbt={Item:{id:\"hbm1201resource:battery_spark\"}}]" | tee -a "$RCON_OUT")
check "infinite box refunded battery_spark" 'Test passed' "$refund"

echo "===== pest-control smoke: $fail failure(s) ====="
exit $fail
