#!/usr/bin/env bash
# Automated fluid-network stress test.
#
#   bash hbm_work/gen/stress_test.sh [machines] [ticks]
#
# Starts a fresh disposable dedicated world, builds N heat boilers via /hbm stress build,
# measures tick/settle/capability metrics for T ticks, then stops the server.
# Exit code 0 = all thresholds pass. Logs/report under hbm_work/logs/n0/ and hbm_work/audit/.
#
# Tunables (env): MACHINES, TICKS, RCON_PORT, RCON_PASS,
#                 TICK_AVG_MAX, TICK_P95_MAX, LOOKUPS_PER_TICK_MAX, VIEWS_PER_TICK_MAX, SETTLE_MS_MAX,
#                 GRADLE_OFFLINE (default --offline; set empty to allow network resolution)
#
# Note: this runs the instrumented dev classes. A dev runServer built with
# -Pdevmonitor.skipInstrument fails FML with "mods.toml missing metadata for modid devmonitor"
# because the dev classpath still contains devmonitor classes while mods.toml omits the block.
# The instrumented overhead is consistent run-to-run, so the thresholds below are regression gates.
set -uo pipefail

ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
CORE="$ROOT/hbm1.20.1_core/hbm1201core"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
AUDIT_DIR="$ROOT/hbm_work/audit"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/stress-$STAMP.log"
REPORT="$RUN/stress-report.json"
RESULT="$AUDIT_DIR/stress-$STAMP.json"
UNIVERSE="$RUN/stress-universe"

MACHINES="${MACHINES:-${1:-20}}"
TICKS="${TICKS:-${2:-400}}"
RCON_PORT="${RCON_PORT:-25575}"
RCON_PASS="${RCON_PASS:-hbmstress}"
TICK_AVG_MAX="${TICK_AVG_MAX:-40}"
TICK_P95_MAX="${TICK_P95_MAX:-60}"
LOOKUPS_PER_TICK_MAX="${LOOKUPS_PER_TICK_MAX:-3000}"
VIEWS_PER_TICK_MAX="${VIEWS_PER_TICK_MAX:-30000}"
SETTLE_MS_MAX="${SETTLE_MS_MAX:-25}"
# Offline by default: --refresh-dependencies made this script hang on slow/unreachable repos.
GRADLE_OFFLINE="${GRADLE_OFFLINE---offline}"

export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR" "$AUDIT_DIR"
rm -f "$REPORT"
rm -rf "$UNIVERSE"

PROPS="$RUN/server.properties"
PROPS_BAK="$RUN/server.properties.stress-bak"
if [ -f "$PROPS" ]; then cp "$PROPS" "$PROPS_BAK"; else : > "$PROPS"; fi
restore_props() {
  if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi
}
cleanup() { restore_props; }
trap cleanup EXIT

set_prop() {
  local key="$1" value="$2"
  if grep -q "^${key}=" "$PROPS" 2>/dev/null; then
    sed -i "s/^${key}=.*/${key}=${value}/" "$PROPS"
  else
    printf '%s=%s\n' "$key" "$value" >> "$PROPS"
  fi
}
set_prop enable-rcon true
set_prop rcon.port "$RCON_PORT"
set_prop rcon.password "$RCON_PASS"
set_prop online-mode false
set_prop enable-query false
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"

# Always run the instrumented dev classes (see note above); the flag stays for documentation.
INSTR_FLAG=""
if [ "${INSTRUMENTED:-0}" = "0" ]; then
  echo "[stress] note: skipInstrument dev runs are unsupported (devmonitor FML metadata); using instrumented classes"
fi

echo "[stress] building core + machine (instrumented dev, ${GRADLE_OFFLINE:-online}) ..."
(cd "$CORE" && ./gradlew publish $GRADLE_OFFLINE) > "$LOG_DIR/stress-core-publish.log" 2>&1 || {
  echo "[stress] core publish FAILED (see stress-core-publish.log)"; exit 1; }
