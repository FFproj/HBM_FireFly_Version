# 187 Phase 4a：精确端口数据审计

- 日期：2026-10-28
- 状态：✅ 提取/审计完成；位置与类型修正留到 4b
- 关联：`分析/181` Phase 4、`CMD-2026-10-28-139`

## 1. 提取结果

新增 `hbm_work/gen/extract_typed_ports.mjs`：按 SOUTH 帧（dir=SOUTH, rot=EAST）求值旧版
`getPowerPorts/getFluidPorts`（TurbineGas 用 `getPorts`），输出
`hbm_work/ports/old_typed_ports.tsv`（69 条：industrial 7、turbinegas 6、chungus 4、
chemical_factory 52）。

关键点：旧版 **同一个 cell 可以同时是电力口和流体口，但连接方向不同**：

```text
chemical_factory 1,0,2   ENERGY dir=SOUTH
chemical_factory 1,0,2   FLUID  dir=EAST
```

因此端口模型需要保留“每类型的方向”，不能只保留一份方向并集。

## 2. 位置审计

新增 `hbm_work/gen/audit_port_positions.mjs`，对比旧精确数据与
`MachinePorts.java` / `MachinePortDirections.java` / `old_port_types.tsv`：

```text
issues=34
```

### chemical_factory（30 项）

- 类型错：`±1,0,±2` 应为 ENERGY（当前 BOTH）；`±2,0,±1` 应为 BOTH（当前 ENERGY）；
  顶部 `±2,2,*` 应为 ENERGY（当前 FLUID/BOTH）；
- 缺 cells：顶部 `±2,3,-2..2` 10 个 FLUID（当前完全没有，y=3 在 slice 外）；
- 缺 cells：`±3,0,±1` 4 个 FLUID（slice 外）；
- 即当前 26 cells 只覆盖 power y0 16 + top y2 10，缺 fluid 顶部/两侧共 14 个。

### turbinegas（2 项）

- 旧西侧流体口 `-5,1,0`（dir WEST）缺失；
- 当前 `-4,1,0` 是人工内移的替代，应删除并恢复 `-5,1,0`。

### industrial_turbine / chungus

- 无差异（cells/type/dirs 全部匹配）。

## 3. 方向语义

`PortDef.make(x,y,z,dir)` 的连接点是 `cell + dir`；管道/电缆放在 `cell + dir`，
查询该 port cell 的 capability 时 `side = dir.getOpposite()`（从管道看向 port cell）。

Phase 4b 需要在 `CableBlock/FluidPipeBlock` 增加“世界方向 ∈ 端口方向”的检查，
并处理每类型方向（同一 cell ENERGY/FLUID 不同方向）。

## 4. 4b 待办

- 更新 `old_port_types.tsv`：chemical_factory 精确类型；turbinegas 西侧改 `-5,1,0`；
- 更新 `MachinePorts` / `MachinePortDirections`（或新增 extra cell 表）；
- slice 外 cells（chemical_factory 14 个、turbinegas 1 个）放不可见扩展 part；
- `PortCell` 支持每类型方向；连接判断按 worldDir/facing；
- 重新运行 position audit 至 `issues=0`；
- 更新 `smoke_port_types` 使用真实方向（工业汽轮机流体口是 EAST，不是南面）；
- 全量回归。

## 5. 验证

```text
extract_typed_ports   69 entries
audit_port_positions  issues=34（预期；4b 修）
现有 dev_gate/回归    仍全绿（本阶段未改运行时）
```
