#!/usr/bin/env bash
# 849c smoke: single-face fluid/exhaust pipe anchors.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/anchor-$STAMP.log"
UNIVERSE="anchor-universe"
RCON_PORT="${RCON_PORT:-25798}"
RCON_PASS="${RCON_PASS:-hbmanchor}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE"
PROPS="$RUN/server.properties"; BAK="$RUN/server.properties.anchor-bak"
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

# Anchor mounted with FACING=UP: open side DOWN.
rcon "setblock 0 -60 0 hbm1201machine:pipe_anchor[facing=up]"
rcon "setblock 0 -61 0 hbm1201machine:fluid_pipe[north=false,east=false,south=false,west=false,up=true,down=false]"
rcon "setblock 0 -59 0 hbm1201machine:fluid_pipe[north=false,east=false,south=false,west=false,up=false,down=false]"
sleep 1
anchor=$(get "hbm pipe info 0 -60 0")
below=$(get "hbm pipe info 0 -61 0")
above=$(get "hbm pipe info 0 -59 0")
echo "$anchor" | grep -q 'links=D$' && echo "  PASS anchor open side down" || bad "anchor: $anchor"
echo "$below" | grep -q 'links=U$' && echo "  PASS pipe below connects" || bad "below: $below"
echo "$above" | grep -q 'links=$' && echo "  PASS anchor top is closed" || bad "above: $above"

# Exhaust anchor defaults to the smoke tag.
rcon "setblock 4 -60 0 hbm1201machine:exhaust_pipe_anchor[facing=up]"
sleep 1
ea=$(get "hbm pipe info 4 -60 0")
echo "$ea" | grep -q 'filter=TAG:hbm1201resource:smoke' && echo "  PASS exhaust anchor smoke filter" || bad "exhaust anchor: $ea"

echo "===== anchor smoke: $fail failure(s) ====="
echo "log: $LOG"
exit $fail
