#!/usr/bin/env bash
# Crystallizer smoke (1053): input count consumption + fluid-aware recipe selection.
#   A: 16x scrap_oil + 100 mB radiosolvent -> 100x nugget_arsenic (requires count 16)
#   B: sand without fluid -> ingot_fiberglass (no-fluid fallback)
#   C: sand + 1000 mB colloid -> clay (fluid recipe wins over no-fluid recipe)
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/crystallizer-$STAMP.log"
RCON_OUT="$LOG_DIR/crystallizer-$STAMP.rcon.txt"
UNIVERSE="$RUN/crystallizer-universe"
RCON_PORT="${RCON_PORT:-25843}"
RCON_PASS="${RCON_PASS:-hbmcryst}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.cryst-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe crystallizer-universe --world smoke" ) > "$LOG" 2>&1 &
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

# A: scrap_oil x16 + radiosolvent 100.
rcon "setblock 4 -60 4 hbm1201machine:machine_crystallizer[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {energy:1000000,behavior:{inventory:{Size:5,Items:[{Slot:0b,id:"hbm1201resource:scrap_oil",Count:16b}]},tank_type:"hbm1201resource:radiosolvent",tank:{FluidName:"hbm1201resource:radiosolvent",Amount:100}}}' >/dev/null

# B: sand with no fluid -> ingot_fiberglass.
rcon "setblock 24 -60 4 hbm1201machine:machine_crystallizer[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 24 -60 4 {energy:1000000,behavior:{inventory:{Size:5,Items:[{Slot:0b,id:"minecraft:sand",Count:1b}]}}}' >/dev/null

# C: sand + colloid 1000 -> clay.
rcon "setblock 44 -60 4 hbm1201machine:machine_crystallizer[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 44 -60 4 {energy:1000000,behavior:{inventory:{Size:5,Items:[{Slot:0b,id:"minecraft:sand",Count:1b}]},tank_type:"hbm1201resource:colloid",tank:{FluidName:"hbm1201resource:colloid",Amount:1000}}}' >/dev/null

sleep 9
be_a=$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")
be_b=$(get "data get block 24 -60 4 behavior" | tee -a "$RCON_OUT")
be_c=$(get "data get block 44 -60 4 behavior" | tee -a "$RCON_OUT")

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
if echo "$be_a" | grep -qE 'id: "hbm1201resource:nugget_arsenic".*Count: 1b' && ! echo "$be_a" | grep -q 'scrap_oil'; then
  echo "  PASS scrap_oil x16 + radiosolvent -> 1x nugget_arsenic (count 16 consumed)"
else
  echo "  FAIL scrap_oil count recipe: $(echo "$be_a" | tail -4)"; FAIL=1
fi
if echo "$be_b" | grep -qE 'id: "hbm1201resource:ingot_fiberglass".*Count: 1b' && ! echo "$be_b" | grep -q 'minecraft:sand'; then
  echo "  PASS sand without fluid -> ingot_fiberglass"
else
  echo "  FAIL sand no-fluid recipe: $(echo "$be_b" | tail -4)"; FAIL=1
fi
if echo "$be_c" | grep -qE 'id: "minecraft:clay".*Count: 1b' && ! echo "$be_c" | grep -q 'ingot_fiberglass'; then
  echo "  PASS sand + colloid -> clay (fluid recipe selected)"
else
  echo "  FAIL sand colloid recipe: $(echo "$be_c" | tail -4)"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[crystallizer] PASS" || echo "[crystallizer] FAIL"
exit "$FAIL"
