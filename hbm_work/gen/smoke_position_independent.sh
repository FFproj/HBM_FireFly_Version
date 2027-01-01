#!/usr/bin/env bash
# Position-independent input smoke:
#   plant: coal in slot 6 + water in tank 2 (instead of slot 4/tank 0)
#   factory: coal in slot 7 + water in tank 2 (module 1)
#   plant: hard plastic with xylene/phosgene swapped across tank 1/2
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/pos-independent-$STAMP.log"
RCON_OUT="$LOG_DIR/pos-independent-$STAMP.rcon.txt"
UNIVERSE="$RUN/pos-independent-universe"
RCON_PORT="${RCON_PORT:-25592}"
RCON_PASS="${RCON_PASS:-hbmposind}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.pos-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe pos-independent-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -4 -4 20 12" >/dev/null

UPGRADES='{Slot:2b,id:"hbm1201resource:upgrade_speed_3",Count:1b},{Slot:3b,id:"hbm1201resource:upgrade_overdrive_3",Count:1b}'

# 1) plant hydrogen: coal in slot 6, water in tank 2
rcon "setblock 4 -60 4 hbm1201machine:machine_chemical_plant[facing=south]" >/dev/null
sleep 2
rcon "data merge block 4 -60 4 {energy:1000000L,behavior:{inventory:{Size:22,Items:[$UPGRADES,{Slot:6b,id:\"minecraft:coal\",Count:2b}]},in2_type:\"minecraft:water\",in2:{FluidName:\"minecraft:water\",Amount:8000}}}" >/dev/null
sleep 3
rcon "data get block 4 -60 4 behavior" >/dev/null

# 2) plant hard plastic: xylene in tank 2, phosgene in tank 1
rcon "setblock 10 -60 4 hbm1201machine:machine_chemical_plant[facing=south]" >/dev/null
sleep 2
rcon "data merge block 10 -60 4 {energy:1000000L,behavior:{inventory:{Size:22,Items:[$UPGRADES]},in1_type:\"hbm1201resource:phosgene\",in1:{FluidName:\"hbm1201resource:phosgene\",Amount:500},in2_type:\"hbm1201resource:xylene\",in2:{FluidName:\"hbm1201resource:xylene\",Amount:500}}}" >/dev/null
sleep 3
rcon "data get block 10 -60 4 behavior" >/dev/null

# 3) factory module 1 hydrogen: coal in slot 7, water in tank 2
rcon "setblock 18 -60 4 hbm1201machine:machine_chemical_factory[facing=south]" >/dev/null
sleep 3
rcon "data merge block 18 -60 4 {energy:2000000L,behavior:{inventory:{Size:32,Items:[{Slot:1b,id:\"hbm1201resource:upgrade_speed_3\",Count:1b},{Slot:2b,id:\"hbm1201resource:upgrade_overdrive_3\",Count:1b},{Slot:7b,id:\"minecraft:coal\",Count:2b}]},in2_type:\"minecraft:water\",in2:{FluidName:\"minecraft:water\",Amount:8000},water_type:\"minecraft:water\",water:{FluidName:\"minecraft:water\",Amount:4000}}}" >/dev/null
sleep 3
rcon "data get block 18 -60 4 behavior" >/dev/null

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi
if grep -q '4, -60, 4 has the following block data:.*FluidName: "hbm1201resource:hydrogen", Amount: 500' "$RCON_OUT"; then
  echo "  PASS plant: coal slot 6 + water tank 2 -> hydrogen"; else echo "  FAIL plant swapped positions"; FAIL=1; fi
if grep -q '10, -60, 4 has the following block data:.*id: "hbm1201resource:ingot_pc"' "$RCON_OUT"; then
  echo "  PASS plant: xylene/phosgene swapped -> hard plastic"; else echo "  FAIL plant swapped fluids"; FAIL=1; fi
if grep -q '18, -60, 4 has the following block data:.*FluidName: "hbm1201resource:hydrogen", Amount: 500' "$RCON_OUT"; then
  echo "  PASS factory: coal slot 7 + water tank 2 -> hydrogen"; else echo "  FAIL factory swapped positions"; FAIL=1; fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[pos-independent] PASS" || echo "[pos-independent] FAIL=$FAIL"
exit "$FAIL"
