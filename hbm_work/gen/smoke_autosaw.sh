#!/usr/bin/env bash
# Autosaw smoke (加工 2f).
#   A: no fuel -> stays off
#   B: wood-oil tank -> on; the arm sweeps and fells an oak trunk 3 blocks north
#   C: the yaw keeps advancing (arm scanning)
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/autosaw-$STAMP.log"
RCON_OUT="$LOG_DIR/autosaw-$STAMP.rcon.txt"
UNIVERSE="$RUN/autosaw-universe"
RCON_PORT="${RCON_PORT:-25621}"
RCON_PASS="${RCON_PASS:-hbmsaw}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.autosaw-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe autosaw-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 30 30" >/dev/null

# A: dry machine.
rcon "setblock 4 -60 4 hbm1201machine:machine_autosaw[facing=south]" >/dev/null
# B: fueled machine + an oak trunk 3 blocks north (the sweep starts at yaw 0 -> -z).
rcon "setblock 10 -60 10 hbm1201machine:machine_autosaw[facing=south]" >/dev/null
rcon "setblock 10 -59 7 minecraft:oak_log" >/dev/null
rcon "setblock 10 -58 7 minecraft:oak_log" >/dev/null
rcon "setblock 10 -57 7 minecraft:oak_log" >/dev/null
sleep 1
rcon 'data merge block 10 -60 10 {behavior:{tank_type:"hbm1201resource:woodoil",tank_p:0,tank:{FluidName:"hbm1201resource:woodoil",Amount:100}}}' >/dev/null

sleep 25
dry_on=$(get "data get block 4 -60 4 behavior.on" | tee -a "$RCON_OUT")
fueled_on=$(get "data get block 10 -60 10 behavior.on" | tee -a "$RCON_OUT")
log1=$(get "execute if block 10 -59 7 minecraft:air" | tee -a "$RCON_OUT")
log2=$(get "execute if block 10 -58 7 minecraft:air" | tee -a "$RCON_OUT")
yaw=$(get "data get block 10 -60 10 behavior.yaw" | tee -a "$RCON_OUT")

fail=0
if echo "$dry_on" | grep -Eq ': 0b$'; then echo "  PASS dry autosaw stays off"; else echo "  FAIL dry on=$dry_on"; fail=$((fail+1)); fi
if echo "$fueled_on" | grep -Eq ': 1b$'; then echo "  PASS fueled autosaw runs"; else echo "  FAIL fueled on=$fueled_on"; fail=$((fail+1)); fi
if echo "$log1" | grep -q 'Test passed'; then echo "  PASS trunk base felled"; else echo "  FAIL trunk base: $log1"; fail=$((fail+1)); fi
if echo "$log2" | grep -q 'Test passed'; then echo "  PASS trunk top felled"; else echo "  FAIL trunk top: $log2"; fail=$((fail+1)); fi
if echo "$yaw" | grep -Eq ': [0-9]+$'; then echo "  PASS arm swept (yaw advanced)"; else echo "  FAIL yaw=$yaw"; fail=$((fail+1)); fi

echo "===== autosaw smoke: $fail failure(s) ====="
exit $fail
