#!/usr/bin/env bash
# Sentry turret: place, load FE/9mm ammo, lock a zombie and fire until it dies.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/turret-sentry-$STAMP.log"
RCON_OUT="$LOG_DIR/turret-sentry-$STAMP.rcon.txt"
UNIVERSE="$RUN/turret-sentry-universe"
RCON_PORT="${RCON_PORT:-25642}"
RCON_PASS="${RCON_PASS:-hbmturret}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.turret-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe turret-sentry-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 32 32" >/dev/null
rcon "difficulty easy" >/dev/null
rcon "time set midnight" >/dev/null
rcon "weather clear" >/dev/null

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }

rcon "setblock 0 -59 0 hbm1201machine:turret_sentry[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 0 -59 0 {energy:1000,ammo:{Size:11,Items:[{Slot:1b,id:"hbm1201machine:ammo_9mm_jhp",Count:64b}]}}' >/dev/null
rcon "summon minecraft:zombie 0 -59 20 {NoAI:1b,PersistenceRequired:1b}" >/dev/null
sleep 2
rcon "hbm radar turret probe 0 -59 0" | tee -a "$RCON_OUT"
sleep 10

zombie=$(get "execute if entity @e[type=minecraft:zombie]")
if echo "$zombie" | grep -q 'Test passed'; then
  echo "  FAIL turret did not kill the zombie"; fail=$((fail+1))
else
  echo "  PASS turret killed the zombie"
fi

energy=$(get "data get block 0 -59 0 energy" | tee -a "$RCON_OUT")
if echo "$energy" | grep -q '1000'; then
  echo "  FAIL turret did not drain energy: $energy"; fail=$((fail+1))
else
  echo "  PASS turret drained energy"
fi

ammo=$(get "data get block 0 -59 0 ammo" | tee -a "$RCON_OUT")
if echo "$ammo" | grep -q 'Count: 64b\|Count:64b'; then
  echo "  FAIL turret did not consume ammo: $ammo"; fail=$((fail+1))
else
  echo "  PASS turret consumed ammo"
fi

# AI chip: a whitelisted custom-named zombie is ignored, a plain one is still engaged.
rcon 'data merge block 0 -59 0 {energy:1000,ammo:{Size:11,Items:[{Slot:1b,id:"hbm1201machine:ammo_9mm_jhp",Count:64b},{Slot:0b,id:"hbm1201machine:turret_chip",Count:1b,tag:{playercount:1,player_0:"Dev"}}]}}' >/dev/null
rcon "summon minecraft:zombie 0 -59 20 {NoAI:1b,PersistenceRequired:1b,CustomName:'\"Dev\"'}" >/dev/null
sleep 4
probe=$(get "hbm radar turret probe 0 -59 0")
check "AI chip ignores the whitelisted zombie" 'target=null' "$probe"
rcon 'data merge block 0 -59 0 {energy:1000}' >/dev/null
rcon "summon minecraft:zombie 4 -59 12 {NoAI:1b,PersistenceRequired:1b}" >/dev/null
sleep 8
named=$(get 'execute if entity @e[type=minecraft:zombie,name=Dev]')
if echo "$named" | grep -q 'Test passed'; then
  echo "  PASS whitelisted zombie survived"
else
  echo "  FAIL whitelisted zombie died"; fail=$((fail+1))
fi
other=$(get 'execute if entity @e[type=minecraft:zombie,name=!Dev]')
if echo "$other" | grep -q 'Test passed'; then
  echo "  FAIL unlisted zombie survived"; fail=$((fail+1))
else
  echo "  PASS unlisted zombie still engaged"
fi

# Battery slot: an empty turret charges from battery_lead in slot 10.
rcon "setblock 6 -59 0 hbm1201machine:turret_chekhov[facing=north]" >/dev/null
rcon 'data merge block 6 -59 0 {energy:0,ammo:{Size:11,Items:[{Slot:10b,id:"hbm1201resource:battery_lead",Count:1b}]}}' >/dev/null
sleep 2
battery=$(get "data get block 6 -59 0 energy" | tee -a "$RCON_OUT")
if echo "$battery" | grep -qE 'energy: ?0([^0-9]|$)'; then
  echo "  FAIL battery slot did not charge the turret: $battery"; fail=$((fail+1))
else
  echo "  PASS battery slot charged the turret"
fi

echo "===== turret sentry smoke: $fail failure(s) ====="
exit $fail
