# 社区版 NTM 可借鉴清单（结合我方开发进程）

> 日期：2026-11-27
> 关联：`分析/682_社区版NTM调研_20261127.md`、`CMD-2026-11-27-732`、`分析/606`、`分析/605`、`分析/122`、`docs/STATIC_MACHINE_LOADER.md`
> 范围：只写"能落到我方路线图上的东西"，不重复 `682` 的调研事实；引用对方实现时给出的路径以 `hbm_work/tmp/comunity/repos/` 为准。

---

## 0. 一句话结论

社区版值得借的**不是**它的三件重工程（Stonecutter 多版本、Gem 声明式模型、Flywheel 实例化），
而是 **三个小机制 + 一条纪律**：

| 借鉴项 | 一句话 | 价值 |
|---|---|---|
| **静态网格**（StaticMeshes 1.20.1 分支） | 不变几何烘进 `VertexBuffer`，配自建 `ShaderInstance` 把颜色/光照/overlay 变成 uniform | ★★★ |
| **烘焙资格判定**（两遍 Capture 比对） | "这个组能不能静态化"由机器判定，而不是靠人看 | ★★★ |
| **包围盒剔除 + reach 学习** | 用实际画出来的部件盒做视锥测试，被剔后定期放行重测 | ★★★ |
| **纪律：快路径必须带开关 / 计数 / 失败即回退** | 所有新增渲染路径都能 A/B、能观测、能整局降级 | ★★★ |

他们为了"一份源码跑 6 个 MC 版本"付出的抽象税（Stonecutter 替换、CompatBER facade、Gem、Flywheel），
对我们是**负收益**——我们只有 1.20.1，而且已经有职责高度重叠的 `MachineRenderSpec` + `static_machine` 管线。

---

## 1. 双方坐标系

| 维度 | 我方 | 社区版（NTM-Continuum） |
|---|---|---|
| 目标 | 单版本 **1.20.1 / Forge 47.3.10**，把 1.7.10 的 149 台机器与全部内容**保真**搬过来 | 一份源码同时出 **6 个 MC 版本 × 2 个加载器** |
| 构建 | ForgeGradle 6，`--offline`，Java 17 | Stonecutter 12 节点，源码真相是 **26.1-neoforge**，旧版由规则生成 |
| 渲染抽象 | `MachineRenderSpec`（代码描述符）+ `static_machine` loader（`whole`/`slice`/`auto`）+ `MachineBerRenderer` + 15 个内置 controller | `Gem.Model` 声明树 + `GemBER` + 可选 `GemRender`/Flywheel 实例化 |
| 静态几何 | **区块烘焙**（129 台机器的模型已迁移到 `static_machine`；柱体另有 `TOP_MODEL` 裁剪） | 区块烘焙（Disguises，仅 1.7 世界渲染方块）+ 实例化（RBMK/机器） |
| 规模 | machine 1,099 java / core 333 java；149 台机器；30 个 `*Renderer.java` | hbm 5,039 java / 5,925 class；373 方块实体；约 250 个 BER |
| 验证 | `dev_gate.sh` 15 步静态审计 + 200 多个 `smoke_*.sh` + `smoke_hazard`（checks=237）+ 截图 harness | 300 个 gametest + 465 个 harness scenario + 12 节点矩阵 + 截图采集 |
| 进展 | 接口重构 129/129；149/149 机器实现；渲染策略表已生成（STATIC=69 / HYBRID=50 / VANILLA_CUBE=28 / BER=2） | 1.0.6 发布，RBMK/机器/武器/导弹/世界生成基本齐备 |

**本质差异**：他们解决的是"多版本"，我们解决的是"149 台机器的保真与可审计"。
所以凡是"为了抹平版本差异"而存在的设计（Stonecutter 替换、CompatBER、Gem 的双后端），我们都不需要；
凡是"为了把静态几何从 CPU 每帧提交里拿掉"而存在的设计（StaticMeshes、reach 剔除、资格判定），我们都**直接受益**。

---

## 2. 可借鉴项（按性价比排序）

### 2.1 ★★★ 静态网格：把"不变几何"从每帧提交里拿掉

**他们怎么做**（`Golem-Core-main/src/main/java/dev/golem/core/render/StaticMeshes.java`，1.20.1 分支 607-745 行）

