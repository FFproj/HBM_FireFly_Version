#!/usr/bin/env bash
# Print the exact resume state after /clear: git, first unchecked task, next-step docs.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"

echo "== git"
echo "branch: $(git branch --show-current 2>/dev/null || echo '-')"
echo "head:   $(git rev-parse --short HEAD 2>/dev/null || echo '-')"
git status --short | head -10
echo
echo "== first unchecked item in 分析/181"
awk '/^### Phase/{phase=$0} /^- \[ \]/{print phase; print; exit}' "分析/181_接口重构执行清单.md" || true
echo
echo "== next-step docs"
echo "  分析/182_上下文连续性方案总结.md (§1 状态卡)"
echo "  分析/181_接口重构执行清单.md (§4)"
echo "  分析/183_Phase1_core_energy_hook任务卡.md"
echo
echo "== coverage"
node hbm_work/gen/audit_machine_coverage.mjs 2>&1 | tail -1
