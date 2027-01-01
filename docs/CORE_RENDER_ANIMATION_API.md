# core 作为 API mod：模型 / 动画 / 资源打包方案

- 日期：2026-10-25
- 目标：`fireflytechcore` 作为稳定 API 依赖，附属 mod 无需复制渲染引擎，也不把内容资产塞进 core
- 关联：`docs/渲染与动画架构长期报告.md`、`docs/CORE_RENDER_CLASS_STRUCTURE.md`、
  `docs/模型与动画最终推进方案.md`、`docs/模型与动画_老版与现代对比.md`、`分析/120`、`分析/121`

## 0. 一句话原则

**引擎、Schema、BER/动画运行时、状态同步接口放 core；机器 OBJ/贴图/描述符放各自内容模块/附属命名空间。**

core 的 jar 里不应出现 `machine_coker.obj` 这类内容资产；附属 mod 也不应复制
`MultiblockSlice*`、BER 基类、状态同步逻辑。

> **实现状态（2026-10-26）**：
> - R0：schema v1、parser、client reload listener、validator 已落地；字段与规则以
>   `docs/RENDER_DESCRIPTOR_SCHEMA.md` 为准。
> - R1：129 个方块模型已迁到 `fireflytechcore:static_machine`（`docs/STATIC_MACHINE_LOADER.md`）。
> - R2（最小）：`MachineBerRenderer` + 组过滤 + 语义状态包/缓存已实现；试点
>   `machine_compressor`（Pump/Fan）与 `heater_firebox`（Door/火焰层）。CUSTOM controller、
>   slice HYBRID、完整 Pass/cull 仍是后续工作（`分析/128`）。

## 1. core 里放什么

### 1.1 稳定 API（`api/render/**`，common 侧）

- `MachineRenderDescriptor`：机器渲染的只读描述（backend、模型、组、材质、剔除、动画、
  item pose）。
- `RenderBackend`：`STATIC / BER / HYBRID / VANILLA_CUBE`。
- `AnimationSpec` / `AnimationGroup`：组名、pivot、轴、模式（continuous/progress/door/fluid）、
  状态键、速度/相位。
- `MachineRenderState`：BE 暴露的**语义状态**接口（working/progress/speed/lid/fluidType/fill）。
- `MachineRenderRegistry`：addon 在 client setup 注册 descriptor / 自定义 controller。
- `RenderDescriptorSchema`：版本、校验规则；`schema_version` 不匹配时给出明确错误。

### 1.2 客户端引擎（`client/render/**`，仅 `Dist.CLIENT`）

- descriptor 资源重载监听器（扫描 `assets/*/render/machines/*.json`）；
- OBJ/组模型 loader（`grouped_obj` / `slice`）；
- 通用 BER 基类（只渲染动画组、距离裁剪、按组材质/剔除/lightmap）；
- 动画运行时：连续旋转、progress、door、fluid 的插值实现；
- item 模型 loader（从 descriptor/模型生成静态 pose）；
- 多材质 MTL/Sprite、双面/alpha/cull 工具；
- 失败降级：descriptor/模型缺失时渲染占位或空，不 crash，并记录日志。

### 1.3 共享但不属于机器内容的资产

只放**跨内容通用**的东西，例如：

- `assets/fireflytechcore/textures/gui/fluids/*`（流体图标）；
- 通用仪表/警告图标（`gui_utility` 等）；
- 基类 GUI 纹理、空槽/箭头等。

**不要**把 `hbm1201machine` 的机器模型/贴图搬进 core。老 HBM 模型如需共享，
建议单独做 `hbm1201assets` 资源包/mod，或由内容模块各自携带；core 只负责 loader。

## 2. 内容模块 / 附属 mod 里放什么

每个命名空间（`hbm1201machine`、`addon_x`）自己的 assets：

```text
assets/<ns>/
  models/machines/<machine>.obj
  models/machines/<machine>.mtl
  models/machines/slices/<machine>/<cell>.obj
  models/machines/slices/<machine>/shared.mtl
  models/block/<machine>.json
  models/block/machine_part_<machine>.json
  models/item/<machine>.json
  render/machines/<machine>.json      <- RenderDescriptor
  textures/block/<machine>.png
  textures/block/<machine>_tank.png   (按需)
```

- 内容模块只提供 **数据**：OBJ/MTL/PNG/descriptor；
- 需要特殊动画时，注册一个 `AnimationController`（Java），不复制 BER 基类；
- 机器专属的 `SliceManifests`/`MachineShapes` 由内容模块提供（R0 可定义通用
  `MachineGeometryProvider` API，但默认不放进 core 数据）。

## 3. 模型 JSON 的 loader 约定

core 注册以下 loader（附属无需自己写 loader/注册）：