1. 顶点格式缩到 `Position + UV0 + Normal`（32 B/顶点），自定义一个 `VertexFormatElement(0, FLOAT, GENERIC, 3)` 当 Normal；
2. 用私有 `BufferBuilder` 按该格式写入，`VertexBuffer.bind() → upload(builder.end()) → unbind()`；
3. 自建 `ShaderInstance`（`static_mesh_legacy120`），fragment 直接复用原版 `rendertype_entity_cutout`；
4. 绘制：`RenderType.setupRenderState()` → 设 `MeshPose/MeshNormal/MeshColor/MeshLight/MeshOverlay/MeshNormalize` →
   `buffer.bind()` → `drawWithShader(RenderSystem.getModelViewMatrix(), getProjectionMatrix(), program)` →
   `unbind()` → `finally clearRenderState()`；
5. 顶点着色器里复刻 CPU 的 pose 变换、法线矩阵、`clamp(-1,1)*127 → trunc → /127` 量化。

**我们现状**

- RBMK 控制台：5,148 面 → **20,592 顶点/台/帧**、724 KiB/帧、41,184 个短命 `Vector4f/Vector3f`；
- `MachineBerRenderer`：逐 `BakedQuad` `putBulkData`，每帧新建 `ArrayList`/`RandomSource`；
- `static_machine` 只管**区块烘焙**，管不到 BER 里画的东西。

**怎么改（照思路自写，不复制代码）**

| 步骤 | 落点 | 说明 |
|---|---|---|
| 1 | 新增 `client/render/RbmkStaticMesh.java` | 持 `VertexBuffer(Usage.STATIC)`；upload/draw 严格按上面 4 步（**两次 bind 都不能漏**） |
| 2 | 新增 `client/render/RbmkStaticMeshes.java` | 32 B 顶点格式；按 `(model, facing, texture)` 缓存；`active() = 配置开 && !failed && !iris/oculus` |
| 3 | 新增 `resources/assets/hbm1201machine/shaders/core/rbmk_static_mesh.{json,vsh}` | fragment 复用 `rendertype_entity_cutout_no_cull`；uniform 6 个自定义量 |
| 4 | `ClientSetupEvents` | `RegisterShadersEvent` 建 `ShaderInstance`；`RegisterClientReloadListenersEvent` 释放并按需重建 |
| 5 | 客户端 tick 预烘焙 | **绝不在 render 首帧建网格**（`CMD-729` 的教训：会打断进行中的 `MultiBufferSource`） |
| 6 | `RbmkColumnRenderer.renderConsoleModel` | body 分支先试静态网格，返回 false 再走现状；grid/screens 不动 |

**为什么价值高**：这不是一个控制台的局部优化，而是给 core 补上"静态组零 CPU 提交"的能力。
`分析/122` 里 STATIC=69 台、HYBRID=50 台的 `staticGroups` 现在只能靠区块烘焙；一旦进 BER（例如跨格、需要动态光），
就退回逐顶点。静态网格正好补这个空档。

**验收**：config 开/关两张截图 SHA-256 相同（控制台姿态只有 0.5 平移 + 90° 旋转，float 精确）；
`glGetError()==0`；F3 与 F3+L 对比 blockentities 段。
**风险**：网格必须烘在**模型空间**、传 `pose.last().pose()`（728/729 就是错在这里）；光影包下必须回退。

---

### 2.2 ★★★ 烘焙资格判定：把"能不能静态化"交给机器

**他们怎么做**（`StaticMeshes.bake` 193-204 行、`Capture` 207-330 行）

用 identity pose 把几何**画两遍**，两遍用不同的 `light/overlay/tint`：

```java
A: light=0x00A50070, overlay=0x00070003, tint=-1
B: light=0x00300010, overlay=0x000A0005, tint=0x80C04020
```

`Capture` 顶点消费者逐顶点校验：收到的 color/light/overlay 必须**恰好等于**传入值、7 个属性齐全、顶点数 4 的倍数。
两遍输出完全一致 → 说明这些量是"纯直通"，几何不依赖它们 → 才允许上传；否则进 `REJECTED`，整局不再尝试。

**我们现状**：`MachineRenderSpec` 已经有 `staticGroups` / `animatedGroups`，但"某个组真的静态吗"目前靠人读代码判断
（`分析/122` 里还有 "2 anim groups need review" 这类待复核项）。

**借法**：写一个**开发期校验器**（客户端命令 `/machineaudit` 或 gametest），对每个 descriptor 的 `staticGroups` 做同样的两遍比对，
输出"可静态 / 不可静态（原因）"报告，作为 `分析/` 的一张表。
收益：不会把带动画/染色的组误静态化——这正是他们 `REJECTED` 机制要防的事。
成本：一个只读校验器，不影响发布逻辑。

---

### 2.3 ★★★ 包围盒剔除与 reach 学习：我们有一个真实的保真缺陷

