#!/usr/bin/env bash
# Battery family audit. Run from project root: bash hbm_work/gen/audit_battery_family.sh
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
CORE="$ROOT/hbm1.20.1_core/hbm1201core/src/main/java/com/fireflytech/core"
MAC="$ROOT/hbm1.20.1_machine/hbm1201machine"
LOG="$ROOT/hbm_work/logs/n0"
OUT="$ROOT/hbm_work/audit"; TSV="$OUT/battery_family.tsv"; REPORT="$ROOT/分析/83_电池家族审计.md"
mkdir -p "$OUT"
: > "$TSV"; printf 'id\tfile\texpected\tactual\tresult\n' >> "$TSV"
row(){ printf '%s\t%s\t%s\t%s\t%s\n' "$1" "$2" "$3" "$4" "$5" >> "$TSV"; }
check(){ local id="$1" file="$2" pattern="$3" expect="$4"; local n=0; [ -f "$file" ] && n=$(grep -Ec "$pattern" "$file" || true); [ "$n" -gt 0 ] && r=PASS || r=FAIL; row "$id" "${file#$ROOT/}" "$expect" "$n" "$r"; }
check_absent(){ local id="$1" file="$2" pattern="$3" expect="$4"; local n=0; [ -f "$file" ] && n=$(grep -Ec "$pattern" "$file" || true); [ "$n" -eq 0 ] && r=PASS || r=FAIL; row "$id" "${file#$ROOT/}" "$expect" "$n" "$r"; }
check_file(){ local id="$1" file="$2"; local r=FAIL; [ -f "$file" ] && r=PASS; row "$id" "${file#$ROOT/}" 'exists' "$([ -f "$file" ] && echo yes || echo no)" "$r"; }

# --- core: asymmetric rates + external access/priority ---
check DEF-RECEIVE "$CORE/api/machine/MachineDefinition.java" 'energyReceiveRate' 'receive hook'
check DEF-EXTRACT "$CORE/api/machine/MachineDefinition.java" 'energyExtractRate' 'extract hook'
check HOST-ACCESS "$CORE/api/machine/MachineHost.java" 'setEnergyAccess' 'access hook'
check HOST-PRIORITY "$CORE/api/machine/MachineHost.java" 'setEnergyPriority' 'priority hook'
check STORAGE-ACCESS "$CORE/api/energy/EnergyStorage64.java" 'setExternalAccess' 'external gate'
check STORAGE-RATES "$CORE/common/machine/AbstractMachineBlockEntity.java" 'energyReceiveRate\(\)' 'rate wiring'
check STORAGE-EXTRACT-WIRING "$CORE/common/machine/AbstractMachineBlockEntity.java" 'energyExtractRate\(\)' 'rate wiring'

