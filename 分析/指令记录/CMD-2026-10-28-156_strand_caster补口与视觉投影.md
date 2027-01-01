# CMD-2026-10-28-156 strand_caster 补口 + visualPort 视觉投影

## 1. 指令原文

- 用户：「按照推荐继续」（推荐顺序：strand_caster 补口 → visualPort）

## 2. 动作

### 2.1 strand_caster 补 2 个端口

老 `TileEntityMachineStrandCaster` 有 4 个端口（两条铸造线各一个东向、一个西向）；
当前表只有 2 个东向。按 `rot=WEST` 求值补上 `(-1,0,-1) WEST`、`(-1,0,-5) WEST`（两格都在
切片里，接入格在机体外）。

### 2.2 visualPort（P1-3）

- 新增生成器 `hbm_work/gen/gen_port_visuals.mjs`：对每个 (机器, 端口格, 方向) 从 OBJ 里
  找该格子截面内、沿方向最外的三角面，算出「从格子面到模型表面」的内缩量；
- 生成 `client/render/MachinePortVisuals.java`：85 条内缩 / 17 台机器；
- `PortOverlayRenderer`：`drawFacePlate` 增加 `inset` 参数，`PortMarker` 增加按方向的内缩映射
  （canonical 帧查表，旋转后再映射到世界方向）。

不改任何网络数据。

## 3. 验证

```text
node hbm_work/gen/gen_port_visuals.mjs     85 insets / 17 machines
bash hbm_work/gen/dev_gate.sh --client     PASS（5 项审计 + client smoke）
attach audit 0 台 / directions 77/77 / types FAIL=0 WARN=0
```

## 4. 遗留

- 骨架镂空机器（well 等）投影仍可能悬空；
- 法兰小模型（P1-4）可复用该表作为挂点。
