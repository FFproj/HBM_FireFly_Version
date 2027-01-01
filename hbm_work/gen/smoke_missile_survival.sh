#!/usr/bin/env bash
# Missile survival chain: datapack recipes resolve, and the launch code/key global loot
# modifier adds its items only to the listed vanilla chest tables.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/missile-survival-$STAMP.log"
RCON_OUT="$LOG_DIR/missile-survival-$STAMP.rcon.txt"
UNIVERSE="$RUN/missile-survival-universe"
RCON_PORT="${RCON_PORT:-25639}"
RCON_PASS="${RCON_PASS:-hbmsurvival}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.survival-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe missile-survival-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 16 16" >/dev/null

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }

check_recipe() {
  local id="$1" item="$2"
  local out
  out=$(get "hbm radar recipe $id" | tee -a "$RCON_OUT")
  check "recipe $id" "result=$item" "$out"
}

check_recipe "hbm1201machine:machine_missile_assembly" "hbm1201machine:machine_missile_assembly"
check_recipe "hbm1201machine:machine_keyforge" "hbm1201machine:machine_keyforge"
check_recipe "hbm1201machine:key" "hbm1201machine:key"
check_recipe "hbm1201machine:key_kit" "hbm1201machine:key_kit"
check_recipe "hbm1201machine:key_red" "hbm1201machine:key_red"
check_recipe "hbm1201machine:launch_code" "hbm1201machine:launch_code"

# 150 dungeon chests: launch_code_piece is 20%, launch_key 5%, so both are near-certain.
rcon "kill @e[type=minecraft:item]" >/dev/null
i=0
while [ "$i" -lt 150 ]; do
  rcon "loot spawn 0 60 0 loot minecraft:chests/simple_dungeon" >/dev/null
  i=$((i+1))
  if [ $((i % 50)) -eq 0 ]; then sleep 1; fi
done
sleep 2
piece=$(get 'execute if entity @e[type=minecraft:item,nbt={Item:{id:"hbm1201machine:launch_code_piece"}}]' | tee -a "$RCON_OUT")
check "dungeon chests drop launch_code_piece" 'Test passed' "$piece"
key=$(get 'execute if entity @e[type=minecraft:item,nbt={Item:{id:"hbm1201machine:launch_key"}}]' | tee -a "$RCON_OUT")
check "dungeon chests drop launch_key" 'Test passed' "$key"

# A chest table outside the modifier's list must stay untouched.
rcon "kill @e[type=minecraft:item]" >/dev/null
i=0
while [ "$i" -lt 30 ]; do
  rcon "loot spawn 0 60 0 loot minecraft:chests/spawn_bonus_chest" >/dev/null
  i=$((i+1))
done
sleep 1
off=$(get 'execute if entity @e[type=minecraft:item,nbt={Item:{id:"hbm1201machine:launch_code_piece"}}]')
if echo "$off" | grep -q 'Test passed'; then
  echo "  FAIL unlisted chest table received launch_code_piece"; fail=$((fail+1))
else
  echo "  PASS unlisted chest table stays untouched"
fi

echo "===== missile survival smoke: $fail failure(s) ====="
exit $fail