(cd "$MACH" && ./gradlew compileJava $GRADLE_OFFLINE $INSTR_FLAG) > "$LOG_DIR/stress-machine-compile.log" 2>&1 || {
  echo "[stress] machine compile FAILED (see stress-machine-compile.log)"; exit 1; }

echo "[stress] starting dedicated server (log: $LOG)"
(
  cd "$MACH"
  ./gradlew runServer $GRADLE_OFFLINE $INSTR_FLAG --args="--universe stress-universe --world stress"
) > "$LOG" 2>&1 &
GRADLE_PID=$!

STOPPED=0
stop_server() {
  if [ "$STOPPED" = "0" ]; then
    STOPPED=1
    node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true
    sleep 5
    kill "$GRADLE_PID" 2>/dev/null || true
  fi
}
trap 'stop_server; restore_props' EXIT

wait_log() {
  local pattern="$1" timeout="$2" elapsed=0
  while [ "$elapsed" -lt "$timeout" ]; do
    if grep -q "$pattern" "$LOG" 2>/dev/null; then return 0; fi
    if ! kill -0 "$GRADLE_PID" 2>/dev/null; then
      echo "[stress] server process exited before '$pattern'"; return 1
    fi
    sleep 2; elapsed=$((elapsed + 2))
  done
  return 1
}

if ! wait_log "Done (" 240; then
  echo "[stress] server did not start (see $LOG)"; tail -20 "$LOG"; exit 1
fi
sleep 5

rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*"; }

echo "[stress] build $MACHINES boilers"
rcon "hbm stress build $MACHINES 8" || { echo "[stress] build command failed"; exit 1; }
sleep 3

echo "[stress] measure $TICKS ticks"
rcon "hbm stress measure $TICKS" || { echo "[stress] measure command failed"; exit 1; }

elapsed=0
while [ "$elapsed" -lt 180 ]; do
  if [ -f "$REPORT" ]; then break; fi
  sleep 2; elapsed=$((elapsed + 2))
done
if [ ! -f "$REPORT" ]; then
  echo "[stress] no report after 180s (see $LOG)"; tail -30 "$LOG"; exit 1
fi

cp "$REPORT" "$RESULT"
rcon "hbm stress clear" >/dev/null 2>&1 || true
stop_server

echo "[stress] report: $RESULT"
node - "$RESULT" "$TICK_AVG_MAX" "$TICK_P95_MAX" "$LOOKUPS_PER_TICK_MAX" "$VIEWS_PER_TICK_MAX" "$SETTLE_MS_MAX" <<'NODE'
const fs = require('fs');
const [file, tickAvgMax, tickP95Max, lookupsMax, viewsMax, settleMax] = process.argv.slice(2);
const r = JSON.parse(fs.readFileSync(file, 'utf8'));
const checks = [
  ['tickAvgMs', r.tickAvgMs, Number(tickAvgMax)],
  ['tickP95Ms', r.tickP95Ms, Number(tickP95Max)],
  ['capabilityLookupsPerTick', r.capabilityLookupsPerTick, Number(lookupsMax)],
  ['pressureViewsPerTick', r.pressureViewsPerTick, Number(viewsMax)],
  ['settleAvgMsPerTick', r.settleAvgMsPerTick, Number(settleMax)],
];
let fail = 0;
console.log(`[stress] machines=${r.machines} ticks=${r.ticks}`);
for (const [name, value, max] of checks) {
  const ok = value <= max;
  if (!ok) fail++;
  console.log(`[stress] ${name.padEnd(28)} ${value.toFixed(3).padStart(10)}  (max ${max})  ${ok ? 'PASS' : 'FAIL'}`);
}
process.exit(fail === 0 ? 0 : 1);
NODE
STATUS=$?
if [ "$STATUS" -eq 0 ]; then echo "[stress] PASS"; else echo "[stress] FAIL"; fi
exit "$STATUS"
