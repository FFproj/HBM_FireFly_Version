#!/usr/bin/env bash
# Side-aware item interface audit. Run from project root:
#   bash hbm_work/gen/audit_interfaces_fix.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CORE="$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core"
BEH="$ROOT/hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/interfaces_fix.tsv"; REPORT="$ROOT/分析/72_机器接口整改审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check SIDED-CLASS "$CORE/api/machine/SidedItemHandler.java" 'class SidedItemHandler' PASS
check SIDED-FOR-SIDE "$CORE/api/machine/SidedItemHandler.java" 'forSide' PASS
check BEHAVIOR-HOOK "$CORE/api/machine/MachineBehavior.java" 'itemHandler\(@Nullable Direction side\)' PASS
check PROVIDER-SIDED "$CORE/common/capability/ItemHandlerProvider.java" 'Function<Direction, IItemHandler>' PASS
check PROVIDER-WIRING "$CORE/common/machine/AbstractMachineBlockEntity.java" 'behavior::itemHandler' PASS

for f in FurnaceIronBehavior FurnaceSteelBehavior HeaterFireboxBehavior ArcFurnaceBehavior WoodBurnerBehavior PumpElectricBehavior; do
  check "$f" "$BEH/$f.java" 'itemHandler\(Direction side\)' PASS
  check "$f-SIDED" "$BEH/$f.java" 'SidedItemHandler' PASS
done
check IRON-TOP "$BEH/FurnaceIronBehavior.java" 'Direction.UP, INPUT' PASS
check IRON-OUTPUT "$BEH/FurnaceIronBehavior.java" 'extract\(Direction.DOWN, OUTPUT\)' PASS
check STEEL-OUTPUT "$BEH/FurnaceSteelBehavior.java" 'extract\(Direction.DOWN, 3, 4, 5\)' PASS
check ARC-OUTPUT "$BEH/ArcFurnaceBehavior.java" 'extract\(Direction.DOWN, 25' PASS
check WOOD-ASH "$BEH/WoodBurnerBehavior.java" 'extract\(Direction.DOWN, ASH_OUT' PASS

for log in interface-core-compile.log interface-core-publish.log interface-machine-compile.log interface-machine-publish.log interface-nuclear-compile.log interface-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/interface-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/interface-server-smoke.log" "Done (startup)" "$sr"
missing=$(grep -icE 'missing texture|unable to load model.*hbm1201resource' "$LOG/interface-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/interface-client-smoke.log" "resource_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

{
 echo "# 72 机器接口整改审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_interfaces_fix.sh\`；数据源 \`hbm_work/audit/interfaces_fix.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
