# CMD-2026-11-09-329 卫星子系统 S2（卫星ID芯片 + 卫星ID管理器）

- 日期：2026-11-09
- 状态：✅ 完成；linker 冒烟 3/3、gate/client PASS
- 关联：`分析/300`、`分析/301`、`分析/303`

## 指令
> 继续卫星子系统 MVP：S2 sat chip 物品 + `machine_satlinker`（3 槽、GUI 176×166、频率复制/分配）+ smoke。

## 产出
1. `SatChipItem`（实现 core `ISatChip`，tooltip 卫星频率），注册 `sat_chip`（贴图/模型/创造页/双语文案）。
2. `SatLinkerBehavior`：槽 0→1 复制、槽 2 随机未占用频率（0..99999）、自动化只出不进
   （top=0/bottom=1/side=2）、`behavior.inventory` NBT。
3. `SatLinkerMenu`（44/80/116,35；176×166）+ `SatLinkerScreen`（`gui_linker.png`）+ 菜单/屏幕注册。
4. 方块模型改 `cube_bottom_top`（top/side 旧贴图），导入 `sat_chip.png`。
5. `hbm_work/gen/smoke_satellite_linker.sh`（复制/槽 2/随机频率）。
6. `分析/303` 记录行为、资源与验证。

## 验证
- machine `compileJava processResources`：**BUILD SUCCESSFUL**。
- `smoke_satellite_linker.sh`：**3/3 PASS，0 failure**。
- `dev_gate.sh`：**PASS**。
- `smoke_client_render.sh`：**PASS**（62 descriptors）。
- 覆盖：122 → **123/129**（`machine_satlinker` IMPLEMENTED）。

## 备注
- 槽 2 沿用旧版“每 tick 重新随机”的行为；值未变时不写 NBT。
- GUI 标题按框架使用方块名；旧 `container.satLinker` 文案未单独覆盖。
