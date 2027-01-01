# CMD-2026-11-04-251 对齐批次 2b：MenuDataBuilder 推广（Shredder / GasFlare）

- 日期：2026-11-04
- 状态：✅ 完成；dev_gate + shredder/flare 冒烟（含菜单探针）PASS
- 关联：CMD-250、接续卡 17 §7

## 1. 动作

| 菜单 | 迁移内容 |
|---|---|
| `ShredderMenu` | 5 个数据槽（power low/high、progress、gearLeft、gearRight）改用 `MenuDataBuilder`；删除 `ShredderData` |
| `GasFlareMenu` | 7 个数据槽（power、tank amount、fluid id、on、burn）改用 `MenuDataBuilder`；删除 `FlareData`；阀/点火按钮不变 |
| 冒烟探针 | `smoke_shredder.sh` 增加 `/hbm gui probe`：`custom menu ShredderMenu data=5` + power>0；`smoke_flare.sh` 增加 `custom menu GasFlareMenu data=7` + on/burn=1 + amount>0 |

## 2. 验证

| 项 | 结果 |
|---|---|
| machine `compileJava` | PASS |
| `dev_gate.sh` | PASS |
| `smoke_shredder.sh` | PASS；新探针 `power=9100` |
| `smoke_flare.sh` | PASS；新探针 `amount=2890, on/burn=1` |
| `audit_api_alignment.mjs --check` | PASS；`menu.dataBuilder` 1/46 → **3/46** |

## 3. 下一步

继续逐菜单迁移（建议先做有现成冒烟的：`BarrelMenu`、`OilWellMenu`、`TurbofanMenu`），每批
补 `/hbm gui probe` 断言；或转做 `MachineAutoOutput` / `MachineItemInteractions`。
