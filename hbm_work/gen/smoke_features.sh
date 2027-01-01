#!/usr/bin/env bash
# 1030: modpack feature gates (hbm1201machine-features.toml).
#   A: defaults are generated and all gates report true
#   B: space/gas/meteor gates off: /hbm features reports false, the meteor command refuses,
#      the satellite command tree disappears
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG1="$LOG_DIR/features-a-$STAMP.log"
LOG2="$LOG_DIR/features-b-$STAMP.log"
RCON_OUT="$LOG_DIR/features-$STAMP.rcon.txt"
UNIVERSE="$RUN/features-universe"
RCON_PORT="${RCON_PORT:-25725}"
RCON_PASS="${RCON_PASS:-hbmfeatures}"
# SERVER configs are per-world in 1.20.1: <world>/serverconfig, not run/config.
FEATURE_CFG="$UNIVERSE/smoke/serverconfig/hbm1201machine-features.toml"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.features-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
restore() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:flat
set_prop generate-structures false; set_prop spawn-protection 0; set_prop difficulty peaceful
[ -f "$RUN/eula.txt" ] || printf 'eula=true\n' > "$RUN/eula.txt"
GRADLE_PID=""
cleanup() {
  if [ -n "$GRADLE_PID" ]; then
    node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true
    sleep 5; kill "$GRADLE_PID" 2>/dev/null || true; wait "$GRADLE_PID" 2>/dev/null || true
  fi
  restore
}
trap cleanup EXIT
get() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$1"; }
rcon() { node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "$*" | tee -a "$RCON_OUT"; }

start_server() { # $1 log
  ( cd "$MACH" && ./gradlew runServer --offline --args="--universe features-universe --world smoke" ) > "$1" 2>&1 &
  GRADLE_PID=$!
  local e=0
  while [ "$e" -lt 300 ]; do
    grep -q 'Done (' "$1" 2>/dev/null && return 0
    kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$1"; return 1; }
    sleep 2; e=$((e+2))
  done
  echo "server timeout"; tail -20 "$1"; return 1
}

stop_server() {
  node "$ROOT/hbm_work/gen/rcon.mjs" 127.0.0.1 "$RCON_PORT" "$RCON_PASS" "stop" >/dev/null 2>&1 || true
  sleep 6
  kill "$GRADLE_PID" 2>/dev/null || true
  wait "$GRADLE_PID" 2>/dev/null || true
  GRADLE_PID=""
}

FAIL=0
rm -f "$FEATURE_CFG"

# --- A: defaults -----------------------------------------------------------
start_server "$LOG1" || exit 1
sleep 3
out_a=$(get "hbm features" | tee -a "$RCON_OUT")
if echo "$out_a" | grep -q 'space.enabled=true' \
  && echo "$out_a" | grep -q 'systems.gasHazards=true meteors=true' \
  && echo "$out_a" | grep -q 'effective: soyuz=true satellites=true mining=true science=true strikes=true' \
  && echo "$out_a" | grep -q 'modules: resource=true nuclear=true industry=true decoration=true world=true disabledMachines=0 disabledItems=0'; then
  echo "  PASS default gates true"
else
  echo "  FAIL default gates: $out_a"; FAIL=1
fi
if grep -q 'gasHazards = true' "$FEATURE_CFG" 2>/dev/null \
  && grep -q 'enabled = true' "$FEATURE_CFG" 2>/dev/null \
  && grep -q 'disabledMachines' "$FEATURE_CFG" 2>/dev/null; then
  echo "  PASS feature config generated ($FEATURE_CFG)"
else
  echo "  FAIL feature config not generated"; ls -l "$FEATURE_CFG" 2>/dev/null; FAIL=1
fi

# Tick sentinel: with no inputs a machine with active ticking resets a merged progress value.
# A blacklisted / module-disabled machine must keep the sentinel untouched.
rcon "setblock 8 -60 8 hbm1201machine:machine_rockmill[facing=north]" >/dev/null
rcon "setblock 24 -60 8 hbm1201machine:machine_silex[facing=north]" >/dev/null
sleep 1
rcon 'data merge block 8 -60 8 {behavior:{progress:123}}' >/dev/null
rcon 'data merge block 24 -60 8 {behavior:{progress:123}}' >/dev/null
sleep 2
pa=$(get "data get block 8 -60 8 behavior.progress")
sa=$(get "data get block 24 -60 8 behavior.progress")
if echo "$pa" | grep -qE ': 0$' && echo "$sa" | grep -qE ': 0$'; then
  echo "  PASS active machines reset the progress sentinel"
else
  echo "  FAIL progress sentinel: rockmill=$pa silex=$sa"; FAIL=1
fi
active_a=$(get "hbm features machine hbm1201machine:machine_microwave" | tee -a "$RCON_OUT")
if echo "$active_a" | grep -q 'active=true'; then
  echo "  PASS default machines active"
else
  echo "  FAIL default machine active: $active_a"; FAIL=1
fi

# Recipe controls: with the default config every recipe is present.
rec_ok=1
check_recipe() { # id expected
  local out
  out=$(get "hbm features recipe $1" | tee -a "$RCON_OUT")
  if ! echo "$out" | grep -q "present=$2"; then
    echo "  FAIL recipe $1 expected present=$2: $out"; rec_ok=0
  fi
}
check_recipe "hbm1201machine:crafting_tools/geiger_counter" true
check_recipe "hbm1201machine:anvil_construction/machine_rockmill" true
check_recipe "hbm1201machine:assembly_machines/ass_satdock" true
check_recipe "hbm1201machine:crafting_deco/concrete_white" true
check_recipe "hbm1201machine:crafting_machines/machine_microwave" true
check_recipe "minecraft:crafting_table" true
if [ "$rec_ok" -eq 1 ]; then
  echo "  PASS default recipes present"
