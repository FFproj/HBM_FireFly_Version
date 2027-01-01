# CMD-2026-11-09-335 mass_storage 实现

- 日期：2026-11-09
- 状态：✅ 完成；冒烟 4/4、gate/client PASS
- 关联：`分析/307`、`分析/308`

## 指令
> 骨架审计后开始实现 mass_storage（4 变体、3 槽库存、GUI、输出/提供、红石）。

## 产出
1. `MassStorageBlock`（VARIANT wood/iron/steel/desh，容量 100/10k/1M/100k）+ 4 个 `MassStorageItem`。
2. `MassStorageBehavior`：类型样本、库存计数、输入/输出、红石、自动化（插 0 抽 2）、NBT。
3. `MassStorageMenu`（176×221，5 数据槽，按钮）+ `MassStorageScreen`（库存文本 + 1/64/OUT）。
4. 注册（方块/物品/菜单/行为/屏幕/创造页）+ 资源（12 贴图、4 方块模型、16 blockstate、4 物品模型、4 池掉落、双语）。
5. `hbm_work/gen/smoke_mass_storage.sh` + `分析/308`。

## 验证
- `compileJava processResources`：BUILD SUCCESSFUL。
- `smoke_mass_storage.sh`：**4/4 PASS，0 failure**。
- `dev_gate.sh`：**PASS**（重生成 render_policy 后）。
- `smoke_client_render.sh`：**PASS**（62 descriptors）。
- 覆盖：124 → **125/129**。

## 备注
- 未移植：AE2/ROR/IControlReceiverFilter、lock/spiders；GUI 按钮改为 1/64/OUT 三键。
- `render_policy.tsv`、`分析/122`、`分析/98` 为生成文件，已重生成。
