# RenderDescriptor Schema v1（R0 冻结）

- 日期：2026-10-26
- 状态：**v1 冻结**；R0.2 实现（parser + client reload listener）
- 关联：`docs/模型与动画最终推进方案.md`、`docs/CORE_RENDER_ANIMATION_API.md`、
  `docs/CORE_RENDER_CLASS_STRUCTURE.md`、`分析/122_渲染策略表.md`、`分析/123_老版动画映射.md`

## 0. 一句话

每台机器一个 `assets/<namespace>/render/machines/<machine>.json`，描述 backend、模型、
静态/动画组、材质、Pass、anchor 和 item pose；它是静态 loader、BER 和审计脚本的**唯一真相源**。

## 1. 位置与加载

```text
assets/<namespace>/render/machines/<machine>.json
```

- 客户端启动和 F3+T 资源重载时由 `RenderDescriptorReloadListener` 扫描所有命名空间；
- 单个 descriptor 解析失败只记录错误并跳过，不阻断其他机器；
- `machine` 必须与文件路径一致（不一致记 WARN，仍以 JSON 的 `machine` 为准）；
- 未知字段忽略并 WARN；未知 `schema_version` 拒绝；
- 当前实现：
  - `api/render/RenderDescriptorParser`（common，Gson）；
  - `api/render/RenderDescriptorValidator`（common，schema 规则）；
  - `client/render/descriptor/RenderDescriptorReloadListener`（client，资源加载）；
  - `client/render/descriptor/RenderDescriptorRegistry`（client，只读缓存）。

## 2. 顶层字段

| 字段 | 类型 | 必填 | 默认 | 说明 |
|---|---|---|---|---|
| `schema_version` | int | 是 | — | 当前为 `1`；不匹配直接拒绝 |
| `machine` | ResourceLocation | 是 | — | 机器 id，如 `hbm1201machine:machine_compressor` |
| `backend` | enum | 是 | — | `STATIC` / `BER` / `HYBRID` / `VANILLA_CUBE` / `CUSTOM` |
| `model` | ResourceLocation | 除 `VANILLA_CUBE`/`CUSTOM` 外必填 | — | `ns:models/machines/x.obj` |
| `anchor` | enum | 否 | `MASTER` | `MASTER` / `CELL` / `BLOCK` |
| `anchor_cell` | `[x,y,z]` | `CELL` 时必填 | — | 动画组挂载的 master-local cell |
| `materials` | object | 非 cube 必填 | — | 见 §4 |
| `static_groups` | string[] | HYBRID 必填 | `[]` | 进 block model / slice 的组 |
| `animated_groups` | object[] | BER/HYBRID 必填 | `[]` | 见 §5 |
| `passes` | object[] | 否 | `[]` | 见 §6；STATIC 不允许 |
| `item_model` | ResourceLocation | 否 | — | item 模型；缺省用 block model 的静态 pose |
| `item_pose` | string/object | 否 | `"static"` | `static` / `inventory` / `none`；或 `{pose, groups}` |
| `display_item` | object | 否 | — | BER 内展示物品（压台输入等），字段见 §5.2 |
| `renderer` | ResourceLocation | `CUSTOM` 时必填 | — | 注册的 `AbstractMachineRenderer` factory |

### backend 规则

| backend | 约束 |
|---|---|
| `STATIC` | 不得有 `animated_groups`/`passes`；静态组由 chunk 烘焙 |
| `BER` | 不得有 `static_groups`；全部组由 BER 渲染 |
| `HYBRID` | 必须同时有 `static_groups` 和 `animated_groups` |
| `VANILLA_CUBE` | 无 OBJ；不需要 materials/animated/passes |
| `CUSTOM` | 必须提供 `renderer`；由 addon 接管整条管线 |

## 3. anchor

- `MASTER`：普通多格机器，BER 挂在 master；
- `CELL`：动画组在某个壳格（需 `anchor_cell`）；
- `BLOCK`：每格独立 BE（RBMK 类），用轻量 per-block 渲染器。

R0 只冻结字段；R6 才实现 `CELL`/`BLOCK` 运行时。

## 4. materials

```json
"materials": {
  "hbm": { "texture": "hbm1201machine:block/machine_compressor",
            "render_type": "cutout", "cull": true }
}
```

