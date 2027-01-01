# 65 电弧炉审计（自动生成）

> `hbm_work/gen/audit_arc_furnace.sh`；数据源 `hbm_work/audit/arc_furnace.tsv`。

| 检查 | 文件 | 结果 |
|---|---|---|
| RECIPE-CODE | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/recipe/ArcFurnaceRecipe.java` | class ArcFurnaceRecipe | PASS |
| RECIPE-TYPE | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/ModRecipeTypes.java` | ARC_FURNACE | PASS |
| BEHAVIOR | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/ArcFurnaceBehavior.java` | class ArcFurnaceBehavior | PASS |
| ENERGY | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachineRegistry.java` | 2_500_000L | PASS |
| JSON-TYPE | `hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes/arc_furnace_hbm1201resource_ore_uranium.json` | hbm1201machine:arc_furnace | PASS |
| MENU | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/menu/ArcFurnaceMenu.java` | class ArcFurnaceMenu | PASS |
| SCREEN | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/client/screen/ArcFurnaceScreen.java` | class ArcFurnaceScreen | PASS |
| MENU-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/ModMenus.java` | ARC_FURNACE | PASS |
| SCREEN-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/client/ClientSetupEvents.java` | ARC_FURNACE | PASS |
| BEHAVIOR-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/event/CommonSetupEvents.java` | ArcFurnaceBehavior.MACHINE | PASS |
| GUI-EXISTS | `hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_arc_furnace.png` | exists=1 | PASS |
| COUNT-recipes | `hbm1.20.1_machine/hbm1201machine/src/main/resources/data/hbm1201machine/recipes` | recipes=29 | PASS |
| LOG-arc-furnace-compile.log | `hbm_work/logs/n0/arc-furnace-compile.log` | BUILD SUCCESSFUL | PASS |
| LOG-arc-furnace-machine-publish.log | `hbm_work/logs/n0/arc-furnace-machine-publish.log` | BUILD SUCCESSFUL | PASS |
| LOG-arc-furnace-nuclear-compile.log | `hbm_work/logs/n0/arc-furnace-nuclear-compile.log` | BUILD SUCCESSFUL | PASS |
| LOG-arc-furnace-client-smoke.log | `hbm_work/logs/n0/arc-furnace-client-smoke.log` | BUILD SUCCESSFUL | PASS |
| LOG-server-smoke | `hbm_work/logs/n0/arc-furnace-server-smoke.log` | Done (startup) | PASS |
| LOG-recipe-parse | `hbm_work/logs/n0/arc-furnace-server-smoke.log` | parse_errors=0 | PASS |
| LOG-client-assets | `hbm_work/logs/n0/arc-furnace-client-smoke.log` | resource_missing=0 | PASS |

失败项：**0**。