else
  FAIL=1
fi
stop_server

# --- B: gates off ----------------------------------------------------------
rm -f "$FEATURE_CFG"
mkdir -p "$(dirname "$FEATURE_CFG")"
cat > "$FEATURE_CFG" <<'EOF'
[systems]
	gasHazards = false
	meteors = false

[modules]
	resource = false
	nuclear = false
	industry = false
	decoration = false
	world = false

[content]
	disabledMachines = ["machine_rockmill"]
	disabledItems = ["hbm1201machine:sat_science"]

[space]
	enabled = false
EOF
start_server "$LOG2" || exit 1
sleep 3
out_b=$(get "hbm features" | tee -a "$RCON_OUT")
if echo "$out_b" | grep -q 'space.enabled=false' \
  && echo "$out_b" | grep -q 'systems.gasHazards=false meteors=false' \
  && echo "$out_b" | grep -q 'modules: resource=false nuclear=false industry=false decoration=false world=false disabledMachines=1 disabledItems=1' \
  && echo "$out_b" | grep -q 'effective: soyuz=false satellites=false mining=false science=false strikes=false'; then
  echo "  PASS disabled gates reported"
else
  echo "  FAIL disabled gates: $out_b"; FAIL=1
fi

# Visibility predicate used by the creative tabs, JEI info pages and catalysts.
vis_ok=1
check_visible() { # id expected
  local out
  out=$(get "hbm features item $1" | tee -a "$RCON_OUT")
  if ! echo "$out" | grep -q "visible=$2"; then
    echo "  FAIL visibility $1 expected $2: $out"; vis_ok=0
  fi
}
check_visible "hbm1201machine:machine_rockmill" false
check_visible "hbm1201machine:machine_silex" false
check_visible "hbm1201resource:wrench" false
check_visible "hbm1201nuclear:geiger_counter" false
check_visible "hbm1201machine:sat_laser" false
check_visible "hbm1201machine:concrete_white" false
check_visible "hbm1201machine:block_meteor" false
check_visible "hbm1201machine:machine_microwave" false
check_visible "minecraft:stone" true
if [ "$vis_ok" -eq 1 ]; then
  echo "  PASS item visibility gates"
else
  FAIL=1
fi

# Hidden outputs must also disappear from the recipe manager (F4).
rec_ok=1
check_recipe "hbm1201machine:crafting_tools/geiger_counter" false
check_recipe "hbm1201machine:anvil_construction/machine_rockmill" false
check_recipe "hbm1201machine:assembly_machines/ass_satdock" false
check_recipe "hbm1201machine:crafting_deco/concrete_white" false
check_recipe "hbm1201machine:crafting_machines/machine_microwave" false
check_recipe "minecraft:crafting_table" true
if [ "$rec_ok" -eq 1 ]; then
  echo "  PASS disabled outputs removed from recipes"
else
  FAIL=1
fi

# Same sentinel after restart: the blacklisted rock mill and the nuclear-disabled silex
# must not tick, so their timers stay at 123.
rcon 'data merge block 8 -60 8 {behavior:{progress:123}}' >/dev/null
rcon 'data merge block 24 -60 8 {behavior:{progress:123}}' >/dev/null
sleep 2
pb=$(get "data get block 8 -60 8 behavior.progress")
sb=$(get "data get block 24 -60 8 behavior.progress")
if echo "$pb" | grep -qE ': 123$' && echo "$sb" | grep -qE ': 123$'; then
  echo "  PASS disabled machines stay inert (sentinel kept)"
else
  echo "  FAIL disabled machines ticked: rockmill=$pb silex=$sb"; FAIL=1
fi
active_b=$(get "hbm features machine hbm1201machine:machine_microwave" | tee -a "$RCON_OUT")
if echo "$active_b" | grep -q 'active=false'; then
  echo "  PASS industry machines inactive"
else
  echo "  FAIL industry machine still active: $active_b"; FAIL=1
fi
meteor=$(get "hbm meteor 0 0" | tee -a "$RCON_OUT")
if echo "$meteor" | grep -qi 'Meteors are disabled'; then
  echo "  PASS meteor command refused"
else
  echo "  FAIL meteor command: $meteor"; FAIL=1
fi
sat=$(get "hbm satellite list" | tee -a "$RCON_OUT")
if echo "$sat" | grep -qiE 'Unknown|incomplete|Incorrect argument'; then
  echo "  PASS satellite command tree disabled"
else
  echo "  FAIL satellite command still present: $sat"; FAIL=1
fi

# /reload reloads the recipe manager from the datapack; OnDatapackSyncEvent must re-apply the
# filter before vanilla resends the recipe packet.
rcon "reload" >/dev/null
sleep 8
rec_reload=$(get "hbm features recipe hbm1201machine:anvil_construction/machine_rockmill" | tee -a "$RCON_OUT")
if echo "$rec_reload" | grep -q 'present=false'; then
  echo "  PASS recipe filter survives /reload"
else
  echo "  FAIL recipe returned after /reload: $rec_reload"; FAIL=1
fi
stop_server

echo "log A: $LOG1"
echo "log B: $LOG2"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[features] PASS" || echo "[features] FAIL"
exit "$FAIL"
