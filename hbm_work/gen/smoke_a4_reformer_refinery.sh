#!/usr/bin/env bash
# A4 reformer/refinery server smoke: naphtha -> reformate/petroleum/hydrogen and
# hotoil -> heavyoil/naphtha/lightoil/petroleum, injected via NBT.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/a4-reformer-refinery-$STAMP.log"
RCON_OUT="$LOG_DIR/a4-reformer-refinery-$STAMP.rcon.txt"
UNIVERSE="$RUN/a4-reformer-refinery-universe"
RCON_PORT="${RCON_PORT:-25589}"
RCON_PASS="${RCON_PASS:-hbma4ref}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.a4-reformer-refinery-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe a4-reformer-refinery-universe --world smoke" ) > "$LOG" 2>&1 &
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

# --- catalytic reformer: naphtha -> reformate + petroleum + hydrogen (needs catalyst) ---------
rcon "setblock 4 -60 4 hbm1201machine:machine_catalytic_reformer[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {energy:1000000,behavior:{input_type:"hbm1201resource:naphtha",input:{FluidName:"hbm1201resource:naphtha",Amount:5000},inventory:{Size:11,Items:[{Slot:0b,id:"hbm1201resource:battery_lithium",Count:1b},{Slot:10b,id:"hbm1201resource:catalytic_converter",Count:1b}]}}}' >/dev/null
sleep 5
REF_O1="$(rcon "data get block 4 -60 4 behavior.o1")"
REF_O2="$(rcon "data get block 4 -60 4 behavior.o2")"
REF_O3="$(rcon "data get block 4 -60 4 behavior.o3")"
REF_MENU="$(rcon "hbm gui probe 4 -60 4")"
echo "$REF_O1"; echo "$REF_O2"; echo "$REF_O3"

# --- refinery: hotoil -> heavyoil + naphtha + lightoil + petroleum ----------------------------
rcon "setblock 10 -60 4 hbm1201machine:machine_refinery[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 10 -60 4 {energy:1000,behavior:{input_type:"hbm1201resource:hotoil",input:{FluidName:"hbm1201resource:hotoil",Amount:5000},inventory:{Size:13,Items:[{Slot:0b,id:"hbm1201resource:battery_lithium",Count:1b}]}}}' >/dev/null
sleep 5
REFN_HEAVY="$(rcon "data get block 10 -60 4 behavior.heavy")"
REFN_NAPHTA="$(rcon "data get block 10 -60 4 behavior.naphtha")"
REFN_LIGHT="$(rcon "data get block 10 -60 4 behavior.light")"
REFN_PETRO="$(rcon "data get block 10 -60 4 behavior.petroleum")"
REFN_MENU="$(rcon "hbm gui probe 10 -60 4")"
echo "$REFN_HEAVY"; echo "$REFN_NAPHTA"; echo "$REFN_LIGHT"; echo "$REFN_PETRO"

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
if echo "$REF_O1" | grep -q 'hbm1201resource:reformate' \
    && echo "$REF_O2" | grep -q 'hbm1201resource:petroleum' \
    && echo "$REF_O3" | grep -q 'hbm1201resource:hydrogen'; then
  echo "  PASS reformer produced reformate/petroleum/hydrogen"
else
  echo "  FAIL reformer outputs: $(echo "$REF_O1" | tail -1) / $(echo "$REF_O2" | tail -1) / $(echo "$REF_O3" | tail -1)"; FAIL=1
fi
if echo "$REFN_HEAVY" | grep -q 'hbm1201resource:heavyoil' \
    && echo "$REFN_NAPHTA" | grep -q 'hbm1201resource:naphtha' \
    && echo "$REFN_LIGHT" | grep -q 'hbm1201resource:lightoil' \
    && echo "$REFN_PETRO" | grep -q 'hbm1201resource:petroleum'; then
  echo "  PASS refinery produced heavyoil/naphtha/lightoil/petroleum"
else
  echo "  FAIL refinery outputs: $(echo "$REFN_HEAVY" | tail -1) / $(echo "$REFN_NAPHTA" | tail -1) / $(echo "$REFN_LIGHT" | tail -1) / $(echo "$REFN_PETRO" | tail -1)"; FAIL=1
fi
if echo "$REF_MENU" | grep -q 'custom menu CatalyticReformerMenu'; then
  echo "  PASS reformer menu"
else
  echo "  FAIL reformer menu: $(echo "$REF_MENU" | tail -1)"; FAIL=1
fi
if echo "$REFN_MENU" | grep -q 'custom menu RefineryMenu'; then
  echo "  PASS refinery menu"
else
  echo "  FAIL refinery menu: $(echo "$REFN_MENU" | tail -1)"; FAIL=1
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[a4-reformer-refinery] PASS" || echo "[a4-reformer-refinery] FAIL=$FAIL"
exit "$FAIL"
