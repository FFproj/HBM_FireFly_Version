#!/usr/bin/env bash
# Arc-furnace electrode audit. Run from project root:
#   bash hbm_work/gen/audit_electrodes.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
RES="$ROOT/hbm1.20.1_machine/hbm1201machine"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
RJAVA="$RES/src/main/java/org/ffp/hbm1201resource"
MJAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
ASSETS="$RES/src/main/resources/assets/hbm1201resource"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/electrodes.tsv"; REPORT="$ROOT/分析/67_electrode审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local r=FAIL m=0; [ -f "$file" ] && grep -Eq "$pattern" "$file" && m=1; if [ "$expect" = EXPECT_ABSENT ]; then [ "$m" -eq 0 ] && r=PASS; else [ "$m" -eq 1 ] && r="$expect"; fi; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check DATA "$RJAVA/common/item/LegacyArcElectrodeData.java" 'record Info' PASS
check FRESH "$RJAVA/common/item/LegacyArcElectrodeItem.java" 'class LegacyArcElectrodeItem' PASS
check BURNT "$RJAVA/common/item/LegacyBurntElectrodeItem.java" 'class LegacyBurntElectrodeItem' PASS
check REG "$RJAVA/common/init/ModItems.java" 'ARC_ELECTRODES|BURNT_ARC_ELECTRODES' PASS
check CREATIVE "$RJAVA/common/init/ModCreativeTabs.java" 'ARC_ELECTRODES' PASS
check BEHAVIOR "$MJAVA/common/machine/behavior/ArcFurnaceBehavior.java" 'hasElectrodes' PASS
check DAMAGE "$MJAVA/common/machine/behavior/ArcFurnaceBehavior.java" 'damageElectrodes' PASS
check BURNT-REPLACE "$MJAVA/common/machine/behavior/ArcFurnaceBehavior.java" 'burntId' PASS
check SLOT-VALID "$MJAVA/common/machine/behavior/ArcFurnaceBehavior.java" 'LegacyArcElectrodeItem' PASS

models=$(find "$ASSETS/models/item" -maxdepth 1 -name 'arc_electrode*.json' | wc -l)
tex=$(find "$ASSETS/textures/item" -maxdepth 1 -name 'arc_electrode*.png' | wc -l)
row COUNT-assets "${ASSETS#$ROOT/}" "models=$models textures=$tex" "$([ "$models" -eq 8 ] && [ "$tex" -eq 8 ] && echo PASS || echo FAIL)"

for log in electrode-resource-compile.log electrode-resource-publish.log electrode-machine-publish.log electrode-nuclear-compile.log electrode-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/electrode-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/electrode-server-smoke.log" "Done (startup)" "$sr"
missing=$(grep -icE 'missing texture|unable to load model.*hbm1201resource' "$LOG/electrode-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/electrode-client-smoke.log" "resource_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

{
 echo "# 67 电弧炉电极审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_electrodes.sh\`；数据源 \`hbm_work/audit/electrodes.tsv\`。"; echo; echo '| 检查 | 文件 | 结果 |'; echo '|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
