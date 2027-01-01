# 126 R1：统一静态 loader + item 裁剪试点

- 日期：2026-10-26
- 指令：**“差不多了，推进”**
- 上游：`分析/125`（R1 前置）、`docs/模型与动画最终推进方案.md` R1
- 产物：`docs/STATIC_MACHINE_LOADER.md`、`hbm_work/gen/gen_item_from_slices.mjs`
- 后续：本文件的 2 台试点已在 `分析/127` 扩展为 129 个模型全量迁移

## 0. 结论

R1 的第一刀已落地：

1. 新增统一静态 loader `hbm1201core:static_machine`，同一实现支持 `whole` / `slice` / `auto`；
2. 试点迁移 `machine_compressor`（whole）与 `machine_electrolyser`（slice）；
3. 电解机/储罐 item 模型改为按放置切片合并的裁剪 OBJ（R1.3 试点）；
4. `SliceMultiblock.place` 对显式端口/大型 portless 机器改用 `UPDATE_CLIENTS`；
5. part 的 offset 在 `setMaster` 后显式 `sendBlockUpdated`，修复“客户端先收到空 offset”的时序。

服务端逻辑未改业务语义；客户端视觉需验收。

## 1. 统一 loader

- `StaticMachineLoader` / `StaticMachineGeometry`（core client）；
- `whole`：Forge `ObjModel.bake`，保留 MTL 多材质、`automatic_culling`、`shade_quads`、`flip_v`；
- `slice`：复用 `MultiblockSliceBakedModel`（懒 bake/section 去重/失败标记）；
- `auto`：有 `SliceManifestRegistry` 清单走 slice，否则 whole；
- 旧 `hbm1201core:slice` / `hbm1201machine:slice` 保留，避免其他内容模块立刻失效。

字段与迁移/回滚见 `docs/STATIC_MACHINE_LOADER.md`。

## 2. 试点迁移

| 机器 | 旧 | 新 | 备份 |
|---|---|---|---|
| `machine_compressor` | `forge:obj` | `static_machine` + `whole` | `hbm_work/backup/r1/machine_compressor.json.bak` |
| `machine_electrolyser` | `hbm1201machine:slice` | `static_machine` + `slice` | `hbm_work/backup/r1/machine_electrolyser.json.bak` |

未迁移其余机器：先看客户端效果，再按 footprint/small 分批。

## 3. Item 裁剪（R1.3 试点）

问题：`models/item/machine_electrolyser.json` / `machine_fluidtank.json` 仍用完整 OBJ，
包含已从切片清单删除的 overhang 一圈。

做法：

- `hbm_work/gen/gen_item_from_slices.mjs`：
  - 从 `SliceManifests.java` 的 `render.put` 读取放置格；
  - 读取 `models/machines/slices/<machine>/<x>_<y>_<z>.obj`；
  - 顶点平移到 master-local，去重 v/vt/vn，保留材质分组；
  - 输出 `models/machines/items/<machine>.obj`，并把 item JSON 的 `model` 指过去；
- 产物：
  - electrolyser：254 cells / 2,182 verts / 9,142 faces；
  - fluid tank：81 cells / 2,244 verts / 7,840 faces；
- 材质仍用完整 MTL（`hbm`/`tank`），item JSON 保留 `render_type: cutout`；
- 局限：display 变换沿用旧 full OBJ 的数值，视觉上可能需要微调。

## 4. 放置批量化

- `SliceMultiblock.place`：
  - 显式端口机器：`UPDATE_CLIENTS`；端口格由 `setMaster` 做邻接更新；
  - portless 且 `<=64` 格：保持 `UPDATE_ALL`（壳格是导管）；
  - portless 且 `>64` 格：`UPDATE_CLIENTS`（只在 master 接网络）；
- part `setMaster`：
  - 仅端口格 `updateNeighborsAt`；
  - 显式 `level.sendBlockUpdated(..., UPDATE_CLIENTS)` 推送紧凑 offset tag，
    避免客户端先收到空 offset 后一直渲染 origin slice。

## 5. 验证

- core `compileJava publish --offline`：**BUILD SUCCESSFUL**；
- machine `compileJava/processResources --offline`：**BUILD SUCCESSFUL**；
- `node hbm_work/gen/audit_render.mjs`：`policy=135 static_models=2 descriptors=3 FAIL=0 WARN=6`；
- item OBJ 索引校验：max v/vt/vn 均在范围内，材质 `hbm`/`tank` 存在；
- **未跑客户端**：compressor/electrolyser 的新 loader、裁剪 item、part offset 推送需视觉验收。

## 6. 风险

1. `StaticMachineLoader` 只在编译/资源层面验证，运行时若 `ObjModel.loadModel` 或 slice manifest
   时序有问题，compressor/electrolyser 会缺模型；回滚 `.bak` 即可。
2. 裁剪 item 的 bounding box 与 full OBJ 不同（储罐 x 从 ±5 缩到 ±2.75），display 可能需要调。
3. `UPDATE_CLIENTS` 依赖端口格 `setMaster` 的邻接更新；非端口壳格的管线连接不再变化（符合
   portless >64 策略）。

## 7. 下一步

1. 客户端验收 compressor/electrolyser（模型/材质/剔除/item）；
2. 按 footprint/small 分批迁移其余 `forge:obj` 模型到 `static_machine`；
3. 其余 sliced 机器的 item 裁剪（按需）；
4. descriptor 级 `cull/render_type` 覆盖模型 JSON；
5. R2 BER 试点。
