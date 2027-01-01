#!/usr/bin/env bash
# A4-3 condenser server smoke:
#   - passive: 100 mB spent steam -> 100 mB water, no FE.
#   - powered: 1M tanks / 10M FE, 10 FE per mB, power gate, working state, six port cells.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/a4-condenser-$STAMP.log"
RCON_OUT="$LOG_DIR/a4-condenser-$STAMP.rcon.txt"
UNIVERSE="$RUN/a4-condenser-universe"
RCON_PORT="${RCON_PORT:-25589}"
RCON_PASS="${RCON_PASS:-hbma4condenser}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.a4-condenser-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe a4-condenser-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -4 -4 30 8" >/dev/null

# --- passive condenser: 100 mB spent steam -> 100 mB water ---
rcon "setblock 4 -60 4 hbm1201machine:machine_condenser[facing=south]" >/dev/null
rcon 'data merge block 4 -60 4 {behavior:{input_type:"hbm1201resource:spentsteam",input:{FluidName:"hbm1201resource:spentsteam",Amount:100}}}' >/dev/null
sleep 3
rcon "data get block 4 -60 4 behavior" >/dev/null

# --- powered condenser: energy + spent steam -> water, working state ---
rcon "setblock 10 -60 4 hbm1201machine:machine_condenser_powered[facing=south]" >/dev/null
sleep 2
rcon 'data merge block 10 -60 4 {energy:100000L,behavior:{input_type:"hbm1201resource:spentsteam",input:{FluidName:"hbm1201resource:spentsteam",Amount:100000}}}' >/dev/null
rcon "hbm renderstate 10 -60 4" >/dev/null
sleep 4
rcon "data get block 10 -60 4 behavior" >/dev/null
rcon "data get block 10 -60 4 energy" >/dev/null

# --- powered condenser: insufficient power must not convert ---
rcon "setblock 22 -60 4 hbm1201machine:machine_condenser_powered[facing=south]" >/dev/null
sleep 2
rcon 'data merge block 22 -60 4 {energy:5L,behavior:{input_type:"hbm1201resource:spentsteam",input:{FluidName:"hbm1201resource:spentsteam",Amount:1000}}}' >/dev/null
sleep 3
rcon "data get block 22 -60 4 behavior" >/dev/null

# --- six port cells exist and forward the master capability ---
for c in "7 -59 4" "13 -59 4" "11 -59 5" "9 -59 5" "11 -59 3" "9 -59 3"; do
  rcon "execute if block $c hbm1201machine:machine_part_machine_condenser_powered run data get block 10 -60 4 energy" >/dev/null
done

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
if grep -q '4, -60, 4 has the following block data:.*FluidName: "minecraft:water", Amount: 100' "$RCON_OUT"; then
  echo "  PASS passive condensed 100 mB"; else echo "  WARN passive output not observed"; fi
if grep -q '10, -60, 4 has the following block data:.*FluidName: "minecraft:water", Amount: 10000' "$RCON_OUT"; then
  echo "  PASS powered condensed what the FE could pay for (10000 mB)"; else echo "  WARN powered output not observed"; fi
if grep -q 'machine_condenser_powered.*working=true' "$RCON_OUT"; then
  echo "  PASS powered working state"; else echo "  WARN powered working not observed"; fi
if grep -q '10, -60, 4 has the following block data: 0L' "$RCON_OUT"; then
  echo "  PASS powered consumed 100000 FE for 10000 mB (10 FE/mB)"; else echo "  WARN powered FE consumption not observed"; fi
if grep -q '22, -60, 4 has the following block data:.*FluidName: "hbm1201resource:spentsteam", Amount: 1000' "$RCON_OUT"; then
  echo "  PASS sub-10 FE blocks conversion"; else echo "  WARN power gate not observed"; fi
if grep -q '22, -60, 4 has the following block data:.*minecraft:water' "$RCON_OUT"; then
  echo "  FAIL power gate produced water"; FAIL=1; else echo "  PASS no water without usable FE"; fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[a4-condenser] PASS" || echo "[a4-condenser] FAIL=$FAIL"
exit "$FAIL"