**他们怎么做**（`GemBER.java` 274-290、209-213、247-272）

- `learnReach` 用 `Gem.extents` 累计"实际画出来的部件"的角点并集，得到该 BE 的真实 AABB；
- 视锥测试用该 AABB 外扩 `REACH_PAD=3` 格；
- 被剔除后每 `CULL_PROBE=32` 次放行一次重测，否则盒子永远不再增长；
- BE/方块状态更换时清零重学。

**我们现状（两个问题）**

1. `RbmkColumnRenderer.shouldRender` 只有球距（控制台 96 格），**没有包围盒**；
2. 控制台没有覆盖 `getRenderBoundingBox()`，`LevelRenderer` 按 master 的 1×1×1 视锥剔除 →
   **master 出视锥时整个 2×4×5 模型整块消失**（保真缺陷，与性能无关）。

**借法**

- 给跨格模型统一生成 AABB：console 2×4×5、crane 2×2×3、autoloader 1×9×1，按 `FACING` 旋转后并集；
  能直接从 `RbmkConsoleStructure.CONSOLE_CELLS` 推出，不需要手写坐标；
- 对**高度可变**的（燃料柱堆叠、动态多方块）再用 reach 学习，而不是写死最大盒。

**验收**：站在"master 出视锥、壳体仍可见"的位置截图，模型不再整块消失；记录该场景的 rendered 计数（允许略增，这是正确性修复）。

---

### 2.4 ★★ 索引化几何：借结构，不借 EBO

**他们怎么做**（`WavefrontObj.java` 490-600、`Geometry.java`）

`Geometry` 有两种等价形态：`draw(pose,buffer,...)` 与 `vertices()+indices()`（8 float/顶点），后者供 GPU 上传。
Flywheel 路径把 5,148 面展开成 15,444 顶点 / 15,444 索引的三角汤（OBJ 的 4,034 个唯一位置没有去重）。

**我们现状**：`PanelObj.render` 每帧对每个角做 8 次 record 数组访问 + 4 次顶点写；3 角面也写 4 个顶点。

**借法**：给 `PanelObj` 加 `geometry(String group)` 惰性缓存（`float[]` + 顺序索引），旧的 `render()`/`renderAll()` **保持不变**。
**关键约束**：1.20.1 的 `BufferBuilder` 只产顺序索引、`RenderedBuffer` 构造器包私有 → **不能上传自定义 EBO**；
现实做法是 `TRIANGLES` 顺序索引、每三角 3 顶点 = **15,444 顶点（-25%）**，三角数从 10,296 降到 5,148（去掉一半退化三角）。
真正的 EBO 去重（4,034 顶点）要自建 VAO/VBO/EBO，留给 P3，别在 P1 里承诺。

**影响面**：`PanelObj` 被 RBMK 控制台/起重机/装载机/仪表/键盘/拉杆与 `RbmkItemRenderer` 共用。
只给 `CONSOLE`/`CRANE_CONSOLE` 开常驻路径，其余保持即时；每个模型单独开关灰度。

---

### 2.5 ★★ "正信号"验证：把"没报错"变成"有断言"

**他们怎么做**

- `HbmEntityRenderers.verifyCoverage(bound)` 断言每个实体类型都有渲染器（启动即失败）；
- `GEM_DECLARED` 计数 + F3 显示 declared/instanced；
- 每个 scenario 产出报告 + 截图。

**我们现状**：`dev_gate.sh` 有 15 步审计（渲染/多方块/资源路径/覆盖率/API 对齐/端口/标签…），
`smoke_hazard` 237 个 checks；但**"渲染器覆盖"没有断言**——某个 `BlockEntityType` 忘了注册 BER，
只会表现为"什么都不显示"，不会让门禁失败。

**借法**（都可以放进现有 `dev_gate.sh`）

1. 新增审计：每个 `BlockEntityType` / `EntityType` 必须有渲染器或显式豁免（白名单写在审计脚本里）；
2. 客户端启动日志/F3 输出 backend 计数：STATIC 走了多少台、HYBRID 动画组多少、fallback 多少；
3. 截图 harness 增加"基线 SHA-256 清单"：渲染改动必须逐字节一致，或人工确认 diff。

---

### 2.6 ★ 区块烘焙的注册方式（Disguises）：先确认现状再决定

**他们怎么做**：`ChunkModelRegistrations` 把 1.7 世界渲染方块（可涂装电缆、气动管、流体管/盒管、铁砧等）
注册成"画进 chunk mesh"的模型，享受世界光照与区块剔除。

