# CMD-2026-11-03-233 CORE Machine Kit P1：注册骨架

- 日期：2026-11-03
- 状态：✅ 完成
- 关联：`分析/241` §9 P1、`分析/242`、`docs/API.md`、`分析/待办/2026-11-03_接续卡7_clear之后.md`

## 1. 指令

> P1 第一刀：MachineSpec/MachineKit/CoreMachineBlock/CoreMachineBlockEntity + addon 模板示例。

## 2. 实际动作

### core 新增

| 文件 | 内容 |
|---|---|
| `api/machine/MachineSpec.java` | 声明 + Builder：id/definition/behavior/shape/properties/creativeTab；id 必须等于 `definition.id()` |
| `api/machine/MachineHandle.java` | 注册结果：spec、完整 id、block/item 的 `RegistryObject` |
| `api/machine/MachineKit.java` | `create/register/attach/attachClient/specs`；4 个 DeferredRegister、共享 BE 类型、`FMLCommonSetupEvent` 行为注册、创造栏条目 |
| `common/machine/CoreMachineBlock.java` | 继承 `AbstractMachineBlock`；共享 BE 创建、行为 ticker、右键 `onUse`/菜单/能量报告、放置拦截规则 |
| `common/machine/CoreMachineBlockEntity.java` | 继承 `AbstractMachineBlockEntity`；从方块状态读取 spec 与共享 BE 类型 |

### 关键实现点

- 共享 BE 类型：每个 kit 一个 `<modid>:machine`，supplier 在 `BLOCK_ENTITY_TYPES` 注册事件
  执行，此时所有 `register(spec)` 已收集。
- `MachineBehaviors` 用完整 id（`modid:路径`）注册；第一方 machine 仍用裸 `def.name()`。
- BE 直接使用 `spec.behaviorFactory()`，不依赖行为注册表时序。
- `attachClient()` 空实现，P3/P4 填充。
- 未指定 `creativeTab` 时默认原版 `building_blocks`。

### addon 模板

- `AddonTemplate` 改用 `MachineKit`，`demo_machine` 变成 `MachineRole.PASSIVE` + 无 GUI 行为；
- 新增 `DemoMachineBehavior`（tick 计数、持久化、右键报告），P2 换成处理基类；
- 删除 `AddonTemplateEvents`（创造栏由 kit 处理）；
- blockstate 补 `facing` 四向；战利品表放 `data/hbmaddontemplate/loot_tables/blocks/`。

### 工具

- 新增 `hbm_work/gen/smoke_machine_kit_server.sh`：专用服务器 RCON 冒烟
  （放置 → 共享 BE tick → 战利品 → 移除 → 异常检查）。

## 3. 验证

| 项 | 结果 |
|---|---|
| core `publish --offline` | BUILD SUCCESSFUL |
| addon 模板 `build --offline` | BUILD SUCCESSFUL |
| machine `compileJava processResources` | BUILD SUCCESSFUL |
| nuclear / resource `compileJava` | BUILD SUCCESSFUL |
| `dev_gate.sh` | PASS（render FAIL=0 WARN=7；其余 FAIL=0） |
| `smoke_machine_kit_server.sh` | PASS（5/5） |

## 4. 遗留

- 客户端渲染/菜单/动画/datagen 属 P3–P5；`attachClient()` 目前为空。
- 专用服务器日志未发现 client 类加载错误。
- 游戏内右键报告待玩家目视。

## 5. 下一步

P2 运行语义统一：`MachineStatus`/`StatusLineProvider`/状态包/overlay、
`ProcessingMachineBehavior`、`UpgradeType`/`MachineUpgrades`、能力交互助手；
addon 示例 behavior 改用处理基类，并新增 `smoke_machine_kit_client.sh`（P3 起）。
