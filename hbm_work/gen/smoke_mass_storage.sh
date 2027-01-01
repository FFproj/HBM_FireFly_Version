#!/usr/bin/env bash
# mass_storage: stockpile counter, type filter, output toggle and per-variant capacity.
#   iron block: 64 iron ingots -> stock 64; output on -> slot 2 gets 64, stock 0;
#   wood block: capacity 100 -> two 64-stacks clamp at 100 (28 left in the input slot);
#   steel block: a mismatched item never enters the stockpile.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/massstorage-$STAMP.log"
RCON_OUT="$LOG_DIR/massstorage-$STAMP.rcon.txt"
UNIVERSE="$RUN/massstorage-universe"
RCON_PORT="${RCON_PORT:-25626}"
RCON_PASS="${RCON_PASS:-hbmmassstorage}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.massstorage-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe massstorage-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 16 16" >/dev/null

FAIL=0
# --- iron variant: stockpile + output -------------------------------------------------------
rcon "setblock 4 -60 4 hbm1201machine:mass_storage[variant=iron,facing=south]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{inventory:{Size:3,Items:[{Slot:0b,id:"minecraft:iron_ingot",Count:64b},{Slot:1b,id:"minecraft:iron_ingot",Count:1b}]}}}' >/dev/null
sleep 2
IRON="$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")"
if echo "$IRON" | grep -q 'stock: 64'; then
  echo "  PASS mass_storage: 64 iron ingots stored"
else
  echo "  FAIL mass_storage: stock not 64: $IRON"; FAIL=$((FAIL+1))
fi

rcon 'data merge block 4 -60 4 {behavior:{output:1b}}' >/dev/null
sleep 2
OUT="$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")"
if echo "$OUT" | grep -q 'stock: 0' && echo "$OUT" | grep -q 'Slot: 2' \
   && echo "$OUT" | grep -Eq 'Count: 64b'; then
  echo "  PASS mass_storage: output slot filled 64 and stock cleared"
else
  echo "  FAIL mass_storage: output did not fill: $OUT"; FAIL=$((FAIL+1))
fi

# --- wood variant: capacity 100 ------------------------------------------------------------
rcon "setblock 6 -60 4 hbm1201machine:mass_storage[variant=wood,facing=south]" >/dev/null
sleep 1
rcon 'data merge block 6 -60 4 {behavior:{inventory:{Size:3,Items:[{Slot:0b,id:"minecraft:iron_ingot",Count:64b},{Slot:1b,id:"minecraft:iron_ingot",Count:1b}]}}}' >/dev/null
sleep 2
rcon 'data merge block 6 -60 4 {behavior:{inventory:{Size:3,Items:[{Slot:0b,id:"minecraft:iron_ingot",Count:64b},{Slot:1b,id:"minecraft:iron_ingot",Count:1b}]}}}' >/dev/null
sleep 2
WOOD="$(get "data get block 6 -60 4 behavior" | tee -a "$RCON_OUT")"
if echo "$WOOD" | grep -q 'stock: 100'; then
  echo "  PASS mass_storage: wood variant capped at 100"
else
  echo "  FAIL mass_storage: wood capacity not enforced: $WOOD"; FAIL=$((FAIL+1))
fi

# --- steel variant: mismatched type rejected ----------------------------------------------
rcon "setblock 8 -60 4 hbm1201machine:mass_storage[variant=steel,facing=south]" >/dev/null
sleep 1
rcon 'data merge block 8 -60 4 {behavior:{inventory:{Size:3,Items:[{Slot:0b,id:"minecraft:gold_ingot",Count:64b},{Slot:1b,id:"minecraft:iron_ingot",Count:1b}]}}}' >/dev/null
sleep 2
STEEL="$(get "data get block 8 -60 4 behavior" | tee -a "$RCON_OUT")"
if echo "$STEEL" | grep -q 'stock: 0'; then
  echo "  PASS mass_storage: mismatched item rejected"
else
  echo "  FAIL mass_storage: mismatched item entered: $STEEL"; FAIL=$((FAIL+1))
fi

echo "===== mass storage smoke: $FAIL failure(s) ====="
exit $FAIL
