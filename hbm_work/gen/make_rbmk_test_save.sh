#!/usr/bin/env bash
# Builds a flat test world with the 7x5 RBMK starter reactor, then copies it into
# hbm1.20.1_machine/hbm1201machine/run/saves/RBMK_Test for the client.
# The generated world is a run artifact (run/ is git-ignored); this script is the source.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG="$ROOT/hbm_work/logs/n0/rbmk-test-save.log"
RCON_PORT="${RCON_PORT:-25627}"
RCON_PASS="${RCON_PASS:-rbmktest}"
UNIVERSE="rbmk-test-universe"
WORLD="RBMK_Test"
SAVE="$RUN/saves/$WORLD"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
export PATH="$JAVA_HOME/bin:$PATH"

mkdir -p "$(dirname "$LOG")" "$RUN/saves"
rm -rf "$RUN/$UNIVERSE" "$SAVE"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.rbmk-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:flat
set_prop generate-structures false; set_prop spawn-protection 0; set_prop difficulty peaceful
set_prop level-name "$WORLD"
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"

GRADLE_PID=""
cleanup() {
  if [ -n "$GRADLE_PID" ]; then
    node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true
    sleep 4; kill "$GRADLE_PID" 2>/dev/null || true
  fi
  restore_props
}
trap cleanup EXIT
rcon() { timeout 40 node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe $UNIVERSE --world $WORLD" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -30 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -30 "$LOG"; exit 1; }
sleep 3

# Rules + platform (stone top at y=99, reactor columns at y=100).
rcon "gamerule doDaylightCycle false" >/dev/null
rcon "gamerule doFireTick false" >/dev/null
rcon "gamerule keepInventory true" >/dev/null
rcon "gamerule spawnRadius 0" >/dev/null
rcon "time set day" >/dev/null
rcon "fill -3 99 -2 3 99 4 minecraft:stone" >/dev/null

# Main line: reflector, HEU235, control, Po210Be, control, HEU235, reflector.
rcon "setblock -3 100 0 hbm1201machine:rbmk_reflector" >/dev/null
rcon "setblock 3 100 0 hbm1201machine:rbmk_reflector" >/dev/null
rcon "setblock -2 100 0 hbm1201machine:rbmk_rod" >/dev/null
rcon "setblock -1 100 0 hbm1201machine:rbmk_control" >/dev/null
rcon "setblock 0 100 0 hbm1201machine:rbmk_rod" >/dev/null
rcon "setblock 1 100 0 hbm1201machine:rbmk_control" >/dev/null
rcon "setblock 2 100 0 hbm1201machine:rbmk_rod" >/dev/null
# Start safely shut down; right-click a control rod and set 0% to start.
rcon 'data merge block -1 100 0 {rbmkInsertion:1.0d,rbmkTarget:1.0d}' >/dev/null
rcon 'data merge block 1 100 0 {rbmkInsertion:1.0d,rbmkTarget:1.0d}' >/dev/null
# Moderators, console, absorbers, gauge, indicator.
rcon "setblock -2 100 1 hbm1201machine:rbmk_moderator" >/dev/null
rcon "setblock 2 100 1 hbm1201machine:rbmk_moderator" >/dev/null
rcon "setblock 0 100 1 hbm1201machine:rbmk_console" >/dev/null
rcon "setblock -2 100 -1 hbm1201machine:rbmk_absorber" >/dev/null
rcon "setblock 2 100 -1 hbm1201machine:rbmk_absorber" >/dev/null
rcon "setblock 0 100 -1 hbm1201machine:rbmk_gauge" >/dev/null
rcon "setblock 3 100 1 hbm1201machine:rbmk_indicator" >/dev/null

# Fuel: Po210Be source and two HEU235 channels.
rcon 'data merge block 0 100 0 {rbmkItems:{Items:[{Slot:0b,id:"hbm1201machine:rbmk_fuel_po210be",Count:1b}]}}' >/dev/null
rcon 'data merge block -2 100 0 {rbmkItems:{Items:[{Slot:0b,id:"hbm1201machine:rbmk_fuel_heu235",Count:1b}]}}' >/dev/null
rcon 'data merge block 2 100 0 {rbmkItems:{Items:[{Slot:0b,id:"hbm1201machine:rbmk_fuel_heu235",Count:1b}]}}' >/dev/null

# Test kit chest at the south edge of the platform.
rcon "setblock 3 100 3 minecraft:chest" >/dev/null
rcon 'data merge block 3 100 3 {Items:[{Slot:0b,id:"hbm1201machine:rbmk_fuel_heu235",Count:4b},{Slot:1b,id:"hbm1201machine:rbmk_fuel_po210be",Count:2b},{Slot:2b,id:"hbm1201machine:rbmk_lid",Count:8b},{Slot:3b,id:"hbm1201machine:rbmk_control",Count:2b},{Slot:4b,id:"hbm1201machine:rbmk_boiler",Count:1b},{Slot:5b,id:"hbm1201machine:rbmk_cooler",Count:1b},{Slot:6b,id:"hbm1201machine:rbmk_gauge",Count:1b},{Slot:7b,id:"hbm1201machine:rbmk_console",Count:1b},{Slot:8b,id:"hbm1201machine:rbmk_fuel_meu",Count:2b}]}' >/dev/null

# Spawn on the platform, looking north at the reactor.
rcon "setworldspawn 0 100 4 180" >/dev/null

# Let a few ticks run so the source/fuel heat is non-default, then save.
sleep 3
rcon "save-all flush" >/dev/null
sleep 2
rcon "stop" >/dev/null || true
sleep 5
kill "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
wait 2>/dev/null || true
restore_props

SRC="$RUN/$UNIVERSE/$WORLD"
if [ ! -d "$SRC" ]; then
  echo "world folder missing: $SRC"
  exit 1
fi
cp -a "$SRC" "$SAVE"
echo "created $SAVE"
echo "open singleplayer world: $WORLD"
