# 156 A4-3：冷凝器 + 电动冷凝器实现

- 日期：2026-10-27
- 状态：**实现完成，静态/服务端/客户端冒烟通过，待游戏内验收**
- 关联：`分析/155`（计划）、`分析/111`（A4）、`分析/152`（A4-1）、`分析/154`（A4-2）
- 指令：**“可以推进”**

## 0. 结果

| 机器 | 角色 | 结果 |
|---|---|---|
| `machine_condenser` | PASSIVE | 100 mB 低压蒸汽 → 100 mB 水，无 FE/GUI，六向端口，看向状态面板 |
| `machine_condenser_powered` | CONSUMER 10M FE | 1M mB 双罐，10 FE/mB（5% 容差），双风扇反向旋转 + 云粒子，6 端口 |

- 覆盖统计：**38/135（28.1%）**；
- `audit_render` FAIL=0；`audit_multiblock` FAIL=0；`audit_machine_coverage` 38/135；
- 服务端冒烟全部 PASS；客户端资源加载 PASS（15 个 machine descriptor，含本机）。

## 1. 老版参数（已核对 1.7.10 源码）

### 被动 `TileEntityCondenser`

- 输入罐 `SPENTSTEAM` 100 mB，输出罐 `WATER` 100 mB；
- 每 tick：`convert = min(input, outputCapacity - output)`；`input -= convert; output += convert`；
- `convert > 0` 时 `waterTimer = 20`；无 FE、无升级、无 GUI；
- 端口 `TilePortShapes.around`：本格六向；
- 1×1，`cube_all` 贴图 `machine_condenser`。

### 电动 `TileEntityCondenserPowered`

- 输入/输出罐各 1,000,000 mB；FE 10,000,000；
- 10 FE/mB，判定 `power >= convert * 10 * 0.95`；转换后扣 `convert * 10`；
- `waterTimer > 0` 时客户端风扇 `+30°/tick`，每 4 tick 前后各 1.5 格喷 cloud；
- 端口 `TilePortShapes.condenser`：6 个，全在 y+1；
- 模型组 `Condenser`（静态）、`Fan1`/`Fan2`（绕 X，pivot y=1.5，两风扇反向）。

## 2. 实现

### 2.1 代码

| 文件 | 内容 |
|---|---|
| `CondenserBehavior.java` | 被动转换、双罐、六向 `fluidHandler`、状态面板、NBT |
| `CondenserPoweredBehavior.java` | 继承被动；FE 门控/扣费、1M 罐、渲染 working、粒子入口 |
| `client/CondenserClientEffects.java` | 客户端 cloud 粒子（客户端专用类，专用服务器不加载） |
| `CommonSetupEvents.java` | 注册两台 Behavior |
| `MachineBlock.java` | `getTicker` 改为双端 tick（客户端执行 `clientTick`，用于粒子），原先仅服务端 |
| `MachineRegistry.java` | 电动改 `CONSUMER, 10_000_000L, 100_000L` |
| `MachinePorts.java` | 电动 6 端口单元 |
| `MachinePortDirections.java` | 被动六向；电动 6 端口方向 |
| `SlicedMachinePartBlock.java` | 电动加入 `WHOLE_RENDERED`（壳体不渲染切片，避免重复） |

转换逻辑严格照老版顺序：先递减 `waterTimer`，再计算 `convert`，转换成功后重置为 20。
电动版使用宿主 FE 缓冲（`getEnergyStoredLong`/`extractEnergyLong`），不再自建 `power` 字段。

**2026-10-27 修正（用户反馈“有蒸汽和 FE 却不工作”）**：老版会一次性转换
`min(输入罐, 输出剩余空间)`，并要求 FE 足够支付**整批**；满罐 1M mB 需要 10M FE，
只有部分 FE 时转换量为 0。现改为按可用 FE 分批：`convert = min(convert, FE/10)`，
每 tick 最多转换 FE 能支付的数量，仍保持 10 FE/mB。FE 少于 10 时仍不转换。


### 2.2 端口

| 机器 | 单元（SOUTH 主格局部） | 方向 |
|---|---|---|
| 被动 | `(0,0,0)` | `DOWN/UP/NORTH/SOUTH/WEST/EAST` |
| 电动 | `(-3,1,0)`、`(3,1,0)`、`(1,1,1)`、`(-1,1,1)`、`(1,1,-1)`、`(-1,1,-1)` | `WEST`、`EAST`、`SOUTH`、`SOUTH`、`NORTH`、`NORTH` |

- 所有端口都是 transceiver：填罐进输入，抽液从输出；
- 端口方向由运行时按 FACING 旋转（与其它多格机一致）；
- `PartCapabilityProvider` 在这些单元转发 master 的流体 capability。

### 2.3 渲染

- 新增 `render/machines/machine_condenser_powered.json`（HYBRID）：
  - static：`Condenser`；
  - animated：`Fan1` / `Fan2` 绕 **Z** continuous，`speed=±5.0`；
  - pivot `[0.5, 1.5, 0.5]`，state `working`，`cull=false`（老 renderer 禁用剔除）；
  - **轴向修正**：老 renderer 写的是绕 X，但移植后的 OBJ 中 Fan1/Fan2 厚度在 Z
    （z 厚度约 0.13，X/Y 跨约 0.9），圆盘法线为 Z，实际必须以 Z 为旋转轴；
    2026-10-27 用户验收发现“XZ 轴搞反”，已改为 Z；
