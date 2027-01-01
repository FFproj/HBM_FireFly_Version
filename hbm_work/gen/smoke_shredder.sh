#!/usr/bin/env bash
# Shredder smoke (加工批次 2a, 分析/228).
#   A: iron ore + steel blades -> powder_iron, blades wear
#   B: no blades -> no progress, input untouched
#   C: item without a recipe (dirt) -> scrap fallback
#   D: blades at max-1 damage -> break after one operation and stop
#   E: cable on the shell energises the 10k buffer
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/shredder-$STAMP.log"
RCON_OUT="$LOG_DIR/shredder-$STAMP.rcon.txt"
UNIVERSE="$RUN/shredder-universe"
RCON_PORT="${RCON_PORT:-25617}"
RCON_PASS="${RCON_PASS:-hbmshredder}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

# Static preflight: the GUI sheet must sit at the path MachineGuiTextures.SHREDDER resolves.
GUI_TEX="$MACH/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_shredder.png"
if [ ! -f "$GUI_TEX" ]; then
  echo "  FAIL missing GUI texture: $GUI_TEX"
  exit 1
fi
echo "  PASS GUI texture present: processing/gui_shredder.png"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.shredder-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe shredder-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 20 20" >/dev/null

# A: normal operation (iron ore -> 2 powder_iron, 60 ticks per item).
rcon "setblock 4 -60 4 hbm1201machine:machine_shredder[facing=south]" >/dev/null
sleep 1
rcon 'data merge block 4 -60 4 {behavior:{inventory:{Size:30,Items:[{Slot:0b,id:"minecraft:iron_ore",Count:3b},{Slot:27b,id:"hbm1201resource:blades_steel",Count:1b},{Slot:28b,id:"hbm1201resource:blades_steel",Count:1b}]}},energy:10000}' >/dev/null

# B: no blades -> cannot process.
rcon "setblock 8 -60 4 hbm1201machine:machine_shredder" >/dev/null
sleep 1
rcon 'data merge block 8 -60 4 {behavior:{inventory:{Size:30,Items:[{Slot:0b,id:"minecraft:iron_ore",Count:2b}]}},energy:10000}' >/dev/null

# C: no recipe -> scrap fallback (dirt).
rcon "setblock 12 -60 4 hbm1201machine:machine_shredder" >/dev/null
sleep 1
rcon 'data merge block 12 -60 4 {behavior:{inventory:{Size:30,Items:[{Slot:0b,id:"minecraft:dirt",Count:1b},{Slot:27b,id:"hbm1201resource:blades_steel",Count:1b},{Slot:28b,id:"hbm1201resource:blades_steel",Count:1b}]}},energy:10000}' >/dev/null

# D: one operation left on both blades -> they break and the machine stops.
rcon "setblock 16 -60 4 hbm1201machine:machine_shredder" >/dev/null
sleep 1
rcon 'data merge block 16 -60 4 {behavior:{inventory:{Size:30,Items:[{Slot:0b,id:"minecraft:iron_ore",Count:2b},{Slot:27b,id:"hbm1201resource:blades_steel",Count:1b,tag:{Damage:399}},{Slot:28b,id:"hbm1201resource:blades_titanium",Count:1b,tag:{Damage:499}}]}},energy:10000}' >/dev/null

