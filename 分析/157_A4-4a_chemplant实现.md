# 157 A4-4a：化工装置（machine_chemical_plant）实现

- 日期：2026-10-27
- 状态：**实现完成，静态/服务端/客户端资源冒烟通过，待游戏内验收**
- 关联：`分析/111` A4、`分析/154`（A4-2）、`分析/156`（A4-3）
- 指令：**“继续A4”**

## 0. 结果

| 项 | 内容 |
|---|---|
| 机器 | `machine_chemical_plant`，3×3×3 多方块，CONSUMER 1M FE |
| 配方 | 数据驱动 `hbm1201machine:chemical_plant`，**29 条**已移植 |
| 槽位 | 电池、蓝图（预留）、2 升级、3 固料输入、3 固料输出 |
| 罐 | 3 输入 + 3 输出，各 24,000 mB |
| GUI | `gui_chemplant.png` 176×256（上游恢复），三对罐、能量、进度、配方切换按钮 |
| 渲染 | HYBRID：Base/Frame 静态；Slider 往复、Spinner 连续旋转、Fluid 着色液面 |
| 覆盖 | **39/135（28.9%）** |

A4-4 正式拆为 **4a 化工装置**（本批）与 **4b 化工厂**（4 模块、12+12 罐，下一批）。

## 1. 老版参数（已核对）

- `TileEntityMachineChemicalPlant`：22 槽，3 输入罐/3 输出罐各 24,000 mB；
- 1 个 `ModuleMachineChemplant`：3 固料输入、3 固料输出、3 液输入、3 液输出；
- 升级 SPEED/POWER/OVERDRIVE 各 3 级：
  - `speed = 1 + SPEED/3 + OVERDRIVE`
  - `power = 1 - POWER*0.25 + SPEED + OVERDRIVE*10/3`
- 每 tick 消耗 `recipe.power * power`；进度按 `speed/duration` 累加；
- 端口 `TilePortShapes.assembler`：8 个环形端口（已有端口表/方向）；
- 渲染组：`Base`、`Frame`、`Slider`、`Spinner`、`Fluid`。

## 2. 实现

### 2.1 配方

| 文件 | 内容 |
|---|---|
| `ChemicalPlantRecipe.java` | 最多 3 固料输入/3 液输入/3 固料输出/3 液输出 + duration/power |
| `ModRecipeTypes` | `chemical_plant` 类型 + serializer |
| `gen_chemplant_recipes.mjs` | 生成 29 条 JSON 到 `data/hbm1201machine/recipes/chemical_plant/` |

JSON 结构：

```json
{
  "type": "hbm1201machine:chemical_plant",
  "duration": 20,
  "power": 400,
  "item_inputs": [{"items": ["minecraft:coal", "minecraft:charcoal"], "count": 1}],
  "fluid_inputs": [{"fluid": "minecraft:water", "amount": 8000}],
  "item_outputs": [],
  "fluid_outputs": [{"fluid": "hbm1201resource:hydrogen", "amount": 500}]
}
```

- 固料输入用 `items` 数组模拟旧 OreDict 多候选（煤/木炭、三种焦炭）；
- 水/岩浆统一用 `minecraft:water` / `minecraft:lava`（与 mixer/锅炉一致）。

**已移植 29 条**：氢（煤/焦炭）、氧、氙、氙+氧、CO₂、乙醇、生物燃料、
回收油、汽油、煤焦油/重油润滑、圆石/石头/黑曜石、骨料、液态混凝土、
电木、硬塑料、凯夫拉、过氧化氢、Birkeland 硝酸、钶钽清洗/结晶、凝固汽油、
DHC、末影珍珠、油/润滑电极。

**暂未移植**（依赖未移植物品/方块）：硫粉、硝石粉、萤石粉、镉粉、铋粒、
生物质/固体燃料、电池包、通用零件、混凝土/沥青/钢装饰块、
UF6/PuF6/SAS3/焦油/爆炸物等约 48 条。后续物品批次补齐后按同一 JSON 格式追加。

### 2.2 行为

`ChemicalPlantBehavior`：

- 22 槽（与老版索引一致；10–21 液罐槽暂未接线）；
- 6 罐、按配方自动定型：空罐设为配方流体，非空且异种则拒绝绑定；
- **输入位置无关**（CMD-121）：任意输入槽可放任意配方原料，任意输入罐可放任意配方流体；
  使用 `ChemplantInputMatcher` 做集合匹配，每个配方输入占一个不同槽/罐；输出仍固定顺序；
- 自动选配方：严格匹配已用输入，未用输入槽/罐必须为空；
- 自动选中的配方在输入变化时自动让位；GUI 手动切换后保持；
- 进度/能量/升级按老公式；电池槽放电；
- `fluidHandler` 6 罐：填充走输入罐，抽取走输出罐；
- 流体网络注册只使用配方可能用到的 44 种流体（不是全量 source fluid），避免 8 个端口 ×
  全部流体产生大量空节点；新增配方流体时需同步 `plantFluids()` 列表；