```jsonc
// block model
{
  "loader": "fireflytechcore:grouped_obj",       // 或 "fireflytechcore:slice"
  "namespace": "addon_x",                    // 必填（不再默认 hbm1201machine）
  "machine": "machine_x",
  "render_type": "cutout",
  "descriptor": "addon_x:render/machines/machine_x"
}
```

```jsonc
// item model
{
  "loader": "fireflytechcore:descriptor_item",
  "namespace": "addon_x",
  "machine": "machine_x"
}
```

- `namespace` 必填，去掉 core 对 `hbm1201machine` 的硬编码默认值；
- `machine` 与 `descriptor` 必须一致，否则审计/日志报错；
- loader 从 descriptor 读取组/材质/剔除/动画；
- 旧内容可用可选默认保持兼容：显式 `namespace` 优先，未写时仅对 `hbm1201machine`
  保留兼容默认（标注 deprecated）。

## 4. RenderDescriptor 范例（放在 addon assets）

```jsonc
{
  "schema_version": 1,
  "machine": "addon_x:machine_press",
  "backend": "HYBRID",
  "model": "addon_x:models/machines/machine_press.obj",
  "materials": {
    "hbm": {
      "texture": "addon_x:block/machine_press",
      "render_type": "cutout",
      "cull": true
    }
  },
  "static_groups": ["Base", "Body"],
  "animated_groups": [
    {
      "group": "Head",
      "pivot": [0.5, 1.5, 0.5],
      "axis": "Y",
      "mode": "progress",
      "state": "progress",
      "distance": 0.5
    }
  ],
  "item_pose": { "pose": "static" }
}
```

- `backend` 必须明确；`HYBRID` 时 `static_groups`/`animated_groups` 不能重叠；
- `cull=false` 时 static 生成正反绕序，BER 使用 NO_CULL RenderType；
- `state` 必须在 `MachineRenderState` 中声明并同步；
- `schema_version` 与 core 版本绑定；core 拒绝未知版本并在日志给出 addon 名称。

## 5. 动画 API 与状态同步

### 5.1 状态接口（common）

```java
public interface MachineRenderState {
    boolean working();
    int progress();
    int duration();
    int speed();
    float lid();
    /* fluid/tank keys as needed */
}
```

- `AbstractMachineBlockEntity`/内容 BE 实现该接口；
- 服务端只同步**语义值**；客户端 BER 用 `partialTick` 插值；
- 连续旋转由客户端 tick 推角度，不逐帧发包；
- 变化触发 + 每秒保底 + 距离限制（沿用 `分析/110`）。

### 5.2 自定义动画

- 普通连续/进给/开合动画：descriptor JSON 即可；
- 特殊曲线/多段联动：addon 注册 `AnimationController` 实现：
  ```java
  public interface AnimationController {
      void apply(AnimationContext ctx); // ctx 提供 group、pivot、partialTick、state
  }
  ```
- core 的 BER 负责遍历、裁剪、渲染；addon 不直接操作 `MultiBufferSource`/矩阵。

## 6. 不可放进 core 的东西

- 机器 OBJ/MTL/PNG 内容资产（尤其带旧 HBM 版权的模型/贴图）；
- 具体机器的动画公式/组名/端口/碰撞形状；
- `hbm1201machine` 的 `SliceManifests`、`MachineShapes`、`MachinePorts` 等数据；
- 会 import 内容模块类的代码（core 不能依赖 machine）。

core 只提供**机制**：descriptor schema、组模型 loader、BER/动画运行时、状态同步、
审计/校验工具。

## 7. 当前代码需要做的解耦（迁移清单）

| 现状 | 目标 |
|---|---|
| `MultiblockSliceLoader` 默认 namespace `hbm1201machine` | 改为必填/显式；兼容旧值标 deprecated |
| `SliceManifestRegistry` 仅 client 的简单 Map | 提升为稳定 API，支持 addon 注册/重载清理 |
| `SliceManifests`/`MachineShapes` 在 machine 模块 | 保持内容数据；core 定义 `MachineGeometryProvider` 接口（可选） |
| `MachinePartModelData` 在 core client | 保留，补充 descriptor/animation model data 键 |
| `SlicedMachinePartBlock`/`MachineBlockEntity` 在 machine | 通用 slice/part 机制可下沉 core；内容只提供数据/行为 |
| 无 BER/动画 | core 新增 BER 基类/动画运行时/状态接口 |
| 模型单材质 | core loader 支持多材质 MTL / per-group sprite |
| 单 render_type | descriptor 可按组声明 cull/alpha/render type |

## 8. 构建与发布

- core 发布一个 mod jar + API 包；附属依赖 `fireflytechcore`（`fg.deobf`），不依赖
  `hbm1201machine`；
