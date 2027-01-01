#!/usr/bin/env bash
# Teleporter smoke (CMD-309):
#   A: a charged pad with a destination teleports an entity and spends 1M FE;
#   B: no destination -> nothing happens, energy untouched;
#   C: less than 1M FE -> nothing happens.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/teleporter-$STAMP.log"
RCON_OUT="$LOG_DIR/teleporter-$STAMP.rcon.txt"
UNIVERSE="$RUN/teleporter-universe"
RCON_PORT="${RCON_PORT:-25631}"
RCON_PASS="${RCON_PASS:-hbmtele}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.tele-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe teleporter-universe --world smoke" ) > "$LOG" 2>&1 &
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
zombie() { rcon "summon minecraft:zombie $2 $3 $4 {Tags:[\"$1\"],NoAI:1b,NoGravity:1b,PersistenceRequired:1b,Silent:1b}" >/dev/null; }
pos() { get "data get entity @e[tag=$1,limit=1] Pos" | tee -a "$RCON_OUT"; }

rcon "fill 4 59 4 44 59 12 minecraft:stone" >/dev/null

# A: destination + full power.
rcon "setblock 8 60 8 hbm1201machine:machine_teleporter[facing=south]" >/dev/null
rcon 'data merge block 8 60 8 {energy:1500000L,behavior:{targetX:24,targetY:60,targetZ:8,targetDim:"minecraft:overworld"}}' >/dev/null
zombie tpA 8.5 60 8.5
sleep 2
pA=$(pos tpA)
xA=$(echo "$pA" | grep -oE '\[[^]]+\]' | tr -d '[]d ' | cut -d, -f1)
if [ -n "$xA" ] && awk "BEGIN{exit !($xA > 20)}"; then
  echo "  PASS entity teleported to x=$xA"
else
  echo "  FAIL entity did not teleport: $pA"; fail=$((fail+1))
fi
energy=$(number "$(get 'data get block 8 60 8 energy')")
if [ "$energy" = "500000" ]; then
  echo "  PASS teleport spent 1M FE (remaining $energy)"
else
  echo "  FAIL unexpected energy: $energy"; fail=$((fail+1))
fi
probe=$(get "hbm machine probe 8 60 8" | tee -a "$RCON_OUT")
check "teleporter behaviour registered" 'behavior=TeleporterBehavior' "$probe"
check "status shows the destination" 'destination.*24.*60.*8' "$probe"

# B: no destination -> no teleport, no energy spent.
rcon "setblock 40 60 8 hbm1201machine:machine_teleporter[facing=south]" >/dev/null
rcon 'data merge block 40 60 8 {energy:1500000L}' >/dev/null
zombie tpB 40.5 60 8.5
sleep 2
pB=$(pos tpB)
xB=$(echo "$pB" | grep -oE '\[[^]]+\]' | tr -d '[]d ' | cut -d, -f1)
if [ -n "$xB" ] && awk "BEGIN{exit !($xB < 45)}"; then
  echo "  PASS no destination left the entity in place (x=$xB)"
else
  echo "  FAIL entity moved without a destination: $pB"; fail=$((fail+1))
fi
energyB=$(number "$(get 'data get block 40 60 8 energy')")
if [ "$energyB" = "1500000" ]; then
  echo "  PASS no energy spent without a destination"
else
  echo "  FAIL unexpected energy without destination: $energyB"; fail=$((fail+1))
fi

# C: insufficient power -> no teleport.
rcon 'data merge block 8 60 8 {energy:500000L}' >/dev/null
zombie tpC 8.5 60 8.5
sleep 2
pC=$(pos tpC)
xC=$(echo "$pC" | grep -oE '\[[^]]+\]' | tr -d '[]d ' | cut -d, -f1)
if [ -n "$xC" ] && awk "BEGIN{exit !($xC < 20)}"; then
  echo "  PASS insufficient FE left the entity in place (x=$xC)"
else
  echo "  FAIL entity teleported with 500k FE: $pC"; fail=$((fail+1))
fi

echo "===== teleporter smoke: $fail failure(s) ====="
exit $fail
