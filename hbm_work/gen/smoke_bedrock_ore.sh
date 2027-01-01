#!/usr/bin/env bash
# Bedrock ore subsystem smoke (1097): deposits are derived from chunk/coordinates on any
# vanilla bedrock block; the dedicated ore_bedrock block and its block entity are gone.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/bedrock-ore-$STAMP.log"
RCON_OUT="$LOG_DIR/bedrock-ore-$STAMP.rcon.txt"
UNIVERSE="$RUN/bedrock-ore-universe"
RCON_PORT="${RCON_PORT:-25591}"
RCON_PASS="${RCON_PASS:-hbmbore}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.bedrock-ore-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe bedrock-ore-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -2 -2 2 2" >/dev/null
rcon "setblock 4 -60 4 minecraft:bedrock" >/dev/null
# Legacy 1073 ore_bedrock saves must auto-convert to vanilla bedrock on the next tick.
rcon "setblock 4 -60 5 hbm1201resource:ore_bedrock" >/dev/null
sleep 2
BEDROCK="$(get "execute if block 4 -60 4 minecraft:bedrock" | tee -a "$RCON_OUT")"
LEGACY="$(get "execute if block 4 -60 5 minecraft:bedrock" | tee -a "$RCON_OUT")"
PROBE="$(get "hbm radar bedrock_probe" | tee -a "$RCON_OUT")"
echo "$PROBE"

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Unknown packet' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi
if echo "$PROBE" | grep -q '\[bedrock_probe\] PASS.*oreItemGone=true.*overworld=true.*sampleDensity=true.*nether=true'; then
  echo "  PASS coordinate-derived deposit probe (no ore_bedrock item, overworld density, nether chunk table)"
else
  echo "  FAIL bedrock probe: $(echo "$PROBE" | tail -1)"; FAIL=1
fi
if echo "$BEDROCK" | grep -q 'Test passed'; then
  echo "  PASS vanilla bedrock block accepted at test coordinates"
else
  echo "  FAIL vanilla bedrock: $(echo "$BEDROCK" | tail -1)"; FAIL=1
fi
if echo "$LEGACY" | grep -q 'Test passed'; then
  echo "  PASS legacy ore_bedrock converted to vanilla bedrock on load"
else
  echo "  FAIL legacy ore_bedrock migration: $(echo "$LEGACY" | tail -1)"; FAIL=1
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[bedrock-ore] PASS" || echo "[bedrock-ore] FAIL=$FAIL"
exit "$FAIL"
