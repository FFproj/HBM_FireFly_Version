# CMD-2026-11-04-248 Machine Kit 收尾：quickMove / 按钮 / 自定义菜单 / 配方 datagen

- 日期：2026-11-04
- 状态：✅ 已完成；build + dev_gate + 全量冒烟 PASS，按钮/自定义屏幕待游戏内目视
- 关联：分析/241 P3/P5 收尾项、接续卡 17、`docs/ADDON_DEVELOPER_GUIDE.md`、`docs/API.md`

## 1. 指令

> 接续卡 16 §4 选择 **C. Kit 收尾缺口**：`quickMoveStack`、按钮/切换控件、自定义菜单/屏幕出口、
> 配方 datagen。

## 2. 实际动作

| 项 | 内容 |
|---|---|
| `quickMoveStack` | `CoreMachineMenu` 实现双向 Shift 点击：机器槽→玩家背包；玩家背包→机器槽时按 `SlotKind` 路由（能量物品→BATTERY、升级→UPGRADE、其余→INPUT/NORMAL/FILTER），`OUTPUT` 仅出不进。按连续区间调用 `moveItemStackTo`，兼容同类槽位不连续声明 |
| 按钮 API | 新增 `ButtonSpec`（record，`button`/`toggle` 工厂 + tooltip/状态文案）、`ButtonStyle`、`MachineGuiButtonHandler`；`MachineGuiSpec.Builder.button(...)` |
| 菜单/屏幕 | `CoreMachineMenu` 为每个按钮分配 `MenuDataBuilder` 数据槽（服务端求值、客户端镜像），实现 `clickMenuButton`；`CoreMachineScreen` 绘制按钮/悬停高亮/状态色/工具提示，`mouseClicked` 发送原版菜单按钮包 |
| 自定义菜单出口 | 新增 `MachineMenuFactory`、`MachineSpec.customMenu(...)`；`MachineKit` 为每个 customMenu spec 注册 `<id>_menu`，`MachineHandle.customMenuType(...)` 提供类型化视图；`MachineHost.behavior()` 让菜单直接取实例行为；`CoreMachineBlock/BlockEntity` 优先走 customMenu |
| 自定义屏幕 | 不引入客户端类到 API：addon 在自己的 `FMLClientSetupEvent` 里 `MenuScreens.register(handle.customMenuType(MyMenu.class), MyScreen::new)`（模板已示范） |
| 配方 datagen | 新增 `common.datagen.MachineRecipeProvider`（继承原版 `RecipeProvider`）：`id(path)` 加 modid 前缀、`shaped/shapeless` 构造、`saveOut` 自动补 `unlockedBy`；模板新增 `AddonRecipeProvider` 并接入 `includeServer()` |
| 演示 | `demo_processing_machine` 增加 Auto Output 开关按钮（`DemoProcessingBehavior` 实现按钮 handler，状态存 NBT）；`demo_machine` 改用自定义 `DemoMachineMenu`/`DemoMachineScreen`，普通右键开菜单、sneak 保留文本读数 |
| 确定性修复 | `runData` 发现物品模型 particle 在两次运行间从 `demo_machine` 漂到 `demo_machine_rotor`：`MachineRenderSpec`/`MachineRenderDescriptor` 的 `Map.copyOf` 丢失声明顺序。改为 `unmodifiableMap(LinkedHashMap)`，datagen 可复现 |
| 开发探针 | `/hbm gui probe` 增加 `buttons=N buttonX=state`；新增 `/hbm gui button <pos> <id>`、`/hbm gui quickmove <pos>`（FakePlayer 跑双向前置校验） |
| 冒烟 | `smoke_kit_gui.sh` 扩到 16 项（按钮初值/点击翻转/双向 shift/自定义菜单）；新增 `smoke_kit_recipes.sh`（runData + 生成物存在 + JSON 可解析） |
| 文档 | `ADDON_DEVELOPER_GUIDE.md` §3.1/3.2/§5/§6/§7；`API.md` 类清单；`分析/241` P3/P5 复选框 |

## 3. 验证

| 项 | 结果 |
|---|---|
| 构建链 core→resource→machine→nuclear→addon | PASS（addon `build --offline`；仅原有 `FMLJavaModLoadingContext.get()` 弃用提示） |
| `dev_gate.sh` | PASS（render/multiblock/port/tag/duplicate/coverage 全 FAIL=0） |
| `smoke_kit_gui.sh` | PASS 16/16（含 `buttons=1 button0=1` → 点击后 `button0=0`；`quickmove player_to_machine=true machine_to_player=true`；`[gui] custom menu DemoMachineMenu`） |
| `smoke_kit_recipes.sh` | PASS 8/8（配方 + advancement 生成、JSON 可解析） |
| `smoke_kit_gui_client.sh` | PASS 8/8（屏幕注册无崩溃、descriptor/BER 正常） |
| 全量回归 | `machine_kit_server`、`face_access`、`processing_behavior`、`face_config`、`port_face_override`、`barrel_faces`、`a5_barrel`、`a5_barrel_output`、`port_role_override`、`machine_turbine_ports`、`machine_intake_ports`、`fluid_ie_network`、`client_render` —— 13/13 rc=0 |
| `runData` 幂等 | 连续两次运行，`src/generated/resources` 无新增差异 |

## 4. 待游戏内验收

- [ ] 声明式 GUI 的 Auto Output 开关：点击翻转、重开界面/重进世界保持。
- [ ] `demo_machine` 普通右键打开自定义 176×166 屏幕；sneak 仍显示 tick 文本；槽位可存取。
- [ ] Shift 点击在真实客户端下物品落到预期槽位（服务端逻辑已由探针覆盖）。
- [ ] 合成表中两个 demo 机器配方可解锁、可合成。

## 5. 注意

- customMenu 优先级高于 `spec.gui()`；同一 spec 不要同时依赖两者。
- 自定义菜单的屏幕必须由 addon 注册；API 刻意不引用 `Screen`。
- 配方 datagen 只负责原版合成配方 JSON；处理配方匹配仍由行为子类负责（配方选择面板未做）。
