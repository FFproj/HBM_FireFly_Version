#!/usr/bin/env bash
# Excavator smoke (采矿批次 step 3, 分析/260).
#   A: steel drill + 3x3 stone layer -> 9 cobblestone, then drills into the world-floor bedrock
#   B: crusher mode -> the same layer becomes 9 gravel
#   C: hss drill + vein miner -> a 7x7 iron-ore layer yields 49 raw iron (25 without vein)
#   D: steel-diamond drill + silk touch -> stone blocks instead of cobblestone
#   E: ferro-diamond drill + SPEED III/POWER III -> any vanilla bedrock block yields a
#      coordinate-derived bedrock_ore_base sample (1097: no dedicated ore block)
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/excavator-$STAMP.log"
RCON_OUT="$LOG_DIR/excavator-$STAMP.rcon.txt"
UNIVERSE="$RUN/excavator-universe"
RCON_PORT="${RCON_PORT:-25596}"
RCON_PASS="${RCON_PASS:-hbmexcavator}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

GUI_TEX="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/machine/gui_mining_drill.png"
if [ ! -f "$GUI_TEX" ]; then
  echo "  FAIL missing GUI texture: $GUI_TEX"
  exit 1
fi
echo "  PASS GUI texture present: machine/gui_mining_drill.png"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.excavator-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe excavator-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -16 -16 112 32" >/dev/null

# --- five machines, master at y=40 (shell bottom y=40); first drill target y=39 ---
place() { # x drill-bit extraItems extraBehaviour
  rcon "setblock $1 40 4 hbm1201machine:machine_excavator[facing=south]" >/dev/null
  sleep 1
  rcon "data merge block $1 40 4 {energy:1000000,behavior:{inventory:{Size:14,Items:[{Slot:0b,id:\"hbm1201resource:battery_creative\",Count:1b},{Slot:4b,id:\"hbm1201resource:$2\",Count:1b}$3]}$4,drill:true}}" >/dev/null
}

# A: plain steel drill, 3x3 stone.
rcon "fill 3 39 3 5 39 5 minecraft:stone" >/dev/null
place 4 drillbit_steel "" ""
# B: crusher mode, 3x3 stone.
rcon "fill 23 39 3 25 39 5 minecraft:stone" >/dev/null
place 24 drillbit_steel "" ',"crusher":true'
# C: vein miner with an HSS drill. 7x7 so ring 1 + outer-ore ring (5x5 = 25) is not enough:
# only the recursive vein pass reaches all 49 ores.
rcon "fill 41 39 1 47 39 7 minecraft:iron_ore" >/dev/null
place 44 drillbit_hss "" ',"vein":true'
# D: silk touch with a diamond-tipped steel drill, 3x3 stone.
rcon "fill 63 39 3 65 39 5 minecraft:stone" >/dev/null
place 64 drillbit_steel_diamond "" ',"silk":true'
# E: vanilla bedrock with a ferro-diamond drill + SPEED III/POWER III (10k FE/t, 960 ticks).
# No ore block / BE: the deposit comes from coordinates at (84, 4).
rcon "setblock 84 39 4 minecraft:bedrock" >/dev/null
place 84 drillbit_ferro_diamond ',{Slot:2b,id:"hbm1201resource:upgrade_speed_3",Count:1b},{Slot:3b,id:"hbm1201resource:upgrade_power_3",Count:1b}' ""

sleep 10
a_inv=$(get "data get block 4 40 4 behavior.inventory" | tee -a "$RCON_OUT")
a_drill=$(get "data get block 4 40 4 behavior.drill" | tee -a "$RCON_OUT")
b_inv=$(get "data get block 24 40 4 behavior.inventory" | tee -a "$RCON_OUT")
c_inv=$(get "data get block 44 40 4 behavior.inventory" | tee -a "$RCON_OUT")
d_inv=$(get "data get block 64 40 4 behavior.inventory" | tee -a "$RCON_OUT")
a_menu=$(get "hbm gui probe 4 40 4" | tee -a "$RCON_OUT")

# E needs the old 6,000-tick bedrock hardness: poll up to 120 s.
e_inv=""
waited=0
while [ "$waited" -lt 120 ]; do
  e_inv=$(get "data get block 84 40 4 behavior.inventory")
  if echo "$e_inv" | grep -q 'hbm1201resource:bedrock_ore'; then break; fi
  sleep 5; waited=$((waited+5))
done
echo "$e_inv" >> "$RCON_OUT"
e_block=$(get "execute if block 84 39 4 minecraft:bedrock" | tee -a "$RCON_OUT")

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG"; then
  echo "  FAIL server/recipe exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server/recipe exceptions"
fi
if echo "$a_inv" | grep -qE 'id: "minecraft:cobblestone".*Count: 9b'; then
  echo "  PASS 3x3 stone layer produced 9 cobblestone"
else
  echo "  FAIL case A inventory: $(echo "$a_inv" | tail -1)"; FAIL=1
fi
if echo "$a_drill" | grep -qE 'data: 1b$'; then
  echo "  PASS drill stays active on the vanilla bedrock layer at the world bottom"
else
  echo "  FAIL case A drill flag: $(echo "$a_drill" | tail -1)"; FAIL=1
fi
if echo "$b_inv" | grep -qE 'id: "minecraft:gravel".*Count: 9b' && ! echo "$b_inv" | grep -q 'minecraft:cobblestone'; then
  echo "  PASS crusher mode turned cobblestone into 9 gravel"
else
  echo "  FAIL case B inventory: $(echo "$b_inv" | tail -1)"; FAIL=1
fi
if echo "$c_inv" | grep -qE 'id: "minecraft:raw_iron".*Count: 49b'; then
  echo "  PASS vein miner broke the whole 7x7 cluster (49 raw iron)"
else
  echo "  FAIL case C inventory: $(echo "$c_inv" | tail -1)"; FAIL=1
fi
if echo "$d_inv" | grep -qE 'id: "minecraft:stone".*Count: 9b' && ! echo "$d_inv" | grep -q 'minecraft:cobblestone'; then
  echo "  PASS silk touch dropped 9 stone blocks"
else
  echo "  FAIL case D inventory: $(echo "$d_inv" | tail -1)"; FAIL=1
fi
if echo "$e_inv" | grep -q 'hbm1201resource:bedrock_ore_base'; then
  if echo "$e_inv" | grep -q 'Density'; then
    echo "  PASS bedrock ore base emitted with Density NBT"
  else
    echo "  WARN bedrock_ore_base emitted but Density differs: $(echo "$e_inv" | tail -1)"
  fi
else
  echo "  FAIL case E produced no bedrock_ore_base after ${waited}s: $(echo "$e_inv" | tail -1)"; FAIL=1
fi
if echo "$e_block" | grep -q 'Test passed'; then
  echo "  PASS vanilla bedrock remained in place after extraction"
else
  echo "  FAIL case E bedrock was removed: $(echo "$e_block" | tail -1)"; FAIL=1
fi
menu_data=$(echo "$a_menu" | grep -oE 'data=18:[0-9,-]+' | head -1)
if echo "$a_menu" | grep -q 'custom menu ExcavatorMenu' && [ -n "$menu_data" ]; then
  echo "  PASS excavator menu uses MenuDataBuilder ($menu_data)"
else
  echo "  FAIL excavator menu probe: $a_menu"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[excavator] PASS" || echo "[excavator] FAIL"
exit "$FAIL"
