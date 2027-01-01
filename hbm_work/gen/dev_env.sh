#!/usr/bin/env bash
# Shared dev environment. Source this from other scripts:
#   . "$ROOT/hbm_work/gen/dev_env.sh"
export JAVA_HOME="${JAVA_HOME:-C:/Users/Administrator/.jdks/ms-17.0.20.1}"
export PATH="$JAVA_HOME/bin:$PATH"
export HBM_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
