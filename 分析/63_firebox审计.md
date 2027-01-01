# 63 heater_firebox 审计（自动生成）

> `hbm_work/gen/audit_firebox.sh`；数据源 `hbm_work/audit/firebox.tsv`。

| 检查 | 文件 | 结果 |
|---|---|---|
| BEHAVIOR | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/HeaterFireboxBehavior.java` | class HeaterFireboxBehavior | PASS |
| HEAT-IFACE | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/HeaterFireboxBehavior.java` | IHeatSource | PASS |
| HEAT-MAX | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/HeaterFireboxBehavior.java` | MAX_HEAT = 100_000 | PASS |
| SLOTS | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/HeaterFireboxBehavior.java` | SLOT_COUNT = 2 | PASS |
| MENU | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/menu/HeaterFireboxMenu.java` | class HeaterFireboxMenu | PASS |
| SCREEN | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/client/screen/HeaterFireboxScreen.java` | class HeaterFireboxScreen | PASS |
| MENU-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/ModMenus.java` | HEATER_FIREBOX | PASS |
| SCREEN-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/client/ClientSetupEvents.java` | HEATER_FIREBOX | PASS |
| BEHAVIOR-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/event/CommonSetupEvents.java` | HeaterFireboxBehavior.MACHINE | PASS |
| ROLE | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachineRegistry.java` | heater_firebox.*PASSIVE | PASS |
| GUI-EXISTS | `hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/textures/gui/machine/gui_firebox.png` | exists=1 | PASS |
| LOG-firebox-compile.log | `hbm_work/logs/n0/firebox-compile.log` | BUILD SUCCESSFUL | PASS |
| LOG-firebox-machine-publish.log | `hbm_work/logs/n0/firebox-machine-publish.log` | BUILD SUCCESSFUL | PASS |
| LOG-firebox-nuclear-compile.log | `hbm_work/logs/n0/firebox-nuclear-compile.log` | BUILD SUCCESSFUL | PASS |
| LOG-firebox-client-smoke.log | `hbm_work/logs/n0/firebox-client-smoke.log` | BUILD SUCCESSFUL | PASS |
| LOG-server-smoke | `hbm_work/logs/n0/firebox-server-smoke.log` | Done (startup) | PASS |
| LOG-client-assets | `hbm_work/logs/n0/firebox-client-smoke.log` | resource_missing=0 | PASS |

失败项：**0**。
