#!/usr/bin/env bash
# soyuz_capsule: 19-slot container shell (18 cargo + 1 module slot), 176x168 GUI.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/soyuzcapsule-$STAMP.log"
RCON_OUT="$LOG_DIR/soyuzcapsule-$STAMP.rcon.txt"
UNIVERSE="$RUN/soyuzcapsule-universe"
RCON_PORT="${RCON_PORT:-25628}"
RCON_PASS="${RCON_PASS:-hbmsoyuzcapsule}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.soyuzcapsule-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe soyuzcapsule-universe --world smoke" ) > "$LOG" 2>&1 &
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
rcon "setblock 4 -60 4 hbm1201machine:soyuz_capsule[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{inventory:{Size:19,Items:[{Slot:0b,id:"minecraft:iron_ingot",Count:3b},{Slot:18b,id:"minecraft:gold_ingot",Count:1b}]}}}' >/dev/null
sleep 1

BE="$(get "data get block 4 -60 4 behavior" | tee -a "$RCON_OUT")"
if echo "$BE" | grep -q 'Size: 19'; then
  echo "  PASS capsule: 19-slot inventory"
else
  echo "  FAIL capsule: inventory size: $BE"; FAIL=$((FAIL+1))
fi
if echo "$BE" | grep -q 'Slot: 0' && echo "$BE" | grep -q 'Slot: 18'; then
  echo "  PASS capsule: cargo and module slots persisted"
else
  echo "  FAIL capsule: slots missing: $BE"; FAIL=$((FAIL+1))
fi

# Regression (2026-11-11): a capsule spawned with no payload must land without crashing. The old
# ItemStack[18] started null and ItemStackHandler rejects null, so the landing tick NPE'd.
# Superflat surface is grass at -61; spawn over the forceloaded area and let it fall to -60.
rcon "summon hbm1201machine:soyuz_capsule_entity 8 -40 8" >/dev/null
sleep 8
LANDED="$(get "data get block 8 -60 8 behavior.inventory" | tee -a "$RCON_OUT")"
if echo "$LANDED" | grep -q 'Size: 19'; then
  echo "  PASS capsule: empty-payload capsule lands without crashing"
else
  echo "  FAIL capsule: empty-payload landing: $LANDED"; FAIL=$((FAIL+1))
fi

echo "===== soyuz capsule smoke: $FAIL failure(s) ====="
exit $FAIL
