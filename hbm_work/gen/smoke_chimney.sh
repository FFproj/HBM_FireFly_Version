#!/usr/bin/env bash
# Chimney smoke (燃烧副产批次, 分析/238).
#   A: brick chimney flushes fly ash into the ashpit below (no soot)
#   B: industrial chimney flushes fly ash + soot
#   C: static checks + no server exceptions
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/chimney-$STAMP.log"
RCON_OUT="$LOG_DIR/chimney-$STAMP.rcon.txt"
UNIVERSE="$RUN/chimney-universe"
RCON_PORT="${RCON_PORT:-25627}"
RCON_PASS="${RCON_PASS:-hbmchimney}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

FAIL=0
SRC="$MACH/src/main/java/org/ffp/hbm1201machine"
for f in \
  "$SRC/common/machine/behavior/ChimneyBehavior.java" \
  "$SRC/common/machine/behavior/BrickChimneyBehavior.java" \
  "$SRC/common/machine/behavior/IndustrialChimneyBehavior.java"; do
  if [ -f "$f" ]; then echo "  PASS $(basename "$f") present"; else echo "  FAIL missing $f"; FAIL=1; fi
done
grep -q "BrickChimneyBehavior.MACHINE" "$SRC/common/event/CommonSetupEvents.java" \
  && echo "  PASS brick chimney registered" || { echo "  FAIL brick chimney not registered"; FAIL=1; }
grep -q "IndustrialChimneyBehavior.MACHINE" "$SRC/common/event/CommonSetupEvents.java" \
  && echo "  PASS industrial chimney registered" || { echo "  FAIL industrial chimney not registered"; FAIL=1; }

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.chimney-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe chimney-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 24 8" >/dev/null

# A: brick chimney over an ashpit, seeded with 1000 fly-ash units.
rcon "setblock 0 39 0 hbm1201machine:machine_ashpit" >/dev/null
rcon "setblock 0 40 0 hbm1201machine:chimney_brick" >/dev/null
rcon 'data merge block 0 40 0 {behavior:{ashTick:1000}}' >/dev/null

# B: industrial chimney over an ashpit, seeded with 1000 fly / 500 soot.
rcon "setblock 5 39 0 hbm1201machine:machine_ashpit" >/dev/null
rcon "setblock 5 40 0 hbm1201machine:chimney_industrial" >/dev/null
rcon 'data merge block 5 40 0 {behavior:{ashTick:1000,sootTick:500}}' >/dev/null

sleep 3
brick_fly=$(get "data get block 0 39 0 behavior.ash_fly" | tee -a "$RCON_OUT")
brick_soot=$(get "data get block 0 39 0 behavior.ash_soot" | tee -a "$RCON_OUT")
ind_fly=$(get "data get block 5 39 0 behavior.ash_fly" | tee -a "$RCON_OUT")
ind_soot=$(get "data get block 5 39 0 behavior.ash_soot" | tee -a "$RCON_OUT")

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Couldn.t parse ingredient' "$LOG"; then
  echo "  FAIL server/recipe exceptions"
  grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Couldn.t parse ingredient' "$LOG" | head -5
  FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi

bf=$(echo "$brick_fly" | grep -oE '[0-9]+$' | tail -1)
if [ -n "$bf" ] && [ "$bf" -ge 1000 ]; then
  echo "  PASS brick chimney sent fly ash: $bf"
else
  echo "  FAIL brick fly ash: $(echo "$brick_fly" | tail -1)"; FAIL=1
fi
if echo "$brick_soot" | grep -qE '(^|: )0$'; then
  echo "  PASS brick chimney sent no soot"
else
  echo "  FAIL brick soot: $(echo "$brick_soot" | tail -1)"; FAIL=1
fi
indfly=$(echo "$ind_fly" | grep -oE '[0-9]+$' | tail -1)
if [ -n "$indfly" ] && [ "$indfly" -ge 1000 ]; then
  echo "  PASS industrial chimney sent fly ash: $indfly"
else
  echo "  FAIL industrial fly ash: $(echo "$ind_fly" | tail -1)"; FAIL=1
fi
indsoot=$(echo "$ind_soot" | grep -oE '[0-9]+$' | tail -1)
if [ -n "$indsoot" ] && [ "$indsoot" -ge 500 ]; then
  echo "  PASS industrial chimney sent soot: $indsoot"
else
  echo "  FAIL industrial soot: $(echo "$ind_soot" | tail -1)"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[chimney] PASS" || echo "[chimney] FAIL"
exit "$FAIL"