- block model 补 `machine`/`namespace`，`mode: whole`，使 master 只渲染 descriptor 静态组；
- 预拆分生成：`models/machines/static/machine_condenser_powered.obj` +
  `animated/machine_condenser_powered/fan1.obj`、`fan2.obj`；
- item 模型保持完整 OBJ（静态展示，含风扇静止姿态）。

### 2.4 顺带修复：读档能量被接收速率截断

`NbtUtils.readEnergy` 原先调用 `receiveEnergyLong`，会被 `maxReceive` 截断；大缓冲机器
（本机 10M、电解机 20M 等）读档时能量会掉到接收速率上限。现改为：

- `EnergyStorage64` 走 `addEnergyInternal`（按容量截断，不按接收速率）；
- 其它存储仍走 `receiveEnergyLong`。

服务端冒烟注入 1,000,000 FE 后转换 1000 mB，读回 **990,000 FE**，验证修复生效。

## 3. 验证

### 3.1 静态门禁

| 检查 | 结果 |
|---|---|
| `audit_render.mjs` | `FAIL=0`，descriptors=16 |
| `audit_multiblock.mjs` | `FAIL=0`，directions=50（+2） |
| `audit_machine_coverage.mjs` | implemented=38 / 135（28.1%） |
| `gen_render_policy.mjs` | 已重新生成 `122`，38 台已实现 |

### 3.2 服务端冒烟（`smoke_a4_condenser.sh`）

| 检查 | 结果 |
|---|---|
| 服务端无 `Exception ticking` / `NoClassDefFoundError` | PASS |
| 被动：100 mB spent steam → 100 mB water | PASS |
| 电动：100,000 mB spent steam + 100,000 FE → 10,000 mB water | PASS |
| 电动 working 状态（`renderstate working=true`） | PASS |
| 电动 FE：100,000 → 0（10 FE/mB，按可用 FE 分批） | PASS |
| FE < 10 时不转换 | PASS |
| 6 个端口单元存在并可转发 master capability | PASS |

日志：`hbm_work/logs/n0/a4-condenser-20261027-113659.log`
RCON：`hbm_work/logs/n0/a4-condenser-20261027-113659.rcon.txt`

> 注意：电动冷凝器的能量端口是 **y+1 的 6 个端口格**。master（中心底部，y=0）
> 对显式端口多格机不注册能量网络，FE 线必须接到端口格；手持网络分析仪可看端口轮廓。
> 状态面板新增诊断：`No spent steam` / `Output tank full` / `No FE — feed the six y+1 ports`。

### 3.3 客户端资源冒烟

`smoke_client_render.sh` PASS：descriptor 解析、预拆分加载、模型烘焙无错误；日志显示
`Using pre-split grouped model ...machine_condenser_powered.obj: static=... groups=[Fan1, Fan2]`。

## 4. 游戏内验收清单（待用户）

| # | 检查 | 期望 |
|---|---|---|
| 1 | 放置被动冷凝器，管道/桶灌低压蒸汽 | 输出罐出现水，100 mB 上限 |
| 2 | 看向被动冷凝器 | 状态面板显示 Low-Pressure Steam / Water / Conversion |
| 3 | 六向接管道 | 任意方向可输入/输出 |
| 4 | 放置电动冷凝器（7×3×3 结构） | 自动成形，壳体不重复渲染 |
| 5 | 输入低压蒸汽并通电 | 产出水，风扇转动 |
| 6 | 观察风扇 | 两个风扇反向旋转，无抖动/错轴 |
| 7 | 观察粒子 | 前后各 1.5 格出现 cloud 粒子（工作时） |
| 8 | 断开 FE | 停止转换，风扇停转；恢复供电后继续 |
| 9 | 功率不足（< 95% 费用） | 不转换 |
| 10 | 六个端口（四向 + 前后） | 位置/方向正确，四朝向旋转正确 |
| 11 | 看向电动冷凝器 | 状态面板含 FE 与转换速率 |
| 12 | 存档/读档 | 罐内流体、FE、waterTimer 正常；10M 缓冲不缩水 |

## 5. 风险 / 待观察

- 风扇 pivot/转向按老 renderer 的 `(0,1.5,0)` 对应 master-local `(0.5,1.5,0.5)`；若游戏内
  看到偏心，需按模型几何微调；
- 被动冷凝器沿用 `cube_all`，老模型 OBJ 中的风扇组未使用（老被动方块本身无 TESR）；
- 无 GUI，状态面板是唯一交互反馈；
- 粒子依赖同步的 `working` 状态，首次收到状态包前可能短暂不喷。

## 6. 下一步

1. 用户游戏内验收本批次；
2. A4-4：`chemical_plant` / `chemical_factory`；
3. R5 电池/储罐可在 A4 批次间穿插。
