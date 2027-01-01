# 分析/346 — core `api.hazard` 与第一批危害表（2026-11-12）

> 核能批次第 1 步（`分析/344` §5-2）。core 新增危害/防护契约，nuclear 侧落第一批
> 真实数据并接上 tick 与效果；服务器冒烟自检 7 项全过。

## 1. core：`org.ffp.hbm1201core.api.hazard`

| 类型 | 作用 |
|---|---|
| `HazardType` | 8 种旧类型：RADIATION / DIGAMMA / HOT / ASBESTOS / BLINDING / HYDROACTIVE / COAL / EXPLOSIVE；带 `id()`、`translationKey()`、`byId()` |
| `HazardEntry` | 一条危害：type + base amount + `HazardModifier` 列表；`level(stack, holder)` 现算；`scaled(mult)` 对应旧 `clone(mult)` |
| `HazardModifier` | `float modify(stack, holder, level)` 函数式接口 + `evalAll`；对应旧 `HazardModifier`（FuelRadiation / RBMKHot 等以后按此实现） |
| `HazardData` | 注册载荷：`add(type, amount)` / `add(entry)` / `override()` / `mutex(bits)`，完全对应旧 `HazardData` |
| `HazardProvider` | 物品自己提供条目（NBT 容器类）；在注册数据之后追加 |
| `HazardRegistry` | 注册表与查询：Item / Block / `TagKey<Item>` / 黑名单；`of(stack)`、`level(stack, type, holder)`；`applyToInventory/applyToHolder/applyToStack/applyToDrop` |
| `HazmatRegistry` | 护甲抗性：`register(item/tag, resistance)`、`resistance(entity)`、`attenuation = 10^-res`、`protectionPercent`、`NBT_CLADDING` 与旧槽位权重常量 |
| `HazardSink` | 效果出口，nuclear 安装；core 自身不产生任何效果 |

### 关键语义（对齐旧版）

- 解析顺序：**物品标签（按 tag id 排序，结果与注册顺序无关） → 物品数据 → `HazardProvider`**，
  对应旧版的 ore dict → item → stack。
- `override` 清空之前条目；`mutex` 位掩码命中则整条让位（旧版 `registerHazards` 用 `0b1`）。
- 旧 ore dict 键 → 1.20.1 **物品标签**；旧 dict 黑名单 → `blacklist(TagKey<Item>)`。
- 旧 `register(Object, HazardData)` 的多态注册 → Item/Block/TagKey 三个重载。

### 性能

`stack.is(tag)` 按物品解析，结果只取决于 Item，因此 `of()` 有 **按 Item 的解析缓存**
（`RESOLVED_CACHE`，注册/黑名单/clear 时失效）；把 per-stack 的修饰符求值留在 `level()`。
每秒一次的全背包遍历因此是 O(条目数) 而不是 O(标签数 × 槽位)。

## 2. nuclear：`common.hazard`

### `ModHazards.register()`（第一批数据）

1.1 值全部取自旧 `HazardRegistry` 常量与形状倍率（nugget 0.1 / ingot 1 / dust 3 /
dustTiny 0.3 / block 10 / gem 1 / plate 1 / ore 1）：

| 组 | 内容 |
|---|---|
| 爆炸物 | `minecraft:tnt` 4、`minecraft:gunpowder` 1 |
| 煤尘 | `forge:dusts/coal` 3、`coal_tiny` 0.3、`lignite` 同；`dusts/coltan_ore` ASBESTOS 3 |
| 遇水/高温 | sodium / lithium / strontium（HYDROACTIVE 1）、caesium（+HOT） |
| 锕系与活化产物 | uranium 0.35、u233 5、u235 1、u238 0.25、th232/thorium 0.1、plutonium 7.5、pu_mix 6.25、pu238 10+hot3、pu239 5、pu240 7.5、pu241 25、am241 8.5、am242 9.5、am_mix 9、neptunium 2.5、polonium 75+hot3、technetium 2.75、ra226 7.5、actinium 30、co60 30+hot1、sr90 15、pb209 10000、au198 500、schrabidium 15、schraranium 1.5、gh336 5、mud 1 |
| 燃料化合物 | uranium_fuel 0.5、thorium_fuel 1.75、plutonium_fuel 4.25、americium_fuel 4.75、neptunium_fuel 1.5、schrabidium_fuel 5.85、mox_fuel 2.5、hes/les 5.85 |
| 黑名单 | `forge:ores/uranium`、`forge:ores/thorium`（旧版铀/钍矿石不辐射） |

每种的形状集合：nuggets / ingots / dusts / storage_blocks / gems / plates / ores（不存在的标签
注册后无害）。

### `NuclearHazardSink`（效果）

| 类型 | 行为 |
|---|---|
| RADIATION | `RadiationSystem.pulse(level)` 到持有者脚下（**临时**：实体剂量随辐射扩展落地） |
| HOT | 不在水中/雨中时 `setSecondsOnFire(ceil(level))` |
| BLINDING | 玩家加 BLINDNESS `ceil(level)` tick |
| HYDROACTIVE | 遇水 → 引爆 + 清空堆叠 |
| EXPLOSIVE | 着火 → 引爆 + 清空堆叠；掉落物同理（着火/入水） |
| ASBESTOS / COAL / DIGAMMA | 旧版写入肺/石棉/digamma 计数，端口暂无该属性体系 → 明确 no-op（不映射成错误的原版伤害） |

### tick 接入

`ServerTickEvents`（每 20 tick，与辐射衰减同一轮）：玩家 `applyToInventory`（含护甲/副手）、
掉落物 `applyToDrop`。不给所有生物做装备遍历（每秒 × 标签查找，收益低）。

### 命令

- `/hbm hazard hand` — 打印手持物解析后的条目 + 实测等级 + 玩家抗性/百分比（需玩家）
- `/hbm hazard debug selftest` — 控制台可跑的表自检

## 3. 验证

| 项 | 结果 |
|---|---|
| core `publish --offline` | PASS |
| machine `compileJava --offline` | PASS |
| `dev_gate.sh` | PASS（tags 1077、render FAIL=0） |
| `smoke_hazard.sh` | **PASS 0 failures**：`[hazard] PASS checks=7`（ingot 0.35 / powder 1.05 / block 3.5 / nugget 0.035 / coal 3.0 / ore 黑名单 0 / TNT 4.0 / attenuation 0.1） |

## 4. 已知缺口 / 下一步

- 辐射仍走 **区块场**，实体自身剂量（旧 `HbmLivingProps.radiation` + `ContaminationUtil`）
  未实现 → `分析/344` P0-2。落地后 sink 的 RADIATION 分支改为对实体累加剂量并按
  `HazmatRegistry.attenuation` 减免，`/hbm hazard hand` 追加显示当前剂量。
- ASBESTOS/COAL/DIGAMMA 需要实体状态（肺、石棉、digamma），随 P0-2 一起做。
- 燃料棒/RBMK/RTG 的 `HazardModifier`（旧 `FuelRadiation` / `RBMKHot` / `RBMKRadiation` /
  `RTG`）在对应物品实现时补。
- 护甲抗性表暂无数据——resource 还没有可穿装备；做防化服时按旧 `HazmatRegistry.initDefault()`
  的系数 × 槽位权重注册。
