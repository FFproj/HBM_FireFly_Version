# 67 电弧炉电极审计（自动生成）

> `hbm_work/gen/audit_electrodes.sh`；数据源 `hbm_work/audit/electrodes.tsv`。

| 检查 | 文件 | 结果 |
|---|---|---|
| DATA | `hbm1.20.1_resource/hbm1201resource/src/main/java/org/ffp/hbm1201resource/common/item/LegacyArcElectrodeData.java` | record Info | PASS |
| FRESH | `hbm1.20.1_resource/hbm1201resource/src/main/java/org/ffp/hbm1201resource/common/item/LegacyArcElectrodeItem.java` | class LegacyArcElectrodeItem | PASS |
| BURNT | `hbm1.20.1_resource/hbm1201resource/src/main/java/org/ffp/hbm1201resource/common/item/LegacyBurntElectrodeItem.java` | class LegacyBurntElectrodeItem | PASS |
| REG | `hbm1.20.1_resource/hbm1201resource/src/main/java/org/ffp/hbm1201resource/common/init/ModItems.java` | ARC_ELECTRODES|BURNT_ARC_ELECTRODES | PASS |
| CREATIVE | `hbm1.20.1_resource/hbm1201resource/src/main/java/org/ffp/hbm1201resource/common/init/ModCreativeTabs.java` | ARC_ELECTRODES | PASS |
| BEHAVIOR | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/ArcFurnaceBehavior.java` | hasElectrodes | PASS |
| DAMAGE | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/ArcFurnaceBehavior.java` | damageElectrodes | PASS |
| BURNT-REPLACE | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/ArcFurnaceBehavior.java` | burntId | PASS |
| SLOT-VALID | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/machine/behavior/ArcFurnaceBehavior.java` | LegacyArcElectrodeItem | PASS |
| COUNT-assets | `hbm1.20.1_resource/hbm1201resource/src/main/resources/assets/hbm1201resource` | models=8 textures=8 | PASS |
| LOG-electrode-resource-compile.log | `hbm_work/logs/n0/electrode-resource-compile.log` | BUILD SUCCESSFUL | PASS |
| LOG-electrode-resource-publish.log | `hbm_work/logs/n0/electrode-resource-publish.log` | BUILD SUCCESSFUL | PASS |
| LOG-electrode-machine-publish.log | `hbm_work/logs/n0/electrode-machine-publish.log` | BUILD SUCCESSFUL | PASS |
| LOG-electrode-nuclear-compile.log | `hbm_work/logs/n0/electrode-nuclear-compile.log` | BUILD SUCCESSFUL | PASS |
| LOG-electrode-client-smoke.log | `hbm_work/logs/n0/electrode-client-smoke.log` | BUILD SUCCESSFUL | PASS |
| LOG-server-smoke | `hbm_work/logs/n0/electrode-server-smoke.log` | Done (startup) | PASS |
| LOG-client-assets | `hbm_work/logs/n0/electrode-client-smoke.log` | resource_missing=0 | PASS |

失败项：**0**。
