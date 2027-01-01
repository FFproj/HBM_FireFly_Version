# 794 P1d：湮灭机（Annihilator）

> 日期：2026-12-03
> 关联：`784`（P1 缺失机器线）、`793`（P1c）
> 指令记录：`CMD-2026-12-03-844`
> 范围：`machine_annihilator` 1 台

## 1. 老版依据

`MachineAnnihilator` 是 `BlockDummyable`，`getDimensions()` 为
`{2, 0, 4, 4, 1, 1}`，另有一段 8 格高的烟囱结构（`{8, -2, 1, 1, 1, 1}`）；
`TileEntityMachineAnnihilator`：

- 11 格：0 垃圾、1 流体识别器、2–7 产物、8 监视器、9 兑换请求、10 兑换产物；
- 2,500,000 mB 输入罐，可接收任意流体；
- 无 FE；
- 物品/流体销毁时写入 `AnnihilatorSavedData` 的全存档池：
  `pool` 字符串默认 `"Recycling"`，GUI 文本框可改（最长 20）；
- 每个池按 key 计数（BigInteger）：物品、物品+meta、流体、矿物词典；
- 监视器槽显示当前池中该物品/流体的累计量；
- 兑换请求槽每次消耗 1 个，并按里程碑表发放奖励；
- 默认配置下里程碑表为空（仅 `GeneralConfig.enable528` 时注册，
  奖励是蓝图物品，端口没有蓝图系统）；
- 销毁放射性物品时给烟囱位置增加区块辐射；销毁流体会触发
  `FluidTrait.onRelease`。

## 2. 端口实现

### 2.1 存档池

新增 `common/saveddata/AnnihilatorSavedData`：

- 每维度 `SavedData`（旧版 `perWorldStorage` 语义），键
  `hbm1201machine_annihilator`；
- 结构 `pool -> key -> long`，key 为 `item:<id>`、`tag:<id>`、`fluid:<id>`；
- BigInteger 改为饱和 long（远超实际游戏时长）；
- 物品入池时同时计 item 与所有物品 tag（对应旧矿物词典）。

### 2.2 行为

`AnnihilatorBehavior`：

- 11 格与老版一致；0/8/9 可放物品，1 只放流体识别器，2–7/10 只出不进；
- 输入罐 2.5M mB，外部只进不出；
- 每 tick：
  - 识别器槽在罐为空时设置罐类型；
  - 垃圾槽物品入池并清空；
  - 罐内流体按 `fluid:<id>` 入池并清空；
  - 监视器槽刷新 `monitor`；
  - 兑换请求槽消耗 1 个并计入池（无奖励，见偏差）；
- 无 FE。

### 2.3 网络与 GUI

- 新增 `AnnihilatorPoolPacket`（C→S，BlockPos + UTF≤20），
  服务端校验距离 20 格后设置池名；
- `AnnihilatorMenu` 176×208：垃圾 (17,45)、识别器 (35,45)、
  2×3 产物 (80/98, 36/54/72)、监视器 (152,18)、请求 (152,62)、
  兑换产物 (152,80)、玩家背包 (8,126)；
- `AnnihilatorScreen`：`EditBox` 池名 (31,85) 80×8 绿色无边框，
  等价于老 `GuiTextField`，每次修改发送包；监视器/识别器槽 tooltip；
- 数据槽：monitor(long)、tankAmount(long)、tankFluid(int)。

### 2.4 资源

- `machine_annihilator` 注册为 `PASSIVE`；
- 老 OBJ 顶点 x/z +0.5；`Annihilator/Roller` 用 `hbm` 材质，
  `Belt` 用独立 `belt` 材质；MTL 两条 `map_Kd`；
- 贴图 `annihilator.png`（384×196）与 `annihilator_belt.png`（56×24）
  取自上游仓库 API；
- blockstate/物品模型/中英文（Annihilator / 焚毁炉）。

## 3. 与旧版的已知偏差

- **兑换奖励未移植**：默认老配置里程碑表为空；端口没有 528 模式/蓝图，
  请求槽仍会消耗并计数，但不会产出奖励；
- **放射性入池未触发区块辐射**：端口辐射系统在 `hbm1201nuclear`，
  本批未跨模块调用；
- **流体释放未触发** `FluidTrait.onRelease`（燃烧/污染等副作用）；
- **BigInteger → long**；
- **9×9×3 dummyable 折叠为单方块**，烟囱结构不单独占位；
- **Roller/Belt 动画未渲染**：模型静态，皮带 UV 不滚动；
- **池名回显**：GUI 初始文本来自客户端行为的默认/上次值，服务器池名
  通过 C→S 包更新，未额外做 S→C 同步。

## 4. 验证

```
./gradlew compileJava --offline        # BUILD SUCCESSFUL
bash hbm_work/gen/dev_gate.sh          # PASS
bash hbm_work/gen/smoke_annihilator.sh # 5/5 PASS
```

`smoke_annihilator.sh` 覆盖：

- 5 个泥土入池后监视器显示 5，1,000 mB 水被清空；
- 不同池（`Test`）独立计数为 3；
- 兑换请求槽消耗 2 个泥土并计数为 2；
- `hbm gui probe` 显示 `AnnihilatorMenu` 的 5 个数据槽。

## 5. P1 后续

- P1e PUREX：3 流体输入 + 配方选择 + 后处理配方；
- P1f 超级计算机/磁带机、研究/增殖堆、HE↔RF 转换器、大型储罐。
