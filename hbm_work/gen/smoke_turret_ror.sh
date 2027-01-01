#!/usr/bin/env bash
# Turret ROR: drive setactive / target flags / whitelist / setmanual / enqueue / setmode
# through a radio_torch_controller fed by the dev "hbm radar rtty send" command.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/turret-ror-$STAMP.log"
RCON_OUT="$LOG_DIR/turret-ror-$STAMP.rcon.txt"
UNIVERSE="$RUN/turret-ror-universe"
RCON_PORT="${RCON_PORT:-25654}"
RCON_PASS="${RCON_PASS:-hbmror}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.turret-bak"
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
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }

( cd "$MACH" && ./gradlew runServer --offline --args="--universe turret-ror-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3
rcon "forceload add 0 0 32 32" >/dev/null
rcon "gamerule doMobSpawning false" >/dev/null
rcon "difficulty easy" >/dev/null

fail=0

# HIMARS + controller torch on top.
rcon "setblock 0 -59 0 hbm1201machine:turret_himars[facing=north]" >/dev/null
for dx in 0 1 2 3; do
  for dz in 0 1 2 3; do
    if [ "$dx" -eq 0 ] && [ "$dz" -eq 0 ]; then continue; fi
    rcon "setblock $dx -59 $dz hbm1201machine:turret_part_large[facing=north,dx=$dx,dz=$dz]" >/dev/null
  done
done
rcon 'data merge block 0 -59 0 {energy:1000000,ammo:{Size:11,Items:[{Slot:0b,id:"hbm1201machine:turret_chip",Count:1b},{Slot:1b,id:"hbm1201machine:ammo_himars_standard",Count:1b}]}}' >/dev/null
rcon "setblock 0 -58 0 hbm1201machine:radio_torch_controller[facing=up]" >/dev/null
rcon 'data merge block 0 -58 0 {rttyChannel:"turt",rttyPolling:0b,rttyPrev:"",rttyReceiving:0b}' >/dev/null
sleep 1

torch=$(get "execute if block 0 -58 0 hbm1201machine:radio_torch_controller[facing=up]")
check "controller torch sits on the turret" 'Test passed' "$torch"

rcon "hbm radar rtty send turt setactive!0" >/dev/null
sleep 2
state=$(get "hbm radar turret probe 0 -59 0" | tee -a "$RCON_OUT")
check "setactive!0 turns the turret off" 'active=false' "$state"

rcon "hbm radar rtty send turt setactive!1" >/dev/null
sleep 2
state=$(get "hbm radar turret probe 0 -59 0" | tee -a "$RCON_OUT")
check "setactive!1 turns the turret back on" 'active=true' "$state"

rcon "hbm radar rtty send turt targetplayers!1" >/dev/null
sleep 2
players=$(get "data get block 0 -59 0 targetPlayers" | tee -a "$RCON_OUT")
check "targetplayers!1 enables player targeting" 'block data: ?1' "$players"

rcon "hbm radar rtty send turt targetmobs!0" >/dev/null
sleep 2
mobs=$(get "data get block 0 -59 0 targetMobs" | tee -a "$RCON_OUT")
check "targetmobs!0 disables mob targeting" 'block data: ?0' "$mobs"

rcon "hbm radar rtty send turt addwhitelist!Dev" >/dev/null
sleep 2
chip=$(get "data get block 0 -59 0 ammo" | tee -a "$RCON_OUT")
check "addwhitelist!Dev records the name on the chip" 'Dev' "$chip"

rcon "hbm radar rtty send turt setmanual!1" >/dev/null
sleep 2
mode=$(get "data get block 0 -59 0 mode" | tee -a "$RCON_OUT")
check "setmanual!1 switches HIMARS to manual" 'block data: ?1' "$mode"

# Freeze the turret while queueing so the queued shot cannot fire before the check.
rcon "hbm radar rtty send turt setactive!0" >/dev/null
sleep 2
rcon "hbm radar rtty send turt enqueue!2:-59:300" >/dev/null
sleep 2
queued=$(get "hbm radar turret probe 0 -59 0" | tee -a "$RCON_OUT")
check "enqueue!x:y:z fills the coordinate queue" 'queued=1' "$queued"

rcon "hbm radar rtty send turt setactive!1" >/dev/null
sleep 18
consumed=$(get "hbm radar turret probe 0 -59 0" | tee -a "$RCON_OUT")
check "reactivated turret fires the queued coordinate" 'queued=0' "$consumed"

# Arty: setmode!2 through its own controller.
rcon "setblock 20 -59 0 hbm1201machine:turret_arty[facing=north]" >/dev/null
rcon "setblock 20 -58 0 hbm1201machine:radio_torch_controller[facing=up]" >/dev/null
rcon 'data merge block 20 -58 0 {rttyChannel:"arty",rttyPolling:0b,rttyPrev:"",rttyReceiving:0b}' >/dev/null
sleep 1
rcon "hbm radar rtty send arty setmode!2" >/dev/null
sleep 2
artymode=$(get "data get block 20 -59 0 mode" | tee -a "$RCON_OUT")
check "setmode!2 switches Arty to manual" 'block data: ?2' "$artymode"

# Reader torches: publish VAL:energy and VAL:active.
rcon "hbm radar rtty send turt setactive!0" >/dev/null
sleep 2
rcon "setblock 0 -59 -1 hbm1201machine:radio_torch_reader[facing=north]" >/dev/null
rcon 'data merge block 0 -59 -1 {rttyPolling:1b,rttyChannel0:"tval",rttyName0:"energy",rttyPrev0:"",rttyChannel1:"tact",rttyName1:"active",rttyPrev1:""}' >/dev/null
sleep 3
energy=$(get "data get block 0 -59 0 energy" | grep -oE '[0-9]+$')
listen=$(get "hbm radar rtty listen tval" | tee -a "$RCON_OUT")
check "reader publishes VAL:energy ($energy)" "= ?$energy$" "$listen"
tact=$(get "hbm radar rtty listen tact" | tee -a "$RCON_OUT")
check "reader publishes VAL:active=0" '= ?0$' "$tact"

echo "===== turret ror smoke: $fail failure(s) ====="
exit $fail
