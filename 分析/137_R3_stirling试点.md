# 137 R3 试点：stirling 三变体

- 日期：2026-10-26
- 指令：**“正确了，可以继续推进了”**
- 范围：`machine_stirling`、`machine_stirling_steel`、`machine_stirling_creative`

## 1. Descriptor

三台同结构，仅模型/贴图/item 不同：

```text
backend: HYBRID
static:  Base
animated:
  Cog      CONTINUOUS Z, pivot [0.5,1.375,1.375], speed -1
  CogSmall CONTINUOUS X, pivot [1.625,1.375,0.75], speed 2, phase 3
  Piston   OSCILLATE  X, distance 0.25, speed π/90 (0.034906585)
```

pivot 用的是移植模型几何中心，不是老 TESR 的原始 `(0,1.375,0)` / `(0,1.375,0.25)`。

## 2. 状态

- `StirlingBehavior` 实现 `MachineRenderStateSource`：
  - `active` = 本 tick 从下方热源抽到热并发电；
  - `renderWorking()` = active；
  - 无热源 → 冻结；
- `CreativeSourceBehavior` 始终 working，创造斯特林会一直转。

## 3. 资产

- 三个模型 JSON 加 `machine`/`namespace`；
- 预拆分已生成：
  - `models/machines/static/machine_stirling*.obj`
  - `models/machines/animated/machine_stirling*/cog.obj|cogsmall.obj|piston.obj`
- 客户端日志确认 3 台都走 `Using pre-split grouped model`。

## 4. 验证

- machine compile/processResources：BUILD SUCCESSFUL；
- audit：descriptors=6（compressor/firebox/stirling×3/template），FAIL=0；
- 客户端启动 75s：
  - 5 machine descriptors；
  - 无模型/bake/RenderType 异常。

## 5. 游戏内验收

- `machine_stirling_creative`：无需热源，Cog/CogSmall/Piston 应持续运动；
- `machine_stirling` / `_steel`：下方放火箱/热源，抽到热后开始转；
- 看：
  - Cog 是否绕自身中心转（Z）；
  - CogSmall 是否绕自身中心转（X）；
  - Piston 是否沿 X 往复；
  - 四个朝向下 pivot/轴是否正确。

## 6. 已知简化

- `hasCog` 在老版是“飞轮存在/超速炸飞”；本 port 默认一直有 Cog，未做超速炸飞；
- Piston 老公式有 `+0.125` 空间偏移，当前 OSCILLATE 只表达 `distance*sin`，缺这个常量偏移；
- 停机后 Cog 角度冻结，不模拟老版惯性衰减；
- 这些不影响 R3 架构验证，可在后续精修。
