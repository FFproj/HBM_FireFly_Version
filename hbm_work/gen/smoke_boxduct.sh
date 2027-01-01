#!/usr/bin/env bash
# 849 smoke: 15 box-duct blocks, shared BE, connection and filter inheritance.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/boxduct-$STAMP.log"
UNIVERSE="boxduct-universe"
RCON_PORT="${RCON_PORT:-25796}"
RCON_PASS="${RCON_PASS:-hbmboxduct}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE"
PROPS="$RUN/server.properties"; BAK="$RUN/server.properties.boxduct-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$BAK" || : > "$PROPS"
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop level-type minecraft:flat; set_prop generate-structures false
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
PID=""
cleanup() { if [ -n "$PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$PID" 2>/dev/null || true; fi; [ -f "$BAK" ] && mv "$BAK" "$PROPS"; }
trap cleanup EXIT
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }
rcon() { get "$*" >/dev/null; }
( cd "$MACH" && ./gradlew runServer --offline --args="--universe $UNIVERSE --world smoke" ) > "$LOG" 2>&1 &
PID=$!
e=0; while [ "$e" -lt 300 ]; do grep -q 'Done (' "$LOG" 2>/dev/null && break; kill -0 "$PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }; sleep 2; e=$((e+2)); done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 2
rcon "forceload add -2 -2 2 2"

fail=0
bad() { echo "  FAIL $1"; fail=$((fail+1)); }

# All 15 blocks register, place and carry the shared pipe BE.
i=0
for material in silver copper white; do
  for size in 0 1 2 3 4; do
    x=$((i * 2))
    rcon "setblock $x -60 0 hbm1201machine:fluid_duct_box_${material}_${size}"
    i=$((i+1))
  done
done
sleep 1
i=0
for material in silver copper white; do
  for size in 0 1 2 3 4; do
    x=$((i * 2))
    out=$(get "hbm pipe info $x -60 0")
    echo "$out" | grep -q "^\[pipe\]" || bad "boxduct ${material}_${size}: $out"
    i=$((i+1))
  done
done
[ "$fail" -eq 0 ] && echo "  PASS 15 box ducts place with pipe BE"

# Two adjacent silver_0 ducts connect like the plain pipe.
rcon "setblock 40 -60 0 hbm1201machine:fluid_duct_box_silver_0[north=false,east=true,south=false,west=false,up=false,down=false]"
rcon "setblock 41 -60 0 hbm1201machine:fluid_duct_box_silver_0[north=false,east=false,south=false,west=true,up=false,down=false]"
sleep 1
a=$(get "hbm pipe info 40 -60 0")
b=$(get "hbm pipe info 41 -60 0")
echo "$a" | grep -q 'links=E$' && echo "$b" | grep -q 'links=W$' \
  && echo "  PASS box duct connects" || { echo "  FAIL box duct links: $a / $b"; fail=$((fail+1)); }

# Filter inheritance: different labels split the two box ducts.
rcon "hbm pipe filter 40 -60 0 hbm1201resource:oil"
rcon "hbm pipe filter 41 -60 0 hbm1201resource:water"
sleep 1
a=$(get "hbm pipe info 40 -60 0")
b=$(get "hbm pipe info 41 -60 0")
echo "$a" | grep -q 'links=$' && echo "$b" | grep -q 'links=$' \
  && echo "  PASS box duct filter split" || { echo "  FAIL box duct filter: $a / $b"; fail=$((fail+1)); }

echo "===== boxduct smoke: $fail failure(s) ====="
echo "log: $LOG"
exit $fail
