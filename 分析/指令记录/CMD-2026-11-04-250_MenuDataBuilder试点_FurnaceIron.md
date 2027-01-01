# CMD-2026-11-04-250 对齐批次 2：MenuDataBuilder 试点（FurnaceIronMenu）

- 日期：2026-11-04
- 状态：✅ 试点完成；dev_gate + furnace 9/9 + 4 项菜单回归 PASS
- 关联：CMD-249、接续卡 17 §7、`hbm_work/gen/smoke_furnace_menu.sh`

## 1. 指令

> 推进对齐：先做一个 `MenuDataBuilder` 试点，验证模式后再批量推进。

## 2. 实际动作

| 项 | 内容 |
|---|---|
| 通用数据槽探针 | `BaseMenu` 跟踪自己注册的 `ContainerData`（vainilla 的 `dataSlots` 是私有的），新增 `dataCount()` / `dataValue(index)`；这是所有菜单可用的只读诊断口 |
| 探针命令 | `/hbm gui probe <pos>` 对非 `CoreMachineMenu` 现在输出 `[gui] custom menu <Class> data=N:v0,v1,...`（保留原 `custom menu` 前缀，kit 冒烟不受影响） |
| 试点迁移 | `FurnaceIronMenu` 的 6 个数据槽（progress / processTime / burn / maxBurn / smelting / speed）改用 `MenuDataBuilder`，删除手写 `FurnaceData`；槽位顺序与访问器不变 |
| 新冒烟 | `smoke_furnace_menu.sh`：放置 `furnace_iron`，塞入铁矿石 + 煤，3 秒后读探针，验证 6 个槽与运行状态 |

## 3. 验证

| 项 | 结果 |
|---|---|
| core `publish` + machine `compileJava --rerun-tasks` | PASS |
| `dev_gate.sh` | PASS |
| `smoke_furnace_menu.sh` | **9/9**；探针 `data=6:63,160,1937,2000,1,0` |
| `smoke_kit_gui.sh`（CoreMachineMenu + 自定义菜单） | PASS |
| `smoke_flare.sh`（按钮 + 手写 data） | PASS |
| `smoke_shredder.sh`（自写菜单 data） | PASS |
| `smoke_face_config.sh`（配置面板 data） | PASS |
| 对齐记分板 `menu.dataBuilder` | 0/46 → **1/46** |

## 4. 结论与下一步

`MenuDataBuilder` 的模式可复用：索引按注册顺序、服务端求值、客户端镜像，与手写 `ContainerData`
等价，且 `BaseMenu` 探针不依赖具体菜单实现。下一步可**逐菜单批量迁移**（从 data 槽少、无按钮
的菜单开始），每批跑对应冒烟；也可先转做 `MachineAutoOutput` / `MachineItemInteractions`。

注意：`BaseMenu.addDataSlots` 现在额外保存 `ContainerData` 引用（仅内部诊断用），不改变
vanilla 数据槽行为；客户端菜单读到的仍是镜像值。
