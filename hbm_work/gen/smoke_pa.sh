#!/usr/bin/env bash
# Albion particle accelerator: three beamline layouts (straight, dipole turn, rfc+quadrupole)
# must carry a particle from the source to the detector and report CRASH_NORECIPE there.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/pa-$STAMP.log"
RCON_OUT="$LOG_DIR/pa-$STAMP.rcon.txt"
UNIVERSE="$RUN/pa-universe"
RCON_PORT="${RCON_PORT:-25662}"
RCON_PASS="${RCON_PASS:-hbmpa}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.pa-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:flat
set_prop generate-structures false; set_prop spawn-protection 0; set_prop difficulty peaceful
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
GRADLE_PID=""
cleanup() { if [ -n "$GRADLE_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$GRADLE_PID" 2>/dev/null || true; fi; restore_props; rm -rf "$UNIVERSE"; }
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*" | tee -a "$RCON_OUT"; }
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe pa-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }

place() { rcon "setblock $1 $2 $3 $4" >/dev/null; }
source_run() {
  local x="$1" y="$2" z="$3"
  rcon "hbm radar pa charge $x $y $z 1000000" >/dev/null
  rcon "hbm radar pa cool $x $y $z" >/dev/null
  rcon "hbm radar pa insert $x $y $z 1 minecraft:redstone" >/dev/null
  rcon "hbm radar pa insert $x $y $z 2 minecraft:gunpowder" >/dev/null
}
cool_charge() {
  local x="$1" y="$2" z="$3" fe="$4"
  rcon "hbm radar pa charge $x $y $z $fe" >/dev/null
  rcon "hbm radar pa cool $x $y $z" >/dev/null
}

# Layout 1: source -> beamline -> detector. Downstream machines are prepared first so the
# particle cannot reach an unpowered component while RCON is still issuing commands.
place 0 4 0 'hbm1201machine:pa_source[facing=east]'
place 1 4 0 'hbm1201machine:pa_beamline[facing=east]'
place 2 4 0 'hbm1201machine:pa_detector[facing=east]'
cool_charge 2 4 0 1000000
source_run 0 4 0

# Layout 2: source -> dipole (turn north) -> detector.
place 5 4 0 'hbm1201machine:pa_source[facing=east]'
place 6 4 0 'hbm1201machine:pa_dipole'
place 6 4 -1 'hbm1201machine:pa_detector[facing=north]'
cool_charge 6 4 0 2000000
rcon "hbm radar pa insert 6 4 0 1 hbm1201machine:pa_coil_gold" >/dev/null
cool_charge 6 4 -1 1000000
source_run 5 4 0

# Layout 3: source -> rfc -> quadrupole -> detector (defocus must cancel out).
place 10 4 0 'hbm1201machine:pa_source[facing=east]'
place 11 4 0 'hbm1201machine:pa_rfc[facing=east]'
place 12 4 0 'hbm1201machine:pa_quadrupole[facing=east]'
place 13 4 0 'hbm1201machine:pa_detector[facing=east]'
cool_charge 11 4 0 1000000; cool_charge 12 4 0 1000000
rcon "hbm radar pa insert 12 4 0 1 hbm1201machine:pa_coil_gold" >/dev/null
cool_charge 13 4 0 1000000
source_run 10 4 0

# Layout 4: recipe completion. source -> 3x(rfc -> quadrupole) -> detector.
# Momentum 3x100 = 300 (hydrogen + copper -> antimatter), defocus 3x100 - 3x100 = 0.
place 20 4 0 'hbm1201machine:pa_source[facing=east]'
place 21 4 0 'hbm1201machine:pa_rfc[facing=east]'
place 22 4 0 'hbm1201machine:pa_quadrupole[facing=east]'
place 23 4 0 'hbm1201machine:pa_rfc[facing=east]'
place 24 4 0 'hbm1201machine:pa_quadrupole[facing=east]'
place 25 4 0 'hbm1201machine:pa_rfc[facing=east]'
place 26 4 0 'hbm1201machine:pa_quadrupole[facing=east]'
place 27 4 0 'hbm1201machine:pa_detector[facing=east]'
for x in 21 23 25; do cool_charge $x 4 0 1000000; done
for x in 22 24 26; do cool_charge $x 4 0 1000000; rcon "hbm radar pa insert $x 4 0 1 hbm1201machine:pa_coil_gold" >/dev/null; done
cool_charge 27 4 0 1000000
rcon "hbm radar pa insert 27 4 0 1 hbm1201machine:particle_empty" >/dev/null
rcon "hbm radar pa charge 20 4 0 1000000" >/dev/null
rcon "hbm radar pa cool 20 4 0" >/dev/null
rcon "hbm radar pa insert 20 4 0 1 hbm1201machine:particle_hydrogen" >/dev/null
rcon "hbm radar pa insert 20 4 0 2 hbm1201machine:particle_copper" >/dev/null

sleep 5

check "recipe pa_hydrogen_copper_amat loads" \
  'result=hbm1201machine:particle_amat count=1' \
  "$(get 'hbm radar recipe hbm1201machine:pa_hydrogen_copper_amat')"
check "recipe pa_sparkticle_higgs_digamma loads" \
  'result=hbm1201machine:particle_digamma count=1' \
  "$(get 'hbm radar recipe hbm1201machine:pa_sparkticle_higgs_digamma')"
check "accelerator recipe completes" 'state=SUCCESS' "$(get 'hbm radar pa status 20 4 0')"
check "detector output A is antimatter" \
  'item=hbm1201machine:particle_amat count=1' "$(get 'hbm radar pa slot 27 4 0 3')"
check "detector capsule consumed" 'slot=1 empty' "$(get 'hbm radar pa slot 27 4 0 1')"

check "straight line reaches detector" 'state=CRASH_NORECIPE' "$(get 'hbm radar pa status 0 4 0')"
check "straight line particle cleared" 'particle=none' "$(get 'hbm radar pa status 0 4 0')"
check "dipole turn reaches detector" 'state=CRASH_NORECIPE' "$(get 'hbm radar pa status 5 4 0')"
check "dipole turn particle cleared" 'particle=none' "$(get 'hbm radar pa status 5 4 0')"
check "rfc+quadrupole reaches detector" 'state=CRASH_NORECIPE' "$(get 'hbm radar pa status 10 4 0')"
check "rfc+quadrupole particle cleared" 'particle=none' "$(get 'hbm radar pa status 10 4 0')"

echo "===== PA smoke: $fail failure(s) ====="
exit $([ "$fail" -eq 0 ] && echo 0 || echo 1)
