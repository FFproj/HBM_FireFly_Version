#!/usr/bin/env bash
# Snapshot core/machine sources before a risky refactor phase.
# (machine now also carries the former hbm1201resource / hbm1201nuclear sources)
# Usage: bash hbm_work/gen/dev_snapshot.sh [label]
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
LABEL="${1:-snapshot}"
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT="$ROOT/hbm_work/backup/${STAMP}_${LABEL}"
mkdir -p "$OUT"
cd "$ROOT"
tar -czf "$OUT/src_snapshot.tar.gz" \
  hbm1.20.1_core/hbm1201core/src \
  hbm1.20.1_machine/hbm1201machine/src
echo "$OUT/src_snapshot.tar.gz"
