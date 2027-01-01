#!/usr/bin/env bash
# Richard turret: 2x2 footprint, rocket magazine, kill a zombie with an explosion.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/turret-richard-$STAMP.log"
RCON_OUT="$LOG_DIR/turret-richard-$STAMP.rcon.txt"
UNIVERSE="$RUN/turret-richard-universe"
RCON_PORT="${RCON_PORT:-25646}"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe turret-richard-universe --world smoke" ) > "$LOG" 2>&1 &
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
rcon "gamerule doMobSpawning false" >/dev/null

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }

rcon "setblock 0 -59 0 hbm1201machine:turret_richard[facing=north]" >/dev/null
rcon "setblock 1 -59 0 hbm1201machine:turret_part[facing=north,part=east]" >/dev/null
rcon "setblock 0 -59 1 hbm1201machine:turret_part[facing=north,part=south]" >/dev/null
rcon "setblock 1 -59 1 hbm1201machine:turret_part[facing=north,part=southeast]" >/dev/null
rcon 'data merge block 0 -59 0 {energy:10000,ammo:{Size:11,Items:[{Slot:1b,id:"hbm1201machine:ammo_rocket_he",Count:64b},{Slot:10b,id:"hbm1201resource:battery_lead",Count:1b}]}}' >/dev/null
rcon "summon minecraft:zombie 0 -59 24 {NoAI:1b,PersistenceRequired:1b}" >/dev/null
sleep 2
rcon "hbm radar turret probe 0 -59 0" | tee -a "$RCON_OUT"
sleep 14

zombie=$(get "execute if entity @e[type=minecraft:zombie]")
if echo "$zombie" | grep -q 'Test passed'; then
  echo "  FAIL turret did not kill the zombie"; fail=$((fail+1))
else
  echo "  PASS turret killed the zombie"
fi

energy=$(get "data get block 0 -59 0 energy" | tee -a "$RCON_OUT")
if echo "$energy" | grep -qE 'energy: ?10000'; then
  echo "  FAIL turret did not drain energy: $energy"; fail=$((fail+1))
else
  echo "  PASS turret drained energy"
fi

ammo=$(get "data get block 0 -59 0 ammo" | tee -a "$RCON_OUT")
if echo "$ammo" | grep -q 'Count: 64b\|Count:64b'; then
  echo "  FAIL turret did not consume rockets: $ammo"; fail=$((fail+1))
else
  echo "  PASS turret consumed rockets"
fi

loaded=$(get "data get block 0 -59 0 loaded" | tee -a "$RCON_OUT")
if echo "$loaded" | grep -qE 'loaded: ?0$'; then
  echo "  FAIL magazine never loaded: $loaded"; fail=$((fail+1))
else
  echo "  PASS magazine loaded rockets"
fi

echo "===== turret richard smoke: $fail failure(s) ====="
exit $fail
