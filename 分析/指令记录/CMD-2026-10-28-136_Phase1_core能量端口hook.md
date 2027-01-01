# CMD-2026-10-28-136 Phase 1：core 能量端口 hook

- 状态：✅ 完成；零回归验证 PASS
- 时间：2026-10-28
- 前置：CMD-2026-10-27-135（开发环境配置）
- 文档：`分析/183`、`分析/181`、`分析/182`

## 指令原文

> 开始

## 改动

只改 `hbm1.20.1_core/.../common/blockentity/EnergyBlockEntity.java`：

- 新增 `shouldRegisterEnergyTerminal()`（默认 `energy != null`）；
- 新增 `isEnergySideAllowed(@Nullable Direction side)`（默认 true）；
- `getCapability` 在能量 capability 前检查 `isEnergySideAllowed(side)`；
- `onLoad/setRemoved` 使用 `shouldRegisterEnergyTerminal()`；
- 未改 `AbstractMachineBlockEntity.onLoad` 调用顺序（`shouldRegisterFluidTerminal` 推迟到 Phase 3）。

## 验证

```text
core publish                         BUILD SUCCESSFUL
machine compileJava/processResources BUILD SUCCESSFUL
dev_gate --client                    PASS（29 descriptors）
smoke_a5_diesel                      PASS
smoke_a5_large_turbine               PASS
coverage                             61/135（不变）
```

日志：

- `hbm_work/logs/n0/client-render-20261028-082551.log`
- `hbm_work/logs/n0/a5-diesel-20261028-082634.log`
- `hbm_work/logs/n0/a5-large-turbine-20261028-082726.log`

## 提交

- commit：`22f916b`；
- tag：`phase1-core-hooks`；
- 快照：`hbm_work/backup/20261028-083123_phase1_done/src_snapshot.tar.gz`。

## 下一步

Phase 2：类型化 `PortCell` + 提取器/审计（`分析/181` §4 Phase 2）。
