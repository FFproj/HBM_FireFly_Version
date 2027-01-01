# 145 R4：press / epress 动画 + 缺失资产恢复

- 日期：2026-10-26
- 指令：**“按照你的计划进行，做到 18:30”**
- 范围：`machine_press`、`machine_epress`（R4 门/往复家族）
- 关联：`分析/144`（电弧炉）、`分析/146`（剩余资产缺口）

## 0. 过程：先发现资产缺口，再恢复

原计划先做 press，但本地 `_old-hbm-src` 与 `hbm-master.tar.gz` **缺少**：

- `models/press_body.obj`、`models/press_head.obj`
- `textures/models/press_head.png`、`textures/models/epress_head.png`

本地只有 `epress_body/head.obj`，且当前 port 的 `machine_press.obj` / `machine_epress.obj`
只包含 body（88/130 顶点，分别等于老 press_body/epress_body），**压头从未移植**。

于是通过 GitHub API 从上游仓库 `HbmMods/Hbm-s-Nuclear-Tech-GIT`（master）取回了：

| 文件 | 用途 |
|---|---|
| `models/press_body.obj` | press 机身 |
| `models/press_head.obj` | press 压头 |
| `textures/models/press_head.png` | `machine_press_head.png` |
| `textures/models/epress_head.png` | `machine_epress_head.png` |

- 上游 `press_body.png` / `epress_body.png` 与 port 的 `machine_press.png` /
  `machine_epress.png` **MD5 完全一致**，机身贴图无需替换；
- 取回的文件已回填到 `_old-hbm-src/.../models/` 与 port 的 `textures/block/`，保证后续可复现；
- `raw.githubusercontent.com` 在本机不可达，使用 `api.github.com/contents`（base64）下载。

## 1. 老渲染器与坐标换算

老 `RenderPress` / `RenderEPress` 的压头是独立模型 + 独立贴图，按 progress 下移：

```text
p = renderPress / maxPress
head translate y = clamp(1 - p, 0, 1) * 0.875
```

- press body：`translate(x+0.5, y, z+0.5)`，然后 `rotate 180Y`；
- press head：`translate(x+0.5, y, z+0.5)`，`scale(0.99,1,0.99)`，**没有** 180Y；
- epress body/head：同样的 `180Y + metadata` 旋转链，head 额外 `translate y+1`。

### 烘焙到 port 模型

port 模型 = 老模型 `+0.5`（x/z），已由 R1 验证；把压头烘到**空闲位置**，动画只用 progress
向下移动 `-0.875`：

| 机器 | Body | Head |
|---|---|---|
| press | `(x+0.5, y, z+0.5)` | `(0.5-0.99x, y+0.875, 0.5-0.99z)`，法线 `(-nx, ny, -nz)` |
| epress | `(x+0.5, y, z+0.5)` | `(x+0.5, y+1.875, z+0.5)` |

生成结果：

- press Head bbox `0.13,1.88,0.13 .. 0.87,2.88,0.87`；
- epress Head bbox `0.40,1.88,0.13 .. 0.90,2.88,0.88`。

两者空闲高度一致（1.88..2.88），与老版 `body y 0..3 + head y 1.875..2.875` 对齐。

生成器：`hbm_work/gen/gen_press_models.mjs`（输出 `machine_press.obj` / `machine_epress.obj`，
组 `Body` + `Head`，材质 `body` + `head`）。

## 2. 多材质

- `machine_press.mtl` / `machine_epress.mtl` 改为两个 `newmtl`：
  - `body` → 原机身贴图；
  - `head` → 新增 `machine_press_head` / `machine_epress_head`；
- OBJ 面使用 `usemtl body` / `usemtl head`；
- descriptor `materials` 同时登记两者（`cutout`，`cull=true`，与老版 GL_CULL_FACE 一致）。

## 3. Descriptor 与资产

- `render/machines/machine_press.json`、`machine_epress.json`：
  - HYBRID；static `Body`；animated `Head`；
  - `mode=progress`，`axis=Y`，`distance=-0.875`，`state=progress`；
- block model 加 `machine` / `namespace`，启用预拆分查找；
- `gen_group_models.mjs` 生成：
  - `models/machines/static/machine_press.obj`（Body）
  - `models/machines/animated/machine_press/head.obj`
  - epress 同理。

## 4. 行为状态

`MachinePressBehavior` / `ElectricPressBehavior` 实现 `MachineRenderStateSource`：

```text
renderProgress() = press        (0..200)
renderDuration() = 200
renderWorking()  = press > 0 || retracting
```

- 旧版 `renderPress` 的客户端插值由通用 progress 同步替代；
- 同步阈值：progress 分 16 桶，工作时常有变化，实际约每 tick 发包，压头不会明显跳变；
- `press` 到 200 时压头完全压下，回程时随 press 下降而抬起。

## 5. 验证

- `core publish`：BUILD SUCCESSFUL（aux 通道、LID/OSCILLATE_ROT 已在 `分析/144`）；
- `machine compileJava processResources`：BUILD SUCCESSFUL；
- `audit_render.mjs`：`FAIL=0`（press 的旧组名 WARN 来自策略表，见 §6）；
- 客户端启动：`smoke_client_render.sh` PASS
  （`hbm_work/logs/n0/client-render-20261026-152424.log`）：
  - `Loaded 11 machine render descriptors`；
  - `Using pre-split grouped model ... machine_press.obj ... groups=[Head]`；
  - `machine_epress.obj ... groups=[Head]`；
  - 无 descriptor/bake/controller 异常；
- 服务端处理冒烟：`smoke_r4_processing.sh` PASS
  （`hbm_work/logs/n0/r4-processing-20261026-152801.log` / `.rcon.txt`）：
  - press：煤 8→7，模具 Damage 3，输出 3×`circuit_silicon`；
  - epress：输出 4×`circuit_silicon`，模具 Damage 4；
  - `/hbm renderstate`：`machine_press progress=200/200 display=1x Silicon Billet`；
  - 无 tick 异常，progress 状态源不影响加工；
- 视觉冒烟：
  - `r4-world-20261026-155103.png`：平地世界三台同框，arc/press/epress 均正常渲染，
    无紫黑/缺失贴图；
  - `r4-visual-press-20261026-155600.png`：press 机身 + 压头可见；
  - epress/arc 的单机自动截图受 quick-play 出生点朝向影响未入镜（日志仍 PASS），
    以三台同框图和 `分析/147` 人工验收为准。

## 6. 已知遗留

1. **压台物品展示已补**：通用 `display_item` 能力见 `分析/148`；两个 descriptor 已配置，
   输入槽物品会同步并渲染在压台上，位置/缩放为首轮经验值，可能需要微调；
2. **策略表已修正**：`gen_render_policy.mjs` 增加 `INFO_OVERRIDES`，press/epress 记为
   `Body` + `Head`；审计 WARN 已从 11 降到 7（剩余为 fracking/fluidtank/orbus/addon 已知项）；
3. **item 模型**：`models/item/machine_press.json` 仍指向完整 OBJ，包含 Head；旧的
   `renderInventory` 缩放/平移未逐项复刻，待视觉回归；
4. 压头动画不做旧版 `renderPress` 的 approach 插值（用 progress 同步 + partialTick 替代）。

## 7. 游戏内验收点

见 `分析/147_R系列测试清单.md` 的 R4-press 章节。
