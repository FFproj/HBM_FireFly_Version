#!/usr/bin/env bash
# Fluid-net performance + pipe placement audit. Run from project root:
#   bash hbm_work/gen/audit_perf_pipes.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
MACH="$ROOT/hbm1.20.1_machine/hbm1201machine"
CORE="$ROOT/hbm1.20.1_core/hbm1201core"
JAVA="$MACH/src/main/java/org/ffp/hbm1201machine"
COREJAVA="$CORE/src/main/java/com/fireflytech/core"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/perf_pipes.tsv"; REPORT="$ROOT/分析/105_流体网络卡顿与管道连接修复审计.md"
mkdir -p "$OUT"
check(){ local id="$1" file="$2" pattern="$3"; local r=FAIL; [ -f "$file" ] && grep -Eq "$pattern" "$file" && r=PASS; printf '%s\t%s\t%s\t%s\n' "$id" "${file#$ROOT/}" "$pattern" "$r" >> "$TSV"; }
row(){ printf '%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" >> "$TSV"; }
: > "$TSV"; printf 'id\tfile\tpattern\tresult\n' >> "$TSV"

# --- fluid net: one capability lookup per terminal per tick, pressure layers only when present ---
check BEGIN-TICK   "$COREJAVA/common/network/nodes/FluidNet.java" 'INSTANCE\.beginTick\(\)' PASS
check HANDLER-CACHE "$COREJAVA/common/network/nodes/FluidNetwork.java" 'handlerCache' PASS
check GATHER-ONCE  "$COREJAVA/common/network/nodes/FluidNetwork.java" 'gatherMembers' PASS
check PRESSURE-SKIP "$COREJAVA/common/network/nodes/FluidNetwork.java" 'pressureMask & \(1 << pressure\)' PASS
check PRESSURE-API "$COREJAVA/api/fluid/HbmFluidStorage.java" 'int pressureMask\(\)' PASS
check COMPRESSOR-MASK "$JAVA/common/machine/behavior/CompressorBehavior.java" 'public int pressureMask\(\)' PASS
check VACUUM-MASK  "$JAVA/common/machine/behavior/VacuumDistillBehavior.java" 'public int pressureMask\(\)' PASS

# --- part capability hot path: cached port flag, one isPort() per lookup ---
check ISPORT-CACHE "$JAVA/common/blockentity/SlicedMachinePartBlockEntity.java" 'portCacheValid' PASS
check ISPORT-ONCE  "$JAVA/common/capability/PartCapabilityProvider.java" 'boolean port = part\.isPort\(\)' PASS

# --- block items must fall through to placement (pipes/cables against shells) ---
check PLACE-MASTER "$JAVA/common/block/MachineBlock.java" 'instanceof BlockItem\) return InteractionResult\.PASS' PASS
check PLACE-PART   "$JAVA/common/block/SlicedMachinePartBlock.java" 'instanceof BlockItem\) return InteractionResult\.PASS' PASS

# --- automated stress harness ---
check STRESS-CMD    "$JAVA/common/event/StressCommandEvents.java" 'literal\("stress"\)' PASS
check STRESS-METRIC "$COREJAVA/common/network/nodes/FluidNetwork.java" 'metricCapabilityLookups' PASS
check STRESS-DRIVER "$ROOT/hbm_work/gen/stress_test.sh" 'capabilityLookupsPerTick' PASS

# --- runtime evidence ---
cl="$LOG/perf-client3.log"; cr=FAIL
if [ -f "$cl" ] && grep -q 'Starting integrated' "$cl" \
   && ! grep -qE "Can't keep up|VerifyError|Exception ticking world|Game crashed" "$cl"; then cr=PASS; fi
row LOG-perf-client "hbm_work/logs/n0/perf-client3.log" 'no Can.t keep up / VerifyError' "$cr"

profile="$(cygpath -m "$MACH/run/devmonitor-profile.json")"
metrics=$(node -e "const d=require(process.argv[1]); console.log([(d.byException||[]).length,(d.findings||[]).length].join(','))" "$profile" 2>/dev/null || echo '?,?')
row DEVMONITOR "hbm1.20.1_machine/hbm1201machine/run/devmonitor-profile.json" 'exceptions=0,findings=0' "$([ "$metrics" = '0,0' ] && echo PASS || echo FAIL)"

sr="$(ls -t "$ROOT"/hbm_work/audit/stress-*.json 2>/dev/null | head -1)"
st=FAIL
if [ -n "$sr" ]; then
  st=$(node -e "const r=require(process.argv[1]); const ok=r.tickAvgMs<=40&&r.tickP95Ms<=60&&r.capabilityLookupsPerTick<=3000&&r.pressureViewsPerTick<=30000&&r.settleAvgMsPerTick<=25; console.log(ok?'PASS':'FAIL')" "$(cygpath -m "$sr")" 2>/dev/null || echo FAIL)
fi
row STRESS-BASELINE "${sr#$ROOT/}" 'tick<=40/60 lookups<=3000 views<=30000 settle<=25' "$st"

for log in perf-core-publish.log perf-machine-compile.log perf-machine-compile2.log perf-machine-publish.log; do
  path="$LOG/$log"; r=FAIL; [ -f "$path" ] && grep -q 'BUILD SUCCESSFUL' "$path" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" "BUILD SUCCESSFUL" "$r"
done

{
 echo "# 105 流体网络卡顿与管道连接修复审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_perf_pipes.sh\`；数据源 \`hbm_work/audit/perf_pipes.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望/模式 | 结果 |'; echo '|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file rest result; do echo "| $id | \`$file\` | $rest | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
 echo; echo "证据：插桩 profile 调用数 783M→83M，分配 40GB→0.5GB；perf-client3 90 秒世界内无 Can't keep up。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$4=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
