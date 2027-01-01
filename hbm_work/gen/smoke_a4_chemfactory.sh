#!/usr/bin/env bash
# A4-4b chemical factory server smoke: four independent modules at once, coolant loop, FE.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/a4-chemfactory-$STAMP.log"
RCON_OUT="$LOG_DIR/a4-chemfactory-$STAMP.rcon.txt"
UNIVERSE="$RUN/a4-chemfactory-universe"
RCON_PORT="${RCON_PORT:-25591}"
RCON_PASS="${RCON_PASS:-hbma4chemfactory}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.a4-chemfactory-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe a4-chemfactory-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -2 -2 12 12" >/dev/null

UPGRADES='{Slot:1b,id:"hbm1201resource:upgrade_speed_3",Count:1b},{Slot:2b,id:"hbm1201resource:upgrade_overdrive_3",Count:1b},{Slot:3b,id:"hbm1201resource:upgrade_power_3",Count:1b}'
ITEMS="$UPGRADES"
ITEMS="$ITEMS,{Slot:5b,id:\"minecraft:coal\",Count:2b}"
ITEMS="$ITEMS,{Slot:26b,id:\"hbm1201resource:powder_coltan_ore\",Count:2b},{Slot:27b,id:\"hbm1201resource:powder_coal\",Count:1b}"

TANKS='in0:{FluidName:"minecraft:water",Amount:8000},in0_type:"minecraft:water"'
TANKS="$TANKS,in3:{FluidName:\"hbm1201resource:air\",Amount:8000},in3_type:\"hbm1201resource:air\""
TANKS="$TANKS,in6:{FluidName:\"hbm1201resource:xylene\",Amount:500},in6_type:\"hbm1201resource:xylene\""
TANKS="$TANKS,in7:{FluidName:\"hbm1201resource:phosgene\",Amount:500},in7_type:\"hbm1201resource:phosgene\""
TANKS="$TANKS,in9:{FluidName:\"hbm1201resource:peroxide\",Amount:250},in9_type:\"hbm1201resource:peroxide\""
TANKS="$TANKS,in10:{FluidName:\"hbm1201resource:hydrogen\",Amount:500},in10_type:\"hbm1201resource:hydrogen\""
TANKS="$TANKS,water:{FluidName:\"minecraft:water\",Amount:4000},water_type:\"minecraft:water\""

rcon "setblock 4 -60 4 hbm1201machine:machine_chemical_factory[facing=south]" >/dev/null
sleep 3
rcon "data merge block 4 -60 4 {energy:4000000L,behavior:{inventory:{Size:32,Items:[$ITEMS]},$TANKS}}" >/dev/null
rcon "hbm renderstate 4 -60 4" >/dev/null
sleep 4
rcon "data get block 4 -60 4 behavior" >/dev/null
rcon "data get block 4 -60 4 energy" >/dev/null
MENU_PROBE="$(rcon "hbm gui probe 4 -60 4")"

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
  echo "  FAIL recipe parse"; grep -E 'Failed to parse recipe|Parsing error' "$LOG" | head -8; FAIL=1
else
  echo "  PASS recipes parsed"
fi
if grep -q '4, -60, 4 has the following block data:.*FluidName: "hbm1201resource:hydrogen", Amount: 500' "$RCON_OUT"; then
  echo "  PASS module 1 hydrogen"; else echo "  WARN module 1 output not observed"; fi
if grep -q '4, -60, 4 has the following block data:.*FluidName: "hbm1201resource:oxygen", Amount: 500' "$RCON_OUT"; then
  echo "  PASS module 2 oxygen"; else echo "  WARN module 2 output not observed"; fi
if grep -q '4, -60, 4 has the following block data:.*id: "hbm1201resource:ingot_pc"' "$RCON_OUT"; then
  echo "  PASS module 3 hard plastic"; else echo "  WARN module 3 output not observed"; fi
if grep -q '4, -60, 4 has the following block data:.*id: "hbm1201resource:powder_coltan"' "$RCON_OUT"; then
  echo "  PASS module 4 coltan cleaning"; else echo "  WARN module 4 output not observed"; fi
if grep -q '4, -60, 4 has the following block data:.*FluidName: "hbm1201resource:spentsteam"' "$RCON_OUT"; then
  echo "  PASS coolant produced spent steam"; else echo "  WARN coolant output not observed"; fi
if grep -q 'machine_chemical_factory.*working=true' "$RCON_OUT"; then
  echo "  PASS factory working state"; else echo "  WARN working state not observed"; fi
cf_data=$(echo "$MENU_PROBE" | grep -oE 'data=74:[0-9,-]+' | head -1)
cf_vals="${cf_data#*:}"
cf_elo=$(echo "$cf_vals" | cut -d',' -f1); cf_ehi=$(echo "$cf_vals" | cut -d',' -f2)
# Water is fully consumed by probe time; use the lps tank (index 72, the 73rd field).
cf_lps=$(echo "$cf_vals" | cut -d',' -f73)
cf_energy=$(( ${cf_elo:-0} + ${cf_ehi:-0} * 65536 ))
if echo "$MENU_PROBE" | grep -q 'custom menu ChemicalFactoryMenu' && [ -n "$cf_data" ] \
    && [ "$cf_energy" -gt 0 ] && [ "${cf_lps:-0}" -gt 0 ]; then
  echo "  PASS chemical-factory menu uses MenuDataBuilder (energy=$cf_energy, lps=$cf_lps)"
else
  echo "  FAIL chemical-factory menu probe: $MENU_PROBE"; FAIL=1
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[a4-chemfactory] PASS" || echo "[a4-chemfactory] FAIL=$FAIL"
exit "$FAIL"
