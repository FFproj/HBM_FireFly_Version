#!/usr/bin/env bash
# Gas centrifuge smoke: UF6 chain regression + WATZ -> MUD stage (1050/1051).
#   A: UF6 2,000 mB -> stage uf6, 300 mB output, one u238 nugget
#   B: WATZ 2,000 mB -> stage MUD, powder_lead + dust, 500 mB MUD_HEAVY output
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/gascentrifuge-$STAMP.log"
RCON_OUT="$LOG_DIR/gascentrifuge-$STAMP.rcon.txt"
UNIVERSE="$RUN/gascentrifuge-universe"
RCON_PORT="${RCON_PORT:-25841}"
RCON_PASS="${RCON_PASS:-hbmgascent}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.gascent-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe gascentrifuge-universe --world smoke" ) > "$LOG" 2>&1 &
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

# A: UF6 regression.
rcon "setblock 4 -60 4 hbm1201machine:machine_gascent[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {energy:100000,behavior:{tank_type:"hbm1201resource:uf6",tank:{Fluid:"hbm1201resource:uf6",FluidName:"hbm1201resource:uf6",Amount:2000}}}' >/dev/null

# B: WATZ -> MUD stage.
rcon "setblock 24 -60 4 hbm1201machine:machine_gascent[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {energy:100000,behavior:{tank_type:"hbm1201resource:watz",tank:{Fluid:"hbm1201resource:watz",FluidName:"hbm1201resource:watz",Amount:2000}}}' >/dev/null

sleep 12
uf6_be=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
watz_be=$(get "data get block 24 -60 4 behavior" | tee -a "$RCON_OUT")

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
if echo "$uf6_be" | grep -q 'stage: "uf6"' && echo "$uf6_be" | grep -qE 'id: "hbm1201resource:nugget_u238".*Count: 1b'; then
  echo "  PASS UF6 processed through uf6 stage -> u238 nugget"
else
  echo "  FAIL UF6 regression: $(echo "$uf6_be" | tail -3)"; FAIL=1
fi
if echo "$watz_be" | grep -q 'stage: "MUD"' && echo "$watz_be" | grep -qE 'id: "hbm1201resource:powder_lead".*Count: 1b' && echo "$watz_be" | grep -qE 'id: "hbm1201resource:dust".*Count: 1b'; then
  echo "  PASS WATZ converted to MUD stage -> powder_lead + dust"
else
  echo "  FAIL WATZ->MUD: $(echo "$watz_be" | tail -4)"; FAIL=1
fi
if echo "$watz_be" | grep -q 'output: 500'; then
  echo "  PASS MUD produced 500 mB MUD_HEAVY output"
else
  echo "  FAIL MUD output amount: $(echo "$watz_be" | tail -4)"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[gascentrifuge] PASS" || echo "[gascentrifuge] FAIL"
exit "$FAIL"
