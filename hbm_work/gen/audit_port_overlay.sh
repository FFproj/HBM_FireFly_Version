#!/usr/bin/env bash
# Port analyzer overlay coverage audit. Run from project root:
#   bash hbm_work/gen/audit_port_overlay.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
OVERLAY="$MACH/src/main/java/org/ffp/hbm1201machine/client/render/PortOverlayRenderer.java"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/port_overlay.tsv"; REPORT="$ROOT/分析/100_分析仪端口覆盖审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3"; local r=FAIL; [ -f "$file" ] && grep -Eq "$pattern" "$file" && r=PASS; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check PORT-KIND      "$OVERLAY" 'enum PortKind'
check FLUID-FALLBACK "$OVERLAY" 'FLUID_FALLBACK'
check ENERGY-FALLBACK "$OVERLAY" 'ENERGY_FALLBACK'
check NONE-FALLBACK  "$OVERLAY" 'PortKind.NONE'
check FLUID-CHECK    "$OVERLAY" 'MachineBehaviors\.fluidTypesOf'
check ROLE-CHECK     "$OVERLAY" 'MachineRole\.PASSIVE'
check HUD-EVENT      "$OVERLAY" 'RenderGuiOverlayEvent'
check HUD-SUMMARY    "$OVERLAY" 'summaryAt'
check FALLBACK-LIMIT "$OVERLAY" 'FALLBACK_CELL_LIMIT'
check EXPLICIT-PORTS "$OVERLAY" 'MachinePorts\.of'
check CACHE          "$OVERLAY" 'cachedPorts'

coverage="$ROOT/hbm_work/audit/port_coverage.tsv"
if [ -f "$coverage" ]; then
  total=$(tail -n +2 "$coverage" | wc -l)
  explicit=$(awk -F'\t' '$7=="explicit"' "$coverage" | wc -l)
  fluid=$(awk -F'\t' '$7=="fluid-fallback"' "$coverage" | wc -l)
  energy=$(awk -F'\t' '$7=="energy-fallback" || $7=="energy-fallback-skeleton"' "$coverage" | wc -l)
  item=$(awk -F'\t' '$7=="none-item-heat"' "$coverage" | wc -l)
  none=$(awk -F'\t' '$7=="none-skeleton"' "$coverage" | wc -l)
else
  total=0 explicit=0 fluid=0 energy=0 item=0 none=0
fi
row COUNT-total "hbm_work/audit/port_coverage.tsv" "machines=$total" "$([ "$total" -eq 135 ] && echo PASS || echo FAIL)"
row COUNT-explicit "hbm_work/audit/port_coverage.tsv" "explicit=$explicit" "$([ "$explicit" -eq 66 ] && echo PASS || echo FAIL)"
row COUNT-fluid "hbm_work/audit/port_coverage.tsv" "fluid_fallback=$fluid" "$([ "$fluid" -eq 0 ] && echo PASS || echo FAIL)"
row COUNT-energy "hbm_work/audit/port_coverage.tsv" "energy_fallback=$energy" "$([ "$energy" -eq 29 ] && echo PASS || echo FAIL)"
row COUNT-item "hbm_work/audit/port_coverage.tsv" "item_heat=$item" "$([ "$item" -eq 3 ] && echo PASS || echo FAIL)"
row COUNT-none "hbm_work/audit/port_coverage.tsv" "skeleton_none=$none" "$([ "$none" -eq 37 ] && echo PASS || echo FAIL)"

for log in port-overlay-compile.log port-overlay-machine-publish.log port-overlay-nuclear-compile.log port-overlay-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/port-overlay-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/port-overlay-server-smoke.log" "Done (startup)" "$sr"
missing=$(grep -icE 'missing texture|Unable to load model.*hbm1201machine' "$LOG/port-overlay-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/port-overlay-client-smoke.log" "asset_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

profile="$(cygpath -m "$MACH/run/devmonitor-profile.json")"
metrics=$(node -e "const d=require(process.argv[1]); console.log([(d.byException||[]).length,(d.findings||[]).length,Object.values(d.eventHandlers||{}).filter(v=>v&&v.neverFired).length,(d.threadConfusion||[]).filter(v=>v&&v.suspicious).length].join(','))" "$profile" 2>/dev/null || echo '?,?,?,?')
row DEVMONITOR "hbm1.20.1_machine/hbm1201machine/run/devmonitor-profile.json" '0,0,0,0' "$([ "$metrics" = '0,0,0,0' ] && echo PASS || echo FAIL)"

{
 echo "# 100 分析仪端口覆盖审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_port_overlay.sh\`；数据源 \`hbm_work/audit/port_overlay.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望/模式 | 结果 |'; echo '|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
 echo; echo "视觉验收待用户进世界：金色=显式、蓝色=流体回退、绿色=电力回退、灰色=无网络端口。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
