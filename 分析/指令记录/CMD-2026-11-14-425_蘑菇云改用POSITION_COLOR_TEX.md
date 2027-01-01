# CMD-2026-11-14-425 蘑菇云改用 POSITION_COLOR_TEX 核心着色器

- 日期：2026-11-14
- 状态：✅ 完成
- 关联：`分析/395`（本批）、`分析/394`（每顶点矩阵开销）

## 指令

> 我们能采用吗

## 我的理解

用户同意采用上一批建议的“精简顶点格式 + 自定义着色器”方案。
进一步核对后发现不需要自定义着色器：原版 core shader `position_color_tex`
已经等于旧版固定管线（无光照/雾/lightmap/overlay），直接用更稳。

## 实际动作

- RenderType 顶点格式 `NEW_ENTITY` → `POSITION_COLOR_TEX`（36 B → 24 B/顶点）；
- 着色器 `POSITION_COLOR_TEX_SHADER`；去掉 lightmap/overlay 状态；
- 每顶点属性写入 6 → 3 次；
- 闪光改用 `LIGHTNING_TRANSPARENCY`（SRC_ALPHA, ONE），去掉双面发射；
- 保留烘焙平移 + 原始 `vertex(x,y,z)`；
- 冒烟稳定性：在尸体遍历测试前 `hbm radiation field clear`，消除 60→19 的偶发。

## 结果 / 证据

```
compileJava             BUILD SUCCESSFUL
dev_gate.sh --client    PASS
smoke_hazard.sh         PASS（explosion checks=11；in-pass count=60）
```

## 遗留

- `position_color_tex` 的 `alpha < 0.1 discard` 与旧版 `GREATER 0` 略有差异；
  若实测边缘硬切，再换自定义 shader copy。
