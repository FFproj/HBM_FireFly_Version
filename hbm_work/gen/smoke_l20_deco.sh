#!/usr/bin/env bash
# 1039 L20: brick_red, vinyl_tile_large/small and the five-tall lantern post.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/l20-deco-$STAMP.log"
RCON_OUT="$LOG_DIR/l20-deco-$STAMP.rcon.txt"
UNIVERSE="$RUN/l20-deco-universe"
RCON_PORT="${RCON_PORT:-25821}"
RCON_PASS="${RCON_PASS:-hbml20}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.l20-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe l20-deco-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

FAIL=0
check_block() { # blockstate pos
  rcon "setblock $2 $1" >/dev/null
  local out
  out=$(get "execute if block $2 $1" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q 'Test passed'; then echo "  PASS $1"; else echo "  FAIL $1: $out"; FAIL=1; fi
}

# brick_red: six-way facing + plain state.
check_block "hbm1201machine:brick_red[facing=up,plain=false]" "0 -60 4"
check_block "hbm1201machine:brick_red[facing=north,plain=true]" "4 -60 4"
# vinyl tiles.
check_block "hbm1201machine:vinyl_tile_large" "8 -60 4"
check_block "hbm1201machine:vinyl_tile_small" "12 -60 4"

# lantern: placing the core creates the four cells above it.
rcon "setblock 20 -60 4 hbm1201machine:lantern[facing=north,cell=false]" >/dev/null
out=$(get "execute if block 20 -60 4 hbm1201machine:lantern[facing=north,cell=false]" | tee -a "$RCON_OUT")
if echo "$out" | grep -q 'Test passed'; then echo "  PASS lantern core"; else echo "  FAIL lantern core: $out"; FAIL=1; fi
for dy in 1 2 3 4; do
  y=$(( -60 + dy ))
  out=$(get "execute if block 20 $y 4 hbm1201machine:lantern[facing=north,cell=true]" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q 'Test passed'; then echo "  PASS lantern cell +$dy"; else echo "  FAIL lantern cell +$dy: $out"; FAIL=1; fi
done

# Loot: core drops one lantern, a cell drops nothing.
rcon "setblock 24 -60 4 hbm1201machine:lantern[facing=east,cell=false]" >/dev/null
rcon "setblock 40 -60 40 minecraft:chest replace" >/dev/null
rcon "data merge block 40 -60 40 {Items:[]}" >/dev/null
rcon "loot insert 40 -60 40 mine 24 -60 4" >/dev/null
out=$(get "data get block 40 -60 40 Items" | tee -a "$RCON_OUT")
if echo "$out" | grep -q 'hbm1201machine:lantern'; then echo "  PASS lantern core loot"; else echo "  FAIL lantern core loot: $out"; FAIL=1; fi
rcon "data merge block 40 -60 40 {Items:[]}" >/dev/null
rcon "loot insert 40 -60 40 mine 24 -59 4" >/dev/null
out=$(get "data get block 40 -60 40 Items" | tee -a "$RCON_OUT")
if echo "$out" | grep -q '"id"'; then echo "  FAIL lantern cell loot: $out"; FAIL=1; else echo "  PASS lantern cell no loot"; fi

for r in lantern vinyl_tile_large vinyl_tile_small vinyl_tile_large_from_small; do
  out=$(get "hbm features recipe hbm1201machine:crafting_deco/$r" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q 'present=true'; then echo "  PASS recipe $r"; else echo "  FAIL recipe $r: $out"; FAIL=1; fi
done

for id in hbm1201machine:brick_red hbm1201machine:vinyl_tile_large hbm1201machine:vinyl_tile_small hbm1201machine:lantern; do
  out=$(get "hbm features item $id" | tee -a "$RCON_OUT")
  if echo "$out" | grep -q 'visible=true'; then echo "  PASS visible $id"; else echo "  FAIL visible $id: $out"; FAIL=1; fi
done

if grep -qE 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Unable to load model|Couldn.t parse loot table|Unknown item' "$LOG"; then
  echo "  FAIL server/resource exceptions"
  grep -E 'Exception ticking|NoClassDefFoundError|Invalid packet|Failed to parse recipe|Unable to load model|Couldn.t parse loot table|Unknown item' "$LOG" | head -5
  FAIL=1
else
  echo "  PASS no server/resource exceptions"
fi
rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[l20-deco] PASS" || echo "[l20-deco] FAIL"
exit "$FAIL"
