# 2026-10-25 machine_pyrooven（热解炉）暂缓原因与依赖

- 状态：☐ 暂缓（等待依赖）
- 来源：A1 收尾时评估；先做焦化塔（`machine_coker`），热解炉暂不做
- 相关：`分析/111`、`分析/112`、`分析/116`

## 为什么暂缓

老版 `TileEntityMachinePyroOven` 比焦化塔复杂得多：

1. **配方系统**：`PyroOvenRecipes` 同时支持「流体输入 + 物品输入」和「流体输出 + 物品输出」，
   还有多输入/多输出、持续时间（秒）、物品/流体的可选组合；需要新的 recipe matcher。
2. **升级槽**：槽 4/5 的 speed/power/overdrive 升级会影响进度与耗电；我们的升级系统尚未扩展到该机器。
3. **10M FE / 10k 每次**，能量与升级缩放公式 `consumption * (speed+1)^2 / (powerSaving+1)`。
4. **配方依赖未移植内容**：
   - 基岩矿（BedrockOreNew）5 种等级 × 14 类型 → 大量物品；
   - `solid_fuel` / `solid_fuel_bf` 物品与燃料燃烧值；
   - `ingot_tungsten_carbide`、`powder_ash`（SOOT）等；
   - 部分气体/化学品（syngas、coal gas、titanium tetrachloride、chlorine 等，部分已有）。
5. **6 槽 + 2 罐 + 通风/污染/音频/粒子**；GUI 176×?（`gui_pyrooven.png`）。
6. 老版 `getPorts()` 5 个端口（`rot` 方向），需要核实切片/端口帧。

## 依赖清单

- [ ] 基岩矿物品体系（BedrockOreNew）或明确裁剪
- [ ] `solid_fuel` / `solid_fuel_bf` 物品
- [ ] `powder_ash`（SOOT）/ `ingot_tungsten_carbide`
- [ ] 升级槽机制接入（speed/power/overdrive）
- [ ] 多输入/多输出 recipe matcher + 持续时间
- [ ] 端口帧/切片核对

## 建议

- 先继续 A2 电解机产氢 → A3 加氢处理；
- 等基岩矿/升级系统批次完成后，再回来做热解炉；
- 如果只想先跑「煤→合成气/氢」简化版，可裁剪成 2-3 条固定配方，但需用户确认是否接受偏离老版。
