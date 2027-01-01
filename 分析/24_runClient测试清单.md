# 24 runClient 世界内测试清单（2026-10-22）

> **结果：用户 2026-10-22 已 runClient 验收通过（“完成，效果不错”），未报告失败项。** 本清单保留为回归测试用例。
>
> 当前代码已到“必须进世界验证视觉/交互/持久化”的节点。以下是按依赖顺序的测试步骤；通过后把结果/截图/日志回填到 `分析/指令记录/CMD-2026-10-22-006_推进到runClient测试.md`。

## 0. 启动

```bash
export JAVA_HOME="C:/Users/Administrator/curseforge/minecraft/Install/runtime/java-runtime-gamma/windows-x64/java-runtime-gamma"
cd "C:/Users/Administrator/Desktop/HBM-1.20.1重置方案/hbm1.20.1_machine/hbm1201machine"
export JAVA_TOOL_OPTIONS="-Xmx2G -XX:MaxMetaspaceSize=768m"
./gradlew runClient
```

进入一个测试世界（创造模式）。创造标签 `HBM Machine` 里应有：
- `Network Analyzer`（网络分析仪，旧 `power_net_tool` 贴图）
- `Cable` / `Cable MV/HV/EV`
- `Fluid Pipe` / `Item Pipe` / `Item Endpoint`

## 1. 电缆 6 向外观

1. 放一段直线电缆：应显示 core + 两端臂，不再是整方块。
2. 放 T 形/十字/竖直电缆：对应方向长臂。
3. 拆掉一端：该臂应立即消失。
4. 电缆接发电机/用电器（有 FE 能力的方块）：应朝该方块长臂。
5. 电缆贴普通石头/玻璃（无 FE 能力）：不应长臂。
6. 走上去：碰撞是 core+臂的细线框，不是整方块。

## 2. 分析仪：统计 + 粒子

1. 手持 `Network Analyzer` 右键电缆：
   - 聊天栏出现 `[Net] ENERGY nodes=... components=... foreign=... last=... total=...`
   - 网络节点周围出现黄色粒子（能量网）。
2. 对流体管道右键：蓝色粒子 + `FLUID fluid=...`；物品端点：橙色。
3. `/hbm net stats` 应显示同样的 last/total；`/hbm net stats reset` 清零。
4. 让发电机给机器供电，`last/total` 应增长。

## 3. 分析仪：端口 overlay

1. 手持分析仪，准星看向一台机器（如 `machine_fluidtank`、`machine_stirling`、`heater_electric`）：
   - 机器端口格出现金色线框。
   - 有方向的端口额外出现**青色短箭头**，指向 outward 面。
2. 旋转机器（扳手/重新放置朝向）：
   - 端口框与青色箭头应随 FACING 旋转到正确格/方向。
3. 看向没有 `MachinePorts` 条目的机器：不显示框（正常）。
4. 看向非机器方块：不显示框。
5. 已知不完整：`machine_diesel` 的 `around` 六向、`rot`/`meta` 端口只有框无箭头（正常）。

## 4. 分析仪：优先级配置（潜行右键）

1. **能量优先级**：
   - 潜行右键一台有 FE 缓冲的机器（如电炉/电池/发电机）。
   - 动作栏显示 `Energy priority: LOW/NORMAL/HIGH/...`，连续右键循环。
   - 两台接收机抢电时，高优先级应先充满（可用两个电池/机器观察）。
2. **流体罐优先级**：
   - 潜行右键 `machine_fluidtank`（或它的 part 格）。
   - 动作栏显示 `Tank priority: ...`。
   - 两个储罐同时接同一管道时，高优先级先接收。
3. **物品端点优先级**：
   - 潜行右键 `item_endpoint`，动作栏显示 `Endpoint priority: ...`。
   - 多个 INSERT 端点时，高优先级先收。
4. **持久化**：
   - 设置一个非 NORMAL 的优先级，退出世界再进。
   - 再潜行右键一次，应从上次的下一级开始（说明已保存）。
   - 能量优先级存在 BE NBT `energyPriority`；流体罐在 behavior `tankPriority`；端点 `priority`。

## 5. 外部互操作（若装了其它模组）

1. HBM 电缆贴外部 `IEnergyStorage` 方块：分析仪应显示 `foreign=1`，外部机器应能收到电。
2. HBM 流体管贴外部 `IFluidHandler` 方块：应能灌/抽。
3. 拆掉外部方块或电缆：`foreign` 计数应下降，不能残留。

## 6. 需要重点观察的已知风险

- 端口 overlay 的**方向**尚未实现：当前只画格，不画箭头。
- 端口格 overlay 依赖 `MachinePorts` 数据；如果某台机器端口位置看起来不对，记录机器 id + 截图。
- 优先级是“接收端”语义；发电机（纯 source）循环优先级没有可见效果，属正常。
- 端点过滤/顺序/tier 仍无 UI（D19）；分析仪只循环 priority。
- 电缆臂连接判定 = 相邻电缆或实际暴露 `IEnergyStorage`；如果机器只有端口格暴露能力，非端口外壳不会长臂，这是预期。

## 7. 回填

测试后请把以下内容写回 `CMD-2026-10-22-006`（或直接告诉我）：
- 每项 PASS/FAIL；
- 失败项截图/坐标/机器 id；
- `run/devmonitor-profile.json` 是否 `findings/byException` 非空；
- 崩溃日志 `crash-*.txt` 路径（如有）。
