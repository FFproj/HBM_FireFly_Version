# 33 API 完成报告（2026-10-22）

> 用户要求“先做完API”。本报告收口扩展 API 稳定化 + 机器框架下沉后的公开面。

## 1. 完成项

### 公开契约

- `api/machine/MachineDefinition`、`SimpleMachineDefinition`、`MachineRole`
- `api/machine/MachineBehavior`、`MachineHost`
- `api/machine/MachineShapeProvider`
- `common/machine/AbstractMachineBlock`、`AbstractMachineBlockEntity`
- `common/machine/MachineBehaviors`（行为注册表，公开）
- `common/network/nodes/{EnergyNet,FluidNet,ItemNet}`（公开门面，按 API 对待）
- `client/machine/*`（多方块渲染框架，client-only）

### 内部标记

给关键内部类加了 `@ApiStatus.Internal`：

- `NodeGraph`、`NetworkRegistry`、`Node`
- `EnergyNetwork`、`FluidNetwork`、`CapabilityLookup`
- `SettlementScratch`、`SettleStrategy`
- `EnergyBlockEntity`、`Config`

### 扩展入口

- `MachineBehaviors.register(String, Supplier<MachineBehavior>)`：
  - 从 machine 移到 core；
  - 第一方行为在 machine `CommonSetupEvents` 注册；
  - addon 在 `FMLCommonSetupEvent` 调用；
  - 重复 id 抛异常。
- `MachineBlockEntity` 增加 `BlockEntityType<? extends MachineBlockEntity>` 构造器，Tier 2 addon 可用自己的 BE 类型。
- `SimpleMachineDefinition` 提供现成定义。
- `docs/API.md` 允许清单 + `docs/ADDON_TEMPLATE.md` 模板（core-only + Tier 2 + 渲染 JSON + 检查清单）。
- `Hbm1201core.API_VERSION = 1`。

## 2. 验证

- core publish：`n6a-core-publish.log` ✅
- machine compile/publish：`n6a-machine-compile.log`、`n6a-machine-publish.log` ✅
- nuclear compile：`n6a-nuclear-compile.log` ✅
- 客户端冒烟：`n6a-client-smoke.log` BUILD SUCCESSFUL
- 专用服务器：`n6a-server-smoke.log` `Done (18.357s)`，无类加载错误
- devmonitor：`byException=[]`、`findings=[]`、`neverFired=0`
- 审计：`hbm_work/gen/audit_n6a.sh` → `hbm_work/audit/n6a.tsv` → `分析/32_API完成审计.md`，FAIL=0

## 3. 仍保留为后续（非 API 缺口）

- 实际 addon 模板**仓库/模块**（当前只有 `docs/ADDON_TEMPLATE.md` 代码模板）。
- 更全面的 `@ApiStatus.Internal` 覆盖（核心网络/配置/机器基类已覆盖；可选继续扫 `common/init`、`common/event`）。
- 第一方 behavior 菜单仍 cast `MachineHost -> MachineBlockEntity`；可后续改菜单构造器。
- `MachineRegistry` 仍是第一方内容列表；Tier 2 addon 不往里加，使用自己的 `MachineDef`/注册。

## 4. 下一步

API 面已稳定，**恢复 P4 首批机器**。P4 新机器直接使用：
- core-only：`AbstractMachineBlock/Entity` + `SimpleMachineDefinition`；
- Tier 2：machine `MachineBlock/Entity` + `MachineBehaviors.register`；
- 渲染：`hbm1201core:slice` + `SliceManifestRegistry`。
