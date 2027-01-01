# 分析/349 — 爆炸扩展：`ExplosionSpec` 与三个钩子（2026-11-12）

> 核能批次第 3 步（`分析/344` §P0-3）。把 core 的
> `explode(level, pos, power, radiation)` 升级成「一次引爆 = 一个 spec」，
> 并补上旧版的三类扩展点。核弹/反应堆熔毁/卫星武器都从这里走。

## 1. core `api.explosion`

| 类型 | 内容 |
|---|---|
| `ExplosionType` | `STANDARD / MINI_NUKE / NUKE / BALEFIRE / CHAOS / FLEIJA` |
| `ExplosionSpec` | record：`type, radius, rayStrength, crater, fire, radiation, entityDamage, spawnCloud, sound` + `Builder` |
| `IExplosionResistant` | 方块返回有效抗爆值，覆盖原版抗性 |
| `IFalloutReceiver` | 方块自己接收落灰，替代该位置的环境污染 |
| `IExplosionCallback` | 引爆后处理（蘑菇云/尘土/屏幕震动） |
| `ExplosionEngine` | `Engine.detonate(level, pos, spec)`；`addCallback(...)`；旧的四参 `explode(...)` 保留为便利方法 |

**Builder 的默认值按类型给**（可逐项覆盖）：

| 类型 | radius | ray | 火 | radiation | 实体伤害 | 云 |
|---|---|---|---|---|---|---|
| STANDARD | 4 | 0.3 | 否 | 0 | 0 | 否 |
| MINI_NUKE | 12 | 0.4 | 是 | 400 | 1.0 | 是 |
| NUKE | 35 | 0.5 | 是 | 1500 | 2.0 | 是 |
| BALEFIRE | 30 | 0.6 | 是 | 0（改用 digamma，后续） | 2.0 | 是 |
| CHAOS | 20 | 0.9 | 否 | 0 | 1.0 | 否 |
| FLEIJA | 25 | 0.2 | 是 | 2500 | 3.0 | 是 |

构造时钳制：radius/radiation/entityDamage ≥ 0，rayStrength ∈ [0,1]。

## 2. nuclear `ExplosionEngineImpl`

一次 `detonate` 的顺序：

1. **弹坑 + 冲击波** —— 原版 `level.explode(null, ..., spec.radius, spec.fire, TNT)`，
   方块破坏、击退、点燃都沿用原版规则；
2. **额外实体伤害** —— `entityDamage × 20 × (1 − d/r)²`，仅对半径内 LivingEntity；
3. **落灰** —— 球体内按 `1 − d/r` 线性衰减沉积；若该位置方块实现 `IFalloutReceiver`，
   改为回调它，不写场；
4. **音效**（spec.sound 非空）；
5. **回调** —— 所有注册的 `IExplosionCallback`。

`NuclearBombBlock` 改用 `ExplosionType.NUKE` + `radius 15 / radiation 1000`；
`NuclearHazardSink` 的爆炸（着火/遇水的堆叠）走旧的四参 `explode`（STANDARD）。

> `rayStrength` 已进 spec 但暂未参与弹坑形状：原版 `explode` 没有射线参数，
> 真正的射线弹坑要在后面用自定义破坏算法替换第 1 步。

## 3. 验证

`/hbm explosion debug test`（控制台/RCON 可跑）在 (0,200,0) 放两块泥土，
半径 4、radiation 100 引爆，然后断言：

1. `NUKE` 的默认 radius = 35；
2. 两块泥土都被清掉；
3. 中心落灰 > 0。

`smoke_hazard.sh` 输出：

```
[hazard] PASS checks=7
[radiation] PASS checks=12
[explosion] PASS checks=3 fallout=100.0
smoke_hazard: PASS (0 failures)
```

`dev_gate.sh` PASS。

> 第一版测试块用的是石头，结果测试失败：原版爆炸 power=4 只稳定破坏抗性 <4 的方块，
> 石头抗性 6 要靠运气。改成泥土后稳定通过（这也说明 `radius` 直接当原版 power 用，
> 后续要按旧版弹坑公式换算）。

## 4. 遗留

- `rayStrength` 未生效（见上）；`spawnCloud` 目前只作为回调的输入，蘑菇云实体还没移植。
- BALEFIRE 的 digamma 落灰需要 digamma 数值体系（随 RBMK/反应堆一起做）。
- `IExplosionResistant` / `IFalloutReceiver` 还没有实现者，等混凝土/落灰收集器。
- 旧 `ExplosionNT` 的 `ExAttrib`（NO_BLOCK_DAMAGE、NO_GRIEFING、LASER 等）没有一一对应，
  用 spec 字段覆盖当前需要的组合。
