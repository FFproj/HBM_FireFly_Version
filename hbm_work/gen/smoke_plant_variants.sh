#!/usr/bin/env bash
# 868e: plant variant states, two-block plant_tall and three-part plant_reeds.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/plant-variants-$STAMP.log"
RCON_OUT="$LOG_DIR/plant-variants-$STAMP.rcon.txt"
UNIVERSE="$RUN/plant-variants-universe"
RCON_PORT="${RCON_PORT:-25714}"
RCON_PASS="${RCON_PASS:-hbmplant}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.plant-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe plant-variants-universe --world smoke" ) > "$LOG" 2>&1 &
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
for x in 4 5 6 7; do rcon "setblock $x -60 4 minecraft:grass_block" >/dev/null; done
rcon "setblock 4 -60 4 hbm1201nuclear:plant_dead[variant=4]" >/dev/null
rcon "setblock 5 -60 4 hbm1201nuclear:plant_flower[variant=5]" >/dev/null
rcon "setblock 6 -60 4 hbm1201nuclear:plant_tall[half=lower,variant=3]" >/dev/null
rcon "setblock 6 -59 4 hbm1201nuclear:plant_tall[half=upper,variant=3]" >/dev/null
rcon "setblock 7 -60 4 hbm1201nuclear:plant_reeds[part=0]" >/dev/null
rcon "setblock 7 -59 4 hbm1201nuclear:plant_reeds[part=1]" >/dev/null
rcon "setblock 7 -58 4 hbm1201nuclear:plant_reeds[part=2]" >/dev/null
sleep 2

check() { local label="$1" pos="$2" block="$3"; local out; out=$(get "execute if block $pos $block"); if echo "$out" | grep -q 'Test passed'; then echo "  PASS $label"; else echo "  FAIL $label: $out"; FAIL=1; fi; }
check "plant_dead variant 4" "4 -60 4" "hbm1201nuclear:plant_dead[variant=4]"
check "plant_flower variant 5" "5 -60 4" "hbm1201nuclear:plant_flower[variant=5]"
check "plant_tall lower" "6 -60 4" "hbm1201nuclear:plant_tall[half=lower,variant=3]"
check "plant_tall upper" "6 -59 4" "hbm1201nuclear:plant_tall[half=upper,variant=3]"
check "reeds bottom" "7 -60 4" "hbm1201nuclear:plant_reeds[part=0]"
check "reeds mid" "7 -59 4" "hbm1201nuclear:plant_reeds[part=1]"
check "reeds top" "7 -58 4" "hbm1201nuclear:plant_reeds[part=2]"

if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG"; then
  echo "  FAIL server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[plant-variants] PASS" || echo "[plant-variants] FAIL"
exit "$FAIL"
