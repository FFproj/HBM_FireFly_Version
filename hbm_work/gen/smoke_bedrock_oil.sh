#!/usr/bin/env bash
# Bedrock-oil detection smoke (1098): surface-damage clues on generation and the
# restored survey scanner grid / marker contract.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/bedrock-oil-$STAMP.log"
RCON_OUT="$LOG_DIR/bedrock-oil-$STAMP.rcon.txt"
UNIVERSE="bedrock-oil-universe"
RCON_PORT="${RCON_PORT:-25594}"
RCON_PASS="${RCON_PASS:-hbmboil}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"; rm -rf "$RUN/$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.bedrock-oil-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore_props() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:flat
set_prop generator-settings '{"layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:stone","height":120},{"block":"minecraft:dirt","height":3},{"block":"minecraft:grass_block","height":1}],"biome":"minecraft:plains"}'
set_prop generate-structures false; set_prop spawn-protection 0; set_prop difficulty peaceful
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
GRADLE_PID=""
cleanup() { if [ -n "$GRADLE_PID" ]; then node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true; sleep 5; kill "$GRADLE_PID" 2>/dev/null || true; fi; restore_props; }
trap cleanup EXIT
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }
rcon() { get "$*" | tee -a "$RCON_OUT" >/dev/null; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe $UNIVERSE --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -30 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -30 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -2 -2 8 8"

FAIL=0
# Negative scan: clean flat world has none of the scanner's target ores.
NEG="$(get "hbm radar survey_probe 8 60 8" | tee -a "$RCON_OUT")"
echo "$NEG"
if echo "$NEG" | grep -q 'oil=false bedrockOil=false coltan=false depth=false schist=false aussie=false markers=0 markerOk=true itemClass=true packetOk=true'; then
  echo "  PASS survey probe negative scan (no targets)"
else
  echo "  FAIL survey probe negative scan: $(echo "$NEG" | tail -1)"; FAIL=$((FAIL+1))
fi

# Prepare deterministic 16x16 surfaces for each feature chunk; the feature origin is the chunk
# centre so the 50 Gaussian surface spots (width 5) stay inside the chunk.
rcon "fill 0 60 0 47 60 15 minecraft:grass_block"
rcon "fill 48 60 0 63 60 15 minecraft:sand"
rcon "fill 64 60 0 79 60 15 minecraft:red_sand"
rcon "fill 80 60 0 95 60 15 minecraft:stone"
for cx in 8 24 40 56 72 88; do
  rcon "place feature hbm1201resource:ore_bedrock_oil $cx -64 8"
done

# Scanner targets outside the bedrock-oil diamond, on the old 5-block sample grid around (8,60,8).
rcon "setblock 3 39 8 hbm1201resource:ore_oil"
rcon "setblock 13 39 8 hbm1201resource:ore_coltan"
rcon "setblock 8 39 3 hbm1201resource:stone_depth"
rcon "setblock 8 39 13 hbm1201resource:stone_gneiss"
rcon "setblock -2 39 8 hbm1201resource:ore_australium"
sleep 1
POS="$(get "hbm radar survey_probe 8 60 8" | tee -a "$RCON_OUT")"
echo "$POS"
if echo "$POS" | grep -q '\[survey_probe\] PASS' \
  && echo "$POS" | grep -q 'oil=true bedrockOil=true coltan=true depth=true schist=true aussie=true' \
  && echo "$POS" | grep -qE 'markers=[1-9][0-9]* markerOk=true itemClass=true packetOk=true'; then
  echo "  PASS survey probe positive scan (all legacy targets + bedrock oil markers)"
else
  echo "  FAIL survey probe positive scan: $(echo "$POS" | tail -1)"; FAIL=$((FAIL+1))
fi

count_replace() {
  local name="$1" block="$2" x1="$3" y1="$4" z1="$5" x2="$6" y2="$7" z2="$8"
  local out n
  out=$(get "fill $x1 $y1 $z1 $x2 $y2 $z2 minecraft:stone replace $block" | tee -a "$RCON_OUT")
  n=$(echo "$out" | sed -n 's/.*Successfully filled \([0-9][0-9]*\).*/\1/p')
  if [ -n "$n" ] && [ "$n" -ge 1 ]; then
    echo "  PASS $name ($out)"
  else
    echo "  FAIL $name: $out"; FAIL=$((FAIL+1))
  fi
}

# Surface damage pass: dirt/grass -> dead & oily dirt; sand/red sand/stone -> dirty/cracked.
count_replace "grass surface -> dead dirt" "hbm1201nuclear:dirt_dead" 0 60 0 47 60 15
count_replace "grass surface -> oily dirt" "hbm1201nuclear:dirt_oily" 0 60 0 47 60 15
count_replace "sand surface -> oily sand" "hbm1201resource:sand_dirty" 48 60 0 63 60 15
count_replace "red sand surface -> red oily sand" "hbm1201resource:sand_dirty_red" 64 60 0 79 60 15
count_replace "stone surface -> cracked stone" "hbm1201resource:stone_cracked" 80 60 0 95 60 15
count_replace "bedrock oil feature placed" "hbm1201resource:ore_bedrock_oil" 0 -64 0 15 -60 15

rcon "save-all" >/dev/null 2>&1 || true
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""

if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Unknown packet' "$LOG"; then
  echo "  FAIL no server exceptions"; grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Unknown packet' "$LOG" | head -5; FAIL=$((FAIL+1))
else
  echo "  PASS no server exceptions"
fi
echo "log: $LOG"; echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[bedrock-oil] PASS" || echo "[bedrock-oil] FAIL=$FAIL"
exit "$FAIL"
