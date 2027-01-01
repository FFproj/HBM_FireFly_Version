# 统一静态模型 loader（R1）

- 日期：2026-10-26
- 状态：**已实现，compressor/electrolyser 试点迁移；待客户端视觉验收**
- 关联：`docs/RENDER_DESCRIPTOR_SCHEMA.md`、`docs/模型与动画最终推进方案.md` R1

## 0. 目标

把原来的三条静态路径收敛到一个 loader：

| 旧路径 | 新 loader mode |
|---|---|
| `hbm1201machine:slice` 分格 | `slice` |
| `forge:obj` 整机 OBJ（footprint/small） | `whole` |
| vanilla cube | 保持原样（不需要 OBJ loader） |

`auto` 会按机器是否有 `SliceManifestRegistry` 清单自动选择；显式 `mode` 优先。

## 1. 模型 JSON

```json
{
  "loader": "fireflytechcore:static_machine",
  "mode": "whole",
  "machine": "machine_compressor",
  "model": "hbm1201machine:models/machines/machine_compressor.obj",
  "mtl_override": "hbm1201machine:models/machines/machine_compressor.mtl",
  "automatic_culling": false,
  "shade_quads": true,
  "flip_v": true,
  "emissive_ambient": false,
  "textures": { "particle": "hbm1201machine:block/machine_compressor" },
  "ambientocclusion": false,
  "render_type": "cutout"
}
```

切片：

```json
{
  "loader": "fireflytechcore:static_machine",
  "mode": "slice",
  "namespace": "hbm1201machine",
  "machine": "machine_electrolyser",
  "flip_v": true,
  "emissive_ambient": false,
  "textures": { "particle": "hbm1201machine:block/machine_electrolyser" },
  "render_type": "cutout"
}
```

字段：

| 字段 | 适用 | 默认 | 说明 |
|---|---|---|---|
| `mode` | 全部 | `auto` | `whole` / `slice` / `auto` |
| `namespace` | slice | 兼容 `hbm1201machine` | 新 addon 必填 |
| `machine` | 全部 | — | 机器 id（slice 清单查找；whole 仅用于诊断） |
| `model` | whole | — | 整机 OBJ |
| `mtl_override`/`mtl` | whole/slice | slice 默认 `shared.mtl` | MTL |
| `slices` | slice | `models/machines/slices/<machine>` | 切片目录 |
| `automatic_culling` | whole | `true` | 是否自动剔除内部面 |
| `shade_quads` | whole | `true` | 顶点着色 |
| `flip_v` | 全部 | whole `false` / slice `true` | UV V 翻转（whole 跟随 Forge `forge:obj` 默认） |
| `emissive_ambient` | 全部 | whole `true` / slice `false` | 自发光环境光 |
| `render_type` | 全部 | 模型 JSON 管线 | `cutout`/`translucent`/`solid` |

## 2. 实现

- `client/machine/StaticMachineLoader`：`IGeometryLoader<StaticMachineGeometry>`；
- `client/machine/StaticMachineGeometry`：
  - whole → Forge `ObjModel.bake`；
  - slice → `MultiblockSliceBakedModel`（同样的 per-cell 懒 bake/section 去重）；
- slice 的 manifest/MTL 规则抽到 `MultiblockSliceLoader.sliceSettings`，旧 loader 继续兼容；
- 注册：`CoreClientSetupEvents` 注册 `static_machine`（core 命名空间）。

## 3. 迁移状态

hbm1201machine 的 `models/block` 已全部迁移：

| 旧 loader | 数量 | 新 mode |
|---|---:|---|
| `forge:obj` | 86 | `whole` |
| `hbm1201machine:slice` / `fireflytechcore:slice` | 41 | `slice` |
| 已是 `static_machine` | 2 | — |
| **合计** | **129** | — |

迁移脚本：

```bash
node hbm_work/gen/migrate_static_models.mjs
```

回滚：

```bash
node hbm_work/gen/migrate_static_models.mjs --rollback
```

备份在 `hbm_work/backup/r1/block_models_before_migration/`，不打包进 jar。
nuclear/resource 模块暂未迁移。

## 3b. 预拆分资产（R2.3）

生成器：`node hbm_work/gen/gen_group_models.mjs [machine ...]`

```text
assets/<ns>/models/machines/static/<machine>.obj
assets/<ns>/models/machines/animated/<machine>/<group>.obj
```

- 顶点/UV/法线重索引，只保留该组使用的数据；
- loader 文件齐全时直接加载；缺任一文件回退运行期完整 OBJ 过滤（WARN）；
- `audit_render.mjs` 会报告缺失的预拆分资产；
- 当前已生成：compressor、firebox。

## 4. 多材质/双面/alpha

- 多材质已由 MTL 支持：slice 的 `shared.mtl`、whole 的 `mtl_override` 都可含多个 `newmtl`；
  储罐 `hbm`+`tank` 已回归；
- whole grouped 静态模型：`MaterialRenderTypeBakedModel` 按 descriptor
  `materials[].render_type/cull` 把 quads 分到多个 `RenderType`；
- **静态 chunk 只允许 vanilla chunk render type**（solid/cutout/cutout_mipped/translucent）；
  自定义 `CUTOUT_NO_CULL` 只用于 BER pass，放进 `ChunkRenderTypeSet` 会让模型 bake 失败；
  `cull=false` 的静态材质降级为 cutout，双面需要在 OBJ 写正反绕序；
- 双面：slice 生成器写正反绕序；whole 模型沿用 `automatic_culling=false` 或 OBJ 自带双面；
- alpha：`render_type` 可由模型 JSON 或 descriptor material 提供；
- 尚未做：BER 动画组按组内材质细分 RenderType；slice 静态多材质（R5）。

## 5. 回滚

全量回滚：

```bash
node hbm_work/gen/migrate_static_models.mjs --rollback
```

只回滚单台：从 `hbm_work/backup/r1/block_models_before_migration/` 复制同名 JSON 覆盖回去。
备份文件不在 resources 内，不会被 Minecraft 当作模型加载。

## 6. 验证

- core `compileJava publish --offline` ✅
- machine `processResources --offline` ✅
- `audit_render.mjs` FAIL=0 ✅
- **客户端视觉待验收**：compressor/electrolyser 的模型、材质、剔除、item 显示。
