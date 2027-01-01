#!/usr/bin/env bash
# Small-machine batch smoke (CMD-300):
#   detector / fan / siren / transformer / field_disturber / teleanchor /
#   fraction_spacer / machine_difurnace_extension
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/small-machines-$STAMP.log"
RCON_OUT="$LOG_DIR/small-machines-$STAMP.rcon.txt"
UNIVERSE="$RUN/small-machines-universe"
RCON_PORT="${RCON_PORT:-25626}"
RCON_PASS="${RCON_PASS:-hbmsmall}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.small-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe small-machines-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 64 64" >/dev/null

# Place the batch.
rcon "setblock 8 60 8 hbm1201machine:machine_detector[facing=south]" >/dev/null
rcon "setblock 9 60 8 minecraft:redstone_lamp" >/dev/null
rcon "setblock 16 60 16 hbm1201machine:fan[facing=up]" >/dev/null
rcon "setblock 17 60 16 minecraft:redstone_block" >/dev/null
rcon 'summon minecraft:item 16.5 63.0 16.5 {NoGravity:1b,Age:-32768s,Item:{id:"minecraft:stone",Count:1b}}' >/dev/null
rcon "setblock 24 60 24 hbm1201machine:machine_siren[facing=south]" >/dev/null
rcon "setblock 25 60 24 minecraft:redstone_block" >/dev/null
rcon "setblock 28 60 28 hbm1201machine:machine_transformer[facing=south]" >/dev/null
rcon "setblock 32 60 32 hbm1201machine:field_disturber[facing=south]" >/dev/null
rcon "setblock 36 60 36 hbm1201machine:teleanchor[facing=south]" >/dev/null
rcon "setblock 44 60 44 hbm1201machine:fraction_spacer[facing=south]" >/dev/null
rcon "setblock 48 60 48 hbm1201machine:machine_difurnace[facing=south]" >/dev/null
rcon "setblock 48 61 48 hbm1201machine:machine_difurnace_extension[facing=south]" >/dev/null
sleep 2

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }

# A: detector — 5 FE pulse lights the block for a few ticks, then drops.
lit=0
for attempt in 1 2 3; do
  rcon 'data merge block 8 60 8 {energy:5}' >/dev/null
  out=$(get "execute if block 8 60 8 hbm1201machine:machine_detector[lit=true]" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q 'Test passed'; then lit=1; break; fi
done
if [ "$lit" -eq 1 ]; then echo "  PASS detector lit while powered"; else echo "  FAIL detector never lit"; fail=$((fail+1)); fi
probe_det=$(get "hbm machine probe 8 60 8" | tee -a "$RCON_OUT")
check "detector reports its behaviour" 'behavior=DetectorBehavior' "$probe_det"
sleep 1
off=$(get "execute if block 8 60 8 hbm1201machine:machine_detector[lit=false]" | tee -a "$RCON_OUT")
check "detector drops the pulse after the buffer drains" 'Test passed' "$off"

# B: fan — pushes the armour stand up and spins while powered.
sleep 2
stand=$(get "data get entity @e[type=minecraft:item,limit=1] Pos" | tee -a "$RCON_OUT")
y=$(echo "$stand" | grep -oE '\[[^]]+\]' | tr -d '[]d ' | cut -d, -f2)
if [ -n "$y" ] && awk "BEGIN{exit !($y > 63.5)}"; then
  echo "  PASS fan pushed the entity upward (y=$y)"
else
  echo "  FAIL fan did not push the entity: $stand"; fail=$((fail+1))
fi
probe_fan=$(get "hbm machine probe 16 60 16" | tee -a "$RCON_OUT")
check "fan reports blowing" 'behavior=FanBehavior.*status=Blowing' "$probe_fan"

# C: siren — powered alarm.
probe_siren=$(get "hbm machine probe 24 60 24" | tee -a "$RCON_OUT")
check "siren reports the alarm" 'behavior=SirenBehavior.*status=Alarm sounding' "$probe_siren"

# D: decorative/placeholder machines carry a behaviour and a status line.
check "transformer" 'behavior=TransformerBehavior.*status=Transformer shell' \
  "$(get "hbm machine probe 28 60 28" | tee -a "$RCON_OUT")"
check "field disturber" 'behavior=FieldDisturberBehavior.*status=Field disturber' \
  "$(get "hbm machine probe 32 60 32" | tee -a "$RCON_OUT")"
check "teleanchor" 'behavior=TeleanchorBehavior.*status=Teleport anchor' \
  "$(get "hbm machine probe 36 60 36" | tee -a "$RCON_OUT")"
check "fraction spacer" 'behavior=FractionSpacerBehavior.*status=Fraction tower spacer' \
  "$(get "hbm machine probe 44 60 44" | tee -a "$RCON_OUT")"
part=$(get "execute if block 42 60 43 hbm1201machine:machine_part_fraction_spacer" | tee -a "$RCON_OUT")
check "fraction spacer placed its sliced shell" 'Test passed' "$part"
check "difurnace extension" 'behavior=DifurnaceExtensionBehavior' \
  "$(get "hbm machine probe 48 61 48" | tee -a "$RCON_OUT")"

echo "===== small-machines smoke: $fail failure(s) ====="
exit $fail
