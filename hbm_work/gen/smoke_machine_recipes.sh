#!/usr/bin/env bash
# Machine infrastructure recipes: power cables, logistics, crusher and the old
# flow-control/satellite/rail recipes all resolve with the expected result and count.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/machine-recipes-$STAMP.log"
RCON_OUT="$LOG_DIR/machine-recipes-$STAMP.rcon.txt"
UNIVERSE="$RUN/machine-recipes-universe"
RCON_PORT="${RCON_PORT:-25661}"
RCON_PASS="${RCON_PASS:-hbmrecipes}"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"

PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.recipes-bak"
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

( cd "$MACH" && ./gradlew runServer --offline --args="--universe machine-recipes-universe --world smoke" ) > "$LOG" 2>&1 &
GRADLE_PID=$!
e=0
while [ "$e" -lt 300 ]; do
  grep -q 'Done (' "$LOG" 2>/dev/null && break
  kill -0 "$GRADLE_PID" 2>/dev/null || { echo "server exited"; tail -20 "$LOG"; exit 1; }
  sleep 2; e=$((e+2))
done
[ "$e" -lt 300 ] || { echo "server timeout"; tail -20 "$LOG"; exit 1; }
sleep 3

fail=0
check() { local label="$1" pattern="$2" text="$3"; if echo "$text" | grep -qE "$pattern"; then echo "  PASS $label"; else echo "  FAIL $label: $text"; fail=$((fail+1)); fi; }

check_recipe() {
  local id="$1" item="$2" count="$3"
  local out
  out=$(get "hbm radar recipe $id" | tee -a "$RCON_OUT")
  check "recipe $id = $item x$count" "result=$item count=$count" "$out"
}

check_recipe "hbm1201machine:cable_mv" "hbm1201machine:cable_mv" 3
check_recipe "hbm1201machine:cable_hv" "hbm1201machine:cable_hv" 3
check_recipe "hbm1201machine:cable_ev" "hbm1201machine:cable_ev" 3
check_recipe "hbm1201machine:flow_control_pump" "hbm1201machine:flow_control_pump" 1
check_recipe "hbm1201machine:pole_satellite_receiver" "hbm1201machine:pole_satellite_receiver" 1
check_recipe "hbm1201machine:rail_narrow" "hbm1201machine:rail_narrow" 64
check_recipe "hbm1201machine:rail_booster" "hbm1201machine:rail_booster" 6
check_recipe "hbm1201machine:item_pipe" "hbm1201machine:item_pipe" 8
check_recipe "hbm1201machine:item_endpoint" "hbm1201machine:item_endpoint" 1
check_recipe "hbm1201machine:conveyor" "hbm1201machine:conveyor" 8
check_recipe "hbm1201machine:crusher" "hbm1201machine:crusher" 1

# PWR reactor shell parts (old AssemblyMachineRecipes:538-569).
check_recipe "hbm1201machine:assembly_pwr_fuel" "hbm1201machine:pwr_fuel" 4
check_recipe "hbm1201machine:assembly_pwr_control" "hbm1201machine:pwr_control" 4
check_recipe "hbm1201machine:assembly_pwr_channel" "hbm1201machine:pwr_channel" 4
check_recipe "hbm1201machine:assembly_pwr_heatex" "hbm1201machine:pwr_heatex" 4
check_recipe "hbm1201machine:assembly_pwr_heatsink" "hbm1201machine:pwr_heatsink" 4
check_recipe "hbm1201machine:assembly_pwr_reflector" "hbm1201machine:pwr_reflector" 4
check_recipe "hbm1201machine:assembly_pwr_reflector_alt" "hbm1201machine:pwr_reflector" 4
check_recipe "hbm1201machine:assembly_pwr_casing" "hbm1201machine:pwr_casing" 4
check_recipe "hbm1201machine:assembly_pwr_controller" "hbm1201machine:pwr_controller" 1
check_recipe "hbm1201machine:assembly_pwr_port" "hbm1201machine:pwr_port" 4
check_recipe "hbm1201machine:assembly_pwr_neutron_source" "hbm1201machine:pwr_neutron_source" 1

echo "===== machine recipes smoke: $fail failure(s) ====="
exit $([ "$fail" -eq 0 ] && echo 0 || echo 1)
