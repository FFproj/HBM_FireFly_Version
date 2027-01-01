# 分析/310 — soyuz 结构核心 + launcher 空壳（2026-11-09）

> 对应 `分析/307` §3、`分析/309`。前置：装饰方块 `91d85462`。**覆盖 125 → 127/129。**

## 1. struct_soyuz_core

- `StructSoyuzCoreBehavior`：每 20 tick 校验一次发射台结构（几何**逐字转录** 1.0.27
  `TileEntitySoyuzStruct`）：
  - 13×2×13 `struct_launcher` 平台（y+3..4）+ 前后补块（x -1..1 z -8..-7、x -2..2 z 7..9）；
  - y+51 的 5×5 组件平台、y+38 的 3×3 组件平台；
  - 六个混凝土腿区（`concrete`/`concrete_smooth`）；
  - 5..50 层的 3×3 `struct_scaffold` 塔 + (0,5..37,-7) 单列。
- 校验通过：清除脚手架/部分结构 → 自身变空气 → 在 `(x,y+4,z)` 放置
  `soyuz_launcher[facing=east]`。
- 测试入口：`/hbm machine buildsoyuz <pos>`（dev-only）按同一几何搭出完整结构并放置核心。

## 2. soyuz_launcher 空壳

| 项 | 内容 |
|---|---|
| 槽位 | 27（GUI 映射 0..8：62/116 × 18/36 + 8/26/44 × 90/108） |
| 流体 | 煤油/液氧各 128,000 mB，INPUT，`FluidHandlers.of` 合并 |
| 能量 | `MachineDef` 改为 CONSUMER，1M FE 缓冲/接收 |
| GUI | 176×222（`gui_soyuz.png` 已有）；罐 (8,36)/(26,36) 16×52，能量 (49,72) 6×34 |
| 保存 | `inventory` + `kerosene`/`oxygen` 罐 NBT |
| 未做 | 火箭装填/倒计时/发射/载荷/卫星模式、`EntitySoyuz`、`SoyuzPronter` 渲染、多块代理 |

- launcher 方块仍是单块（旧 `BlockDummyable` 多块 + y+4 核心；本实现由结构核心直接放在 y+4）。
- 结构核心放置的 launcher 无掉落（旧 `getItemDropped` 返回 null）；当前骨架的 loot 表仍会掉落，
  后续做 launcher 方块本体时一并处理。

## 3. 验证

| 项 | 结果 |
|---|---|
| `compileJava processResources` | BUILD SUCCESSFUL |
| `smoke_soyuz_core.sh` | **5/5 PASS**：建造 / launcher y+4 / 核心消耗 / 塔架清除 / 27 槽+煤油罐 |
| `dev_gate.sh` | **PASS**（重生成 coverage + render_policy 后） |
| `smoke_client_render.sh` | **PASS**（62 descriptors） |
| 覆盖 | **127/129** |

日志：`hbm_work/logs/n0/soyuzcore-*.log`、`client-render-20261109-192528.log`。

## 4. 剩余

- `soyuz_capsule`（19 槽/176×168，OBJ 已有）→ 128/129。
- `machine_conveyor_press`（需要传送带子系统）。
- launcher 的火箭/载荷/倒计时/渲染；结构核心的实际建造手感（游戏内）。
- 旧 launcher 的多块代理/掉落规则/`fillSpace` 塔架部件。
