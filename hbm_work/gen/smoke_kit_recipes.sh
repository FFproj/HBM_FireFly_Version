#!/usr/bin/env bash
# Recipe datagen smoke (分析/241 P5 收尾): run the addon's runData and verify that the kit recipe
# provider wrote the generated recipes and unlock advancements. No server is started.
#
#   bash hbm_work/gen/smoke_kit_recipes.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
ADDON="$ROOT/hbm1.20.1_addon_template/hbmaddontemplate"
GEN="$ADDON/src/generated/resources"
DATA="$GEN/data/hbmaddontemplate"
LOG_DIR="$ROOT/hbm_work/logs/p5"
STAMP="$(date +%Y%m%d-%H%M%S)"
LOG="$LOG_DIR/kit-recipes-$STAMP.log"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
mkdir -p "$LOG_DIR"

echo "[kit-recipes] running addon runData (log: $LOG)"
( cd "$ADDON" && ./gradlew runData --offline ) > "$LOG" 2>&1
RC=$?

FAIL=0
check() { local n="$1" ok="$2"; if [ "$ok" = "1" ]; then echo "  PASS  $n"; else echo "  FAIL  $n"; FAIL=$((FAIL + 1)); fi; }

check "runData exits 0" "$([ "$RC" -eq 0 ] && echo 1 || echo 0)"
check "recipe provider ran" "$(grep -q 'Starting provider: Recipes' "$LOG" && echo 1 || echo 0)"
check "demo_machine recipe generated" "$(test -f "$DATA/recipes/demo_machine.json" && echo 1 || echo 0)"
check "demo_processing_machine recipe generated" "$(test -f "$DATA/recipes/demo_processing_machine.json" && echo 1 || echo 0)"
check "unlock advancement generated" "$(test -f "$DATA/advancements/recipes/misc/demo_processing_machine.json" && echo 1 || echo 0)"
check "recipe references the kit item" "$(grep -q '"hbmaddontemplate:demo_processing_machine"' "$DATA/recipes/demo_processing_machine.json" && echo 1 || echo 0)"
check "no datagen error" "$(! grep -qE 'Exception|BUILD FAILED|error:' "$LOG" && echo 1 || echo 0)"

if command -v node >/dev/null 2>&1; then
  JSON_OK=1
  for f in "$DATA/recipes/demo_machine.json" "$DATA/recipes/demo_processing_machine.json"; do
    node -e 'JSON.parse(require("fs").readFileSync(process.argv[1], "utf8"))' "$f" 2>/dev/null || JSON_OK=0
  done
  check "generated recipes parse as JSON" "$JSON_OK"
fi

echo "log: $LOG"
if [ "$FAIL" -eq 0 ]; then echo "[kit-recipes] PASS"; exit 0; fi
echo "[kit-recipes] FAIL=$FAIL"; exit 1
