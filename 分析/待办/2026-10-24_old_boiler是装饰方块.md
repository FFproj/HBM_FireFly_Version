# 2026-10-24 `old_boiler`「锅炉」是老版村庄装饰方块

- 状态：✅ 已确认并加游戏内提示
- 来源：用户报告「锅炉无法使用」；玩家在 `(107,-60,84)` 右键 `old_boiler`，HUD 显示 `锅炉 (SOURCE) — Energy: 0/50000 FE`

## 结论
- 老版 `com.hbm.blocks.machine.MachineBoiler` 只注册为 `machine_boiler_off`，`creativeTab(null)`，没有 TileEntity、没有 GUI、不能灌液体/接端口；`world/gen/component/CivilianFeatures` 用它生成村庄装饰。
- 因此本 port 的 `old_boiler` 也不应具备功能；它不是热力锅炉。
- 真正的热力锅炉：`machine_boiler`（大型锅炉）、`machine_industrial_boiler`（工业锅炉），两者都需要**核心正下方**的 `IHeatSource`。

## 已做
- `MachineBlock.use`：无 behavior 的方块右键提示 `未实现（骨架/装饰方块，id ...）`。
- `MachineRegistry`：`old_boiler` 角色 `SOURCE → PASSIVE`（去掉 50000 FE 假缓冲）。
- `HeatBoilerBehavior.statusLine()`：空手/看向时显示热量、输入/输出罐、`[正下方需要热源]` 等提示。

## 后续
- 其他 106 个骨架方块同样会显示“未实现”；如果某个其实是老版装饰块，登记到 `分析/78` 或本目录，避免被误当成待实现机器。
- 不要为 `old_boiler` 做功能；若要完善村庄装饰，可考虑其掉落物/纹理对齐。
