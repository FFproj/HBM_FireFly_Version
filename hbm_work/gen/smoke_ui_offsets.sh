#!/usr/bin/env bash
# Batch 1048 UI offset check: /hbm gui slots coordinates for the machines whose slot grids /
# player inventory were corrected against the old 1.7.10 containers.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/ui-offsets-$STAMP.log"
RCON_OUT="$LOG_DIR/ui-offsets-$STAMP.rcon.txt"
UNIVERSE="$RUN/ui-offsets-universe"
RCON_PORT="${RCON_PORT:-25833}"
RCON_PASS="${RCON_PASS:-hbmuiopt}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.uiopt-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe ui-offsets-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -16 -16 640 32" >/dev/null

FAIL=0
place() { rcon "setblock $1 -60 0 hbm1201machine:$2" >/dev/null; }
expect_slots() { # label pos substring...
  local label="$1" x="$2"; shift 2
  local out; out=$(get "hbm gui slots $x -60 0" | tee -a "$RCON_OUT")
  local ok=1
  for needle in "$@"; do
    if ! echo "$out" | grep -qF -- "$needle"; then ok=0; echo "  FAIL $label missing '$needle': $(echo "$out" | tail -1)"; fi
  done
  if [ "$ok" -eq 1 ]; then echo "  PASS $label"; else FAIL=1; fi
}

place 0 machine_annihilator
place 24 machine_assembly_machine
place 48 machine_blast_furnace
place 72 machine_chemical_factory
place 96 machine_cyclotron
place 120 fusion_klystron
place 144 fusion_torus
place 168 filing_cabinet
place 192 machine_purex
place 216 machine_controller
place 240 machine_reactor_breeding
place 264 machine_reactor_small
place 288 machine_rockmill
place 312 machine_strand_caster
place 336 machine_supercomputer
place 360 machine_tape_drive
place 384 machine_chemical_plant
place 408 crate_iron
place 432 crate_steel
place 456 crate_tungsten
place 480 crate_desh
place 504 machine_assembly_factory
place 528 machine_refinery
sleep 4

expect_slots "annihilator output 3x2 + player 126/184" 0 \
  '[gui] slots=47 ' \
  '17,45 35,45 80,36 98,36 116,36 80,54 98,54 116,54 152,18 152,62 152,80 8,126' \
  '8,184'

expect_slots "assembly machine input 4x3 + player 174/232" 24 \
  '8,18 26,18 44,18 8,36 26,36 44,36 8,54 26,54 44,54 8,72 26,72 44,72' \
  '8,174' '8,232'

expect_slots "blast furnace old slots + player 140/198" 48 \
  '[gui] slots=40 ' \
  '80,81 80,27 80,45 134,72 8,140' \
  '8,198'

expect_slots "chemical factory player x=26" 72 '26,134' '26,192'
expect_slots "cyclotron player x=15" 96 '11,18 11,36 11,54 101,18 101,36 101,54 131,18 131,36 131,54 168,83 60,81 78,81 15,133 33,133' '15,191'
expect_slots "fusion klystron player 17/118 + 17/176" 120 '17,118' '17,176'
expect_slots "fusion torus player 35/162 + 35/220" 144 '35,162' '35,220'
expect_slots "filing cabinet player 88/146" 168 '8,88' '8,146'
expect_slots "purex slots + player 174/232" 192 \
  '152,81 35,126 152,108 152,126 8,90 26,90 44,90 80,36 98,36 80,54 98,54 80,72 98,72 8,174' \
  '8,232'
expect_slots "reactor control player 84/142" 216 '8,84' '8,142'
expect_slots "research reactor player 140/198" 240 '8,84' '8,142'
expect_slots "research reactor small player 140/198" 264 '8,140' '8,198'
expect_slots "rock mill horizontal 3x1 inputs/outputs + player 138/196" 288 \
  '152,91 35,90 8,27 80,27 26,27 98,27 44,27 116,27 8,138' \
  '8,196'
expect_slots "strand caster output 2x3 + player 132/190" 312 \
  '57,62 125,26 143,26 125,44 143,44 125,62 143,62 8,132' \
  '8,190'
expect_slots "supercomputer horizontal 3x1 + player 129/187" 336 \
  '152,81 35,80 8,27 80,27 26,27 98,27 44,27 116,27 8,129' \
  '8,187'
expect_slots "tape drive 6x2 + player 104/162" 360 \
  '35,27 53,27 71,27 89,27 107,27 125,27 35,45 53,45 71,45 89,45 107,45 125,45 8,104' \
  '8,162'
expect_slots "chemical plant old layout holes + player 174/232" 384 \
  '8,54' '8,72' '80,54' '80,72' '8,174' '8,232'
expect_slots "crate iron player 104/162" 408 '8,104' '8,162'
expect_slots "crate steel player 140/198" 432 '8,140' '8,198'
expect_slots "crate tungsten player 86/144" 456 '8,86' '8,144'
expect_slots "crate desh player x=44 / 174 / 232" 480 '44,174' '44,232'
expect_slots "assembly factory player x=33 / 158 / 216" 504 '33,158' '33,216'
expect_slots "refinery player x=11 / 158 / 216" 528 '11,158' '11,216'

if grep -qE 'Parsing error loading recipe|Failed to parse recipe|Unknown block|Couldn.t load loot table|Exception ticking|IllegalArgumentException' "$LOG"; then
  echo "  FAIL server parse/tick errors"
  grep -E 'Parsing error loading recipe|Failed to parse recipe|Unknown block|Couldn.t load loot table|Exception ticking|IllegalArgumentException' "$LOG" | head -8
  FAIL=1
else
  echo "  PASS no server parse/tick errors"
fi

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[ui-offsets] PASS" || echo "[ui-offsets] FAIL"
exit "$FAIL"
