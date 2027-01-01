#!/usr/bin/env bash
# Radio batch A1 smoke: Corrupted Broadcaster (broadcaster_pc).
#   - 25-block nausea (confusion) refresh;
#   - 15-block (15-d)/15*10 broadcast damage per tick, no FE, no switch;
#   - behaviour/status probe reports the danger line.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/broadcaster-$STAMP.log"
RCON_OUT="$LOG_DIR/broadcaster-$STAMP.rcon.txt"
UNIVERSE="$RUN/broadcaster-universe"
RCON_PORT="${RCON_PORT:-25628}"
RCON_PASS="${RCON_PASS:-hbmbcast}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.bcast-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe broadcaster-universe --world smoke" ) > "$LOG" 2>&1 &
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

rcon "setblock 24 60 24 hbm1201machine:broadcaster_pc[facing=south]" >/dev/null
# zA sits on the block centre (10 HP/tick), zB sits 20 blocks away (nausea only).
zombie bcA 24.5 60 24.5
zombie bcB 44.5 60 24.5
sleep 2

probe=$(get "hbm machine probe 24 60 24" | tee -a "$RCON_OUT")
check "broadcaster behaviour registered" 'behavior=BroadcasterBehavior' "$probe"
check "broadcaster reports its danger line" 'DANGER' "$probe"

hpA=$(health bcA)
if [ -n "$hpA" ] && awk "BEGIN{exit !($hpA < 1000 && $hpA > 0)}"; then
  echo "  PASS broadcast damaged the close zombie (health $hpA)"
else
  echo "  FAIL close zombie health '$hpA'"; fail=$((fail+1))
fi

hpB=$(health bcB)
if [ -n "$hpB" ] && awk "BEGIN{exit !($hpB >= 1000)}"; then
  echo "  PASS 20-block zombie took no damage (health $hpB)"
else
  echo "  FAIL 20-block zombie was damaged: '$hpB'"; fail=$((fail+1))
fi

effectsA=$(get "data get entity @e[tag=bcA,limit=1] ActiveEffects" | tee -a "$RCON_OUT")
check "close zombie has nausea" 'Id: ?9\b' "$effectsA"
check "nausea duration is about 300 ticks" 'Duration: ?(2[0-9][0-9]|300)' "$effectsA"
effectsB=$(get "data get entity @e[tag=bcB,limit=1] ActiveEffects" | tee -a "$RCON_OUT")
check "20-block zombie has nausea too" 'Id: ?9\b' "$effectsB"

echo "===== broadcaster smoke: $fail failure(s) ====="
exit $fail
