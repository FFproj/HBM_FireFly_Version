# 174 A5 Chungus 巨型蒸汽涡轮

- 日期：2026-10-27
- 状态：◐ 实现完成；静态门禁 PASS；服务端冒烟验证中；待游戏内验收
- 关联：`分析/168`、`分析/169`、`CMD-2026-10-27-128`

## 0. 结果

| 机器 | 类型 | 结果 |
|---|---|---|
| `machine_chungus` | 蒸汽→FE，巨型多方块，无 GUI | 1B/1B 罐、100 mB→1 + 170 FE、4 端口 |

覆盖率：**57/135 → 58/135**。

## 1. 老版参数

- `TileEntityChungus extends TileEntityTurbineBase`：
  - input/output 1,000,000,000 mB；efficiency 0.85；
  - `consumptionPercent = 1.0`（每 tick 消耗全部可用蒸汽）；
  - `inputOps = min(ceil(steam), steam) / 100 = steam/100`；`outputOps = spent 剩余`；
  - 每 op：100 steam → 1 spent + `200 * 0.85 = 170` FE；
  - 流体端口：`dir*4,y+2`、`±rot*2,y`；电力端口：`-dir*10,y`；
  - 渲染：Body 静态、Lever 随蒸汽等级倾斜（普通蒸汽 15°）、Blades Z 轴连续旋转；
  - 无 GUI，看向状态面板。

## 2. 本 port

- `ChungusBehavior`：双 1B 罐、全蒸汽消耗、170 FE/op；状态面板；
- `MachineDef`：2B FE 缓冲 / 100M 提取速率（老版 powerBuffer 每 tick 清零，本 port 由 host
  缓冲 + 网络抽取近似）；
- 端口 4 格（3 流体 + 1 电力），方向表同步；`MachinePorts` 新增 chungus 条目；
- 渲染：`WHOLE_RENDERED` + whole master；descriptor `HYBRID`（Body/Lever 静态、Blades Z 连续，
  pivot `0.5,2.5,0.5`）；预拆分 static Blades；
- 结构切片/碰撞沿用 `SliceManifests` 现有 576 格数据。

## 3. 已知差异

- Lever 不随热蒸汽/超热蒸汽等级倾斜（当前只支持普通蒸汽，按老版普通蒸汽 15° 也未做动画，
  保持静态）；
- 飞轮 spin/加速曲线、音效、热蒸汽等级、涡轮 20% 规则（chungus 本身是 100%）未移植；
- 巨型多方块渲染依赖 R6 能力，当前按 master 整机渲染验证。

## 4. 验证

```text
machine compileJava/processResources   BUILD SUCCESSFUL
audit_render/multiblock                FAIL=0
coverage                               58/135
smoke_a5_chungus                       PASS（1B steam → 10M spent + 1.7B FE）
smoke_client_render                    PASS（26 descriptors，chungus 预拆分 Body/Lever + Blades）
```
