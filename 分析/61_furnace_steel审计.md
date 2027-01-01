# 61 furnace_steel 审计（自动生成）

> `hbm_work/gen/audit_furnace_steel.sh`；数据源 `hbm_work/audit/furnace_steel.tsv`。

| 检查 | 文件 | 结果 |
|---|---|---|
| BEHAVIOR | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/FurnaceSteelBehavior.java` | class FurnaceSteelBehavior | PASS |
| HEAT | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/FurnaceSteelBehavior.java` | IHeatSource | PASS |
| PROCESS | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/FurnaceSteelBehavior.java` | PROCESS_TIME = 40_000 | PASS |
| MAXHEAT | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/FurnaceSteelBehavior.java` | MAX_HEAT = 100_000 | PASS |
| SLOTS | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/FurnaceSteelBehavior.java` | SLOT_COUNT = 6 | PASS |
| BONUS | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/FurnaceSteelBehavior.java` | bonus\[index\] | PASS |
| MENU | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/menu/FurnaceSteelMenu.java` | class FurnaceSteelMenu | PASS |
| SCREEN | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/client/screen/FurnaceSteelScreen.java` | class FurnaceSteelScreen | PASS |
| MENU-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/ModMenus.java` | FURNACE_STEEL | PASS |
| SCREEN-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/client/ClientSetupEvents.java` | FURNACE_STEEL | PASS |
| BEHAVIOR-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/event/CommonSetupEvents.java` | FurnaceSteelBehavior.MACHINE | PASS |
| ROLE | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachineRegistry.java` | furnace_steel.*PASSIVE | PASS |
| FORM-ORDER | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/block/MachineBlock.java` | largeMultiblock && !sliced && !be.isFormed | PASS |
| CELLS-TOP | `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/api/world/MultiblockHelper.java` | dx == 0 && dz == 0 && y == 0 | PASS |
| DIRECT-GLOBAL | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/block/MachineBlock.java` | ASSEMBLY_ENABLED = false | PASS |
| DIRECT-SHAPE | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachineBoxes.java` | furnace_steel.*1.0, 2.0, 1.0 | PASS |
| DIRECT-FALLBACK | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachineShapes.java` | MachineBlock.ASSEMBLY_ENABLED | PASS |
| GUI-EXISTS | `hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_furnace_steel.png` | exists=1 | PASS |
| LOG-global-direct-compile.log | `hbm_work/logs/n0/global-direct-compile.log` | BUILD SUCCESSFUL | PASS |
| LOG-global-direct-machine-publish.log | `hbm_work/logs/n0/global-direct-machine-publish.log` | BUILD SUCCESSFUL | PASS |
| LOG-global-direct-nuclear-compile.log | `hbm_work/logs/n0/global-direct-nuclear-compile.log` | BUILD SUCCESSFUL | PASS |
| LOG-global-direct-client-smoke.log | `hbm_work/logs/n0/global-direct-client-smoke.log` | BUILD SUCCESSFUL | PASS |
| LOG-server-smoke | `hbm_work/logs/n0/global-direct-server-smoke.log` | Done (startup) | PASS |
| LOG-recipe-parse | `hbm_work/logs/n0/global-direct-server-smoke.log` | parse_errors=0 | PASS |
| LOG-client-assets | `hbm_work/logs/n0/global-direct-client-smoke.log` | resource_missing=0 | PASS |

失败项：**0**。
