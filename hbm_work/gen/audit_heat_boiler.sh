#!/usr/bin/env bash
# Heat boiler family audit. Run from project root:
#   bash hbm_work/gen/audit_heat_boiler.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
COREJAVA="$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/heat_boiler.tsv"; REPORT="$ROOT/分析/104_热锅炉审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3"; local r=FAIL; [ -f "$file" ] && grep -Eq "$pattern" "$file" && r=PASS; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check BEHAVIOR      "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" 'class HeatBoilerBehavior' PASS
check HEATABLE      "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" 'water.*steam' PASS
check OIL-STEP      "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" 'hotoil' PASS
check DIFFUSION     "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" '0\.1D' PASS
check IDENTIFIER    "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" 'onFluidIdentifier' PASS
check WATER-VANILLA "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" 'Fluids\.WATER' PASS
check WATER-MIGRATE "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" 'input\.setFluid\(Fluids\.WATER\)' PASS
check WATER-DIRECT  "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" 'input\.setFluid\(Fluids\.WATER\)' PASS
check FLUID-LOOKUP  "$COREJAVA/api/fluid/FluidIds.java" 'containsKey' PASS
check STEAM-DIRECT  "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" 'output\.setFluid\(fluid\("steam"\)\)' PASS
check DIR-SIDE      "$JAVA/common/init/MachinePortDirections.java" 'machine_boiler".*1,0,0=EAST.*-1,0,0=WEST' PASS
check PORT-SIDE     "$JAVA/common/init/MachinePorts.java" 'machine_boiler", List.of\(new BlockPos\(1, 0, 0\), new BlockPos\(-1, 0, 0\)' PASS
check HUD-PROVIDER  "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" 'statusLines' PASS
check HUD-SERVER    "$JAVA/common/event/MachineStatusOverlayEvents.java" 'StatusLineProvider' PASS
check HUD-CLIENT    "$JAVA/client/network/MachineStatusClientHandler.java" 'public static void render' PASS
check PORT-CONFIG   "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" 'FluidPortConfig' PASS
check STATUS-LINE   "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" 'statusLine' PASS
check SKELETON-MSG  "$JAVA/common/block/MachineBlock.java" 'reportUnimplemented' PASS
check BEH-REG       "$JAVA/common/event/CommonSetupEvents.java" 'HeatBoilerBehavior.BOILER' PASS
check BEH-REG-IND   "$JAVA/common/event/CommonSetupEvents.java" 'HeatBoilerBehavior.INDUSTRIAL_BOILER' PASS
check ROLE-BOILER   "$JAVA/common/init/MachineRegistry.java" 'machine_boiler", MachineRole.PASSIVE' PASS
check ROLE-IND      "$JAVA/common/init/MachineRegistry.java" 'machine_industrial_boiler", MachineRole.PASSIVE' PASS
check PORTS         "$JAVA/common/init/MachinePorts.java" 'machine_boiler' PASS
check PORTS-IND     "$JAVA/common/init/MachinePorts.java" 'machine_industrial_boiler' PASS
check SLICE         "$JAVA/common/init/SliceManifests.java" 'machine_boiler' PASS
check SLICE-IND     "$JAVA/common/init/SliceManifests.java" 'machine_industrial_boiler' PASS

for log in boiler-compile.log boiler-machine-publish.log boiler-nuclear-compile.log boiler-client-smoke.log \
           boiler-verifyfix2-compile.log boiler-verifyfix2-machine-publish.log boiler-verifyfix2-nuclear-compile.log \
           boiler-usability-compile.log boiler-usability-machine-publish.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
vf="$LOG/boiler-verifyfix2-client.log"; vfr=FAIL
if [ -f "$vf" ] && grep -q 'BUILD SUCCESSFUL' "$vf" \
   && ! grep -qE 'VerifyError|Exception ticking world|Game crashed' "$vf"; then vfr=PASS; fi
row LOG-verifyfix-client "hbm_work/logs/n0/boiler-verifyfix2-client.log" 'BUILD SUCCESSFUL; no VerifyError' "$vfr"

uf="$LOG/boiler-usability-client.log"; ufr=FAIL
if [ -f "$uf" ] && grep -q 'BUILD SUCCESSFUL' "$uf" \
   && ! grep -qE 'VerifyError|Exception ticking world|Game crashed' "$uf"; then ufr=PASS; fi
row LOG-usability-client "hbm_work/logs/n0/boiler-usability-client.log" 'BUILD SUCCESSFUL; no VerifyError' "$ufr"

sl="$LOG/boiler-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/boiler-server-smoke.log" "Done (startup)" "$sr"
parse=$(grep -icE 'Failed to parse recipe|Parsing error' "$sl" 2>/dev/null || true); parse=${parse:-0}
row LOG-recipe-parse "hbm_work/logs/n0/boiler-server-smoke.log" "parse_errors=$parse" "$([ "$parse" -eq 0 ] && echo PASS || echo FAIL)"
missing=$(grep -icE 'missing texture|Unable to load model.*hbm1201machine' "$LOG/boiler-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/boiler-client-smoke.log" "asset_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

profile="$(cygpath -m "$MACH/run/devmonitor-profile.json")"
metrics=$(node -e "const d=require(process.argv[1]); console.log([(d.byException||[]).length,(d.findings||[]).length,Object.values(d.eventHandlers||{}).filter(v=>v&&v.neverFired).length,(d.threadConfusion||[]).filter(v=>v&&v.suspicious).length].join(','))" "$profile" 2>/dev/null || echo '?,?,?,?')
row DEVMONITOR "hbm1.20.1_machine/hbm1201machine/run/devmonitor-profile.json" '0,0,0,0' "$([ "$metrics" = '0,0,0,0' ] && echo PASS || echo FAIL)"

{
 echo "# 104 热锅炉审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_heat_boiler.sh\`；数据源 \`hbm_work/audit/heat_boiler.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望/模式 | 结果 |'; echo '|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
 echo; echo "未移植：输出满爆炸、音频/粒子、污染；看向 HUD 已补。加热表当前硬编码 6 项。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
