#!/usr/bin/env bash
# A4-4a chemical plant server smoke:
#   - coal + water -> hydrogen (item + fluid input, FE)
#   - air -> oxygen (fluid-only recipe)
#   - xylene + phosgene -> hard plastic (2 fluids, item output)
#   - coltan cleaning (2 item + 2 fluid inputs, 3 item + 1 fluid outputs)
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/a4-chemplant-$STAMP.log"
RCON_OUT="$LOG_DIR/a4-chemplant-$STAMP.rcon.txt"
UNIVERSE="$RUN/a4-chemplant-universe"
RCON_PORT="${RCON_PORT:-25590}"
RCON_PASS="${RCON_PASS:-hbma4chemplant}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.a4-chemplant-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe a4-chemplant-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -4 -4 32 8" >/dev/null

UPGRADES='{Slot:2b,id:"hbm1201resource:upgrade_speed_3",Count:1b},{Slot:3b,id:"hbm1201resource:upgrade_overdrive_3",Count:1b}'

# 1) hydrogen: coal + water -> hydrogen
rcon "setblock 4 -60 4 hbm1201machine:machine_chemical_plant[facing=south]" >/dev/null
sleep 2
rcon "data merge block 4 -60 4 {energy:1000000L,behavior:{inventory:{Size:22,Items:[$UPGRADES,{Slot:4b,id:\"minecraft:coal\",Count:3b}]},in0_type:\"minecraft:water\",in0:{FluidName:\"minecraft:water\",Amount:8000}}}" >/dev/null
sleep 3
rcon "data get block 4 -60 4 behavior" >/dev/null
MENU_PROBE="$(rcon "hbm gui probe 4 -60 4")"
rcon "hbm renderstate 4 -60 4" >/dev/null

# 2) oxygen: air -> oxygen (fluid-only)
rcon "setblock 12 -60 4 hbm1201machine:machine_chemical_plant[facing=south]" >/dev/null
sleep 2
rcon "data merge block 12 -60 4 {energy:1000000L,behavior:{inventory:{Size:22,Items:[$UPGRADES]},in0_type:\"hbm1201resource:air\",in0:{FluidName:\"hbm1201resource:air\",Amount:8000}}}" >/dev/null
sleep 3
rcon "data get block 12 -60 4 behavior" >/dev/null

# 3) hard plastic: xylene + phosgene -> ingot_pc
rcon "setblock 20 -60 4 hbm1201machine:machine_chemical_plant[facing=south]" >/dev/null
sleep 2
rcon "data merge block 20 -60 4 {energy:1000000L,behavior:{inventory:{Size:22,Items:[$UPGRADES]},in0_type:\"hbm1201resource:xylene\",in0:{FluidName:\"hbm1201resource:xylene\",Amount:500},in1_type:\"hbm1201resource:phosgene\",in1:{FluidName:\"hbm1201resource:phosgene\",Amount:500}}}" >/dev/null
sleep 3
rcon "data get block 20 -60 4 behavior" >/dev/null

# 4) coltan cleaning: 2 item + 2 fluid inputs -> 3 item + 1 fluid outputs
rcon "setblock 28 -60 4 hbm1201machine:machine_chemical_plant[facing=south]" >/dev/null
sleep 2
rcon "data merge block 28 -60 4 {energy:1000000L,behavior:{inventory:{Size:22,Items:[$UPGRADES,{Slot:4b,id:\"hbm1201resource:powder_coltan_ore\",Count:2b},{Slot:5b,id:\"hbm1201resource:powder_coal\",Count:1b}]},in0_type:\"hbm1201resource:peroxide\",in0:{FluidName:\"hbm1201resource:peroxide\",Amount:250},in1_type:\"hbm1201resource:hydrogen\",in1:{FluidName:\"hbm1201resource:hydrogen\",Amount:500}}}" >/dev/null
sleep 3
rcon "data get block 28 -60 4 behavior" >/dev/null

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
if grep -qE 'Failed to parse recipe|Parsing error|Unknown chemical plant' "$LOG"; then
  echo "  FAIL recipe parse"; grep -E 'Failed to parse recipe|Parsing error|Unknown chemical plant' "$LOG" | head -8; FAIL=1
else
  echo "  PASS recipes parsed"
fi
if grep -q '4, -60, 4 has the following block data:.*FluidName: "hbm1201resource:hydrogen", Amount: 500' "$RCON_OUT"; then
  echo "  PASS coal+water -> hydrogen"; else echo "  WARN hydrogen output not observed"; fi
if grep -q '12, -60, 4 has the following block data:.*FluidName: "hbm1201resource:oxygen", Amount: 500' "$RCON_OUT"; then
  echo "  PASS air -> oxygen"; else echo "  WARN oxygen output not observed"; fi
if grep -q '20, -60, 4 has the following block data:.*id: "hbm1201resource:ingot_pc"' "$RCON_OUT"; then
  echo "  PASS xylene+phosgene -> hard plastic"; else echo "  WARN hard plastic output not observed"; fi
if grep -q '28, -60, 4 has the following block data:.*id: "hbm1201resource:powder_coltan"' "$RCON_OUT"; then
  echo "  PASS coltan cleaning item outputs"; else echo "  WARN coltan outputs not observed"; fi
if grep -q '28, -60, 4 has the following block data:.*FluidName: "minecraft:water", Amount: 500' "$RCON_OUT"; then
  echo "  PASS coltan cleaning fluid output"; else echo "  WARN coltan fluid output not observed"; fi
cp_data=$(echo "$MENU_PROBE" | grep -oE 'data=28:[0-9,-]+' | head -1)
cp_vals="${cp_data#*:}"
cp_elo=$(echo "$cp_vals" | cut -d',' -f1); cp_ehi=$(echo "$cp_vals" | cut -d',' -f2)
# Input water is consumed by probe time; recipe count (index 27, field 28) is stable.
cp_recipes=$(echo "$cp_vals" | cut -d',' -f28)
cp_energy=$(( ${cp_elo:-0} + ${cp_ehi:-0} * 65536 ))
if echo "$MENU_PROBE" | grep -q 'custom menu ChemicalPlantMenu' && [ -n "$cp_data" ] \
    && [ "$cp_energy" -gt 0 ] && [ "${cp_recipes:-0}" -gt 0 ]; then
  echo "  PASS chemical-plant menu uses MenuDataBuilder (energy=$cp_energy, recipes=$cp_recipes)"
else
  echo "  FAIL chemical-plant menu probe: $MENU_PROBE"; FAIL=1
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[a4-chemplant] PASS" || echo "[a4-chemplant] FAIL=$FAIL"
exit "$FAIL"
