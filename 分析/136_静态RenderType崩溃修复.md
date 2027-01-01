# 136 静态材质 RenderType 崩溃修复（compressor 整机消失）

- 日期：2026-10-26
- 现象：compressor 机体消失，只剩透明结构块。
- 日志：

```text
Unable to bake model: 'hbm1201machine:machine_compressor#facing=south':
IllegalArgumentException: Attempted to create chunk render type set with a non-chunk render type:
RenderType[hbm_machine_cutout_no_cull...]
```

## 根因

- compressor descriptor 材质 `cull:false`；
- per-material 静态路径把 `cull=false + cutout` 映射成 `MachineRenderTypes.CUTOUT_NO_CULL`；
- `CUTOUT_NO_CULL` 是自定义 RenderType，不是 vanilla chunk render type；
- `ChunkRenderTypeSet.of(...)` 拒绝它 → 模型 bake 异常 → 机体不渲染，结构块仍在。

## 修复

- `StaticMachineGeometry.chunkSafe(...)`：
  - 静态 chunk 只允许 `solid / cutout / cutout_mipped / translucent`；
  - 自定义 RenderType 回退到 `cutout`；
  - descriptor `cull:false` 在静态路径不再生成 no-cull。
- `CUTOUT_NO_CULL` 只用于 BER pass（火箱 InnerBurning），不进入 chunk render type set。

## 验证

- core compile/publish：BUILD SUCCESSFUL；
- 客户端启动：pre-split grouped 模型正常，无 `non-chunk render type` / `Unable to bake model`；
- 用户确认 compressor 恢复。

## 规则

**任何自定义 RenderType 都不能进入 `ChunkRenderTypeSet`。** 需要双面的静态几何必须在 OBJ 里写正反绕序；
需要 no-cull 的动态组走 BER pass。
