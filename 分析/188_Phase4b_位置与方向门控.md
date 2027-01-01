# 188 Phase 4b：位置保真与方向门控

- 日期：2026-10-28
- 状态：✅ 完成；position audit 归零，全量回归 PASS
- 关联：`分析/187`、`分析/181` Phase 4、`CMD-2026-10-28-140`

## 1. 数据修正

| 机器 | 修正 |
|---|---|
| `machine_turbinegas` | 西侧流体口从人工内移的 `-4,1,0` 恢复为旧版 `-5,1,0`（WEST）；作为 slice 外扩展 part |
| `machine_chemical_factory` | 26 → **40 cells**：补顶部 y=3 的 10 个 FLUID、`x±3` 的 4 个 FLUID；类型改为 4 个 inner ENERGY、顶部 y=2 10 个 ENERGY、y=3/x±3 14 个 FLUID、y=0 其余 12 个 BOTH |
| `machine_industrial_turbine` / `chungus` | 无变化（审计已一致） |

`MachinePortTypes` 重新生成（59 条）；`audit_port_positions` **issues=0**。

## 2. Slice 外扩展 part

- `MachinePortViews.extraCells(machine)`：端口表中不在 slice manifest 的 cells
  （turbinegas 1 个、chemical_factory 14 个）；
- `MachinePortViews.placementCells(machine)`：slice cells + 扩展 cells，去重；
- `MachineBlock`（放置检查/成形）、`MachineBlockEntity`（自愈/拆解）、
  `MachineChunkEvents`、`StressCommandEvents` 全部改用 `placementCells`；
- 扩展 cell 不在 `SliceManifests.SOLID`，`cellShape` 返回空 → 无碰撞；
- 两个机器都在 `WHOLE_RENDERED`，part 渲染 INVISIBLE → 无模型/无重复；
- part 仍正常注册网络节点、暴露 capability、无掉落。

## 3. 方向门控

- `MachinePortViews.allowsFace(machine, cell, type, worldDir, facing)`：
  - 先检查端口类型；
  - `MachinePortDirections` 的 canonical SOUTH dirs 经 `MultiblockHelper.rotation(facing)` 旋转；
  - 世界方向匹配才允许连接；
- `CableBlock` / `FluidPipeBlock` 对 part 和显式端口 master 都调用 `allowsFace`；
- 连接点语义：`worldDir = direction.getOpposite()`（`direction` 是管道→机器，旧 connDir 是机器→管道）；
- `smoke_port_types` 改用真实方向：工业汽轮机流体口 `(1,0,3)` 是 EAST，电缆/管道放在 `(6,-60,7)`。

## 4. 验证

```text
dev_gate.sh                          PASS
  render/multiblock                  FAIL=0（15 条 extension port WARN）
  port type audit                    FAIL=0 WARN=0
  port position audit                issues=0
smoke_port_types                     PASS（类型 + 方向）
smoke_a5_gas_turbine                 PASS（含 -5,1,0 扩展 part）
smoke_a4_chemfactory                 PASS（40 cells/扩展 part）
smoke_a4_chemplant                   PASS
smoke_a5_industrial_turbine          PASS
smoke_a5_chungus                     PASS
smoke_a5_barrel                      PASS
smoke_a5_diesel                      PASS
smoke_a5_large_turbine               PASS
smoke_a5_solar_boiler                PASS
smoke_a5_hephaestus                  PASS
dev_gate --client                    PASS（29 descriptors）
coverage                             61/135（不变）
```

## 5. 已知限制

- `PortCell` 仍是“每 cell 一份方向”（`allowsFace` 用方向并集）；当前四个分离式机器中，
  同一 cell 的 ENERGY/FLUID 方向相同（审计未报 DIRS 差异），所以暂不需要每类型方向。
  若未来出现同 cell 不同类型不同方向，需把方向表拆成 `(cell,type)→dirs`；
- 扩展 part 本身不可见、无碰撞，但会占位（与旧版 makeExtra 一致）；
- 化工厂顶部 power y=2 与 fluid extension y=3 是上下相邻的两个 port cell，需在游戏内
  确认电缆/管道均能在各自 cells 正确连接；
- overlay 现在会显示扩展 port 的盒子/箭头。

## 6. 下一步

Phase 5：全量门禁/回归收口、169 测试清单端口项更新、文档/记忆收尾；之后恢复新机器开发。
