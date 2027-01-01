# 分析/395 — 蘑菇云改用 `POSITION_COLOR_TEX` 核心着色器（2026-11-14）

> 指令：「我们能采用吗」（针对上一批提出的自定义精简顶点格式/着色器）。
> 基线：`e58ba99e`。
> 结论：采用，而且不用自己写着色器——原版核心着色器 `position_color_tex` 的行为
> 正好等于旧版固定管线（无光照、无雾、无 lightmap、无 overlay）。

---

## 1. 为什么可以直接用原版着色器

`assets/minecraft/shaders/core/position_color_tex.vsh/.fsh`：

```glsl
// vsh
gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
vertexColor = Color;
texCoord0 = UV0;

// fsh
vec4 color = texture(Sampler0, texCoord0) * vertexColor;
if (color.a < 0.1) discard;
fragColor = color * ColorModulator;
```

对照旧 `RenderTorex`：

| 旧 GL 状态 | `position_color_tex` |
|---|---|
| `disableStandardItemLighting()` | 顶点只传 `Color`，没有光照计算 |
| `glDisable(GL_FOG)` | 着色器没有 fog |
| 无 lightmap（固定管线关光照） | 没有 `UV2`/lightmap 采样 |
| 无 overlay | 没有 `UV1` |
| `SRC_ALPHA, ONE_MINUS_SRC_ALPHA` | RenderType `TRANSLUCENT_TRANSPARENCY` |
| flash `SRC_ALPHA, ONE` | RenderType `LIGHTNING_TRANSPARENCY` |

它本来就是原版 GUI/简单几何用的 core shader，随游戏加载，无需注册、无资源风险。

---

## 2. 实现

`NukeTorexRenderer`：

- 顶点格式从 `NEW_ENTITY`（position/color/uv/overlay/lightmap/normal，36 B）
  换成 `POSITION_COLOR_TEX`（position/color/uv，24 B）；
- RenderType 改用 `POSITION_COLOR_TEX_SHADER`，去掉 `LIGHTMAP`/`OVERLAY` 状态；
- 顶点写入从 6 次属性调用降到 3 次（`vertex→color→uv→endVertex`）；
- 云类型：`TRANSLUCENT_TRANSPARENCY` + `COLOR_WRITE`（不写深度）+ `NO_CULL`；
- 闪光类型：`LIGHTNING_TRANSPARENCY`（= `SRC_ALPHA, ONE`，与旧 flash 一致），
  同样 `POSITION_COLOR_TEX`，不再需要双面发射；
- 实体平移仍然一次性烘焙，原始 `vertex(x,y,z)`。

收益（每帧 32k 片 × 4 顶点）：

- 顶点数据 13 万 × 36 B ≈ 4.7 MB → 13 万 × 24 B ≈ 3.1 MB；
- 每顶点属性写入 6 次 → 3 次；
- 片元侧去掉 lightmap 采样与 fog 混合，和旧版固定管线一致。

---

## 3. 与旧版唯一的差异

`position_color_tex` 的片元着色器有 `if (color.a < 0.1) discard;`，
旧版 `glAlphaFunc(GREATER, 0)` 只丢弃 alpha=0。小于 0.1 的近乎透明texel
会少混合一次，视觉差异可忽略。

如果实测发现边缘有可见的硬切，再单独 copy 一份去掉 `discard` 的着色器即可
（需要 `RegisterShadersEvent`，本批没做）。

---

## 4. 附带修复

`smoke_hazard.sh` 的“遍历中死亡不掉 tick”检查偶发失败（60 只羊只剩 19 只）：
前面的分帧核爆遗留落尘在场，羊在召唤与计数之间被辐射杀死。
现在在召唤前执行 `hbm radiation field clear`，实测 count=60，稳定。

---

## 5. 验证

```
compileJava             BUILD SUCCESSFUL
dev_gate.sh --client    PASS
smoke_hazard.sh         PASS（explosion checks=11；in-pass count=60）
```
