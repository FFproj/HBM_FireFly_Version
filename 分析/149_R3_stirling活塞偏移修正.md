# 149 R3 精修：stirling 活塞 +0.125 常量偏移

- 日期：2026-10-26
- 指令：**“按照你的计划进行，做到 18:30”**
- 范围：`machine_stirling`、`machine_stirling_steel`、`machine_stirling_creative`
- 关联：`分析/137` §6（已知简化第 1 条）

## 0. 老版公式

```java
GL11.glTranslated(Math.sin(rot * Math.PI / 90D) * 0.25 + 0.125, 0, 0);
```

R3 的 `OSCILLATE` 只表达 `distance * sin(phase)`，缺了 `+0.125`，所以活塞整体偏 -0.125。
137 已登记为“不影响架构、后续精修”的项。

## 1. 修改

- `AnimationGroupSpec` 增加 `offset`（默认 0，additive，不升 schema）；
- parser 接受 `"offset"`，未知字段 WARN 列表同步；
- `OscillateTranslationController`：

```java
distance * sin(phase) + offset
```

- 三个 stirling descriptor 的 Piston 加 `"offset": 0.125`。

## 2. 兼容性

- 其它 `oscillate` 组没有 offset，默认 0，行为不变；
- `PROGRESS` / `LID` / `CONTINUOUS` / `OSCILLATE_ROT` 不使用 offset；
- 以后若某台机器的老公式是 `a*sin + b`，直接写 `distance=a, offset=b`，不需要 CUSTOM。

## 3. 验证

- core `publish`：BUILD SUCCESSFUL；
- machine `compileJava processResources`：BUILD SUCCESSFUL；
- `audit_render.mjs`：`FAIL=0`；
- 客户端启动：`smoke_client_render.sh` PASS
  （`hbm_work/logs/n0/client-render-20261026-153804.log`，`Loaded 11 machine render descriptors`）；
- 游戏内：三个 stirling 的 Piston 应在活塞腔中线上往复，不再整体偏一格的四分之一。

## 4. 游戏内验收

见 `分析/147` 2.1.3 与 2.1.1；重点看活塞行程两端是否对称、是否与缸体同心。
