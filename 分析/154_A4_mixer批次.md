# 154 A4-2：工业混合机（machine_mixer）

- 日期：2026-10-26（验收 2026-10-27）
- 状态：**✅ 验收通过**（用户确认“一切正常”）
- 指令：**“很好下一步做什么”**（继续 A4）
- 范围：`machine_mixer`
- 关联：`分析/111` A4、`分析/152`（A4-1）、`分析/153`（R5-0 流体视觉）

## 0. 结果

- 混合机从骨架转为实现：Behavior + Menu/Screen + MixerRecipe + 39 条变体 JSON；
- 覆盖统计：**36/135（26.7%）**；
- 服务端实测：naphtha 5000 + aromatics 5000 → solvent；Coolant（水+niter）→ coolant；
  输入罐交换（aromatics/naphtha 对调）仍能绑定；
- 模型转 whole + descriptor：静态 Main + 转子连续旋转 + 液面按总 fill 缩放；
- GUI 按 port 贴图像素实测重排，机器面板下移 1/3 格；进度改为水平箭头；
- 2026-10-27 用户游戏内验收：“一切正常”。

## 1. 老版参数

| 项 | 值 |
|---|---|
| FE 缓冲 | 10,000 |
| 基础能耗 | 50 FE/t |
| 罐 | 输入1 16k、输入2 16k、输出 24k |
| 槽位 | 0 电池、1 固料、2 识别器、3/4 升级 |
| 升级 | SPEED(3) / POWER(3) / OVERDRIVE(6) |
| 配方 | 按输出流体分组，每组多个变体 |

- 能耗：`50 + speed*150`，再 `-25% * power`，最后 `*(over*3+1)`；
- 时间：`duration * (1 - speed/4) / (over+1)`，最小 1 tick；
- 输入罐类型由选中的配方决定；非空且类型不同时拒绝加工；
- 输出类型由识别器（槽 2）选择。

## 2. 配方

- RecipeType：`hbm1201machine:mixer`；
- 生成器：`hbm_work/gen/gen_mixer_recipes.mjs`；
- 已翻 **39 个变体**，覆盖：
  - 冷却液/冷冻凝胶/硝基燃料（nitan）
  - 裂化溶剂（naphtha 系列 + aromatics，4 变体）
  - 硫酸/硝酸/光气/芥子气
  - 生物燃料/润滑油（鱼油/葵花油/加热油）
  - 硝酸甘油、合成气、氧氢、柴油/煤油重整
  - 焦油/氧化铝等
- 变体选择：优先选与当前输入罐流体匹配的变体；玩家可用 GUI 按钮循环。

### 2.1 未翻 / 跳过

- `pellet_charged`（离子凝胶、超重元素）
- `fuel_additive`（含铅汽油/柴油/煤气）
- `powder_flux`（氯钙石混合）
- `pill_herbal`（信息素）
- `stone_resource` 铝土矿变体、cryolite chunk、chlorocalcite 系列、waste/lead 特殊配方
- 以上物品未移植，相关配方登记后续补。

## 3. 代码

### 3.1 Recipe

- `common/recipe/MixerRecipe.java`：输出流体/数量/时间 + 可选 input1/input2 流体 + 可选固料 Ingredient + solidCount；
- `ModRecipeTypes.MIXER` / `MIXER_SERIALIZER`。

### 3.2 Behavior

`MixerBehavior`：

- 三罐、识别器、固料、SPEED/POWER/OVERDRIVE；
- 变体自动匹配 + `cycleRecipe()`；
- `MachineRenderStateSource`：working/progress/duration/fill/fluidType/color；
- 三罐 `Tanks` handler：输入可填、输出可抽；
- 侧配置 `FluidSideMode`。

### 3.3 Menu / Screen

- `MixerMenu`：电池 (12,72)、固料 (52,72)、识别器 (126,72)、升级 (148,18/36)；
- `clickMenuButton(0)` 循环配方；
- `MixerScreen`：三罐、能量、进度、配方按钮；
- 贴图 `processing/gui_mixer.png`。

### 3.4 渲染

- block model 转 `mode: whole`，part 模型置为不可见；
- descriptor：static `Main`；`Mixer` continuous Y（speed 3.333333 ≈ 20°/tick）；
  `Fluid` FLUID 模式，pivot y=1，按三罐总 fill 缩放，输出流体色；
- Item 模型改用 static Main。

## 4. 验证

- machine compile/processResources：BUILD SUCCESSFUL；
- `audit_render` FAIL=0（descriptors=15）；
- `audit_multiblock` FAIL=0；
- `audit_machine_coverage`：36/135；
- 服务端 `smoke_a4_mixer.sh` PASS：
  - recipes parsed；39 变体加载；
  - `renderstate working=true progress=11/50`；
  - 输出槽/罐：`hbm1201resource:solvent`；
- 客户端视觉未自动拉起（避免打扰），需游戏内验收。

## 5. 游戏内验收

