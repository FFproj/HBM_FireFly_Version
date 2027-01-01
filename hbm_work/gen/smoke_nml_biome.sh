#!/usr/bin/env bash
# 879: TerraBlender generates the No Man's Land biome in the overworld with a waste surface.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/nml-biome-$STAMP.log"
RCON_OUT="$LOG_DIR/nml-biome-$STAMP.rcon.txt"
UNIVERSE="$RUN/nml-biome-universe"
RCON_PORT="${RCON_PORT:-25724}"
RCON_PASS="${RCON_PASS:-hbmnmlbiome}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.nmlbiome-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:normal
set_prop level-seed 1234567; set_prop generate-structures false
set_prop spawn-protection 0; set_prop difficulty peaceful
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
GRADLE_PID=""
cleanup() { if [ -n "$GRADLE_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$GRADLE_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*" | tee -a "$RCON_OUT"; }
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe nml-biome-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 600 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 600 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

FAIL=0
# The biome's sellafite spot feature must place; /place feature ignores its biome/rarity
# placement modifiers. Build a grass platform above sea level first so the test does not
# depend on whether the spawn column is land or ocean.
rcon "fill 0 64 0 8 64 8 minecraft:grass_block" >/dev/null
rcon "place feature hbm1201machine:sellafield_spot 4 66 4" >/dev/null
spots=$(get "fill 0 63 0 8 68 8 minecraft:air replace hbm1201nuclear:sellafield_slaked")
if echo "$spots" | grep -qE 'Successfully filled [1-9]'; then
  echo "  PASS sellafield spot ($spots)"
else
  echo "  FAIL sellafield spot: $spots"; FAIL=1
fi

# 912: the NML-only uranium enrichment feature must place into stone.
# /place feature takes the configured feature id; nml_ore_uranium is the placed wrapper.
rcon "fill 0 58 0 8 66 8 minecraft:stone" >/dev/null
sleep 1
rcon "place feature hbm1201resource:ore_uranium 4 62 4" >/dev/null
ore=$(get "fill 0 58 0 8 66 8 minecraft:air replace hbm1201resource:ore_uranium")
if echo "$ore" | grep -qE 'Successfully filled [1-9]'; then
  echo "  PASS nml uranium ore ($ore)"
else
  echo "  FAIL nml uranium ore: $ore"; FAIL=1
fi

# 928: extra lead/fluorite veins in NML.
rcon "fill 0 58 0 8 66 8 minecraft:stone" >/dev/null
sleep 1
rcon "place feature hbm1201resource:ore_lead 4 62 4" >/dev/null
lead=$(get "fill 0 58 0 8 66 8 minecraft:air replace hbm1201resource:ore_lead")
if echo "$lead" | grep -qE 'Successfully filled [1-9]'; then
  echo "  PASS nml lead ore ($lead)"
else
  echo "  FAIL nml lead ore: $lead"; FAIL=1
fi

rcon "fill 0 58 0 8 66 8 minecraft:stone" >/dev/null
sleep 1
rcon "place feature hbm1201resource:ore_fluorite 4 62 4" >/dev/null
fluorite=$(get "fill 0 58 0 8 66 8 minecraft:air replace hbm1201resource:ore_fluorite")
if echo "$fluorite" | grep -qE 'Successfully filled [1-9]'; then
  echo "  PASS nml fluorite ore ($fluorite)"
else
  echo "  FAIL nml fluorite ore: $fluorite"; FAIL=1
fi

out=$(get "hbm worldgen nml 2048")
echo "$out" | tee -a "$RCON_OUT"

if echo "$out" | grep -qE 'nml at -?[0-9]+ -?[0-9]+ -?[0-9]+ biome=true'; then
  echo "  PASS nml biome found"
else
  echo "  FAIL nml biome: $out"; FAIL=1
fi

x=$(echo "$out" | sed -nE 's/.*nml at (-?[0-9]+) (-?[0-9]+) (-?[0-9]+).*/\1/p' | head -1)
y=$(echo "$out" | sed -nE 's/.*nml at (-?[0-9]+) (-?[0-9]+) (-?[0-9]+).*/\2/p' | head -1)
z=$(echo "$out" | sed -nE 's/.*nml at (-?[0-9]+) (-?[0-9]+) (-?[0-9]+).*/\3/p' | head -1)
surface=$(echo "$out" | sed -nE 's/.*surface=([a-z0-9_:]+).*/\1/p' | head -1)

case "$surface" in
  hbm1201nuclear:waste_earth|hbm1201nuclear:impact_dirt|hbm1201nuclear:waste_trinitite|hbm1201nuclear:sellafield_slaked)
    echo "  PASS waste surface ($surface)" ;;
  *)
    echo "  FAIL waste surface: ${surface:-<none>}"; FAIL=1 ;;
esac

if [ -n "$x" ] && [ -n "$y" ] && [ -n "$z" ]; then
  rcon "forceload add $x $z" >/dev/null
  check=$(get "execute if biome $x $y $z hbm1201nuclear:nuclear_wasteland")
  if echo "$check" | grep -q 'Test passed'; then
    echo "  PASS biome at reported position"
  else
    echo "  FAIL biome at reported position: $check"; FAIL=1
  fi
else
  echo "  FAIL position parse"; FAIL=1
fi

if grep -q 'Initialized TerraBlender biomes' "$LOG"; then
  echo "  PASS TerraBlender initialized"
else
  echo "  FAIL TerraBlender not initialized"; FAIL=1
fi

if grep -qE 'Failed to parse|Unknown biome|Couldn.t parse|Exception in thread "Server thread"|Missing or unsupported mandatory dependencies' "$LOG"; then
  echo "  FAIL load exceptions"
  grep -E 'Failed to parse|Unknown biome|Couldn.t parse|Exception in thread "Server thread"|Missing or unsupported mandatory dependencies' "$LOG" | head -8
  FAIL=1
else
  echo "  PASS no load exceptions"
fi

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[nml-biome] PASS" || echo "[nml-biome] FAIL"
exit "$FAIL"
