#!/usr/bin/env bash
# One-time (repeatable) local dev bootstrap: git config, hooks, commit template, env check.
# Usage: bash hbm_work/gen/dev_bootstrap.sh
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
. "$ROOT/hbm_work/gen/dev_env.sh"
cd "$ROOT"

if ! git rev-parse --git-dir >/dev/null 2>&1; then
  echo "not a git repo: $ROOT" >&2
  exit 1
fi

# Keep Chinese paths readable, stop CRLF conversions, use repo hooks/template.
git config core.quotepath false
git config core.autocrlf false
git config core.safecrlf warn
git config core.hooksPath hbm_work/git-hooks
git config commit.template .gitmessage
git config log.date iso
git config status.showUntrackedFiles normal
# Windows long paths + refactor-friendly conflict/diff settings.
git config core.longpaths true
git config rerere.enabled true
git config merge.conflictStyle zdiff3
git config diff.algorithm histogram

echo "== git config"
git config --local --get core.quotepath
git config --local --get core.hooksPath
git config --local --get commit.template
echo
echo "== java"
"$JAVA_HOME/bin/java" -version 2>&1 | head -2
echo
echo "== status"
bash "$ROOT/hbm_work/gen/dev_status.sh"
