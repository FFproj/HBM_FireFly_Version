#!/usr/bin/env bash
# Tag compatibility smoke (分析/230 T1).
#   Static: cable / electric_furnace / generator use forge:wires/copper;
#           wires + dusts tags contain both variants.
#   A: assembly machine accepts copper_wire and wire_copper -> circuit_basic
#   B: vanilla furnace smelts dust_* and powder_* (uranium/thorium) -> ingot_*
#   Server log must stay free of recipe parse / ticking exceptions.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/tagcompat-$STAMP.log"
RCON_OUT="$LOG_DIR/tagcompat-$STAMP.rcon.txt"
UNIVERSE="$RUN/tagcompat-universe"
RCON_PORT="${RCON_PORT:-25619}"
RCON_PASS="${RCON_PASS:-hbmtagcompat}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

FAIL=0
RECIPES="$MACH/src/main/resources/data/hbm1201machine/recipes"
TAGS="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/resources/data"

# ---- Static preflight -------------------------------------------------------
for f in cable electric_furnace generator; do
  if grep -q '"tag": "forge:wires/copper"' "$RECIPES/$f.json"; then
    echo "  PASS $f.json uses forge:wires/copper"
  else
    echo "  FAIL $f.json does not use forge:wires/copper"; FAIL=1
  fi
  if grep -q 'hbm1201resource:copper_wire' "$RECIPES/$f.json"; then
    echo "  FAIL $f.json still hardcodes copper_wire"; FAIL=1
  fi
done
if grep -q 'hbm1201resource:wire_copper' "$RECIPES/assembly_basic_circuit.json"; then
  echo "  FAIL assembly_basic_circuit.json still hardcodes wire_copper"; FAIL=1
else
  echo "  PASS assembly_basic_circuit.json no longer hardcodes wire_copper"
fi
check_tag() { # <file> <id>...
  local file="$1"; shift
  local missing=""
  for id in "$@"; do
    grep -q "hbm1201resource:$id" "$file" || missing="$missing $id"
  done
  if [ -n "$missing" ]; then echo "  FAIL tag ${file#$TAGS/} missing:$missing"; FAIL=1
  else echo "  PASS tag ${file#$TAGS/} contains:$*"; fi
}
check_tag "$TAGS/forge/tags/items/wires/copper.json" copper_wire wire_copper
check_tag "$TAGS/forge/tags/items/dusts/uranium.json" dust_uranium powder_uranium
check_tag "$TAGS/forge/tags/items/dusts/thorium.json" dust_thorium powder_thorium

# ---- Server -----------------------------------------------------------------
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.tagcompat-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe tagcompat-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 24 24" >/dev/null

# A: assembly machine, legacy copper_wire.
rcon "setblock 0 -60 0 hbm1201machine:machine_assembly_machine[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 0 -60 0 {behavior:{inventory:{Size:17,Items:[{Slot:4b,id:"hbm1201resource:copper_wire",Count:8b},{Slot:5b,id:"hbm1201resource:ingot_rubber",Count:2b},{Slot:6b,id:"hbm1201resource:plate_iron",Count:4b}]}},energy:25000000}' >/dev/null

# A': assembly machine, material wire_copper.
rcon "setblock 5 -60 0 hbm1201machine:machine_assembly_machine[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 5 -60 0 {behavior:{inventory:{Size:17,Items:[{Slot:4b,id:"hbm1201resource:wire_copper",Count:8b},{Slot:5b,id:"hbm1201resource:ingot_rubber",Count:2b},{Slot:6b,id:"hbm1201resource:plate_iron",Count:4b}]}},energy:25000000}' >/dev/null

# B: vanilla furnaces — one per dust variant.
#    Slots: 0 = input, 1 = fuel, 2 = result (vanilla AbstractFurnaceBlockEntity).
#    CookTimeTotal must be seeded: writing Items via NBT load bypasses setItem(), which is the
#    only place vanilla initialises it; with 0 the furnace would burn fuel but never finish.
furnace() { # <x> <z> <input>
  rcon "setblock $1 -60 $2 minecraft:furnace" >/dev/null
  rcon "data merge block $1 -60 $2 {Items:[{Slot:0b,id:\"hbm1201resource:$3\",Count:1b},{Slot:1b,id:\"minecraft:coal\",Count:1b}],CookTimeTotal:200,CookTime:0}" >/dev/null
}
furnace 0 5 dust_uranium
furnace 1 5 powder_uranium
furnace 2 5 dust_thorium
furnace 3 5 powder_thorium

# 300-tick assembly recipe + vanilla 200-tick smelting, with margin.
sleep 26

# Mirror / first output slot: keep the whole inventory in the log, grep for the id.
wire_legacy=$(get "data get block 0 -60 0 behavior.inventory" | tee -a "$RCON_OUT")
wire_material=$(get "data get block 5 -60 0 behavior.inventory" | tee -a "$RCON_OUT")
f_dust_u=$(get "data get block 0 -60 5 Items" | tee -a "$RCON_OUT")
f_powder_u=$(get "data get block 1 -60 5 Items" | tee -a "$RCON_OUT")
f_dust_t=$(get "data get block 2 -60 5 Items" | tee -a "$RCON_OUT")
f_powder_t=$(get "data get block 3 -60 5 Items" | tee -a "$RCON_OUT")

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

# ---- Server log -------------------------------------------------------------
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Couldn.t parse ingredient|Parsing error loading recipe' "$LOG"; then
  echo "  FAIL server/recipe exceptions"
  grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Couldn.t parse ingredient|Parsing error loading recipe' "$LOG" | head -5
  FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi

# ---- Assertions -------------------------------------------------------------
if echo "$wire_legacy" | grep -q 'hbm1201resource:circuit_basic'; then
  echo "  PASS assembly: copper_wire -> circuit_basic"
else
  echo "  FAIL assembly: copper_wire produced no circuit_basic: $(echo "$wire_legacy" | tail -1)"; FAIL=1
fi
if echo "$wire_material" | grep -q 'hbm1201resource:circuit_basic'; then
  echo "  PASS assembly: wire_copper -> circuit_basic"
else
  echo "  FAIL assembly: wire_copper produced no circuit_basic: $(echo "$wire_material" | tail -1)"; FAIL=1
fi
assert_smelt() { # <label> <output> <expected>
  if echo "$2" | grep -q "hbm1201resource:$3"; then
    echo "  PASS furnace: $1 -> $3"
  else
    echo "  FAIL furnace: $1 produced no $3: $(echo "$2" | tail -1)"; FAIL=1
  fi
}
assert_smelt dust_uranium "$f_dust_u" ingot_uranium
assert_smelt powder_uranium "$f_powder_u" ingot_uranium
assert_smelt dust_thorium "$f_dust_t" ingot_thorium
assert_smelt powder_thorium "$f_powder_t" ingot_thorium

echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[tag-compat] PASS" || echo "[tag-compat] FAIL"
exit "$FAIL"