- 状态面板不需要（有 GUI）；渲染状态：working/progress/duration/fill/fluidColor。

### 2.3 GUI

- `ChemicalPlantMenu`：电池 (152,81)、蓝图 (35,126)、升级 (152,108/126)、
  输入槽 (8/26/44,99)、输出槽 (80/98/116,99)、玩家背包 (8,174)；
- `ChemicalPlantScreen`：三对罐、能量条 (152,18,16×61)、进度 (62,126,70×16)、
  配方按钮 (7,125,12×12)；
- 液罐槽（10–21）在贴图上有槽位，但本轮未接线；悬停提示改用管道/端口。

### 2.4 渲染

- 新增 descriptor `machine_chemical_plant.json`（HYBRID）：
  - static `Base`、`Frame`；
  - `Slider`：oscillate X，distance 0.375，speed 0.125；
  - `Spinner`：continuous Y，speed 2.5（≈15°/tick）；
  - `Fluid`：fluid 模式，`visible_if=fill`（纯固料配方不显示液面），按配方输出流体取色；
- 预拆分：`static/machine_chemical_plant.obj` + `animated/.../{slider,spinner,fluid}.obj`；
- block model 加 `machine`/`namespace`，`mode: whole`；壳格加入 `WHOLE_RENDERED`；
- item 模型暂用完整 OBJ（静态展示）。

## 3. 验证

### 3.1 静态门禁

| 检查 | 结果 |
|---|---|
| `audit_render.mjs` | `FAIL=0`，descriptors=17 |
| `audit_multiblock.mjs` | `FAIL=0`，directions=50 |
| `audit_machine_coverage.mjs` | implemented=39 / 135（28.9%） |
| `gen_render_policy.mjs` | 已重新生成 `122` |

### 3.2 服务端冒烟（`smoke_a4_chemplant.sh`）

| 场景 | 结果 |
|---|---|
| 煤 + 水 → 氢（固料+液输入、FE、升级加速） | PASS |
| 空气 → 氧（纯液输入） | PASS |
| 二甲苯 + 光气 → 硬塑料（2 液输入、固料输出） | PASS |
| 钶钽清洗（2 固料 + 2 液输入 → 3 固料 + 1 液输出） | PASS |
| 无 `Exception ticking` / recipe 解析错误 | PASS |

日志：`hbm_work/logs/n0/a4-chemplant-20261027-110743.log`

### 3.3 客户端资源冒烟

`smoke_client_render.sh` PASS：16 个 machine descriptor 加载，无 descriptor/模型烘焙错误。

## 4. 游戏内验收清单（待用户）

| # | 检查 | 期望 |
|---|---|---|
| 1 | 放置 3×3×3 化工装置 | 自动成形，壳格不重复渲染 |
| 2 | 打开 GUI | 176×256 面板、槽位/罐/能量/进度位置正确 |
| 3 | 三输入罐/三输出罐灌液 | 罐位与配方流体绑定，异种液体不混 |
| 4 | 煤 + 水 | 产出氢；CO₂/氧等纯液配方可独立工作 |
| 5 | 多固料/多液输入（钶钽清洗、凯夫拉） | 三个输入槽/三个罐可同时工作 |
| 6 | 多固料输出 | 三个输出槽正确分配 |
| 7 | 配方按钮 | 点击循环配方；输入匹配时自动绑定 |
| 8 | 升级 SPEED/POWER/OVERDRIVE | 速度/能耗变化符合公式 |
| 9 | 动画 | Slider 前后往复、Spinner 旋转、Fluid 有色液面 |
| 10 | 断电/能量不足 | 停止，进度归零 |
| 11 | 存档/读档 | 罐/槽/进度/配方保持 |
| 12 | 8 个端口 | 四向/四角方向正确，四朝向旋转正确 |

## 5. 风险 / 遗留

- **液罐槽（10–21）未接线**：目前只能通过管道/端口进液；后续可补容器槽；
- 蓝图池/配方研究未移植：用确定性配方表 + GUI 循环替代；
- `Fluid` 组使用机器贴图着色，未恢复 `chemical_plant_fluid.png`；视觉近似，待验收后决定是否补贴图；
- Spinner pivot 采用与 mixer 相同的 `(0.5,0,0.5)`，需游戏内确认是否偏心；
- 48 条配方依赖未移植物品，登记在 `分析/111` A 阶段后续物品批次。

## 6. 下一步

1. 用户游戏内验收本批次；
2. **A4-4b `machine_chemical_factory`**：4 个模块、12+12 罐、水/低压蒸汽冷却、8+ 端口；
3. 之后继续 A5 或补齐配方依赖物品。
