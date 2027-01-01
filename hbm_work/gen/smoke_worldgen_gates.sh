#!/usr/bin/env bash
# 1032: worldgen feature gates (ores, meteor impacts, NML biome).
#   A: default config - ore + meteor-impact features are attached to minecraft:plains,
#      the No Man's Land biome is reachable
#   B: worldgen.ores/meteorImpacts/nmlBiome=false - both features disappear from the biome
#      generation settings and /hbm worldgen nml reports "not found"
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RUN="$MACH/run"
LOG_DIR="$ROOT/hbm_work/logs/n0"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG1="$LOG_DIR/worldgen-a-$STAMP.log"
LOG2="$LOG_DIR/worldgen-b-$STAMP.log"
RCON_OUT="$LOG_DIR/worldgen-$STAMP.rcon.txt"
UNIVERSE="$RUN/worldgen-gates-universe"
RCON_PORT="${RCON_PORT:-25726}"
RCON_PASS="${RCON_PASS:-hbmworldgen}"
# Worldgen flags are COMMON: global config/, not the per-world serverconfig.
FEATURE_CFG="$RUN/config/hbm1201machine-worldgen.toml"
FEATURE_BAK="$RUN/config/hbm1201machine-worldgen.toml.smoke-bak"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"

mkdir -p "$LOG_DIR"; rm -rf "$UNIVERSE"; : > "$RCON_OUT"
PROPS="$RUN/server.properties"; PROPS_BAK="$RUN/server.properties.worldgen-bak"
[ -f "$PROPS" ] && cp "$PROPS" "$PROPS_BAK" || : > "$PROPS"
if [ -f "$FEATURE_CFG" ]; then cp "$FEATURE_CFG" "$FEATURE_BAK"; fi
restore() { if [ -f "$PROPS_BAK" ]; then mv "$PROPS_BAK" "$PROPS"; else rm -f "$PROPS"; fi
  rm -f "$FEATURE_CFG"
  if [ -f "$FEATURE_BAK" ]; then mv "$FEATURE_BAK" "$FEATURE_CFG"; fi; }
set_prop() { local k="$1" v="$2"; if grep -q "^${k}=" "$PROPS" 2>/dev/null; then sed -i "s/^${k}=.*/${k}=${v}/" "$PROPS"; else printf '%s=%s\n' "$k" "$v" >> "$PROPS"; fi; }
set_prop enable-rcon true; set_prop rcon.port "$RCON_PORT"; set_prop rcon.password "$RCON_PASS"
set_prop online-mode false; set_prop enable-query false; set_prop level-type minecraft:normal
set_prop level-seed 1234567; set_prop generate-structures false
set_prop spawn-protection 0; set_prop difficulty peaceful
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

start_server() {
  ( cd "$MACH" && ./gradlew runServer --offline --args="--universe worldgen-gates-universe --world smoke" ) > "$1" 2>&1 &
  GRADLE_PID=$!
  local e=0
  while [ "$e" -lt 420 ]; do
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
if echo "$out_a" | grep -q 'ores=true meteorImpacts=true nmlBiome=true'; then
  echo "  PASS default worldgen gates true"
else
  echo "  FAIL default worldgen gates: $out_a"; FAIL=1
fi
ore_a=$(get "hbm worldgen has minecraft:plains hbm1201resource:ore_uranium" | tee -a "$RCON_OUT")
if echo "$ore_a" | grep -q 'ore_uranium in minecraft:plains: true'; then
  echo "  PASS ore feature attached to plains"
else
  echo "  FAIL ore feature missing: $ore_a"; FAIL=1
fi
meteor_a=$(get "hbm worldgen has minecraft:plains hbm1201machine:meteor_impact" | tee -a "$RCON_OUT")
if echo "$meteor_a" | grep -q 'meteor_impact in minecraft:plains: true'; then
  echo "  PASS meteor impact feature attached to plains"
else
  echo "  FAIL meteor impact feature missing: $meteor_a"; FAIL=1
fi
nml_a=$(get "hbm worldgen nml 2048" | tee -a "$RCON_OUT")
if echo "$nml_a" | grep -q 'biome=true'; then
  echo "  PASS NML biome reachable"
else
  echo "  FAIL NML biome not found: $nml_a"; FAIL=1
fi
stop_server

# --- B: worldgen off -------------------------------------------------------
rm -f "$FEATURE_CFG"
mkdir -p "$(dirname "$FEATURE_CFG")"
cat > "$FEATURE_CFG" <<'EOF'
[worldgen]
	ores = false
	meteorImpacts = false
	nmlBiome = false
EOF
start_server "$LOG2" || exit 1
sleep 3
out_b=$(get "hbm features" | tee -a "$RCON_OUT")
if echo "$out_b" | grep -q 'ores=false meteorImpacts=false nmlBiome=false'; then
  echo "  PASS disabled worldgen gates reported"
else
  echo "  FAIL disabled worldgen gates: $out_b"; FAIL=1
fi
ore_b=$(get "hbm worldgen has minecraft:plains hbm1201resource:ore_uranium" | tee -a "$RCON_OUT")
if echo "$ore_b" | grep -q 'ore_uranium in minecraft:plains: false'; then
  echo "  PASS ore feature gated off"
else
  echo "  FAIL ore feature still attached: $ore_b"; FAIL=1
fi
meteor_b=$(get "hbm worldgen has minecraft:plains hbm1201machine:meteor_impact" | tee -a "$RCON_OUT")
if echo "$meteor_b" | grep -q 'meteor_impact in minecraft:plains: false'; then
  echo "  PASS meteor impact feature gated off"
else
  echo "  FAIL meteor impact still attached: $meteor_b"; FAIL=1
fi
nml_b=$(get "hbm worldgen nml 512" | tee -a "$RCON_OUT")
if echo "$nml_b" | grep -qi 'nml not found'; then
  echo "  PASS NML biome gated off"
else
  echo "  FAIL NML biome still reachable: $nml_b"; FAIL=1
fi
if grep -qE 'Failed to parse|Unknown biome modifier|Couldn.t parse|Exception in thread "Server thread"' "$LOG2"; then
  echo "  FAIL load exceptions"
  grep -E 'Failed to parse|Unknown biome modifier|Couldn.t parse|Exception in thread "Server thread"' "$LOG2" | head -6
  FAIL=1
else
  echo "  PASS no biome-modifier load exceptions"
fi
stop_server

echo "log A: $LOG1"
echo "log B: $LOG2"
echo "rcon: $RCON_OUT"
[ "$FAIL" -eq 0 ] && echo "[worldgen-gates] PASS" || echo "[worldgen-gates] FAIL"
exit "$FAIL"