| 字段 | 类型 | 必填 | 默认 | 说明 |
|---|---|---|---|---|
| `texture` | ResourceLocation | 是 | — | `ns:block/x`（不含 `textures/` 与 `.png`） |
| `render_type` | ResourceLocation | 否 | 模型 JSON 的 `render_type` | `minecraft:cutout` / `cutout_mipped` / `translucent` / `solid` 或自定义 |
| `cull` | boolean | 否 | `true` | 老 renderer 的剔除策略；`false` 时 static 写双面、BER 用 NO_CULL |

多层/叠加（等离子、发光层）不要靠一个材质表达，使用 §6 的多个 Pass。

## 5. animated_groups

```json
{
  "group": "Fan",
  "pivot": [0.0, 1.5, 0.0],
  "axis": "X",
  "mode": "continuous",
  "state": "working",
  "speed": 1.0,
  "distance": 0.0,
  "phase": 0.0
}
```

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `group` | string | 是 | OBJ 的 `o/g` 名；必须存在于模型 |
| `parent` | string | 否 | 变换树父组；必须是另一个 animated group |
| `pivot` | `[x,y,z]` | 否 | master-local 坐标；对应老 `glTranslate(p) -> rotate -> glTranslate(-p)` |
| `axis` | `X`/`Y`/`Z` | continuous/progress/door/oscillate/oscillate_rot/lid 必填 | 旋转/位移轴 |
| `mode` | enum | 是 | `continuous` / `progress` / `door` / `fluid` / `conditional` / `oscillate` / `oscillate_rot` / `lid` / `custom`；`fluid` 按 `state.fill()` 在 Y 轴缩放（pivot 为缩放中心），并用 `state.fluidColor()` 着色 |
| `state`/`state_key` | string | `progress`/`door` 必填 | `MachineRenderState` 的语义键 |
| `speed` | float | 否 | `continuous` 旋转倍率 / `oscillate`、`oscillate_rot` 角速度（弧度/tick）/ `door` 开向符号（1 或 -1）/ `lid` 平滑倍率，默认 `1` |
| `distance` | float | 否 | `progress` 位移范围（格）/ `oscillate` 振幅（格）/ `oscillate_rot` 角度振幅（度）/ `lid` 最大位移（格），默认 `0` |
| `phase` | float | 否 | 附加相位（度），默认 `0` |
| `offset` | float | 否 | 动画量之后的常量位移（格），用于老版 `a*sin+b`，默认 `0` |
| `controller` | ResourceLocation | `custom` 必填 | 注册的 `AnimationController` |
| `visible_if` | string | `conditional` 必填 | 语义谓词，见 §5.1 |

### 5.1 visible_if 语法

```text
term (&& term)*
term = key | !key | key==value | key!=value
key  = working | lid | fill | progressing | has_material | electrode0..2 | 未知键（恒真）
```

- 数值比较容差 0.001；未知键保持旧行为（恒真）；
- `electrode0..2 / progressing / has_material` 由 `MachineRenderState.aux(int)` 与
  `scalar(key)` 提供，当前由电弧炉使用；
- `lid` 用 `state.lid() > 0.5` 判断。

### 5.2 display_item

```json
"display_item": {
  "translation": [0.5, 1.05, 0.5],
  "rotation": [90, 0, 0],
  "scale": 0.45
}
```

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `translation` | `[x,y,z]` | 否 | master-local 方块坐标，默认 `[0,0,0]` |
| `rotation` | `[x,y,z]` | 否 | 度，按 Y → X → Z 顺序应用，默认 `[0,0,0]` |
| `scale` | float | 否 | 必须 > 0，默认 `1` |

物品内容来自 `MachineRenderState.item("display")`；空物品不渲染。参见
`分析/148_BER展示物品能力.md`。

`state` 必须在 BE 的同步状态集合中；数组状态用 `striker[0]` 这类索引键，或由
`MachineRenderState.array(key)` 提供。服务端只发语义值，客户端用 `partialTick` 插值。

## 6. passes

```json
{
  "group": "InnerBurning",
  "blend": "cutout",
  "lighting": "fullbright",
  "cull": false,
  "emissive": true,
  "depth_write": true,
  "order": 10,
  "visible_if": "working"
}
```

