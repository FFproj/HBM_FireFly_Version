# CMD-2026-10-22-006 推进到需要 runClient 测试

- 状态：✅ 已完成（用户 2026-10-22 runClient 世界内验收通过）
- 时间：2026-10-22

## 指令原文
> 推进到需要我rumclient测试

（理解为：继续推进，直到必须由用户 `runClient` 进世界验证为止。）

## 理解 / 范围
- 在 N3 诊断/外观基础上，补一个不依赖新 UI、但必须进世界才能验收的功能：**分析仪 sneeak-use 循环网络优先级**。
- 覆盖：能量接收优先级、流体储罐优先级、物品端点优先级；全部服务端字段 + 持久化。
- 完成后停止代码推进，给出世界内测试清单。

## 实际动作（本轮）
- `EnergyBlockEntity`：`cyclePriority()/energyPriority()`；`energyPriority` NBT 持久化。
- `HbmFluidTank`：`cyclePriority()`。
- `NetworkAnalyzerItem`：潜行右键目标机器/part（解析 master）循环对应优先级；tooltip 提示。
- 不改结算数学，只改优先级配置入口。

## 证据
- `hbm_work/logs/n0/n3f-{core-compile,core-publish,machine-publish,nuclear-compile,client-smoke,server-smoke}.log`
- 客户端冒烟 BUILD SUCCESSFUL；server `Done (18.544s)`、无类加载错误；devmonitor 全 0。
- `hbm_work/audit/n3f.tsv`、`分析/23_N3f分析仪优先级配置审计.md` — FAIL=0。

## 用户验收（2026-10-22）
> 完成，效果不错。

- 用户已 runClient 进世界验证本轮效果，判定通过；未报告失败项/崩溃。
- 覆盖：电缆 6 向外观、分析仪统计/粒子、端口 overlay、优先级循环与持久化（按测试清单）。
- 证据补记：`分析/24_runClient测试清单.md`；用户口头验收。

## 遗留 / 下一步
- 正式优先级 UI 仍在 UI 专项阶段。
- 端口方向箭头、专用配置器、N1/N2 全量世界验收、S6 规模基准仍待做。