sleep 14
normal=$(get "data get block 4 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
normal_energy=$(get "data get block 4 -60 4 energy" | tee -a "$RCON_OUT")
no_blades=$(get "data get block 8 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
scrap=$(get "data get block 12 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
broken=$(get "data get block 16 -60 4 behavior.inventory" | tee -a "$RCON_OUT")
menu_probe=$(get "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")

# E: losing power mid-operation resets progress (ProcessingMachineBehavior pilot check).
# 100 FE = 20 ticks of work; the operation needs 60, so it must reset without completing.
# (`/data merge {energy:0}` cannot zero a buffer: NbtUtils.readEnergy ignores values <= 0.)
rcon "setblock 20 -60 4 hbm1201machine:machine_shredder" >/dev/null
sleep 1
rcon 'data merge block 20 -60 4 {behavior:{inventory:{Size:30,Items:[{Slot:0b,id:"minecraft:iron_ore",Count:8b},{Slot:27b,id:"hbm1201resource:blades_desh",Count:1b},{Slot:28b,id:"hbm1201resource:blades_desh",Count:1b}]}},energy:100}' >/dev/null
sleep 0.5
progress_probe=$(get "hbm gui probe 20 -60 4" | tee -a "$RCON_OUT")
sleep 1.5
power_loss_probe=$(get "hbm gui probe 20 -60 4" | tee -a "$RCON_OUT")

# E: empty buffer, charged through a cable on the shell (single block = master on all sides).
rcon "setblock 4 -60 10 hbm1201machine:machine_shredder" >/dev/null
rcon 'data merge block 4 -60 10 {energy:0}' >/dev/null
rcon "setblock 1 -60 10 hbm1201machine:machine_stirling_creative" >/dev/null
rcon "setblock 2 -60 10 hbm1201machine:cable" >/dev/null
rcon "setblock 3 -60 10 hbm1201machine:cable" >/dev/null
sleep 6
cable_energy=$(get "data get block 4 -60 10 energy" | tee -a "$RCON_OUT")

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
if echo "$normal" | grep -q 'hbm1201resource:powder_iron'; then
  echo "  PASS iron ore shredded into powder_iron"
else
  echo "  FAIL iron ore produced no powder_iron: $(echo "$normal" | tail -1)"; FAIL=1
fi
menu_data=$(echo "$menu_probe" | grep -oE 'data=5:[0-9,-]+' | head -1)
menu_power="${menu_data#*:}"; menu_power="${menu_power%%,*}"
if echo "$menu_probe" | grep -q 'custom menu ShredderMenu' && [ -n "$menu_power" ] && [ "$menu_power" -gt 0 ]; then
  echo "  PASS shredder menu uses MenuDataBuilder (power=$menu_power)"
else
  echo "  FAIL shredder menu probe: $menu_probe"; FAIL=1
fi
if echo "$normal" | grep -qE 'Slot: 27, id: "hbm1201resource:blades_steel".*Damage: [1-9]'; then
  echo "  PASS left blade wore down"
else
  echo "  FAIL left blade did not wear: $(echo "$normal" | tail -1)"; FAIL=1
fi
if echo "$no_blades" | grep -qE 'Slot: 0, id: "minecraft:iron_ore".*Count: 2b' && ! echo "$no_blades" | grep -q 'hbm1201resource:powder_iron'; then
  echo "  PASS missing blades left the input untouched"
else
  echo "  FAIL missing blades still processed: $(echo "$no_blades" | tail -1)"; FAIL=1
fi
if echo "$scrap" | grep -q 'hbm1201resource:scrap'; then
  echo "  PASS unknown item fell back to scrap"
else
  echo "  FAIL no scrap fallback: $(echo "$scrap" | tail -1)"; FAIL=1
fi
if echo "$broken" | grep -qE 'Slot: 27, id: "hbm1201resource:blades_steel".*Damage: 400' && echo "$broken" | grep -qE 'Slot: 28, id: "hbm1201resource:blades_titanium".*Damage: 500'; then
  echo "  PASS blades broke at their durability limit"
else
  echo "  FAIL blades did not break: $(echo "$broken" | tail -1)"; FAIL=1
fi
if echo "$broken" | grep -qE 'Slot: 0, id: "minecraft:iron_ore".*Count: 1b'; then
  echo "  PASS broken blades stopped processing (one item consumed, one left)"
else
  echo "  WARN broken-blade inventory: $(echo "$broken" | tail -1)"
fi
if echo "$cable_energy" | grep -qE 'has the following block data: [1-9]'; then
  echo "  PASS cable on the shell charged the shredder"
else
  echo "  FAIL cable did not charge the shredder: $(echo "$cable_energy" | tail -1)"; FAIL=1
fi
progress_vals=$(echo "$progress_probe" | grep -oE 'data=5:[0-9,-]+' | head -1)
progress_vals="${progress_vals#*:}"
IFS=',' read -r _ _ before _ _ <<< "$progress_vals"
power_loss_vals=$(echo "$power_loss_probe" | grep -oE 'data=5:[0-9,-]+' | head -1)
power_loss_vals="${power_loss_vals#*:}"
IFS=',' read -r _ _ after _ _ <<< "$power_loss_vals"
if [ "${before:-0}" -gt 0 ] && [ "${after:-1}" -eq 0 ]; then
  echo "  PASS losing power mid-operation resets progress ($before -> 0)"
else
  echo "  FAIL power-loss reset: before=${before:-?} after=${after:-?}"; FAIL=1
fi
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[shredder] PASS" || echo "[shredder] FAIL"
exit "$FAIL"
