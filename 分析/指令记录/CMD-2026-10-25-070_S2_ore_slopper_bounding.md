# CMD-2026-10-25-070 S2 ore_slopper bounding 数据补全

- 状态：✅ 完成；下一步 S3
- 时间：2026-10-25
- 前置：CMD-069（S1）、`分析/待办/2026-10-25_多方块渲染引擎待办.md`

## 指令来源

> 记下来，开始推进

（S1 完成后按既定顺序继续 S2。）

## 改动

1. `MachineBounding` ore_slopper 补 5 个缺失格：
   - `(-1,3,3) (0,3,3) (1,3,3)`：旧 bounding 盒 z ≤ 1.5 之外，显式 `List.of()`（无碰撞）。
   - `(0,2,1) (0,3,1)`：旧盒内但提取器漏项，暂用保守满方块。
2. `SliceMultiblock.cellShape` 的 bounding 缺省回退从满方块改为空，与
   `MachineBounding` 的 `useDetailedHitbox` 语义一致。
3. `audit_multiblock.mjs` 增加 PER_CELL 全覆盖检查（ore_slopper 84/84、flare 108/108）。

## 验证

- `audit_multiblock.mjs`：machines=58 ports=69 directions=48 FAIL=0。
- machine publish ✅；nuclear compile 见 `s2-nuclear-compile.log`。
- 未做世界内碰撞抽查（ore_slopper 仍是骨架，无功能验证点）。

## 遗留

- `(0,2,1)/(0,3,1)` 的精确 clipped box 仍需用老版 bounding 重新生成；当前满方块是保守值，
  不会丢碰撞，但可能比老版略大。
- 下一步 S3：切片模型主线程预热。
