#!/usr/bin/env bash
# P1e PUREX (分析/795).
#   A: long-lived waste + kerosene + nitric acid -> four isotope/waste outputs (100 ticks)
#   B: uranium fuel billet + 3 zirconium billets + nitric acid + hydrogen -> 4 UZH billets (600 ticks)
#   C: missing fluid -> no progress, inputs untouched
#   D: menu exposes energy/progress/tank data slots
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/purex-$STAMP.log"
RCON_OUT="$LOG_DIR/purex-$STAMP.rcon.txt"
UNIVERSE="$RUN/purex-universe"
RCON_PORT="${RCON_PORT:-25667}"
RCON_PASS="${RCON_PASS:-hbmpurex}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.purex-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe purex-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -16 -16 96 32" >/dev/null

# A: long-waste recycling.
rcon "setblock 4 -60 4 hbm1201machine:machine_purex[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {energy:1000000,behavior:{progress:0.0,inventory:{Size:13,Items:[{Slot:4b,id:"hbm1201machine:nuclear_waste_long",Count:1b}]},in0_type:"hbm1201resource:kerosene",in0:{FluidName:"hbm1201resource:kerosene",Amount:500},in1_type:"hbm1201resource:nitric_acid",in1:{FluidName:"hbm1201resource:nitric_acid",Amount:250}}}' >/dev/null

# B: UZH conversion (600 ticks at speed 1).
rcon "setblock 24 -60 4 hbm1201machine:machine_purex[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {energy:1000000,behavior:{progress:0.0,inventory:{Size:13,Items:[{Slot:4b,id:"hbm1201resource:billet_uranium_fuel",Count:1b},{Slot:5b,id:"hbm1201resource:billet_zirconium",Count:3b}]},in0_type:"hbm1201resource:nitric_acid",in0:{FluidName:"hbm1201resource:nitric_acid",Amount:1000},in1_type:"hbm1201resource:hydrogen",in1:{FluidName:"hbm1201resource:hydrogen",Amount:4000}}}' >/dev/null

# C: long waste without nitric acid.
rcon "setblock 44 -60 4 hbm1201machine:machine_purex[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 44 -60 4 {energy:1000000,behavior:{progress:0.0,inventory:{Size:13,Items:[{Slot:4b,id:"hbm1201machine:nuclear_waste_long",Count:1b}]},in0_type:"hbm1201resource:kerosene",in0:{FluidName:"hbm1201resource:kerosene",Amount:500}}}' >/dev/null

sleep 35
be_a=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
be_b=$(get "data get block 24 -60 4 behavior" | tee -a "$RCON_OUT")
be_c=$(get "data get block 44 -60 4 behavior" | tee -a "$RCON_OUT")
menu_a=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG"; then
  echo "  FAIL server/recipe exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
if echo "$be_a" | grep -q 'nugget_u238' && echo "$be_a" | grep -q 'nugget_pu239' \
  && echo "$be_a" | grep -q 'nuclear_waste_short_tiny' && ! echo "$be_a" | grep -q 'nuclear_waste_long'; then
  echo "  PASS long waste recycled into isotopes"
else
  echo "  FAIL long waste output: $(echo "$be_a" | tail -5)"; FAIL=1
fi
if echo "$be_b" | grep -qE 'id: "hbm1201resource:billet_uzh".*Count: 4b' \
  && ! echo "$be_b" | grep -q 'billet_uranium_fuel'; then
  echo "  PASS UZH recipe produced 4 billets"
else
  echo "  FAIL UZH output: $(echo "$be_b" | tail -5)"; FAIL=1
fi
if echo "$be_c" | grep -qE 'id: "hbm1201machine:nuclear_waste_long".*Count: 1b' \
  && ! echo "$be_c" | grep -q 'nugget_u238'; then
  echo "  PASS missing fluid left the input untouched"
else
  echo "  FAIL missing-fluid case: $(echo "$be_c" | tail -4)"; FAIL=1
fi
menu_a_data=$(echo "$menu_a" | grep -oE 'data=17:[0-9,-]+' | head -1)
if echo "$menu_a" | grep -q 'custom menu PurexMenu' && [ -n "$menu_a_data" ]; then
  echo "  PASS PUREX menu uses MenuDataBuilder ($menu_a_data)"
else
  echo "  FAIL PUREX menu probe: $menu_a"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[purex] PASS" || echo "[purex] FAIL"
exit "$FAIL"
