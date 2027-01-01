#!/usr/bin/env bash
# S1 core satellite contract: runs the pure-logic self-test on a dedicated server.
#   - registry: duplicate id rejected, create by id, unknown id
#   - SavedData: frequency lookup/remove, instance isolation, per-level instance
#   - NBT: round trip (type id + freq + payload), unknown types skipped
#   - manager: launch/descend, random free frequency
#   - ISatChip: default 0, set/get NBT "freq", static helpers ignore non-chips
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/satellitecore-$STAMP.log"
RCON_OUT="$LOG_DIR/satellitecore-$STAMP.rcon.txt"
UNIVERSE="$RUN/satellitecore-universe"
RCON_PORT="${RCON_PORT:-25622}"
RCON_PASS="${RCON_PASS:-hbmsatellitecore}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.satellitecore-bak"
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
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe satellitecore-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

OUT="$(get "hbm satellitecore selftest" | tee -a "$RCON_OUT")"
echo "$OUT"
fail=0
while IFS= read -r line; do
  case "$line" in
    *"[satellitecore] PASS "*) echo "  PASS ${line##*PASS }" ;;
    *"[satellitecore] FAIL "*) echo "  FAIL ${line##*FAIL }"; fail=$((fail+1)) ;;
  esac
done <<< "$OUT"

if echo "$OUT" | grep -q '\[satellitecore\] PASS tests='; then
  echo "  PASS core self-test summary"
else
  echo "  FAIL core self-test did not pass"; fail=$((fail+1))
fi
for t in registry.duplicate registry.create registry.unknown \
         freq.taken freq.lookup data.isolated freq.remove \
         nbt.roundTrip nbt.unknownSkipped data.levelInstance \
         manager.launch manager.descend manager.randomFree manager.randomFreeNone \
         chip.default chip.set chip.staticNonChip chip.staticSetNonChip; do
  if echo "$OUT" | grep -q "\] PASS $t"; then
    :
  else
    echo "  FAIL missing check: $t"; fail=$((fail+1))
  fi
done

echo "===== satellite core smoke: $fail failure(s) ====="
exit $fail
