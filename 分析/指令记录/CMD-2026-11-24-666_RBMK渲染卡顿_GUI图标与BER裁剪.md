# CMD-2026-11-24-666 RBMK 渲染卡顿：GUI 图标与 BER 裁剪

- 时间：2026-11-24
- 用户原文：「目前，rbmk 渲染的问题依然严重」；追问后选择「在看向和在物品栏里查看的时候卡顿严重」
- 关联：`分析/628`、`601`、`603`、`605`、`606`、`622`–`625`

## 我的理解 / 范围

1. 先复现并区分“世界看向”和“物品栏查看”两条渲染路径，不继续凭猜测调性能；
2. 只改客户端渲染与 BER 调度，不改 RBMK 物理/数据；
3. 保持手部/掉落物的完整 3D 图标，物品栏允许低模化。

## 实际过程

1. 临时探针 `RbmkGuiPerfProbe` 在测试界面每帧渲染 36 个 RBMK 物品：
   **34 FPS**（同一界面空列表 64 FPS）→ 确认物品栏是主因；
2. 静态定位：
   - 29 个物品共用 BEWLR，控制台图标 `rbmk_console.obj` 单次 5,148 面；
   - `builtin/entity` 默认 `gui_light` 使 GUI 逐物品切换平面/3D 光照；
   - `RbmkColumnModels.type()` 每次新建 `RenderType`，无法合批且持续分配；
   - 大堆内每格柱体都调度 BER，包括被上方柱体遮住的格子和无盖被动柱。
3. 修改：
   - `RbmkItemRenderer` 增加 `context == GUI` 低模分支：柱体 3 段（被动 2 段）、
     side|top 合并贴图、控制台/起重机/装料机盒体、仪表只画外壳；手部/掉落物保持完整；
   - 新增 18 张 `*_fast.png`（32×16 side|top 拼接）；
   - `rbmk_3d_base.json` 加 `"gui_light": "side"`；
   - `RbmkColumnModels` 缓存 `ResourceLocation`/`RenderType`，新增 `blockTexture` 别名；
   - `RbmkColumnRenderer.shouldRender` 跳过有上方柱体的燃料/控制/装料机格，以及
     无盖无管道的被动柱格。
4. 世界侧 `RbmkPerfProbe`（900 格带燃料 + 3 控制台）复测：看向 64.4 FPS、看天 65.0，
   服务端 6.93 ms。

## 验证

| 项 | 结果 |
|---|---|
| 36 个 RBMK 物品 GUI | **34 → 60 FPS**（空界面 64） |
| 900 格看向 / 看天 | **64.4 / 65.0 FPS**，服务端 6.93 ms |
| 截图 | `run/screenshots/rbmk-gui-fast.png` |
| `compileJava` | PASS |
| `dev_gate.sh` | PASS |
| `smoke_hazard.sh` | PASS（0 failures） |

## 结果 / 证据

- 物品栏不再逐帧跑完整 OBJ：控制台从 5,148 面降到 6 面，柱体从约 594 面降到 14 面；
- 世界的 BER 从“每格都跑”降到“只有顶格/有盖/有仪表的格”；
- 手部/掉落物仍是完整 3D，物品栏为低模轮廓。

## 遗留 / 下一步

1. 若用户要求物品栏也保持完整 3D，应改为预烘焙 `BakedModel`（一次生成，物品渲染
   不再进 BEWLR），而不是恢复逐帧 OBJ；
2. 31×31 级压力场景仍按 606 的结论只保留 P3 项；
3. 通讯/ROR 与 RTG 批次仍后置/暂停，本次未改动。
