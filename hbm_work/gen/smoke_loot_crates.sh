#!/usr/bin/env bash
# P2b loot crates (分析/813): can crate drops and jungle crate gold loot.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/loot-crates-$STAMP.log"
RCON_OUT="$LOG_DIR/loot-crates-$STAMP.rcon.txt"
UNIVERSE="$RUN/loot-crates-universe"
RCON_PORT="${RCON_PORT:-25685}"
RCON_PASS="${RCON_PASS:-hbmloot}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.lootcrates-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe loot-crates-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

rcon "setblock 4 -60 4 hbm1201machine:crate_can" >/dev/null
rcon "setblock 12 -60 4 hbm1201machine:crate_jungle" >/dev/null
sleep 1
can=$(get "hbm radar crate 4 -60 4 can" | tee -a "$RCON_OUT")
jungle=$(get "hbm radar crate 12 -60 4 jungle" | tee -a "$RCON_OUT")
can_after=$(get "execute if block 4 -60 4 minecraft:air" | tee -a "$RCON_OUT")
jungle_after=$(get "execute if block 12 -60 4 minecraft:air" | tee -a "$RCON_OUT")

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG"; then
  echo "  FAIL server/recipe exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
if echo "$can" | grep -qE 'can dropped=[5-8]' && echo "$can_after" | grep -q 'Test passed'; then
  echo "  PASS can crate dropped 5-8 items and was removed"
else
  echo "  FAIL can crate: $can / $can_after"; FAIL=1
fi
if echo "$jungle" | grep -qE 'jungle stacks=(5|6)' && echo "$jungle_after" | grep -q 'Test passed'; then
  echo "  PASS jungle crate generated gold loot and was removed"
else
  echo "  FAIL jungle crate: $jungle / $jungle_after"; FAIL=1
fi
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[loot-crates] PASS" || echo "[loot-crates] FAIL"
exit "$FAIL"
