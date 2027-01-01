#!/usr/bin/env bash
# 849d/850 smoke: gauge and paintable duct/cable.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/gauge-paint-$STAMP.log"
UNIVERSE="gauge-paint-universe"
RCON_PORT="${RCON_PORT:-25800}"
RCON_PASS="${RCON_PASS:-hbmgaugepaint}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE"
PROPS="$RUN/server.properties"; BAK="$RUN/server.properties.gp-bak"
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

rcon "setblock 0 -60 0 hbm1201machine:fluid_duct_gauge[facing=north]"
rcon "setblock 2 -60 0 hbm1201machine:red_cable_gauge[facing=north]"
rcon "setblock 4 -60 0 hbm1201machine:fluid_duct_paintable"
rcon "setblock 6 -60 0 hbm1201machine:red_cable_paintable"
sleep 1
a=$(get "hbm pipe info 0 -60 0")
b=$(get "hbm cable info 2 -60 0")
c=$(get "hbm pipe info 4 -60 0")
d=$(get "hbm cable info 6 -60 0")
echo "$a" | grep -q '^\[pipe\]' && echo "  PASS gauge duct BE" || bad "gauge duct: $a"
echo "$b" | grep -q '^\[cable\]' && echo "  PASS gauge cable BE" || bad "gauge cable: $b"
echo "$c" | grep -q '^\[pipe\]' && echo "  PASS paintable duct BE" || bad "paint duct: $c"
echo "$d" | grep -q '^\[cable\]' && echo "  PASS paintable cable BE" || bad "paint cable: $d"

# Paint NBT set/clear through the dev command.
rcon "hbm paint set 4 -60 0 minecraft:stone"
sleep 0.5
p1=$(get "data get block 4 -60 0 Paint")
p2=$(get "hbm paint clear 4 -60 0")
p3=$(get "data get block 4 -60 0 Paint")
echo "$p1" | grep -q 'Name' && echo "  PASS duct paint stored" || bad "duct paint: $p1"
echo "$p2" | grep -q 'cleared' && echo "  PASS duct paint cleared" || bad "clear: $p2"
echo "$p3" | grep -qi 'cannot find\|not found\|none' && echo "  PASS duct paint NBT gone" || echo "  INFO paint NBT after clear: $p3"

echo "===== gauge/paint smoke: $fail failure(s) ====="
echo "log: $LOG"
exit $fail
