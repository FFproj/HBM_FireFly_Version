#!/usr/bin/env bash
# CORE radar API smoke (CMD-303), runs the addon dev server:
#   A: addon demo radar sees the addon demo drone through core RadarService (redstone 15)
#   B: killing the drone drops the signal back to 0
#   C: a target at the radar's own Y is filtered by the core buffer rule (signal stays 0)
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
ADDON="$ROOT/hbm1.20.1_addon_template/hbmaddontemplate"
RUN="$ADDON/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/radar-api-$STAMP.log"
RCON_OUT="$LOG_DIR/radar-api-$STAMP.rcon.txt"
UNIVERSE="$RUN/radar-api-universe"
RCON_PORT="${RCON_PORT:-25627}"
RCON_PASS="${RCON_PASS:-hbmradarapi}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.radar-api-bak"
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

( cd "$ADDON" && ./gradlew runServer --offline --args="--universe radar-api-universe --world smoke" ) > "$LOG" 2>&1 &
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

# Addon radar + lamp; no target yet.
rcon "setblock 8 60 8 hbmaddontemplate:demo_radar[facing=south]" >/dev/null
rcon "setblock 9 60 8 minecraft:redstone_lamp" >/dev/null
sleep 2
idle=$(get "execute if block 9 60 8 minecraft:redstone_lamp[lit=false]" | tee -a "$RCON_OUT")

# A: drone above the radar (buffer passes) -> signal 15 -> lamp lit.
rcon "summon hbmaddontemplate:demo_drone 9 61 12" >/dev/null
sleep 3
lit=$(get "execute if block 9 60 8 minecraft:redstone_lamp[lit=true]" | tee -a "$RCON_OUT")

# B: kill the drone -> signal drops.
rcon "kill @e[type=hbmaddontemplate:demo_drone]" >/dev/null
sleep 3
off=$(get "execute if block 9 60 8 minecraft:redstone_lamp[lit=false]" | tee -a "$RCON_OUT")

# C: target at the radar's own Y is filtered by the core buffer (0).
rcon "summon hbmaddontemplate:demo_drone 9 60 12" >/dev/null
sleep 3
same_level=$(get "execute if block 9 60 8 minecraft:redstone_lamp[lit=false]" | tee -a "$RCON_OUT")

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }
check "radar idle without targets" 'Test passed' "$idle"
check "addon drone detected through core RadarService" 'Test passed' "$lit"
check "signal drops after the drone is removed" 'Test passed' "$off"
check "core buffer filters a same-Y target" 'Test passed' "$same_level"

echo "===== radar-api smoke: $fail failure(s) ====="
exit $fail
