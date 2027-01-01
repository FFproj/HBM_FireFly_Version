# CMD-2026-11-12-378 爆炸扩展：`ExplosionSpec` + 钩子

- 日期：2026-11-12
- 状态：✅ 完成；core publish / compile / dev_gate / smoke_hazard（含 explosion 3 项）PASS
- 关联：`分析/349`、`分析/344` §P0-3

## 指令

> 行，继续 —— 核能第 4 步：爆炸扩展

## 改动

### core `api.explosion`

- 新增 `ExplosionType`、`ExplosionSpec`（+ Builder，按类型给默认值并钳制）、
  `IExplosionResistant`、`IFalloutReceiver`、`IExplosionCallback`。
- `ExplosionEngine.Engine` 增加 `detonate(level, pos, spec)`；`explode(power, radiation)` 变为
  接口默认方法（STANDARD spec）；新增 `addCallback/callbacks`。

### nuclear

- `ExplosionEngineImpl` 重写为 spec 驱动：原版冲击波 → 额外实体伤害
  (`entityDamage×20×(1−d/r)²`) → 落灰（支持 `IFalloutReceiver` 接管）→ 音效 → 回调。
- `NuclearBombBlock` 改用 `ExplosionType.NUKE`（radius 15 / radiation 1000）。
- `ExplosionCommandEvents`：`/hbm explosion debug test`（默认值 + 弹坑 + 落灰三项断言）。

### 脚本

- `hbm_work/gen/smoke_hazard.sh` 增加 explosion 自检断言。

## 验证

- core `publish --offline` PASS
- machine `compileJava --offline` PASS
- `dev_gate.sh` PASS
- `smoke_hazard.sh` → `[hazard] 7`、`[radiation] 12`、`[explosion] 3 fallout=100.0`，
  `smoke_hazard: PASS (0 failures)`

## 备注

- 弹坑目前直接用原版 `explode`，`rayStrength` 尚未参与形状；测试块因此用泥土
  （石头抗性 6 > power 4，会随机存活）。
- 下一步建议：第一台反应堆（Zirnox 或 PWR）。
