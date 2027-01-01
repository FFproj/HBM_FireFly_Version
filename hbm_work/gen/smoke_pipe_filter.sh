#!/usr/bin/env bash
# 848 smoke: three pipe skins + optional pipe-level filter isolation.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/pipe-filter-$STAMP.log"
UNIVERSE="pipe-filter-universe"
RCON_PORT="${RCON_PORT:-25795}"
RCON_PASS="${RCON_PASS:-hbmpipefilter}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE"
PROPS="$RUN/server.properties"; BAK="$RUN/server.properties.pipefilter-bak"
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
pass() { echo "  PASS $1"; }
bad() { echo "  FAIL $1"; fail=$((fail+1)); }

# Two adjacent pipes with explicit arms; both start universal (skin 0).
rcon "setblock 0 -60 0 hbm1201machine:fluid_pipe[north=false,east=true,south=false,west=false,up=false,down=false,skin=0]"
rcon "setblock 1 -60 0 hbm1201machine:fluid_pipe[north=false,east=false,south=false,west=true,up=false,down=false,skin=0]"
sleep 1
info0=$(get "hbm pipe info 0 -60 0")
info1=$(get "hbm pipe info 1 -60 0")
echo "$info0" | grep -q 'links=E$' && pass "initial pipe 0 links east" || bad "initial pipe 0: $info0"
echo "$info1" | grep -q 'links=W$' && pass "initial pipe 1 links west" || bad "initial pipe 1: $info1"

# Different filters must split the pipe-to-pipe joint.
rcon "hbm pipe filter 0 -60 0 hbm1201resource:oil"
rcon "hbm pipe filter 1 -60 0 hbm1201resource:water"
sleep 1
info0=$(get "hbm pipe info 0 -60 0")
info1=$(get "hbm pipe info 1 -60 0")
echo "$info0" | grep -q 'filter=FLUID:hbm1201resource:oil' && pass "pipe 0 filter oil" || bad "pipe 0 filter: $info0"
echo "$info1" | grep -q 'filter=FLUID:hbm1201resource:water' && pass "pipe 1 filter water" || bad "pipe 1 filter: $info1"
echo "$info0" | grep -q 'links=' && ! echo "$info0" | grep -q 'links=EW' && pass "different filters split" || bad "pipe 0 still linked: $info0"
echo "$info1" | grep -q 'links=' && ! echo "$info1" | grep -q 'links=EW' && pass "different filters split (other side)" || bad "pipe 1 still linked: $info1"

# Same filter reconnects.
rcon "hbm pipe filter 1 -60 0 hbm1201resource:oil"
sleep 1
info0=$(get "hbm pipe info 0 -60 0")
echo "$info0" | grep -q 'links=E$' && pass "same filter reconnects" || bad "same filter no link: $info0"

# Clear returns to universal skin/connections.
rcon "hbm pipe clear 1 -60 0"
sleep 1
info1=$(get "hbm pipe info 1 -60 0")
echo "$info1" | grep -q 'filter=none' && echo "$info1" | grep -q 'skin=0' && echo "$info1" | grep -q 'links=W$' \
  && pass "clear restores universal skin/link" || bad "clear result: $info1"

echo "===== pipe filter smoke: $fail failure(s) ====="
echo "log: $LOG"
exit $fail
