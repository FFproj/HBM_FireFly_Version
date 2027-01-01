# CMD-2026-10-26-084 R1：统一静态 loader + item 裁剪试点

- 状态：◐ 代码/资源完成；客户端视觉待验收
- 时间：2026-10-26
- 前置：CMD-2026-10-26-083
- 文档：`分析/126_R1静态加载器与item裁剪.md`、`docs/STATIC_MACHINE_LOADER.md`

## 指令原文

> 差不多了，推进

## 理解 / 范围

用户确认上一批可接受，继续 R1：
1. 合并 slice/footprint/small 静态 loader；
2. 处理 item 模型裁剪（电解机/储罐）；
3. 继续放置批量化/客户端时序修正。

## 实际动作

### 统一 loader

- 新增 `StaticMachineLoader` / `StaticMachineGeometry`：
  - `mode: whole | slice | auto`；
  - whole 走 Forge `ObjModel.bake`，slice 复用 `MultiblockSliceBakedModel`；
  - 注册 `hbm1201core:static_machine`；
- `MultiblockSliceLoader` 抽出 `resolveNamespace` / `sliceSettings`，旧 loader 保留兼容；
- 试点迁移：
  - `machine_compressor` → `whole`；
  - `machine_electrolyser` → `slice`；
  - 原 JSON 备份 `.bak`。

### Item 裁剪

- 新增 `hbm_work/gen/gen_item_from_slices.mjs`：
  - 按 `SliceManifests.render` 合并 slice OBJ，平移到 master-local，去重 v/vt/vn；
  - 输出 `models/machines/items/<machine>.obj`；
  - 更新电解机/储罐 item JSON 指向裁剪模型；
- 产物约 448K/392K，索引校验通过，材质 hbm/tank 保留。

### 放置/同步

- `SliceMultiblock.place`：显式端口/大型 portless 用 `UPDATE_CLIENTS`，小型 portless 保持 `UPDATE_ALL`；
- `SlicedMachinePartBlockEntity.setMaster`：仅端口格邻接更新；显式 `sendBlockUpdated` 推送 offset。

## 结果 / 证据

- core `compileJava publish --offline`：**BUILD SUCCESSFUL**；
- machine `compileJava/processResources --offline`：**BUILD SUCCESSFUL**；
- `audit_render.mjs`：`policy=135 static_models=2 descriptors=3 FAIL=0 WARN=6`；
- item OBJ 索引/材质校验通过；
- 未跑客户端：新 loader、裁剪 item、offset 推送需视觉验收。

## 遗留 / 下一步

1. 客户端验收 compressor/electrolyser（模型/材质/剔除/item）；
2. 按 footprint/small 分批迁移其余 `forge:obj` 模型；
3. 其余 sliced 机器 item 裁剪按需；
4. descriptor 级 cull/render_type 覆盖；
5. R2 BER 试点。