| 字段 | 类型 | 默认 | 说明 |
|---|---|---|---|
| `group` | string | — | 必须是已声明组 |
| `blend` | enum | `opaque` | `opaque` / `cutout` / `translucent` / `additive` |
| `lighting` | enum | `block` | `block` / `fullbright` / `none` |
| `cull` | boolean | `true` | 该 Pass 是否剔除背面 |
| `emissive` | boolean | `false` | 自发光；与 fullbright 可并用 |
| `depth_write` | boolean | `true` | 透明/叠加 Pass 常设为 `false` |
| `order` | int | `0` | 同组多 Pass 的绘制顺序（小到大） |
| `color_state` / `alpha_state` | string | — | 由状态驱动的颜色/透明度（预留） |
| `color` | `[r,g,b]` | `[1,1,1]` | 顶点色乘数（0..1）；玻璃/特殊层使用 |
| `alpha` | float | `1` | 顶点 alpha（0..1）；半透明玻璃常用 `0.15` |
| `uv_scroll_state` / `pulse_state` | string | — | 动态 UV/脉冲状态键 |
| `render_type` | ResourceLocation | — | 自定义 RenderType；优先于 `blend` |
| `visible_if` | string | — | 条件键 |

融合等离子/发光层用多个 Pass 表达，不要给每种效果新建 Renderer 子类。

## 7. item_pose

```json
"item_pose": { "pose": "static", "groups": "all" }
```

- `static`：从同一模型/静态组生成静态 pose（R1 实现）；
- `inventory`：沿用老 `ItemRenderBase.renderInventory` 的显示变换（由 item JSON display 表达）；
- `none`：不生成 item 模型（仅特殊方块）；
- `groups`：`"all"` 或显式组列表；空 = 所有静态组。

## 8. 两个完整示例

### 8.1 HYBRID：`machine_compressor`

```json
{
  "schema_version": 1,
  "machine": "hbm1201machine:machine_compressor",
  "backend": "HYBRID",
  "model": "hbm1201machine:models/machines/machine_compressor.obj",
  "anchor": "MASTER",
  "materials": {
    "hbm": {
      "texture": "hbm1201machine:block/machine_compressor",
      "render_type": "cutout",
      "cull": false
    }
  },
  "static_groups": ["Compressor"],
  "animated_groups": [
    {
      "group": "Pump",
      "pivot": [0.0, 0.0, 0.0],
      "axis": "Y",
      "mode": "progress",
      "state": "lift",
      "distance": 3.0
    },
    {
      "group": "Fan",
      "pivot": [0.0, 1.5, 0.0],
      "axis": "X",
      "mode": "continuous",
      "state": "working",
      "speed": 1.0
    }
  ],
  "item_pose": { "pose": "static", "groups": "all" }
}
```

### 8.2 STATIC：`machine_boiler`（slice）

```json
{
  "schema_version": 1,
  "machine": "hbm1201machine:machine_boiler",
  "backend": "STATIC",
  "model": "hbm1201machine:models/machines/machine_boiler.obj",
  "anchor": "MASTER",
  "materials": {
    "hbm": { "texture": "hbm1201machine:block/machine_boiler", "render_type": "cutout" }
  },
  "static_groups": ["Plane"],
  "item_pose": { "pose": "static", "groups": "all" }
}
```

## 9. 校验与审计

- 运行时：`RenderDescriptorValidator.validate`；失败 descriptor 不进入 registry；
- 离线：`node hbm_work/gen/audit_render.mjs`
  - 135 台策略表完整性/backend/path/预算列一致性；
  - descriptor schema、组存在性、材质存在性、parent/pass 引用；
  - FAIL>0 返回非零；规划期缺失组/材质只 WARN。

## 10. 版本与兼容

- `schema_version` 与 core `API_VERSION` 同步演进；
- v1 内只加字段，不改语义；删/改字段升 v2；
- 旧模型 JSON 的 `namespace` 缺省仍兼容 `hbm1201machine`，但记录 deprecation WARN；
- **新 addon 必须显式写 `namespace`**。

## 11. R0 之后的实现顺序

| 阶段 | 内容 |
|---|---|
| R1 | `grouped_obj`/slice 统一 static loader；多材质/双面/alpha/item pose |
| R2 | `MachineBerRenderer` + `StandardMachineRenderer` + 内置 controllers/passes；compressor/firebox 试点 |
| R3+ | 按 `分析/122` 的 backend/组分类逐家族迁移 |
