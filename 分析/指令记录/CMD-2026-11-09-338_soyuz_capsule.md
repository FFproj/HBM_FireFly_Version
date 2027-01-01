# CMD-2026-11-09-338 soyuz_capsule

- 日期：2026-11-09
- 状态：✅ 完成；胶囊冒烟 2/2、gate/client PASS
- 关联：`分析/307`、`分析/310`、`分析/311`

## 指令
> 继续 soyuz_capsule：19 槽容器 + 176×168 GUI + 已有 OBJ（再入实体后置）。

## 产出
1. `SoyuzCapsuleBehavior`：19 槽（18 货物 + 1 模块）+ GUI + NBT。
2. `SoyuzCapsuleMenu`（货物槽 44..134 × 17/35/53、模块槽 8,35、玩家背包 84/142）+ `SoyuzCapsuleScreen`。
3. 注册菜单/屏幕/行为、`MachineGuiTextures.SOYUZ_CAPSULE`。
4. `hbm_work/gen/smoke_soyuz_capsule.sh` + `分析/311`。

## 验证
- `compileJava processResources`：BUILD SUCCESSFUL。
- `smoke_soyuz_capsule.sh`：**2/2 PASS，0 failure**。
- `dev_gate.sh`：**PASS**。
- `smoke_client_render.sh`：**PASS**。
- 覆盖：127 → **128/129**（仅剩 conveyor_press）。

## 备注
- 再入/降落/降落伞实体未做；方块目前是容器空壳。
