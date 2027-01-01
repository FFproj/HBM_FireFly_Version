# 69 木柴燃烧机审计（自动生成）

> `hbm_work/gen/audit_woodburner.sh`；数据源 `hbm_work/audit/woodburner.tsv`。

| 检查 | 文件 | 结果 |
|---|---|---|
| BEHAVIOR | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/WoodBurnerBehavior.java` | class WoodBurnerBehavior | PASS |
| FE | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/WoodBurnerBehavior.java` | FE_PER_TICK = 100 | PASS |
| ASH | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/WoodBurnerBehavior.java` | powder_ash_wood | PASS |
| TOGGLE | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/WoodBurnerBehavior.java` | toggle\( | PASS |
| MENU | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/menu/WoodBurnerMenu.java` | class WoodBurnerMenu | PASS |
| SCREEN | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/client/screen/WoodBurnerScreen.java` | class WoodBurnerScreen | PASS |
| MENU-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/ModMenus.java` | WOOD_BURNER | PASS |
| SCREEN-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/client/ClientSetupEvents.java` | WOOD_BURNER | PASS |
| BEHAVIOR-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/event/CommonSetupEvents.java` | WoodBurnerBehavior.MACHINE | PASS |
| ROLE | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachineRegistry.java` | machine_wood_burner.*SOURCE | PASS |
| GUI-EXISTS | `hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/textures/gui/generators/gui_wood_burner_alt.png` | exists=1 | PASS |
| LOG-woodburner-compile.log | `hbm_work/logs/n0/woodburner-compile.log` | BUILD SUCCESSFUL | PASS |
| LOG-woodburner-machine-publish.log | `hbm_work/logs/n0/woodburner-machine-publish.log` | BUILD SUCCESSFUL | PASS |
| LOG-woodburner-nuclear-compile.log | `hbm_work/logs/n0/woodburner-nuclear-compile.log` | BUILD SUCCESSFUL | PASS |
| LOG-woodburner-client-smoke.log | `hbm_work/logs/n0/woodburner-client-smoke.log` | BUILD SUCCESSFUL | PASS |
| LOG-server-smoke | `hbm_work/logs/n0/woodburner-server-smoke.log` | Done (startup) | PASS |
| LOG-client-assets | `hbm_work/logs/n0/woodburner-client-smoke.log` | resource_missing=0 | PASS |

失败项：**0**。
