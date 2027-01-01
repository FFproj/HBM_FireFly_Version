#!/usr/bin/env bash
# P0g food/drink/medical recipes (分析/808): every crafting recipe resolves to its result.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/food-recipes-$STAMP.log"
RCON_OUT="$LOG_DIR/food-recipes-$STAMP.rcon.txt"
UNIVERSE="$RUN/food-recipes-universe"
RCON_PORT="${RCON_PORT:-25680}"
RCON_PASS="${RCON_PASS:-hbmfoodrecipes}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.foodrecipes-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe food-recipes-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

FAIL=0
check_recipe() {
  local id="$1" item="$2" count="$3" out
  out=$(get "hbm radar recipe $id" | tee -a "$RCON_OUT")
  if echo "$out" | grep -qE "result=$item count=$count"; then
    echo "  PASS recipe $id"
  else
    echo "  FAIL recipe $id: $out"; FAIL=1
  fi
}

check_recipe "hbm1201machine:food/can_empty" "hbm1201resource:can_empty" 1
check_recipe "hbm1201machine:food/bottle_empty" "hbm1201resource:bottle_empty" 6
check_recipe "hbm1201machine:food/bottle2_empty" "hbm1201resource:bottle2_empty" 6
check_recipe "hbm1201machine:food/quesadilla" "hbm1201resource:quesadilla" 3
check_recipe "hbm1201machine:food/syringe_empty" "hbm1201resource:syringe_empty" 6
check_recipe "hbm1201machine:food/syringe_metal_empty" "hbm1201resource:syringe_metal_empty" 6
check_recipe "hbm1201machine:food/syringe_metal_stimpak" "hbm1201resource:syringe_metal_stimpak" 1
check_recipe "hbm1201machine:food/syringe_metal_medx" "hbm1201resource:syringe_metal_medx" 1
check_recipe "hbm1201machine:food/syringe_metal_psycho" "hbm1201resource:syringe_metal_psycho" 1
check_recipe "hbm1201machine:food/syringe_metal_super" "hbm1201resource:syringe_metal_super" 1
check_recipe "hbm1201machine:food/med_bag" "hbm1201resource:med_bag" 1
check_recipe "hbm1201machine:food/can_smart" "hbm1201resource:can_smart" 1
check_recipe "hbm1201machine:food/can_mrsugar" "hbm1201resource:can_mrsugar" 1
check_recipe "hbm1201machine:food/can_overcharge" "hbm1201resource:can_overcharge" 1
check_recipe "hbm1201machine:food/bottle_nuka" "hbm1201resource:bottle_nuka" 1
check_recipe "hbm1201machine:food/bottle_cherry" "hbm1201resource:bottle_cherry" 1
check_recipe "hbm1201machine:food/bottle_quantum" "hbm1201resource:bottle_quantum" 1
check_recipe "hbm1201machine:food/bottle_sparkle" "hbm1201resource:bottle_sparkle" 1
check_recipe "hbm1201machine:food/bottle_rad" "hbm1201resource:bottle_rad" 1
check_recipe "hbm1201machine:food/bottle2_korl" "hbm1201resource:bottle2_korl" 1
check_recipe "hbm1201machine:food/bottle2_fritz" "hbm1201resource:bottle2_fritz" 1

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG"; then
  echo "  FAIL server/recipe exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[food-recipes] PASS" || echo "[food-recipes] FAIL"
exit "$FAIL"
