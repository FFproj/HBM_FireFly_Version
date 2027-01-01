#!/usr/bin/env bash
# Compact development status: git, coverage, latest CMD.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
echo "== git"
echo "branch: $(git branch --show-current 2>/dev/null || echo 'no git')"
echo "head:   $(git rev-parse --short HEAD 2>/dev/null || echo '-')"
git status --short | head -10
echo
echo "== coverage"
node hbm_work/gen/audit_machine_coverage.mjs 2>&1 | tail -1
echo
echo "== latest CMD"
tail -8 "分析/指令记录/README.md"