# --- behaviour / registry ---
BEH="$MAC/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/BatteryBehavior.java"
check BEHAVIOR "$BEH" 'class BatteryBehavior' 'class'
check BEHAVIOR-MODES "$BEH" 'MODE_INPUT|MODE_BUFFER|MODE_OUTPUT|MODE_NONE' 'modes'
check BEHAVIOR-ITEMS "$BEH" 'dischargeItem|chargeItem' 'item transfer'
check BEHAVIOR-EXTRACT "$BEH" 'canPull' 'conditional extraction'
check BEHAVIOR-REG "$MAC/src/main/java/org/ffp/hbm1201machine/common/event/CommonSetupEvents.java" 'BatteryBehavior.MACHINES' 'registration loop'
REG="$MAC/src/main/java/org/ffp/hbm1201machine/common/init/MachineRegistry.java"
for pair in 'machine_battery_potato:10_000L' 'machine_battery:1_000_000L' 'machine_lithium_battery:50_000_000L' 'machine_schrabidium_battery:25_000_000_000L' 'machine_dineutronium_battery:1_000_000_000_000L'; do
  id=${pair%%:*}; cap=${pair##*:}
  check "DEF-$id" "$REG" "$id\", MachineRole\.STORAGE, $cap" "$cap"
done
# The legacy capacitor family was removed (CMD-293); the battery family is the only storage.
check_absent CAPACITOR-REMOVED "$REG" 'new MachineDef\("capacitor_' 'absent'

# --- menu / screen ---
MENU="$MAC/src/main/java/org/ffp/hbm1201machine/common/menu/BatteryMenu.java"
SCREEN="$MAC/src/main/java/org/ffp/hbm1201machine/client/screen/BatteryScreen.java"
check MENU "$MENU" 'class BatteryMenu' 'class'
check MENU-SLOTS "$MENU" '26, 17|26, 53|84, 142' 'slot/player coords'
check MENU-REG "$MAC/src/main/java/org/ffp/hbm1201machine/common/init/ModMenus.java" 'BatteryMenu.*BATTERY' 'menu type'
check SCREEN "$SCREEN" 'class BatteryScreen' 'class'
check SCREEN-SIZE "$SCREEN" 'imageHeight = 166' '166 px'
check SCREEN-BAR "$SCREEN" 'BAR_X = 62|BAR_BOTTOM = 69|BAR_H = 52' 'energy bar'
check SCREEN-REG "$MAC/src/main/java/org/ffp/hbm1201machine/client/ClientSetupEvents.java" 'BatteryScreen::new' 'screen registration'
check_file GUI-TEX "$MAC/src/main/resources/assets/hbm1201machine/textures/gui/storage/gui_battery.png"

# --- per-machine diff docs ---
for id in machine_battery_potato machine_battery machine_lithium_battery machine_schrabidium_battery machine_dineutronium_battery; do
  check_file "DIFF-$id" "$ROOT/分析/机器差异/$id.md"
done

# --- logs ---
for log in battery-core-compile.log battery-core-publish.log battery-machine-compile.log battery-machine-publish.log battery-nuclear-compile.log battery-client-smoke.log; do
  p="$LOG/$log"; r=FAIL; [ -f "$p" ] && grep -q 'BUILD SUCCESSFUL' "$p" && r=PASS
  row "LOG-$log" "hbm_work/logs/n0/$log" 'BUILD SUCCESSFUL' '-' "$r"
done
p="$LOG/battery-server-smoke.log"; r=FAIL; [ -f "$p" ] && grep -q 'Done (' "$p" && r=PASS
row LOG-server-smoke "hbm_work/logs/n0/battery-server-smoke.log" 'Done (startup)' '-' "$r"
missing=$(grep -aicE 'missing texture|unable to load model.*hbm1201(resource|machine)' "$LOG/battery-client-smoke.log" 2>/dev/null || true); missing=${missing:-0}
row LOG-client-assets "hbm_work/logs/n0/battery-client-smoke.log" 'resource_missing=0' "$missing" "$([ "$missing" -eq 0 ] && echo PASS || echo FAIL)"
profile="$(cygpath -w "$MAC/run/devmonitor-profile.json")"
metrics=$(node -e "const d=require(process.argv[1]); console.log([(d.byException||[]).length,(d.findings||[]).length,Object.values(d.eventHandlers||{}).filter(v=>v&&v.neverFired).length,(d.threadConfusion||[]).filter(v=>v&&v.suspicious).length].join(','))" "$profile" 2>/dev/null || echo '?,?,?,?')
row DEVMONITOR "hbm1.20.1_machine/hbm1201machine/run/devmonitor-profile.json" '0,0,0,0' "$metrics" "$([ "$metrics" = '0,0,0,0' ] && echo PASS || echo FAIL)"

{
 echo "# 83 电池家族审计（自动生成）"; echo; echo "> \`hbm_work/gen/audit_battery_family.sh\`；数据源 \`hbm_work/audit/battery_family.tsv\`。"; echo
 echo '| 检查 | 文件 | 期望 | 实际 | 结果 |'; echo '|---|---|---|---|---|'
 tail -n +2 "$TSV" | while IFS=$'\t' read -r id file expected actual result; do echo "| $id | \`$file\` | $expected | $actual | $result |"; done
 echo; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$5=="FAIL"{n++} END{print n+0}'); echo "失败项：**$fail**。"
} > "$REPORT"
echo "TSV: $TSV"; echo "Report: $REPORT"; fail=$(tail -n +2 "$TSV" | awk -F'\t' '$5=="FAIL"{n++} END{print n+0}'); echo "FAIL=$fail"; [ "$fail" -eq 0 ]