- client 类只在 `Dist.CLIENT` 加载；common API 不 import `client`；
- API_VERSION + descriptor `schema_version` 同时版本化；
- 提供最小 addon 模板：一个 OBJ + descriptor + 一个 BER 动画组，作为 CI 兼容性测试；
- 资源审计脚本（core 自带）：检查 descriptor 的组是否存在、材质是否可解析、
  item pose 是否有效、schema 版本是否支持。

## 9. 结论

- **core = 引擎 + API + 通用 UI/流体图标**；
- **内容/附属 = 模型 + 贴图 + descriptor + 自定义 controller**；
- 通过 `namespace` + descriptor + 注册表实现多命名空间加载，避免 core 绑死
  `hbm1201machine`；
- 这样 addon 只需写 assets/descriptor（必要时一个 controller），就能复用切片、
  多材质、BER、动画、状态同步和 item 生成。

---

## 10. 反应堆 / 融合 / 大型多格动画的扩展

结论：**可以沿用同一套 descriptor + BER，但必须为反应堆族扩展 5 个能力**，
不能直接假设“每台机器 = 一个 master BER + 几个旋转组”。

### 10.1 反应堆动画比普通机器多什么

以老版 renderer 为例：

- `RenderFusionTorus`：Torus/Magnet 旋转、Plasma 多层叠加（主层/glow/sparkle）、
  `GL_BLEND + SRC_ALPHA/ONE`、关闭 alpha test/光照、按状态改颜色/透明度/振荡；
- `RenderFusionPlasmaForge`：Rotor + Striker 多层嵌套矩阵（SliderStriker → 上/下臂 →
  Striker → 活塞）、多纹理；
- RBMK：控制棒/燃料通道/仪表/显示器是**大量独立方块**，每格有自己的状态/渲染
  （`render/block/RenderRBMK*`），不是“一个大 BER”；
- 部分融合机器按连接状态渲染螺栓/连接件（条件组）。

### 10.2 需要给 descriptor/BER 增加的扩展

1. **变换树**：`AnimationGroup` 支持 `parent` + 局部 pivot/轴，而不是只有 master 下的
   单层旋转；Rotor→Arm→Striker→Piston 这类层级必须按树求矩阵。
2. **数组/索引状态**：控制棒插入量、striker 角度、等离子强度可以是数组/映射；
   state 同步支持定长数组 + 变化触发；动画按 index 应用。
3. **渲染 Pass 描述**：每组可声明
   - `blend`：opaque/cutout/translucent/additive；
   - `lighting`：blocklight / fullbright / none；
   - `cull`：true/false；
   - `emissive`/`color`/`alpha`/`uv_scroll`/`pulse`；
   - `render_type` 注册（core 接受 addon 注册的自定义 RenderType）。
   融合 Plasma 的多层叠加必须能表达为多个 Pass，而不是一个 render_type。
4. **Anchor / Scope**：
   - `MASTER`：普通多格机器，从 master BER 渲染；
   - `CELL`：动画组件在某个 part cell（控制棒驱动、局部转子）；
   - `BLOCK`：RBMK 这类每格独立 BE（每格自己的 descriptor/状态）。
   descriptor 必须允许 `anchor` 和按 cell 注册，不能假设所有动画都从 master 出发。
5. **条件可见/连接组**：`visible_if`（working/connected/state bit）和连接掩码；
   螺栓、连接件、激活层按状态显示。

### 10.3 不建议做成 descriptor 的东西

- **粒子/光照/声音/辐射**：走独立 effect hook（客户端 particle/light/sound；服务端
  radiation），不要塞进模型动画；
- **后处理/bloom**：1.20.1 原版渲染管线没有通用 bloom；用 additive/emissive 多层纹理
  近似，必要时内容侧自定义 RenderType/shader；
- **RBMK 大量方块**：不要每格挂一个重型通用 BER；用轻量 per-block renderer
  或批量渲染器（core 提供接口，内容实现）。

### 10.4 反应堆族的验证/考核标准

- **状态正确**：控制棒插入/抽出、等离子强度/颜色、转子速度、连接状态在客户端插值正确；
- **性能**：N 个 RBMK 通道 / 融合机器下，BER 数量、FPS、tick 不劣化；静态外壳不进 BER；
- **视觉对照**：与老 `RenderFusionTorus/RenderFusionPlasmaForge/RenderRBMK*` 对照
  组名、层叠、混合/发光/剔除；
- **网络**：数组状态不逐帧发包；变化触发 + 每秒保底；重连/重载后状态恢复；
- **资源**：descriptor schema 版本、材质/组缺失降级、F3+T 后正确重载。

### 10.5 归属

- 反应堆模型、descriptor、RBMK/融合 controller、粒子/声音/辐射效果：**hbm1201nuclear
  或附属命名空间**；
- core 只提供：变换树/Pass/数组状态/anchor/条件可见的通用运行时、RenderType 注册、
  审计与性能工具。core 不 import `hbm1201nuclear`。
