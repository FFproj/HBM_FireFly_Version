# CMD-2026-11-28-769 MIRV 核对与 Volcano

- 时间：2026-11-28
- 用户指令：「继续」
- 关联：`分析/719`、`分析/718`

## 处理

1. 复查旧 `EntityMissileMirv`：只是双倍半径核爆，没有真正分导；
   当前实现已一致，更正审计中“MIRV 真正分导”的待做项。
2. 实现 Volcano：10 强度爆炸 + 3×3×3 magma（替代未注册的
   volcanic_lava_block）+ 中心 `volcano_core`。
3. 探针 `core=1 magma=26`。

## 验证

`dev_gate` / `smoke_hazard` / `smoke_client_render` 全 PASS；探针已删除。

## 剩余

雷达、成品导弹模型、发射台家族、穿梭粒子音效、61 涂装、缺失音效。
