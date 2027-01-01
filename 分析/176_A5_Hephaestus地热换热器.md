# 176 A5 Hephaestus 地热换热器

- 日期：2026-10-27
- 状态：◐ 实现完成；静态门禁 PASS；服务端冒烟验证中；待游戏内验收
- 关联：`分析/168`、`分析/169`、`CMD-2026-10-27-129`

## 0. 结果

| 机器 | 类型 | 结果 |
|---|---|---|
| `machine_hephaestus` | 地热→热油，12 高多方块，无 GUI | 油 24k / 热油 24k，8 端口 |

覆盖率：**58/135 → 59/135**。

## 1. 老版参数

- `TileEntityMachineHephaestus`：
  - input OIL 24,000 / output HOTOIL 24,000；
  - 每 tick 扫描 15×15 的一层（`height = worldTime % 10`，共 10 层，向下 10 格）；
  - 热源：lava 5、volcanic_lava_block 150、ore_volcano 300（裂隙 ×3）；
  - `heatFluid`：OIL 的 Heatable 第一步 `addStep(10, 1, HOTOIL, 1)` →
    1 mB OIL + 10 heat → 1 mB HOTOIL；
  - 端口 8 个：y=0 与 y=11 的四个水平面；无 GUI；
  - 渲染：Main 静态、Rotor 绕 Y 旋转（老版渲染 3 份，每份 120°）、Core UV 滚动（熔岩/圆石切换）。

## 2. 本 port

- `HephaestusBehavior`：双罐、10 层滚动热量、油→热油；状态面板；
- 只实现 OIL→HOTOIL 链（port 尚无通用 `FT_Heatable` 数据；见“已知差异”）；
- 8 端口沿用既有 `MachinePorts`/方向表；
- 渲染：master whole + descriptor `HYBRID`（Main/Core 静态、Rotor Y 连续 speed 0.5）；
  pre-split 资产；part 改 particle stub，加入 `WHOLE_RENDERED`；
- Core 的熔岩/圆石贴图切换与 UV 滚动未做。

## 3. 已知差异

- 其他 Heatable 流体（OIL_DS/CRACKOIL/COOLANT/BLOOD…）未支持：需要先补流体热 trait 数据
  （`HeatingStep` 表）；
- ore_volcano/volcanic_lava_block 未注册，当前只有 vanilla lava 产热；
- 三叶转子只渲染一份；Core 岩浆发光/UV 动画、音效、粒子未做；
- 裂隙 ×3 规则未接（依赖火山矿物生成）。

## 4. 验证

```text
machine compileJava/processResources   BUILD SUCCESSFUL
audit_render/multiblock                FAIL=0
coverage                               59/135
smoke_a5_hephaestus                    PASS（oil 24k → hot oil 13,664，working=true）
smoke_client_render                    PASS（27 descriptors，hephaestus Rotor 预拆分）
```
