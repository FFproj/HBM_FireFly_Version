#!/usr/bin/env bash
# Batch 1044: legacy DoorDecl multi-block doors/hatches server smoke.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/legacy-doors-$STAMP.log"
RCON_OUT="$LOG_DIR/legacy-doors-$STAMP.rcon.txt"
UNIVERSE="$RUN/legacy-doors-universe"
RCON_PORT="${RCON_PORT:-25795}"
RCON_PASS="${RCON_PASS:-hbmlegacydoor}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.legacydoor-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe legacy-doors-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add -40 -32 360 40" >/dev/null

FAIL=0
i=0
for id in blast_door sliding_blast_door cargo_door sliding_seal_door vault_door fire_door transition_seal secure_access_door large_vehicle_door qe_containment qe_sliding_door round_airlock_door water_door; do
  x=$((i * 24 - 24)); y=-60; z=8
  rcon "setblock $x $y $z hbm1201machine:$id[facing=south,open=false]" >/dev/null
  master=$(get "execute if block $x $y $z hbm1201machine:$id[facing=south,open=false]" | tee -a "$RCON_OUT")
  part=$(get "execute if block $x $((y + 1)) $z hbm1201machine:legacy_door_part" | tee -a "$RCON_OUT")
  if echo "$master" | grep -q 'Test passed' && echo "$part" | grep -q 'Test passed'; then
    echo "  PASS $id master + shell"
  else
    echo "  FAIL $id: master=$master part=$part"; FAIL=1
  fi
  i=$((i+1))
done

# Silo hatches: 5x5 / 7x7 flat footprint. Facing south rotates local +X to +Z.
for pair in "silo_hatch 1" "silo_hatch_large 1"; do
  set -- $pair; id=$1; off=$2; x=8; y=-60; z=30
  rcon "setblock $x $y $z hbm1201machine:$id[facing=south,open=false]" >/dev/null
  master=$(get "execute if block $x $y $z hbm1201machine:$id[facing=south,open=false]" | tee -a "$RCON_OUT")
  part=$(get "execute if block $x $y $((z + off)) hbm1201machine:legacy_door_part" | tee -a "$RCON_OUT")
  if echo "$master" | grep -q 'Test passed' && echo "$part" | grep -q 'Test passed'; then
    echo "  PASS $id master + shell"
  else
    echo "  FAIL $id: master=$master part=$part"; FAIL=1
  fi
done

# Redstone opens the door: parts switch to open=true and lose collision.
x=40; y=-60; z=8
rcon "setblock $x $y $z hbm1201machine:fire_door[facing=south,open=false]" >/dev/null
rcon "setblock $((x - 1)) $y $z minecraft:redstone_block" >/dev/null
sleep 1
opened=$(get "execute if block $x $y $z hbm1201machine:fire_door[facing=south,open=true]" | tee -a "$RCON_OUT")
shapeOut=$(get "hbm machine shape $x $((y + 1)) $z" | tee -a "$RCON_OUT")
if echo "$opened" | grep -q 'Test passed' && echo "$shapeOut" | grep -q 'collision=\[\]'; then
  echo "  PASS redstone opens fire_door and clears part collision"
else
  echo "  FAIL redstone fire_door: opened=$opened shape=$shapeOut"; FAIL=1
fi
rcon "setblock $((x - 1)) $y $z minecraft:air" >/dev/null
sleep 1
closed=$(get "execute if block $x $y $z hbm1201machine:fire_door[facing=south,open=false]" | tee -a "$RCON_OUT")
if echo "$closed" | grep -q 'Test passed'; then
  echo "  PASS redstone off closes fire_door"
else
  echo "  FAIL redstone off: $closed"; FAIL=1
fi

# Right-clicking any shell cell (not only the master) toggles the door; an open door is still clickable.
x=60; y=-60; z=8
rcon "setblock $x $y $z hbm1201machine:fire_door[facing=south,open=false]" >/dev/null
use1=$(get "hbm machine use $((x - 1)) $((y + 1)) $z minecraft:air" | tee -a "$RCON_OUT")
sleep 1
opened=$(get "execute if block $x $y $z hbm1201machine:fire_door[facing=south,open=true]" | tee -a "$RCON_OUT")
shapeOpen=$(get "hbm machine shape $((x - 1)) $((y + 1)) $z" | tee -a "$RCON_OUT")
use2=$(get "hbm machine use $((x - 1)) $((y + 1)) $z minecraft:air" | tee -a "$RCON_OUT")
sleep 1
closed=$(get "execute if block $x $y $z hbm1201machine:fire_door[facing=south,open=false]" | tee -a "$RCON_OUT")
if echo "$use1" | grep -q "result=CONSUME" && echo "$opened" | grep -q "Test passed" && echo "$shapeOpen" | grep -qF "collision=[]" && echo "$use2" | grep -q "result=CONSUME" && echo "$closed" | grep -q "Test passed"; then
  echo "  PASS part click opens + open shell still clickable to close"
else
  echo "  FAIL part click toggle: use1=$use1 opened=$opened shape=$shapeOpen use2=$use2 closed=$closed"; FAIL=1
fi

if grep -qE 'Parsing error loading recipe|Failed to parse recipe|Unknown block|Couldn.t load loot table|Exception ticking|IllegalArgumentException' "$LOG"; then
  echo "  FAIL server parse/tick errors"; grep -E 'Parsing error loading recipe|Failed to parse recipe|Unknown block|Couldn.t load loot table|Exception ticking|IllegalArgumentException' "$LOG" | head -8; FAIL=1
else
  echo "  PASS no server parse/tick errors"
fi

rcon "stop" >/dev/null 2>&1 || true
sleep 6
kill "$GRADLE_PID" 2>/dev/null || true
wait "$GRADLE_PID" 2>/dev/null || true
GRADLE_PID=""
echo "log: $LOG"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[legacy-doors] PASS" || echo "[legacy-doors] FAIL"
exit "$FAIL"