**我们现状**：已有 `static_machine`（`whole`/`slice`/`auto`），129 台机器模型已迁移；
但管道/电缆/装饰类方块是否仍走 BER 或独立渲染器，**需要先审计**（`分析/122` 只覆盖机器，不含方块类）。

**借法**：若审计发现管道/电缆是"每格 BER 或逐格渲染"，就把它们改成区块烘焙模型——
这是他们证明过的最省路径（区块剔除免费），而且我们的 loader 已经支持 `slice`。

---

### 2.7 ★ 资源管线：只借规则，不借实现

| 他们的规则 | 我们的现状 | 要不要借 |
|---|---|---|
| **authored file wins**：手写 JSON 优先于 Dejson 生成物 | `gen_*.mjs` 生成大量资源，但没有"手写覆盖"的显式规则 | ✅ 借规则（在生成器里加"目标文件已存在且带标记则跳过"） |
| 构建期发射（Java `declare()` → Gradle 生成） | 离线 node 脚本 | ❌ 不借，离线脚本更好调试、不拖慢编译 |
| legacy-assets：26.1 的 `items/`/`equipment/` 降级成 1.20.1 | 只有 1.20.1，无此问题 | ❌ 不适用 |
| 注册覆盖率断言 | 见 2.5 | ✅ |

---

### 2.8 ★ 流程：结构化输出与 A/B 开关

- 他们的 `-Dgolem.staticMeshes=false` 可以整块关掉快路径，`StaticMeshes` 自带 `draws/fallbacks/rejected` 计数；
- 我们已有 `RbmkClientConfig`（`bakeColumnGeometry`、`detailedRodDistance`、`cherenkov`）与 `/rbmkconsole` 掩码，方向是对的。

**借法**：把这条变成硬规矩——**任何新增渲染快路径都必须同时提供：客户端配置开关、失败自动回退、F3 计数**。
`分析/606` 的教训是：没有计数就没有 A/B，没有 A/B 就会把"没变化"当成"优化成功"。

---

## 3. 明确不借鉴（附理由）

| 他们的设计 | 他们的收益 | 我们的替代 | 为什么不搬 |
|---|---|---|---|
| **Stonecutter 多版本 + 可逆替换** | 一份源码出 6 个版本 | 我们只有 1.20.1 | 抽象税；我们的 `//? if` 只会变成噪音 |
| **CompatBER / SubmitSink facade** | 抹平 1.21 的 RenderState 模型差异 | 直接用 1.20.1 的 `BlockEntityRenderer` | 同一原因；我们的 `MachineRenderSpec` 已承担"描述与实现分离" |
| **Gem 声明式模型** | 同一棵树喂 vanilla 与 Flywheel 两种后端 | `MachineRenderSpec` + `static_machine` + controller | 职责重叠；引入它等于再写一遍 descriptor 体系 |
| **Flywheel / GemRender 实例化** | 每帧 O(副本) 而非 O(顶点) | 静态网格（P0）+ 区块烘焙 | 强制客户端依赖、render origin 每 256 格重建、**Iris/Oculus 下两个后端都停摆**、没有静态方块路径、LGPL 义务、Create 会顶替版本 |
| **Dejson 全面替换 JSON** | 模型/blockstate/loot/tag 全部 Java 声明 | 离线 `gen_*.mjs` | 收益是"多版本资源降级"，我们不需要 |
| **燃料柱 16 层声明 + visibleIf** | 高度变化不重建网格 | 我们的 `TOP_MODEL` 区块烘焙 + 每格 BE | 区块烘焙**免费获得区块剔除**，比"50 个实例对象/柱"更省；改动风险大、收益不确定 |
| **1.7 存档导入（deimport/delegacy）** | 老存档无缝迁移 | 无 | 差异化功能，不是当前阶段；可记为长期候选 |
| **250 个 BER 的粒度** | 每台机器一个 BER，声明即注册 | 我们 30 个 `*Renderer.java` + 集中式 | 他们是"全部机器共用一套抽象"，我们是"少数特殊模型手写"，各自匹配规模 |

> 特别提醒：**Gem 的性能收益全部来自 Flywheel 实例化**。只搬 `Gem` 而不搬后端，等于把直接绘制换一种写法，收益接近零。

---

## 4. 落到我们的路线图

### P0（本轮，1 个提交量级）：RBMK 静态网格 + 包围盒

> 静态网格部分已于 2026-11-27 实施并验证（`分析/685`、`CMD-2026-11-27-735`）：控制台体与聚变环
> `Torus`/`Magnet`/`Plasma` 已常驻 GPU，同一相机 on/off 截图控制台区域 0 像素差。包围盒修复仍待做。

