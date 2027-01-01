#!/usr/bin/env bash
# A5 solar boiler smoke: 16 linked mirrors push heat, water 100 -> steam.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/a5-solar-boiler-$STAMP.log"
RCON_OUT="$LOG_DIR/a5-solar-boiler-$STAMP.rcon.txt"
UNIVERSE="$RUN/a5-solar-boiler-universe"
RCON_PORT="${RCON_PORT:-25600}"
RCON_PASS="${RCON_PASS:-hbma5solarboiler}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.a5-solar-boiler-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe a5-solar-boiler-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -12 -12 12 12" >/dev/null
rcon "time set noon" >/dev/null
rcon "weather clear" >/dev/null

# Boiler floats at y=-54; mirrors sit on the ground at y=-60 (target = core+1 = -53).
rcon "setblock 0 -54 0 hbm1201machine:machine_solar_boiler[facing=south]" >/dev/null
sleep 2
rcon "data merge block 0 -54 0 {behavior:{water:{FluidName:\"minecraft:water\",Amount:100}}}" >/dev/null

# 16 mirrors inside the angle cone: dy=7, horizontal radius <= 7.
mirrors=0
for x in -5 -4 -3 -2 2 3 4 5; do
  for z in -5 -4 -3 -2 2 3 4 5; do
    dx=$x; dz=$z
    if [ $((dx*dx + dz*dz)) -le 49 ]; then
      rcon "setblock $x -60 $z hbm1201machine:solar_mirror" >/dev/null
      rcon "data merge block $x -60 $z {behavior:{targetX:0,targetY:-53,targetZ:0}}" >/dev/null
      mirrors=$((mirrors+1))
      [ "$mirrors" -ge 16 ] && break 2
    fi
  done
done
sleep 6
rcon "data get block 0 -54 0 behavior" >/dev/null
rcon "hbm renderstate 0 -54 0" >/dev/null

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
if grep -q 'FluidName: "hbm1201resource:steam", Amount: [1-9]' "$RCON_OUT"; then
  echo "  PASS water -> steam"; else echo "  FAIL no steam produced"; FAIL=1; fi
if grep -q 'water: {FluidName: "minecraft:water", Amount: [0-9][0-9]?}' "$RCON_OUT"; then
  echo "  PASS water consumed"; else echo "  WARN water amount not observed"; fi
echo "mirrors: $mirrors"; echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[a5-solar-boiler] PASS" || echo "[a5-solar-boiler] FAIL=$FAIL"
exit "$FAIL"