1. 放置混合机，打开 GUI；三罐/能量/进度/配方按钮位置；
2. 识别器槽放识别器，选 `solvent`（空输出罐时）；
3. 输入罐灌入 naphtha 与 aromatics（管道/罐），电池槽放满电电池；
4. 等待：转子旋转，输出罐出现溶剂，输入减少；
5. 点配方按钮：多个变体时切换；当前输入匹配的变体会被选中；
6. 放 SPEED/POWER/OVERDRIVE 升级，确认时间/能耗变化；
7. 错误输入/满输出/无电时不加工；
8. 四朝向模型/端口/液面/转子。

## 5.1 用户反馈修正（首次验收）

反馈：
1. UI 有些错位；
2. 配方没有开始合成；
3. XZ 平面上多了一圈透明的结构方块。

处理：

- **透明结构圈 + 3×3 占地**：根因是 `SliceManifests` 里 mixer 仍按 3×3 的 19 格放置部件，
  master 虽已 whole 渲染但部件仍占位/渲染。已改为 **1×1×3 竖直列**（3 格），
  并让 `SlicedMachinePartBlock` 对 `WHOLE_RENDERED = {machine_liquefactor, machine_mixer}`
  返回 `RenderShape.INVISIBLE`；部件只保留碰撞/端口。**需重启客户端**。
- **液体白色**：mixer 的 `Fluid` 组之前用白贴图 + 流体色；Coolant/Solvent 颜色本身接近白色，
  看起来像实心白块。已改为 `minecraft:block/water_still` 液体贴图，并用
  `gen_mixer_fluid_uvs.mjs` 重新投影 Fluid 组 UV；颜色仍由输出流体 tint。
- **UI 错位（真正根因）**：port 的 `gui_mixer.png` **不是**老 ContainerMixer 那套坐标：
  实测面板（像素扫描）：
  - 能量/电池 x=23；输入罐 x=43/52；输出罐 x=117；升级孔 x=139,y=26/44；
  - 进度 x=62,y=31；配方按钮 x=62,y=22；玩家背包仍是 8/122/180。
  旧代码用的 12/52/61/126/148 全部偏右，导致罐体和 slot 覆盖错位；
  已按贴图实测坐标重排 `MixerMenu` 与 `MixerScreen`，并把机器面板整体**下移约
  1/3 格（5 px）**：电池/固料/识别器 23/43/117, **77**；能量/输入罐/输出罐
  y=**23**；升级 137,24/42；进度 62,31；配方按钮 62,22。
- **配方检查**：服务端实测三条全部 PASS：
  - Solvent（naphtha + aromatics）→ solvent 3000；
  - Coolant（水 1800 + niter 固料）→ coolant 2000；
  - **输入罐交换**（aromatics 在 input1、naphtha 在 input2）→ solvent 3000。
  之前不启动是 slot 坐标错位导致物品没进槽。
- **液体槽位不再严格**：`MixerBehavior` 用 `pick/bind` 为每个配方输入自动找罐
  （优先已有该流体的罐，其次空罐），两种液体放在任一输入罐都能绑定；服务端
  swapped 测试已通过。输出流体仍由识别器选择（这是输出类型，不是输入槽位）。
- **进度贴图**：machine panel 整体下移 1/3 格后，进度条 y 从 31 调到 **36**；
  配方按钮 y=22。
  - 进度条从竖直 `drawSheetGauge` 改为老版**水平箭头**（三台机器一起修）；
  - 标题去掉 +20 偏移，回到居中。
- **配方不启动**的另一半原因：识别器/固料槽在旧坐标下与贴图错位，物品可能没进槽；
  坐标修正后应正常。
- **旧 3×3 存档迁移**：`ManualSliceManifests` 记录 mixer 旧 19 格中的 16 个环格为 obsolete，
  master 加载时删除旧部件；建议仍拆掉旧机器重新放一次。
- **配方不启动**：识别器**必须先在空气中右键循环**到 Coolant/Solvent，再放入槽 2；
  新鲜识别器是“未设置”状态。其次检查输入罐/固料/电池；`/hbm renderstate` 若
  `duration=1` 说明没找到配方。

## 5.2 有机溶剂（solvent）配方编号

`MixerRecipe.findAll` 已按 recipe id 排序，GUI 的 `Recipe N / M` 固定为：

| N | 输入1 | 输入2 | 输出 |
|---:|---|---|---|
| 1 | naphtha 500 mB | aromatics 500 mB | solvent 1000 mB |
| 2 | naphtha_coker 500 mB | aromatics 500 mB | solvent 1000 mB |
| 3 | naphtha_crack 500 mB | aromatics 500 mB | solvent 1000 mB |
| 4 | naphtha_ds 500 mB | aromatics 500 mB | solvent 1000 mB |

- 识别器选 **Solvent**；
- 有 naphtha 就选 **1**（最常见）；其余按输入罐实际流体选 2/3/4；
- 行为本身也做“输入匹配优先”，所以只要输入罐是 naphtha+aromatics，即使配方按钮停在别的编号，也会自动选 1。

## 6. 已知遗留

1. 固料相关缺失配方见 §2.1；
2. 配方循环采用“匹配优先”，玩家切到输入不匹配的变体时会自动回到匹配项；如需严格按索引，可改成只按索引；
3. 转子/液面为 BER，玻璃无（老 mixer 无玻璃组）；
4. ~~客户端启动/视觉需重启验证~~ → 2026-10-27 用户验收“一切正常”。
