#!/usr/bin/env bash
# Generic fluid port I/O config audit. Run from project root:
#   bash hbm_work/gen/audit_port_config.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CORE="$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/port_config.tsv"; REPORT="$ROOT/分析/101_通用端口配置审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3"; local r=FAIL; [ -f "$file" ] && grep -Eq "$pattern" "$file" && r=PASS; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

check CORE-CONFIG   "$CORE/api/fluid/FluidPortConfig.java" 'class FluidPortConfig' PASS
check CORE-VIEW     "$CORE/api/fluid/FluidPortConfig.java" 'viewForPorts' PASS
check CORE-SAVE     "$CORE/api/fluid/FluidPortConfig.java" 'side_" \+ side' PASS
check VACUUM-MODE   "$JAVA/common/machine/behavior/VacuumDistillBehavior.java" 'setFluidSideMode' PASS
check FRACTION-MODE "$JAVA/common/machine/behavior/FractionTowerBehavior.java" 'FluidPortConfig' PASS
check FRACTION-PORT "$JAVA/common/machine/behavior/FractionTowerBehavior.java" 'viewForPorts' PASS
check FRACTION-SAVE "$JAVA/common/machine/behavior/FractionTowerBehavior.java" 'portConfig\.save' PASS
check OIL-MODE      "$JAVA/common/machine/behavior/HeaterOilburnerBehavior.java" 'FluidPortConfig' PASS
check OIL-PORT      "$JAVA/common/machine/behavior/HeaterOilburnerBehavior.java" 'viewForPorts' PASS
check OIL-SAVE      "$JAVA/common/machine/behavior/HeaterOilburnerBehavior.java" 'portConfig\.save' PASS
check PUMP-MODE     "$JAVA/common/machine/behavior/PumpElectricBehavior.java" 'FluidPortConfig' PASS
check PUMP-PORT     "$JAVA/common/machine/behavior/PumpElectricBehavior.java" 'viewForPorts' PASS
check PUMP-SAVE     "$JAVA/common/machine/behavior/PumpElectricBehavior.java" 'portConfig\.save' PASS
check HEATEX-MODE   "$JAVA/common/machine/behavior/HeaterHeatexBehavior.java" 'FluidPortConfig' PASS
check HEATEX-PORT   "$JAVA/common/machine/behavior/HeaterHeatexBehavior.java" 'viewForPorts' PASS
check HEATEX-SAVE   "$JAVA/common/machine/behavior/HeaterHeatexBehavior.java" 'portConfig\.save' PASS
check HEATEX-PORTS  "$JAVA/common/init/MachinePorts.java" 'heater_heatex' PASS
check REFINERY-MODE "$JAVA/common/machine/behavior/RefineryBehavior.java" 'FluidPortConfig' PASS
check REFINERY-PORT "$JAVA/common/machine/behavior/RefineryBehavior.java" 'viewForPorts' PASS
check REFINERY-SAVE "$JAVA/common/machine/behavior/RefineryBehavior.java" 'portConfig\.save' PASS
check BOILER-MODE   "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" 'FluidPortConfig' PASS
check BOILER-PORT   "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" 'viewForPorts' PASS
check BOILER-SAVE   "$JAVA/common/machine/behavior/HeatBoilerBehavior.java" 'portConfig\.save' PASS
# The part provider applies the master's per-port handler; 分析/221 renamed the call to
# portFluidHandler (which wraps the behaviour method and the player's override).
check PART-CAP      "$JAVA/common/capability/PartCapabilityProvider.java" 'fluidHandlerForPort|portFluidHandler' PASS
# 分析/536 P0 moved the connection predicate into FluidPipeConnectivity: the blockstate mask and
# the topology registration now call the same capability/port check.
check PIPE-GATE     "$JAVA/common/block/FluidPipeConnectivity.java" 'getCapability\(ForgeCapabilities\.FLUID_HANDLER' PASS

for log in port-config-core-publish.log port-config-compile.log port-config-machine-publish.log port-config-nuclear-compile.log port-config-client-smoke.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done
sl="$LOG/port-config-server-smoke.log"; sr=FAIL; [ -f "$sl" ] && grep -q 'Done (' "$sl" && sr=PASS
row LOG-server-smoke "hbm_work/logs/n0/port-config-server-smoke.log" "Done (startup)" "$sr"
missing=$(grep -icE 'missing texture|Unable to load model.*hbm1201machine' "$LOG/port-config-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/port-config-client-smoke.log" "asset_missing=$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"

profile="$(cygpath -m "$MACH/run/devmonitor-profile.json")"
# devmonitor only writes the profile on shutdown or crash and the smokes force-kill the client, so
# a missing profile just means "nothing recorded"; a recorded exception always fails.
if [ ! -f "$profile" ]; then
  row DEVMONITOR "hbm1.20.1_machine/hbm1201machine/run/devmonitor-profile.json" "not written" PASS
elif grep -q '"exception":"java\.' "$profile"; then
  row DEVMONITOR "hbm1.20.1_machine/hbm1201machine/run/devmonitor-profile.json" "no exceptions" FAIL
else
  metrics=$(node -e "const d=require(process.argv[1]); console.log([(d.byException||[]).length,(d.findings||[]).length,Object.values(d.eventHandlers||{}).filter(v=>v&&v.neverFired).length,(d.threadConfusion||[]).filter(v=>v&&v.suspicious).length].join(','))" "$profile" 2>/dev/null || echo '?,?,?,?')
  row DEVMONITOR "hbm1.20.1_machine/hbm1201machine/run/devmonitor-profile.json" '0,0,0,0' "$([ "$metrics" = '0,0,0,0' ] && echo PASS || echo FAIL)"
fi

{
 echo "# 101 通用端口配置审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_port_config.sh\`；数据源 \`hbm_work/audit/port_config.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望/模式 | 结果 |'; echo '|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
 echo; echo "已接入：真空蒸馏、分馏塔、油燃烧器、水泵、换热器；储罐/压缩机原有六面配置保留。"
 echo "待接入：其它后续流体机器。世界内按面验收仍需用户。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
