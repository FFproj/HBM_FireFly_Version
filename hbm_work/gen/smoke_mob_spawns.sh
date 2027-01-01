#!/usr/bin/env bash
# 877: nuclear creeper / glowing one spawn eggs, placements and biome spawns load.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/mob-spawns-$STAMP.log"
RCON_OUT="$LOG_DIR/mob-spawns-$STAMP.rcon.txt"
UNIVERSE="$RUN/mob-spawns-universe"
RCON_PORT="${RCON_PORT:-25722}"
RCON_PASS="${RCON_PASS:-hbmmob}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.mob-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:flat
set_prop generate-structures false; set_prop spawn-protection 0; set_prop difficulty easy
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
GRADLE_PID=""
cleanup() { if [ -n "$GRADLE_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$GRADLE_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*" | tee -a "$RCON_OUT"; }
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe mob-spawns-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

FAIL=0
for id in nuclear_creeper glowing_one; do
  rcon "summon hbm1201nuclear:$id 0 -59 0 {PersistenceRequired:1b,NoAI:1b}" >/dev/null
  out=$(get "execute if entity @e[type=hbm1201nuclear:$id]")
  if echo "$out" | grep -q 'Test passed'; then echo "  PASS summon $id"; else echo "  FAIL summon $id: $out"; FAIL=1; fi
done
rcon "kill @e[type=!player]" >/dev/null 2>&1 || true

for item in nuclear_creeper_spawn_egg glowing_one_spawn_egg; do
  rcon "summon item 2 -59 2 {Item:{id:\"hbm1201nuclear:$item\",Count:1b}}" >/dev/null
done
if grep -qE 'Unknown item|Failed to parse item|Invalid item' "$LOG"; then
  echo "  FAIL spawn egg item"; FAIL=1
else
  echo "  PASS spawn egg item"
fi

if grep -qE 'Failed to parse|Unknown biome|Couldn.t parse biome modifier|spawners' "$LOG"; then
  echo "  FAIL spawn data parse"; grep -E 'Failed to parse|Unknown biome|Couldn.t parse biome modifier|spawners' "$LOG" | head -8; FAIL=1
else
  echo "  PASS spawn data parse"
fi

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[mob-spawns] PASS" || echo "[mob-spawns] FAIL"
exit "$FAIL"
