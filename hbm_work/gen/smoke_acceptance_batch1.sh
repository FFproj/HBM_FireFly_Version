#!/usr/bin/env bash
# Batch 1043: first manual-acceptance fixes (exposure chamber, small-block shapes, steel, anvils,
# lantern/spotlight collision, barbed-wire state, difurnace extension).
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/acceptance-b1-$STAMP.log"
RCON_OUT="$LOG_DIR/acceptance-b1-$STAMP.rcon.txt"
UNIVERSE="$RUN/acceptance-b1-universe"
RCON_PORT="${RCON_PORT:-25793}"
RCON_PASS="${RCON_PASS:-hbmaccb1}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.accb1-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe acceptance-b1-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -24 -16 24 24" >/dev/null

FAIL=0
shape() {
  local pos="$1" expect="$2" label="$3"
  local out; out=$(get "hbm machine shape $pos" | tee -a "$RCON_OUT")
  if echo "$out" | grep -qF -- "$expect"; then
    echo "  PASS $label"
  else
    echo "  FAIL $label: want $expect, got $(echo "$out" | tail -1)"; FAIL=1
  fi
}

# Exposure chamber: model + shell now cover the 6-block arm (x -8..-3) on facing=south.
rcon "setblock 0 -60 8 hbm1201machine:machine_exposure_chamber[facing=south]" >/dev/null
for pos in "-8 -60 8" "-3 -60 8" "-8 -59 7" "-2 -59 10"; do
  out=$(get "execute if block $pos hbm1201machine:machine_part_machine_exposure_chamber" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q 'Test passed'; then echo "  PASS exposure shell cell $pos"; else echo "  FAIL exposure shell cell $pos: $out"; FAIL=1; fi
done
for pos in "-9 -60 8" "3 -60 8"; do
  out=$(get "execute if block $pos hbm1201machine:machine_part_machine_exposure_chamber" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q 'Test passed'; then echo "  FAIL exposure stray part $pos"; FAIL=1; else echo "  PASS exposure no part $pos"; fi
done
shape "-8 -60 8" 'shape=[0.000,0.000,0.000..1.000,1.000,1.000] collision=[0.000,0.000,0.000..1.000,1.000,1.000]' "exposure arm collision is solid"

# Small blocks: collision/shape no longer full cube.
rcon "setblock 2 -60 2 hbm1201nuclear:anvil_iron[facing=south]" >/dev/null
shape "2 -60 2" 'shape=[0.250,0.000,0.000..0.750,0.750,1.000] collision=[0.250,0.000,0.000..0.750,0.750,1.000]' "anvil_iron south shape"
rcon "setblock 3 -60 2 hbm1201nuclear:anvil_iron[facing=east]" >/dev/null
shape "3 -60 2" 'shape=[0.000,0.000,0.250..1.000,0.750,0.750] collision=[0.000,0.000,0.250..1.000,0.750,0.750]' "anvil_iron east shape"

rcon "setblock 4 -60 2 hbm1201machine:steel_wall[facing=south]" >/dev/null
shape "4 -60 2" 'shape=[0.000,0.000,0.875..1.000,1.000,1.000] collision=[0.000,0.000,0.875..1.000,1.000,1.000]' "steel_wall south shape"
rcon "setblock 5 -60 2 hbm1201machine:steel_corner[facing=south]" >/dev/null
shape "5 -60 2" 'shape=[0.000,0.000,0.000..0.125,1.000,1.000 0.125,0.000,0.750..0.250,1.000,1.000 0.250,0.000,0.875..1.000,1.000,1.000]' "steel_corner south shape"
rcon "setblock 6 -60 2 hbm1201machine:steel_roof" >/dev/null
shape "6 -60 2" 'shape=[0.000,0.000,0.000..1.000,0.063,1.000] collision=[0.000,0.000,0.000..1.000,0.063,1.000]' "steel_roof shape"
rcon "setblock 7 -60 2 hbm1201machine:steel_beam" >/dev/null
shape "7 -60 2" 'shape=[0.438,0.000,0.438..0.563,1.000,0.563] collision=[0.438,0.000,0.438..0.563,1.000,0.563]' "steel_beam shape"

rcon "setblock 8 -60 2 hbm1201machine:spotlight_incandescent[facing=east]" >/dev/null
shape "8 -60 2" 'shape=[0.000,0.300,0.250..0.300,0.700,0.750] collision=[]' "spotlight cage shape/no collision"
rcon "setblock 9 -60 2 hbm1201machine:spotlight_fluoro[facing=east]" >/dev/null
shape "9 -60 2" 'shape=[0.000,0.000,0.000..0.200,1.000,1.000] collision=[]' "spotlight fluoro shape/no collision"
rcon "setblock 10 -60 2 hbm1201machine:spotlight_halogen[facing=east]" >/dev/null
shape "10 -60 2" 'shape=[0.000,0.250,0.150..0.400,0.750,0.850] collision=[]' "spotlight halogen shape/no collision"

rcon "setblock 11 -60 2 hbm1201machine:barbed_wire[facing=south]" >/dev/null
shape "11 -60 2" 'collision=[]' "barbed_wire no collision"
out=$(get "execute if block 11 -60 2 hbm1201machine:barbed_wire[facing=south]" | tee -a "$RCON_OUT")
if echo "$out" | grep -q 'Test passed'; then echo "  PASS barbed_wire facing state"; else echo "  FAIL barbed_wire facing state"; FAIL=1; fi

rcon "setblock 12 -60 2 hbm1201machine:deco_computer[facing=south]" >/dev/null
shape "12 -60 2" 'shape=[0.125,0.000,0.000..0.875,0.875,1.000] collision=[0.125,0.000,0.000..0.875,0.875,1.000]' "deco_computer shape"
rcon "setblock 13 -60 2 hbm1201machine:deco_toaster[facing=south]" >/dev/null
shape "13 -60 2" 'shape=[0.375,0.000,0.188..0.625,0.313,0.750] collision=[0.375,0.000,0.188..0.625,0.313,0.750]' "deco_toaster shape"
rcon "setblock 14 -60 2 hbm1201machine:tape_recorder[facing=south]" >/dev/null
shape "14 -60 2" 'shape=[0.000,0.000,0.000..0.875,1.000,1.000] collision=[0.000,0.000,0.000..0.875,1.000,1.000]' "tape_recorder shape"
rcon "setblock 15 -60 2 hbm1201machine:steel_poles[facing=east]" >/dev/null
shape "15 -60 2" 'shape=[0.125,0.000,0.125..0.875,1.000,0.875] collision=[0.125,0.000,0.125..0.875,1.000,0.875]' "steel_poles shape"
rcon "setblock 16 -60 2 hbm1201machine:pole_top[facing=south]" >/dev/null
shape "16 -60 2" 'shape=[0.250,0.000,0.250..0.750,0.375,0.750] collision=[0.250,0.000,0.250..0.750,0.375,0.750]' "pole_top shape"

rcon "setblock 2 -60 4 hbm1201machine:charger[facing=south]" >/dev/null
shape "2 -60 4" 'shape=[0.313,0.250,0.000..0.688,0.750,0.250] collision=[0.313,0.250,0.000..0.688,0.750,0.250]' "charger shape"
rcon "setblock 3 -60 4 hbm1201machine:filing_cabinet[facing=south]" >/dev/null
shape "3 -60 4" 'shape=[0.188,0.000,0.000..0.813,1.000,0.750] collision=[0.188,0.000,0.000..0.813,1.000,0.750]' "filing_cabinet shape"
rcon "setblock 4 -60 4 hbm1201machine:machine_storage_drum[facing=south]" >/dev/null
shape "4 -60 4" 'shape=[0.125,0.000,0.125..0.875,1.000,0.875] collision=[0.125,0.000,0.125..0.875,1.000,0.875]' "storage_drum shape"
rcon "setblock 5 -60 4 hbm1201machine:machine_tape_drive[facing=south]" >/dev/null
shape "5 -60 4" 'shape=[0.000,0.000,0.000..0.750,1.000,1.000] collision=[0.000,0.000,0.000..0.750,1.000,1.000]' "tape_drive shape"
rcon "setblock 6 -60 4 hbm1201machine:machine_microwave[facing=south]" >/dev/null
shape "6 -60 4" 'shape=[0.137,0.000,0.000..0.888,0.398,0.612] collision=[0.137,0.000,0.000..0.888,0.398,0.612]' "microwave shape"

rcon "setblock 7 -60 4 hbm1201machine:machine_difurnace_extension[facing=south]" >/dev/null
out=$(get "execute if block 7 -60 4 hbm1201machine:machine_difurnace_extension" | tee -a "$RCON_OUT")
if echo "$out" | grep -q 'Test passed'; then echo "  PASS difurnace_extension present"; else echo "  FAIL difurnace_extension: $out"; FAIL=1; fi

if grep -qE 'Parsing error loading recipe|Failed to parse recipe|Couldn.t parse recipe|Unknown block|Couldn.t load loot table|Exception ticking' "$LOG"; then
  echo "  FAIL server parse/tick errors"; grep -E 'Parsing error loading recipe|Failed to parse recipe|Couldn.t parse recipe|Unknown block|Couldn.t load loot table|Exception ticking' "$LOG" | head -8; FAIL=1
else
  echo "  PASS no server parse/tick errors"
fi

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[acceptance-b1] PASS" || echo "[acceptance-b1] FAIL"
exit "$FAIL"
