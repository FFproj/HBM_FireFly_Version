# 59 furnace_iron 审计（自动生成）

> `hbm_work/gen/audit_furnace_iron.sh`；数据源 `hbm_work/audit/furnace_iron.tsv`。

| 检查 | 文件 | 结果 |
|---|---|---|
| BEHAVIOR | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/FurnaceIronBehavior.java` | class FurnaceIronBehavior | PASS |
| SLOTS | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/FurnaceIronBehavior.java` | SLOT_COUNT = 5 | PASS |
| SPEED | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/FurnaceIronBehavior.java` | BASE_TIME / 2 | PASS |
| FUEL | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/FurnaceIronBehavior.java` | ForgeHooks.getBurnTime | PASS |
| SMELT | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/FurnaceIronBehavior.java` | RecipeType.SMELTING | PASS |
| MENU | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/menu/FurnaceIronMenu.java` | class FurnaceIronMenu | PASS |
| MENU-SLOTS | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/menu/FurnaceIronMenu.java` | FurnaceIronBehavior.OUTPUT | PASS |
| SCREEN | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/client/screen/FurnaceIronScreen.java` | class FurnaceIronScreen | PASS |
| GUI-EXISTS | `hbm1.20.1_machine/hbm1201machine/src/main/resources/assets/hbm1201machine/textures/gui/processing/gui_furnace_iron.png` | exists=1 | PASS |
| MENU-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/ModMenus.java` | FURNACE_IRON | PASS |
| SCREEN-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/client/ClientSetupEvents.java` | FURNACE_IRON | PASS |
| BEHAVIOR-REG | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/event/CommonSetupEvents.java` | FurnaceIronBehavior.MACHINE | PASS |
| ROLE | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/init/MachineRegistry.java` | furnace_iron.*PASSIVE | PASS |
| COUNT-recipes | `hbm1.20.1_resource/hbm1201resource/src/main/resources/data/hbm1201resource/recipes` | recipes=32 | PASS |
| RECIPE-URANIUM | `hbm1.20.1_resource/hbm1201resource/src/main/resources/data/hbm1201resource/recipes/smelting_hbm1201resource_ore_uranium.json` | ingot_uranium | PASS |
| RECIPE-DEEPSLATE | `hbm1.20.1_resource/hbm1201resource/src/main/resources/data/hbm1201resource/recipes/smelting_hbm1201resource_deepslate_ore_uranium.json` | ingot_uranium | PASS |
| LOG-furnace-iron-compile.log | `hbm_work/logs/n0/furnace-iron-compile.log` | BUILD SUCCESSFUL | PASS |
| LOG-furnace-iron-resource-publish.log | `hbm_work/logs/n0/furnace-iron-resource-publish.log` | BUILD SUCCESSFUL | PASS |
| LOG-furnace-iron-machine-publish.log | `hbm_work/logs/n0/furnace-iron-machine-publish.log` | BUILD SUCCESSFUL | PASS |
| LOG-furnace-iron-nuclear-compile.log | `hbm_work/logs/n0/furnace-iron-nuclear-compile.log` | BUILD SUCCESSFUL | PASS |
| LOG-furnace-iron-client-smoke.log | `hbm_work/logs/n0/furnace-iron-client-smoke.log` | BUILD SUCCESSFUL | PASS |
| LOG-server-smoke | `hbm_work/logs/n0/furnace-iron-server-smoke.log` | Done (startup) | PASS |
| LOG-recipe-parse | `hbm_work/logs/n0/furnace-iron-server-smoke.log` | parse_errors=0 | PASS |
| LOG-client-assets | `hbm_work/logs/n0/furnace-iron-client-smoke.log` | resource_missing=0 | PASS |

失败项：**0**。
