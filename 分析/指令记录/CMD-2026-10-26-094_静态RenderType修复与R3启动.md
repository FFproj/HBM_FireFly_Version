# CMD-2026-10-26-094 静态 RenderType 修复 + R3 stirling 启动

- 状态：◐ 修复完成；stirling 代码/资产完成，待游戏内验收
- 时间：2026-10-26
- 前置：CMD-2026-10-26-093
- 文档：`分析/136_静态RenderType崩溃修复.md`、`分析/137_R3_stirling试点.md`

## 指令原文

> 正确率，可以继续推进了

## 实际动作

### 1. 修复 compressor 机体消失

- 日志：`Attempted to create chunk render type set with a non-chunk render type:
  hbm_machine_cutout_no_cull`
- 原因：descriptor `cull:false` 被静态材质解析成自定义 no-cull RenderType，进入
  `ChunkRenderTypeSet` 时 bake 失败。
- 修复：`chunkSafe` 只允许 vanilla chunk render type；`cull:false` 静态降级为 cutout；
  `CUTOUT_NO_CULL` 仅 BER pass 使用。

### 2. R3 stirling 试点

- 新增 3 个 descriptor：stirling / steel / creative；
- 分组：static `Base`；animated `Cog`(Z,-1)、`CogSmall`(X,2,phase3)、`Piston`(OSCILLATE X 0.25)；
- pivot 使用移植模型几何中心；
- `StirlingBehavior`/`CreativeSourceBehavior` 实现 `MachineRenderStateSource`；
- 生成 3 台 static + 9 个 group 预拆分 OBJ；
- 模型 JSON 加 machine/namespace。

## 结果 / 证据

- core/machine 编译成功；
- audit：`descriptors=6 FAIL=0`；
- 客户端启动 75s：
  - `Using pre-split grouped model ... machine_stirling / _steel / _creative`
  - `Loaded 5 machine render descriptors`
  - 无 `Unable to bake model` / `non-chunk render type` / 模型异常。

## 遗留

- 游戏内验收 stirling 三变体的 Cog/CogSmall/Piston、四朝向；
- hasCog/超速炸飞、Piston +0.125 偏移、惯性衰减为后续精修；
- 通过后继续 R3：turbine/pump/radar。
