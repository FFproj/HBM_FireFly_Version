#!/usr/bin/env bash
# Static acceptance gate for the R4 batch (arc furnace + press family + display item).
# Run from the project root:
#   bash hbm_work/gen/run_r4_acceptance.sh            # build + audit only
#   bash hbm_work/gen/run_r4_acceptance.sh --with-server  # also run the server processing smoke
#
# Manual in-game checks live in 分析/147_R系列测试清单.md.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
export PATH="$JAVA_HOME/bin:$PATH"
WITH_SERVER=0
[ "${1:-}" = "--with-server" ] && WITH_SERVER=1
FAIL=0

step() { echo; echo "===== $*"; }
run() { "$@"; local code=$?; [ $code -ne 0 ] && FAIL=1; return $code; }

step "core publish"
( cd "$ROOT/hbm1.20.1_core/hbm1201core" && ./gradlew publish --offline ) || FAIL=1

step "machine compileJava processResources"
( cd "$ROOT/hbm1.20.1_machine/hbm1201machine" && ./gradlew compileJava processResources --offline ) || FAIL=1

step "render audit"
AUDIT_OUT="$(node "$ROOT/hbm_work/gen/audit_render.mjs")"
AUDIT_CODE=$?
echo "$AUDIT_OUT" | head -3
if [ $AUDIT_CODE -ne 0 ] || ! echo "$AUDIT_OUT" | grep -q 'FAIL=0'; then
  echo "  audit FAIL"; FAIL=1
fi

step "multiblock audit"
MB_OUT="$(node "$ROOT/hbm_work/gen/audit_multiblock.mjs" 2>&1)"
MB_CODE=$?
echo "$MB_OUT" | tail -2
if [ $MB_CODE -ne 0 ] || ! echo "$MB_OUT" | grep -q 'FAIL=0'; then
  echo "  multiblock audit FAIL"; FAIL=1
fi

if [ "$WITH_SERVER" -eq 1 ]; then
  step "server processing smoke (arc + press + epress)"
  bash "$ROOT/hbm_work/gen/smoke_r4_processing.sh" || FAIL=1
fi

step "manual checklist"
echo "分析/147_R系列测试清单.md"
[ "$FAIL" -eq 0 ] && echo "[acceptance] STATIC PASS" || echo "[acceptance] STATIC FAIL"
exit "$FAIL"
