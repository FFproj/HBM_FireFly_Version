#!/usr/bin/env bash
# 分析/843 X6: block loot tables. Uses /loot insert into a chest to evaluate the
# block loot table (no player needed), then reads the chest contents.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/drops-$STAMP.log"
RCON_OUT="$LOG_DIR/drops-$STAMP.rcon.txt"
UNIVERSE="$RUN/drops-universe"
RCON_PORT="${RCON_PORT:-25790}"
RCON_PASS="${RCON_PASS:-hbmdrops}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.drops-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe drops-universe --world smoke" ) > "$LOG" 2>&1 &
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
# loot <blockSpec> <expectItem|-> <expectCount>
loot() {
  local spec="$1" want="$2" count="$3"
  local x=4 y=-60 z=4 cx=40 cy=-60 cz=40
  rcon "setblock $x $y $z $spec replace" >/dev/null
  rcon "setblock $cx $cy $cz minecraft:chest replace" >/dev/null
  rcon "data merge block $cx $cy $cz {Items:[]}" >/dev/null
  rcon "loot insert $cx $cy $cz mine $x $y $z" >/dev/null
  local out; out=$(get "data get block $cx $cy $cz Items")
  local label="$spec"
  if [ "$want" = "-" ]; then
    if echo "$out" | grep -q '"id"'; then
      echo "  FAIL $label: expected no drop, got $(echo "$out" | tail -1)"; FAIL=1
    else
      echo "  PASS $label: no drop"
    fi
  elif echo "$out" | grep -q "$want" && { [ -z "$count" ] || echo "$out" | grep -q "Count: ${count}b"; }; then
    echo "  PASS $label -> $want${count:+ x$count}"
  else
    echo "  FAIL $label: want $want${count:+ x$count}, got $(echo "$out" | tail -1)"; FAIL=1
  fi
  rcon "setblock $x $y $z air replace" >/dev/null
}

# Machines and machine-family blocks used to drop nothing (分析/843 X6).
loot "hbm1201machine:furnace_iron[facing=north]" hbm1201machine:furnace_iron 1
loot "hbm1201machine:machine_annihilator[facing=north]" hbm1201machine:machine_annihilator 1
loot "hbm1201machine:heater_electric[facing=north]" hbm1201machine:heater_electric 1
loot "hbm1201machine:fluid_pipe" hbm1201machine:fluid_pipe 1
loot "hbm1201machine:radio_telex[facing=north]" hbm1201machine:radio_telex 1
# P2 blocks.
loot "hbm1201machine:crate_iron[facing=north]" hbm1201machine:crate_iron 1
loot "hbm1201machine:filing_cabinet[facing=north]" hbm1201machine:filing_cabinet 1
loot "hbm1201machine:spotlight_incandescent[facing=north]" hbm1201machine:spotlight_incandescent 1
loot "hbm1201machine:deco_toaster[facing=north]" hbm1201machine:deco_toaster 1
loot "hbm1201machine:steel_grate[height=3]" hbm1201machine:steel_grate 1
# Slabs: double drops two, bottom one.
loot "hbm1201machine:asphalt_slab[type=double,waterlogged=false]" hbm1201machine:asphalt_slab 2
loot "hbm1201machine:asphalt_slab[type=bottom,waterlogged=false]" hbm1201machine:asphalt_slab 1
loot "hbm1201machine:concrete_slab[type=top,waterlogged=false]" hbm1201machine:concrete_slab 1
# Doors: only the lower half drops.
loot "hbm1201machine:door_metal[facing=north,half=lower,hinge=left,open=false,powered=false]" hbm1201machine:door_metal 1
loot "hbm1201machine:door_metal[facing=north,half=upper,hinge=left,open=false,powered=false]" - ""
loot "hbm1201machine:blast_door[facing=north,open=false]" hbm1201machine:blast_door 1
# L15 generic doors and vent seal (分析/1038): generated after L15.
loot "hbm1201machine:fire_door[facing=north,open=false]" hbm1201machine:fire_door 1
loot "hbm1201machine:vent_chlorine_seal" hbm1201machine:vent_chlorine_seal 1
# Mass storage maps its variant state to the matching item.
loot "hbm1201machine:mass_storage[facing=north,variant=desh]" hbm1201machine:mass_storage_desh 1
loot "hbm1201machine:mass_storage[facing=north,variant=wood]" hbm1201machine:mass_storage_wood 1

if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Missing loot table|Couldn.t parse loot table|Unknown item' "$LOG"; then
  echo "  FAIL server/recipe/loot exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Missing loot table|Couldn.t parse loot table|Unknown item' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/recipe/loot exceptions"
fi
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[drops] PASS" || echo "[drops] FAIL"
exit "$FAIL"
