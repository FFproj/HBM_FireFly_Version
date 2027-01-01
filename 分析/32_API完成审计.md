# 32 API 完成审计（自动生成）

> 由 `hbm_work/gen/audit_n6a.sh` 生成；数据源 `hbm_work/audit/n6a.tsv`。
> 日期：2026-10-22。

| 检查 | 文件 | 结果 |
|---|---|---|
| API-registry | `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/common/machine/MachineBehaviors.java` | PASS |
| API-registry-register | `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/common/machine/MachineBehaviors.java` | PASS |
| API-simple-def | `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/api/machine/SimpleMachineDefinition.java` | PASS |
| API-doc | `docs/API.md` | PASS |
| API-template | `docs/ADDON_TEMPLATE.md` | PASS |
| MACHINE-registers-behaviors | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/event/CommonSetupEvents.java` | PASS |
| MACHINE-be-type-ctor | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/blockentity/MachineBlockEntity.java` | PASS |
| INTERNAL-nodegraph | `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/common/network/nodes/NodeGraph.java` | PASS |
| INTERNAL-networkregistry | `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/common/network/nodes/NetworkRegistry.java` | PASS |
| INTERNAL-node | `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/common/network/nodes/Node.java` | PASS |
| INTERNAL-energy | `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/common/network/nodes/EnergyNetwork.java` | PASS |
| INTERNAL-fluid | `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/common/network/nodes/FluidNetwork.java` | PASS |
| INTERNAL-capability | `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/common/network/nodes/CapabilityLookup.java` | PASS |
| INTERNAL-energybe | `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/common/blockentity/EnergyBlockEntity.java` | PASS |
| INTERNAL-config | `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/common/config/Config.java` | PASS |
| SIZE-MachineBehaviors | `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/common/machine/MachineBehaviors.java` | PASS |
| SIZE-SimpleMachineDefinition | `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/api/machine/SimpleMachineDefinition.java` | PASS |
| SIZE-CommonSetupEvents | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/event/CommonSetupEvents.java` | PASS |
| SIZE-MachineBlockEntity | `hbm1.20.1_machine/hbm1201machine/src/main/java/org/ffp/hbm1201machine/common/blockentity/MachineBlockEntity.java` | PASS |
| LOG-n6a-core-publish.log | `hbm_work/logs/n0/n6a-core-publish.log` | PASS |
| LOG-n6a-machine-compile.log | `hbm_work/logs/n0/n6a-machine-compile.log` | PASS |
| LOG-n6a-machine-publish.log | `hbm_work/logs/n0/n6a-machine-publish.log` | PASS |
| LOG-n6a-nuclear-compile.log | `hbm_work/logs/n0/n6a-nuclear-compile.log` | PASS |
| LOG-n6a-client-smoke.log | `hbm_work/logs/n0/n6a-client-smoke.log` | PASS |
| LOG-server-smoke | `hbm_work/logs/n0/n6a-server-smoke.log` | PASS |

失败项：**0**。
