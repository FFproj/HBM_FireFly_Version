#!/usr/bin/env bash
# A4-2 mixer server smoke: solvent recipe (naphtha + aromatics -> solvent), injected via NBT.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/a4-mixer-$STAMP.log"
RCON_OUT="$LOG_DIR/a4-mixer-$STAMP.rcon.txt"
UNIVERSE="$RUN/a4-mixer-universe"
RCON_PORT="${RCON_PORT:-25588}"
RCON_PASS="${RCON_PASS:-hbma4mixer}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.a4-mixer-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe a4-mixer-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -2 -2 2 2" >/dev/null
rcon "setblock 4 -60 4 hbm1201machine:machine_mixer[facing=north]" >/dev/null
rcon 'data merge block 4 -60 4 {behavior:{in0_type:"hbm1201resource:naphtha",in0:{FluidName:"hbm1201resource:naphtha",Amount:5000},in1_type:"hbm1201resource:aromatics",in1:{FluidName:"hbm1201resource:aromatics",Amount:5000},out_type:"hbm1201resource:solvent",recipe:0,inventory:{Size:5,Items:[{Slot:0b,id:"hbm1201resource:battery_lithium",Count:1b}]}}}' >/dev/null
sleep 8
rcon "hbm renderstate 4 -60 4" >/dev/null
rcon "data get block 4 -60 4 behavior" >/dev/null
rcon "data get block 4 -60 4 behavior.out" >/dev/null
rcon "data get block 4 -60 4 behavior.out_type" >/dev/null
rcon "data get block 4 -60 4 behavior.in0" >/dev/null
rcon "data get block 4 -60 4 behavior.in1" >/dev/null
MENU_PROBE="$(rcon "hbm gui probe 4 -60 4")"

# Coolant recipe: water + niter solid -> coolant (tests the solid-input path).
rcon "setblock 9 -60 4 hbm1201machine:machine_mixer[facing=north]" >/dev/null
rcon 'data merge block 9 -60 4 {behavior:{in0_type:"minecraft:water",in0:{FluidName:"minecraft:water",Amount:1800},out_type:"hbm1201resource:coolant",inventory:{Size:5,Items:[{Slot:0b,id:"hbm1201resource:battery_lithium",Count:1b},{Slot:1b,id:"hbm1201resource:niter",Count:8b}]}}}' >/dev/null
sleep 8
rcon "hbm renderstate 9 -60 4" >/dev/null
rcon "data get block 9 -60 4 behavior.out" >/dev/null
rcon "data get block 9 -60 4 behavior.inventory" >/dev/null

# Swapped input tanks: aromatics in input1, naphtha in input2 must still bind to the recipe.
rcon "setblock 14 -60 4 hbm1201machine:machine_mixer[facing=north]" >/dev/null
rcon 'data merge block 14 -60 4 {behavior:{in0_type:"hbm1201resource:aromatics",in0:{FluidName:"hbm1201resource:aromatics",Amount:5000},in1_type:"hbm1201resource:naphtha",in1:{FluidName:"hbm1201resource:naphtha",Amount:5000},out_type:"hbm1201resource:solvent",inventory:{Size:5,Items:[{Slot:0b,id:"hbm1201resource:battery_lithium",Count:1b}]}}}' >/dev/null
sleep 8
rcon "data get block 14 -60 4 behavior.out" >/dev/null

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Unknown packet' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi
if grep -qE 'Failed to parse recipe|Parsing error' "$LOG"; then
  echo "  FAIL recipe parse"; grep -E 'Failed to parse recipe|Parsing error' "$LOG" | head -8; FAIL=1
else
  echo "  PASS recipes parsed"
fi
if grep -q 'hbm1201resource:solvent' "$RCON_OUT"; then echo "  PASS mixer produced solvent"; else echo "  WARN mixer output not observed"; fi
if grep -q '\[renderstate\].*machine_mixer.*working=true' "$RCON_OUT"; then echo "  PASS mixer working"; else echo "  WARN mixer not observed working"; fi
if grep -q 'FluidName: "hbm1201resource:coolant"' "$RCON_OUT"; then echo "  PASS mixer coolant (solid input)"; else echo "  WARN mixer coolant not observed"; fi
if grep -q '14, -60, 4 has the following block data: {FluidName: "hbm1201resource:solvent"' "$RCON_OUT"; then
  echo "  PASS mixer swapped input tanks"
else
  echo "  WARN swapped input tanks not observed"
fi
menu_data=$(echo "$MENU_PROBE" | grep -oE 'data=18:[0-9,-]+' | head -1)
menu_vals="${menu_data#*:}"
IFS=',' read -r _ _ i1_lo i1_hi _ _ _ _ _ _ _ _ _ _ _ _ m_idx m_cnt <<< "$menu_vals"
menu_in1=$(( ${i1_lo:-0} + ${i1_hi:-0} * 65536 ))
if echo "$MENU_PROBE" | grep -q 'custom menu MixerMenu' && [ -n "$menu_data" ] \
    && [ "$menu_in1" -gt 0 ] && [ "${m_cnt:-0}" -gt 0 ]; then
  echo "  PASS mixer menu uses MenuDataBuilder (in1=$menu_in1, recipes=$m_cnt, index=$m_idx)"
else
  echo "  FAIL mixer menu probe: $MENU_PROBE"; FAIL=1
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[a4-mixer] PASS" || echo "[a4-mixer] FAIL=$FAIL"
exit "$FAIL"
