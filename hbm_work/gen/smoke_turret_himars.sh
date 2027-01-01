#!/usr/bin/env bash
# HIMARS: 4x4 footprint, pod crane loading, guided rocket kill at 60 blocks.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/turret-himars-$STAMP.log"
RCON_OUT="$LOG_DIR/turret-himars-$STAMP.rcon.txt"
UNIVERSE="$RUN/turret-himars-universe"
RCON_PORT="${RCON_PORT:-25653}"
RCON_PASS="${RCON_PASS:-hbmhimars}"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe turret-himars-universe --world smoke" ) > "$LOG" 2>&1 &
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
rcon "difficulty easy" >/dev/null
rcon "time set midnight" >/dev/null
rcon "weather clear" >/dev/null
rcon "gamerule doMobSpawning false" >/dev/null

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }

rcon "setblock 0 -59 0 hbm1201machine:turret_himars[facing=north]" >/dev/null
for dx in 0 1 2 3; do
  for dz in 0 1 2 3; do
    if [ "$dx" -eq 0 ] && [ "$dz" -eq 0 ]; then continue; fi
    rcon "setblock $dx -59 $dz hbm1201machine:turret_part_large[facing=north,dx=$dx,dz=$dz]" >/dev/null
  done
done
sleep 1
corner=$(get "execute if block 3 -59 3 hbm1201machine:turret_part_large[facing=north,dx=3,dz=3]")
check "4x4 footprint fills the far corner" 'Test passed' "$corner"

rcon 'data merge block 0 -59 0 {energy:1000000,ammo:{Size:11,Items:[{Slot:1b,id:"hbm1201machine:ammo_himars_standard",Count:1b}]}}' >/dev/null
rcon "summon minecraft:zombie 2 -59 60 {NoAI:1b,PersistenceRequired:1b}" >/dev/null
sleep 2
rcon "hbm radar turret probe 0 -59 0" | tee -a "$RCON_OUT"
sleep 30

zombie=$(get "execute if entity @e[type=minecraft:zombie]")
if echo "$zombie" | grep -q 'Test passed'; then
  echo "  FAIL turret did not kill the zombie"; fail=$((fail+1))
else
  echo "  PASS turret killed the zombie"
fi

energy=$(get "data get block 0 -59 0 energy" | tee -a "$RCON_OUT")
if echo "$energy" | grep -qE 'energy: ?1000000'; then
  echo "  FAIL turret did not consume energy: $energy"; fail=$((fail+1))
else
  echo "  PASS turret consumed energy"
fi

pod=$(get "data get block 0 -59 0 typeLoaded" | tee -a "$RCON_OUT")
if echo "$pod" | grep -qE 'block data: ?0'; then
  echo "  PASS turret loaded a rocket pod"
else
  echo "  FAIL turret did not load a pod: $pod"; fail=$((fail+1))
fi

rockets=$(get "data get block 0 -59 0 rockets" | tee -a "$RCON_OUT")
if echo "$rockets" | grep -qE 'rockets: ?6$'; then
  echo "  FAIL turret never fired a rocket: $rockets"; fail=$((fail+1))
else
  echo "  PASS turret fired rockets"
fi

crane=$(get "data get block 0 -59 0 crane" | tee -a "$RCON_OUT")
if echo "$crane" | grep -qE 'block data: ?0\.0'; then
  echo "  PASS crane returned to the stowed position"
else
  echo "  FAIL crane not stowed: $crane"; fail=$((fail+1))
fi

rcon "hbm radar turret mode 0 -59 0 1" >/dev/null
rcon "data merge block 0 -59 0 {energy:1000000}" >/dev/null
rcon "summon minecraft:zombie 2 -59 60 {NoAI:1b,PersistenceRequired:1b}" >/dev/null
rcon "hbm radar turret enqueue 0 -59 0 2 -59 60" >/dev/null
sleep 25
manualprobe=$(get "hbm radar turret probe 0 -59 0" | tee -a "$RCON_OUT")

manualzombie=$(get "execute if entity @e[type=minecraft:zombie]")
if echo "$manualzombie" | grep -q 'Test passed'; then
  echo "  FAIL manual mode did not hit the queued coordinate"; fail=$((fail+1))
else
  echo "  PASS manual mode killed the queued target"
fi

if echo "$manualprobe" | grep -q 'queued=0'; then
  echo "  PASS manual queue was consumed"
else
  echo "  FAIL manual queue not consumed: $manualprobe"; fail=$((fail+1))
fi

# Mini-nuke phase: PARAMS_MEDIUM destroys blocks (NODROP), kills inside 55 blocks and leaves
# chunk radiation. Force the old pod out so the crane has to load the mini-nuke pod.
rcon "hbm radar turret mode 0 -59 0 0" >/dev/null
rcon "setblock 2 -58 56 minecraft:stone" >/dev/null
rcon 'data merge block 0 -59 0 {energy:1000000,typeLoaded:-1,rockets:0,ammo:{Size:11,Items:[{Slot:1b,id:"hbm1201machine:ammo_himars_mini_nuke",Count:1b}]}}' >/dev/null
rcon "summon minecraft:zombie 2 -59 60 {NoAI:1b,PersistenceRequired:1b}" >/dev/null
# The old simple radiation handler decays fast (0.6 self-share per second), so read the chunk
# immediately after the kill instead of after a long fixed sleep.
nukewait=0
while [ "$nukewait" -lt 40 ]; do
  nukezombie=$(get "execute if entity @e[type=minecraft:zombie]")
  if ! echo "$nukezombie" | grep -q 'Test passed'; then break; fi
  sleep 2; nukewait=$((nukewait+2))
done
rcon "hbm radar turret probe 0 -59 0" | tee -a "$RCON_OUT"

if echo "$nukezombie" | grep -q 'Test passed'; then
  echo "  FAIL mini nuke did not kill the zombie"; fail=$((fail+1))
else
  echo "  PASS mini nuke killed the zombie"
fi

shrapnel=$(get "execute if entity @e[type=hbm1201nuclear:shrapnel]" | tee -a "$RCON_OUT")
if echo "$shrapnel" | grep -q 'Test passed'; then
  echo "  PASS mini nuke spawned shrapnels"
else
  echo "  FAIL mini nuke spawned no shrapnels: $shrapnel"; fail=$((fail+1))
fi

nukeblock=$(get "execute if block 2 -58 56 minecraft:stone" | tee -a "$RCON_OUT")
if echo "$nukeblock" | grep -q 'Test passed'; then
  echo "  FAIL mini nuke left the blast block intact: $nukeblock"; fail=$((fail+1))
else
  echo "  PASS mini nuke destroyed blocks"
fi

nukerad=$(get "hbm radiation debug at 2 -59 60" | tee -a "$RCON_OUT")
if echo "$nukerad" | grep -qE '= [1-9][0-9]*\.'; then
  echo "  PASS mini nuke left chunk radiation"
else
  echo "  FAIL mini nuke left no chunk radiation: $nukerad"; fail=$((fail+1))
fi

echo "===== turret himars smoke: $fail failure(s) ====="
exit $fail
