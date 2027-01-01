#!/usr/bin/env bash
# Batch 1042: modern raw-ore drops (1.17+ raw items, silk touch keeps the block) and
# raw-material recipe data load check. Uses /loot insert into a chest via RCON.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/raw-ores-$STAMP.log"
RCON_OUT="$LOG_DIR/raw-ores-$STAMP.rcon.txt"
UNIVERSE="$RUN/raw-ores-universe"
RCON_PORT="${RCON_PORT:-25791}"
RCON_PASS="${RCON_PASS:-hbmrawores}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.raw-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe raw-ores-universe --world smoke" ) > "$LOG" 2>&1 &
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
# loot <blockSpec> <expectItem> [notExpectedItem]
loot() {
  local spec="$1" want="$2" forbid="${3:-}"
  local x=4 y=-60 z=4 cx=40 cy=-60 cz=40
  rcon "setblock $x $y $z $spec replace" >/dev/null
  rcon "setblock $cx $cy $cz minecraft:chest replace" >/dev/null
  rcon "data merge block $cx $cy $cz {Items:[]}" >/dev/null
  rcon "loot insert $cx $cy $cz mine $x $y $z" >/dev/null
  local out; out=$(get "data get block $cx $cy $cz Items")
  if echo "$out" | grep -q "$want" && { [ -z "$forbid" ] || ! echo "$out" | grep -q "$forbid"; }; then
    echo "  PASS $spec -> $want"
  else
    echo "  FAIL $spec: want $want${forbid:+ (and not $forbid)}, got $(echo "$out" | tail -1)"; FAIL=1
  fi
  rcon "setblock $x $y $z air replace" >/dev/null
}

# Overworld / deepslate raw drops.
loot "hbm1201resource:ore_uranium" hbm1201resource:raw_uranium
loot "hbm1201resource:ore_uranium_deepslate" hbm1201resource:raw_uranium
loot "hbm1201resource:ore_uranium_scorched" hbm1201resource:raw_uranium
loot "hbm1201resource:ore_titanium" hbm1201resource:raw_titanium
loot "hbm1201resource:ore_aluminium" hbm1201resource:raw_aluminium
loot "hbm1201resource:ore_aluminium_deepslate" hbm1201resource:raw_aluminium
loot "hbm1201resource:ore_lead" hbm1201resource:raw_lead
loot "hbm1201resource:ore_beryllium" hbm1201resource:raw_beryllium
loot "hbm1201resource:ore_thorium" hbm1201resource:raw_thorium
loot "hbm1201resource:ore_cobalt" hbm1201resource:raw_cobalt hbm1201resource:fragment_cobalt
loot "hbm1201resource:ore_cobalt_deepslate" hbm1201resource:raw_cobalt hbm1201resource:fragment_cobalt
loot "hbm1201resource:ore_copper" minecraft:raw_copper
loot "hbm1201resource:ore_copper_deepslate" minecraft:raw_copper
loot "hbm1201resource:ore_tungsten" hbm1201resource:raw_tungsten
loot "hbm1201resource:ore_lignite_deepslate" hbm1201resource:lignite
loot "hbm1201resource:ore_asbestos_deepslate" hbm1201resource:ingot_asbestos
# Nether / gneiss variants.
loot "hbm1201resource:ore_nether_uranium" hbm1201resource:raw_uranium
loot "hbm1201resource:ore_nether_plutonium" hbm1201resource:raw_plutonium
loot "hbm1201resource:ore_nether_cobalt" hbm1201resource:raw_cobalt hbm1201resource:fragment_cobalt
loot "hbm1201resource:ore_nether_tungsten" hbm1201resource:raw_tungsten
loot "hbm1201resource:ore_nether_schrabidium" hbm1201resource:raw_schrabidium
loot "hbm1201resource:ore_schrabidium" hbm1201resource:raw_schrabidium
loot "hbm1201resource:ore_gneiss_schrabidium" hbm1201resource:raw_schrabidium
loot "hbm1201resource:ore_gneiss_iron" minecraft:raw_iron
loot "hbm1201resource:ore_gneiss_gold" minecraft:raw_gold
loot "hbm1201resource:ore_gneiss_copper" minecraft:raw_copper
loot "hbm1201resource:ore_gneiss_lithium" hbm1201resource:raw_lithium
loot "hbm1201resource:ore_gneiss_uranium" hbm1201resource:raw_uranium
# Non-metal legacy drops must stay unchanged.
loot "hbm1201resource:ore_cinnebar" hbm1201resource:cinnebar
loot "hbm1201resource:ore_fluorite" hbm1201resource:fluorite
loot "hbm1201resource:ore_rare" hbm1201resource:chunk_ore_rare

