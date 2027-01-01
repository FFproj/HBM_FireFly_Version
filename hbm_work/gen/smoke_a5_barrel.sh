#!/usr/bin/env bash
# A5 barrel smoke: water bucket in the load slot fills the tank and moves the empty bucket out.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/a5-barrel-$STAMP.log"
RCON_OUT="$LOG_DIR/a5-barrel-$STAMP.rcon.txt"
UNIVERSE="$RUN/a5-barrel-universe"
RCON_PORT="${RCON_PORT:-25601}"
RCON_PASS="${RCON_PASS:-hbma5barrel}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.a5-barrel-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe a5-barrel-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -4 -4 12 12" >/dev/null

rcon "setblock 4 -60 4 hbm1201machine:barrel_steel" >/dev/null
rcon "setblock 5 -60 4 hbm1201machine:fluid_pipe" >/dev/null
sleep 2
rcon "data merge block 4 -60 4 {behavior:{mode:0,inventory:{Size:6,Items:[{Slot:2b,id:\"minecraft:water_bucket\",Count:1b}]}}}" >/dev/null
sleep 4
rcon "data get block 4 -60 4 behavior" >/dev/null
menu_probe=$(node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "hbm gui probe 4 -60 4" | tee -a "$RCON_OUT")
# An empty generic tank must still accept a pipe: the pipe's WEST arm turns on. `/setblock`
# writes the default (unconnected) state, so force a neighbor update first, then probe with a
# setblock because its "Changed the block" reply is visible over RCON.
rcon "setblock 6 -60 4 minecraft:stone" >/dev/null
rcon "setblock 6 -60 4 minecraft:air" >/dev/null
rcon "execute if block 5 -60 4 hbm1201machine:fluid_pipe[west=true] run setblock 4 -60 5 minecraft:stone" >/dev/null

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

FAIL=0
if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError' "$LOG" | head -5; FAIL=1
else
  echo "  PASS no server exceptions"
fi
if grep -q 'FluidName: "minecraft:water", Amount: 1000' "$RCON_OUT"; then
  echo "  PASS bucket -> tank"; else echo "  FAIL tank did not receive water"; FAIL=1; fi
if grep -q 'id: "minecraft:bucket"' "$RCON_OUT"; then
  echo "  PASS empty bucket moved to output"; else echo "  FAIL empty bucket not moved"; FAIL=1; fi
if grep -q 'mode: 0' "$RCON_OUT"; then
  echo "  PASS mode persisted"; else echo "  WARN mode not observed"; fi
if grep -q 'Changed the block at 4, -60, 5' "$RCON_OUT"; then
  echo "  PASS pipe attaches to empty generic tank"; else echo "  FAIL pipe did not attach"; FAIL=1; fi
menu_data=$(echo "$menu_probe" | grep -oE 'data=5:[0-9,-]+' | head -1)
menu_vals="${menu_data#*:}"
IFS=',' read -r alo ahi _ m_mode _ <<< "$menu_vals"
menu_amount=$(( ${alo:-0} + ${ahi:-0} * 65536 ))
if echo "$menu_probe" | grep -q 'custom menu BarrelMenu' && [ -n "$menu_data" ] \
    && [ "$menu_amount" -gt 0 ]; then
  echo "  PASS barrel menu uses MenuDataBuilder (amount=$menu_amount, mode=$m_mode)"
else
  echo "  FAIL barrel menu probe: $menu_probe"; FAIL=1
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[a5-barrel] PASS" || echo "[a5-barrel] FAIL=$FAIL"
exit "$FAIL"