- 新增 `RbmkStaticMesh` / `RbmkStaticMeshes` / `rbmk_static_mesh.{json,vsh}`；
- 只改 `renderConsoleModel` 的 body 分支；grid/screens 不动；
- 同步补 `getRenderBoundingBox()`（2×4×5），修"master 出视锥模型消失"；
- 验收：截图逐字节、GL 错误 0、`/rbmkconsole body` 计数、F3 与 profile 对比。

### P1：把"静态组常驻"变成 core 能力

- `PanelObj.geometry(group)` + `TRIANGLES` 顺序索引（-25% 顶点）；
- `RbmkColumnRenderer` 之外，评估 `FusionTorusRenderer`、`DfcCoreRenderer`、`IcfControllerRenderer` 等 30 个 Renderer 中
  哪些是"静态壳体 + 少量动画组"，按 P0 的模式接入；
- 每个模型独立开关，先灰度 `CONSOLE`/`CRANE_CONSOLE`。

### P2：资格判定 + 正信号

- `/machineaudit` 校验器（两遍 Capture 思路）；
- F3/日志输出 backend 与 fallback 计数；
- `dev_gate.sh` 增加"渲染器覆盖率"审计；
- 截图基线 SHA-256。

### P3（可选，需先证明必要）

- 管道/电缆的区块烘焙改造（先审计现状）；
- 自建实例化（VAO/VBO + 实例流 + 自有 program，照 GemRender `direct` 路径的结构，不接 Flywheel）；
- 真正 EBO 去重（4,034 唯一顶点）。

### 始终不做

多版本抽象、Gem、Flywheel/GemRender、Dejson、1.7 存档导入（除非产品要求）。

---

## 5. 风险与反例

1. **先取证，再动手**：`分析/606` 实测 8 台控制台只比看天低约 1.2 FPS；用户的 19 FPS 单台 +
   "开关 GUI 恢复"更像 GL 状态/驱动/光影。P0 的价值是"即使诊断未定也不会变差"，**不是**宣称已经定位 19 FPS。
2. **728/729 的三个坑**必须写进代码注释：VAO 未绑（upload 与 draw 前各一次）、顶点格式与 shader 不匹配、
   矩阵来源错（网格模型空间 + `pose.last().pose()`）。
3. **顺序差异**：在 `RenderType` 批处理 buffer 仍打开时立即 `drawWithShader`，与"同类型先排队后绘制"存在顺序差别
   （对方 1.20.1 分支也是这么做的，属推断风险）；不透明 cutout + `LESS_OR_EQUAL` 一般无感，需实测。
4. **光影包**：静态网格与非自定义管线在 Iris/Oculus 下应直接回退；不要试图兼容。
5. **许可**：本报告全部为"照思路重写"。若日后复制对方代码（LGPL-3.0），必须保留版权、附 `LICENSE`/`LICENSE.LESSER`、
   提供源码；jarjar 还会触发 LGPLv3 §4(d)(0)、§5 的额外义务。
6. **过度工程**：不要为了"对齐社区版"而引入抽象。我们缺的是"静态几何零 CPU 提交"与"剔除正确性"，
   不是"跨版本能力"。

---

## 6. 证据索引

| 结论 | 对方依据 | 我方依据 |
|---|---|---|
| 静态网格 1.20.1 的完整调用顺序 | `Golem-Core-main/.../render/StaticMeshes.java:607-745` | `分析/682` §五 |
| 烘焙资格两遍比对 | 同上 `:193-204`、`:207-330` | — |
| reach AABB + probe | `Golem-Core-main/.../render/gem/GemBER.java:209-290` | — |
| 控制台 5,148 面只在装 GemRender 时免费 | `NTM-Continuum-full/.../client/render/RBMKConsoleRenderer.java:31-37`、`Gem.java:819-844` | `分析/682` §3.1 |
| 燃料柱 16 层声明 | `NTM-Continuum-full/.../client/render/RBMKFuelRodRenderer.java:32-78` | — |
| 8 台控制台仅掉 1.2 FPS | — | `分析/606` §5（63.7 vs 64.9） |
| 我方静态管线现状 | — | `docs/STATIC_MACHINE_LOADER.md`（129 台迁移）、`分析/122` |
| 我方控制台每帧 20,592 顶点 | — | `PanelObj.java:86-101`、`rbmk_console.obj` 5,148 个三角面 |
| 控制台视锥缺陷 | — | `RbmkColumnRenderer.java:100-131`（只有球距）、无 `getRenderBoundingBox` |
| 我方 NOTICE 条款错误 | — | `NOTICE:14-16`、`分析/483` §3 |
