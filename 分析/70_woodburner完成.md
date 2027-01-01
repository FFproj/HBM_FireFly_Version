# 70 machine_wood_burner 完成（solid mode 首版）

> 2026-10-23。第一台真正的 FE 电源，按用户“可以推进吧”执行。
> 老源码：`TileEntityMachineWoodBurner`、`ContainerMachineWoodBurner`、`GUIMachineWoodBurner`。

## 1. 完成内容

`WoodBurnerBehavior`：

- 6 槽老布局：
  - 0 燃料、1 灰输出；
  - 2/3/4 流体槽位保留（liquid 模式暂未实现）；
  - 5 电池输出。
- 100,000 FE 缓冲、100 FE/t。
- 固体燃料：原版 burn time ×4（原木）或 ×2（木材/木板）。
- 开关：GUI 点击 ON/OFF；关闭时不燃烧。
- 灰：每 2,000 tick 燃烧向槽 1 产出 `powder_ash_wood`。
- 电池槽 5：从机器缓冲充电（1,000 FE/t）。
- 角色 `machine_wood_burner` 为 SOURCE，容量 100k / rate 1k。
- NBT：物品栏/burnTime/maxBurnTime/ash/on。

## 2. GUI

- `WoodBurnerMenu` + `WoodBurnerScreen`：老 `gui_wood_burner_alt.png`（176×186）。
- 槽位：(26,18) 燃料、(26,54) 灰、(98,54) 流体 ID、(98,18)/(98,36) 流体容器、(143,54) 电池；玩家栏 104/162。
- 能量条 (143,52-p) 16×p、燃烧条 (17,70-b) 4×b、ON 图标 (53,17)。
- 点击 ON 图标发送 menu button 0。

## 3. 验证

- `woodburner-compile`、`woodburner-machine-publish`、`woodburner-nuclear-compile` ✅
- 客户端 BUILD SUCCESSFUL，资源缺失 0。
- 服务器 `Done (7.767s)`，0 注册/配方错误。
- devmonitor：`byException=0`、`findings=0`、`neverFired=0`。
- 审计 `hbm_work/gen/audit_woodburner.sh` → `hbm_work/audit/woodburner.tsv` → `分析/69_woodburner审计.md`，FAIL=0。

## 4. 你可以测试

1. 直接放 `machine_wood_burner`（全局直接放置）。
2. 右键开 GUI，点击 ON 图标（默认 OFF）。
3. 槽 0 放原木/木板/木头。
4. 观察燃烧条、能量条上升；电池槽放 `battery` 可被充电。
5. 用电缆把 FE 接到电弧炉/加热器，验证供电。
6. 燃烧足够久后槽 1 产出木灰。

## 5. 已知限制

- 首版只做固体燃料；木油（liquidBurn）与流体槽 2/3/4 未实现。
- 灰只有 `powder_ash_wood`，未区分煤灰/杂灰。
- 无烟/火/粒子/声音，无灰烬方块。
- 无升级槽（老版无）。
- 产出 100 FE/t 固定；老版也是 100/t。

## 6. 下一步

- wood burner 液体木油模式。
- 燃烧引擎/蒸汽引擎/涡轮等发电类。
- 电弧炉液态/浇铸；化学反应类。