# Added raw items exist as registry + models and recipe data parsed cleanly.
if grep -qE 'Parsing error loading recipe|Failed to parse recipe|Couldn.t parse recipe|Unknown item|Couldn.t load loot table' "$LOG"; then
  echo "  FAIL recipe/loot parse errors"; grep -E 'Parsing error loading recipe|Failed to parse recipe|Couldn.t parse recipe|Unknown item|Couldn.t load loot table' "$LOG" | head -8; FAIL=1
else
  echo "  PASS recipe/loot parse clean"
fi
for id in raw_aluminium raw_beryllium raw_cobalt raw_lead raw_lithium raw_plutonium raw_schrabidium raw_thorium raw_titanium raw_tungsten raw_uranium; do
  if grep -qE "(Unknown item|ItemNotFoundException).*$id" "$LOG"; then echo "  FAIL unknown raw item $id"; FAIL=1; fi
done
echo "  PASS raw item ids recognized"

# Vanilla furnace smelting and blast-furnace blasting consume the new raw items.
rcon "forceload add 0 0 20 20" >/dev/null
rcon "setblock 8 -60 4 minecraft:furnace replace" >/dev/null
rcon "item replace block 8 -60 4 container.0 with hbm1201resource:raw_thorium 1" >/dev/null
rcon "item replace block 8 -60 4 container.1 with minecraft:coal 1" >/dev/null
rcon "setblock 12 -60 4 minecraft:blast_furnace replace" >/dev/null
rcon "item replace block 12 -60 4 container.0 with hbm1201resource:raw_uranium 1" >/dev/null
rcon "item replace block 12 -60 4 container.1 with minecraft:coal 1" >/dev/null
# HBM shredder consumes a raw item through the shared forge:raw_materials tag.
rcon "setblock 16 -60 4 hbm1201machine:machine_shredder[facing=south] replace" >/dev/null
rcon 'data merge block 16 -60 4 {behavior:{inventory:{Size:30,Items:[{Slot:0b,id:"hbm1201resource:raw_aluminium",Count:1b},{Slot:27b,id:"hbm1201resource:blades_steel",Count:1b},{Slot:28b,id:"hbm1201resource:blades_steel",Count:1b}]}},energy:10000}' >/dev/null
sleep 12
smeltOut=$(get "data get block 8 -60 4 Items")
blastOut=$(get "data get block 12 -60 4 Items")
shredOut=$(get "data get block 16 -60 4 behavior.inventory")
if echo "$smeltOut" | grep -q 'hbm1201resource:ingot_th232'; then
  echo "  PASS furnace smelted raw_thorium -> ingot_th232"
else
  echo "  FAIL furnace smelting raw_thorium: $(echo "$smeltOut" | tail -1)"; FAIL=1
fi
if echo "$blastOut" | grep -q 'hbm1201resource:ingot_uranium'; then
  echo "  PASS blast furnace blasted raw_uranium -> ingot_uranium"
else
  echo "  FAIL blast furnace blasting raw_uranium: $(echo "$blastOut" | tail -1)"; FAIL=1
fi
if echo "$shredOut" | grep -q 'hbm1201resource:powder_aluminium'; then
  echo "  PASS shredder shredded raw_aluminium -> powder_aluminium"
else
  echo "  FAIL shredder raw_aluminium: $(echo "$shredOut" | tail -1)"; FAIL=1
fi

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[raw-ores] PASS" || echo "[raw-ores] FAIL"
exit "$FAIL"
