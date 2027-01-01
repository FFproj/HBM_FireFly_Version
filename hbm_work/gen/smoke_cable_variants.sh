#!/usr/bin/env bash
# 850 smoke: classic cable + five box cables.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/cable-variants-$STAMP.log"
UNIVERSE="cable-variants-universe"
RCON_PORT="${RCON_PORT:-25799}"
RCON_PASS="${RCON_PASS:-hbmcablevar}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE"
PROPS="$RUN/server.properties"; BAK="$RUN/server.properties.cablevar-bak"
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

rcon "setblock 0 -60 0 hbm1201machine:red_cable_classic[north=false,east=true,south=false,west=false,up=false,down=false]"
rcon "setblock 1 -60 0 hbm1201machine:red_cable_classic[north=false,east=false,south=false,west=true,up=false,down=false]"
sleep 1
a=$(get "hbm cable info 0 -60 0")
b=$(get "hbm cable info 1 -60 0")
echo "$a" | grep -q 'tier=LV' && echo "$a" | grep -q 'links=E$' \
  && echo "  PASS classic cable east" || bad "classic: $a"
echo "$b" | grep -q 'links=W$' && echo "  PASS classic cable west" || bad "classic: $b"

for size in 0 1 2 3 4; do
  x=$((size * 2 + 10))
  rcon "setblock $x -60 0 hbm1201machine:red_cable_box_${size}"
  sleep 0.2
  out=$(get "hbm cable info $x -60 0")
  echo "$out" | grep -q 'tier=LV' || bad "box cable $size: $out"
done
[ "$fail" -eq 0 ] && echo "  PASS five box cables carry LV cable BE"

echo "===== cable variants smoke: $fail failure(s) ====="
echo "log: $LOG"
exit $fail
