# CMD-2026-11-05-276 采矿批次 2：基岩矿处理机（machine_ore_slopper）

- 日期：2026-11-05
- 状态：✅ 完成；machine 新增行为/菜单/屏幕，无核心改动；构建链 + 冒烟 + gate + audit PASS
- 关联：`分析/259`、接续卡 33 §2、`分析/258`、`分析/240`

## 1. 动作

实现 `machine_ore_slopper`（此前为 SKELETON，资产已存在）：

- `OreSlopperBehavior extends ProcessingMachineBehavior`：11 槽（0 电池、1 识别器、
  2 基岩矿、3–8 产出、9–10 升级）；16k 水罐 → 16k slop 罐；100k FE；
  `200 + 100*SPEED + 200*EFFECT` FE/t；`600 - 150*SPEED` tick；
  每轮 1 矿 + 1,000 水 → 1,000 slop + `fragment_<material>`；EFFECT 每级 +10%，小数累积。
- `OreSlopperMenu`：`MenuDataBuilder` 13 个数据槽（能量/水/slop/进度/时长/耗电/运行/两个流体 id）。
- `OreSlopperScreen`：`gui_ore_slopper.png` 176×204；水/slop 罐、能量条、向上进度条、就绪图标。
- `ModMenus`、`ClientSetupEvents`、`CommonSetupEvents` 注册。
- 新增 `hbm_work/gen/smoke_ore_slopper.sh`。
- 8 端口沿用现有 `MachinePorts`/`MachinePortDirections`；BOTH 收发器，按罐角色登记流体。

## 2. 验证

| 项 | 结果 |
|---|---|
| core publish / resource publish / machine / nuclear / addon | PASS |
| `smoke_ore_slopper.sh`（新增） | PASS 10/10 |
| `smoke_bedrock_ore.sh` | PASS |
| processing_batch / r4_processing / shredder / render_state | PASS |
| 全量 16 项回归冒烟（含 client_render） | PASS |
| `dev_gate.sh` | PASS |
| `audit_api_alignment.mjs --check` | PASS |

覆盖 81 → **82/135**；`behavior.processing` 12 → **13/69**，
`menu.dataBuilder` 45 → **46/47**，`itemInteractions` 32 → **33/69**。

## 3. 下一步

`machine_excavator`（见接续卡 34）：14 槽、1M FE、10k FE/t、16k 流体、钻头/破碎/围墙/
矿脉/精准采集开关，依赖 `barricade`、`BlockDepth`、集装箱/传送带交互。旧类 930 行，
建议先做“钻探 + 基岩矿收获”最小闭环，再补围墙/矿脉。
