# 分析/339 — `machine_satlink` 卫星地面站（2026-11-11）

> B3：雷达/卫星链路的最后一块地面设施。前置 `分析/333`（卫星命令面）、`分析/338`（雷达扫描带）。

## 1. 老版构成

| 老类 | 作用 |
|---|---|
| `MachineSatLink` | 2×7×2 dummyable（`{6,0,1,0,1,0}`：上 6、北 1、西 1）；芯片右键设频率；`printHook` 悬停面板 |
| `TileEntityMachineSatLink` | `freq` / `connected` / `info`；每 tick 判断是否在地表且有卫星；`networkPackNT(150)` |
| `RenderSatLink` | Base 静态；`Rotor` 绕 Y；`Dish` 绕 `(0, 7.375, 0)` 的 Z 轴俯仰 |

`connected` 的两个条件：

```java
this.connected = false;
if(worldObj.getHeightValue(xCoord, zCoord) <= yCoord)
    this.connected = dat.isFreqTaken(freq);
this.updateInfo(connected);   // sat.getInfo(world) → IChatComponent[]
```

客户端动画（只同步 `connected`，姿态由客户端自行逼近）：

```java
targetR = connected ? -15 : 0;      // rot
targetL = connected ? -45 : -85;    // lift
速度 0.25°/tick
```

## 2. 端口实现

### 2.1 方块与几何

- 新增 `machine_satlink`（`MachineRegistry` 130 台，`MachineRole.PASSIVE`，无 FE，与老版一致）。
- 占位：`MachineFootprints` → `(-1, 1, -1, 1)`（2×2，主块在东南角）；`MachineBoxes` →
  `{-1,0,-1, 1,7,1}`（2×2×7 实心，老版 cells 的并集）。
- 模型：`machine_satlink.obj`（上游取回，见 §2.5）顶点为 x/z **±1.5 且以原点为中心**，
  正对老版 2×2 footprint 的中心（主块西北角），因此**不需要额外平移**，只需应用
  方块朝向绕主块中心的旋转。

### 2.2 渲染

`render/machines/machine_satlink.json`：

- `static_groups: ["Base"]`（烘焙进方块模型）；
- `animated_groups`: `Rotor` 与 `Dish`，各绑定一个 CUSTOM 控制器
  （描述符引擎一分组一控制器，所以 `SatLinkController` 以组名构造两份）。

`SatLinkController` 复刻旧的变换顺序：

```java
translate(0.5,0,0.5); rotateY(-yRotation); translate(-0.5,0,-0.5);  // 方块朝向
rotateY(rot);                                                     // 旧 glRotated(rot,0,1,0)
translate(0,7.375,0); rotateZ(lift); translate(0,-7.375,0);       // Dish
```

`rot/lift` 用 `prev + (cur-prev)*partialTick` 插值，`prev/cur` 由 `clientTick` 每 tick 推进。

### 2.3 状态与同步

`SatLinkBehavior`：

- 服务端每 tick 重算 `connected = isOnSurface && SatelliteManager.isFreqTaken(freq)`，
  并且只在**状态变化时**或**每 150 tick**（旧 `networkPackNT(150)`）调用
  `sendBlockUpdated`，把 `freq/connected/info` 经 `getUpdateTag` 送到客户端。
- 客户端 `clientTick` 只做姿态逼近（0.25°/tick），与老版一致。
- 芯片右键：`ISatChip.getFreqS` → `freq`，聊天黄字 `Set frequency to N` + `techBleep`
  （旧 `MachineSatLink.onBlockActivated` 原文）。
- 老版无 GUI，端口同样 `hasMenu=false`。

### 2.4 悬停面板

老版 `ILookOverlay.printHook` 在准星上显示标题 / `freq` / `connected` / `info`。
端口没有通用 look-overlay 框架，新增 `SatLinkOverlayRenderer`：在
`RenderGuiOverlayEvent.Post(CROSSHAIR)` 时若准星指着地面站，就在准星右下角画
标题 + `Freq` + `Connected`（绿/红）+ `Satellite.info()` 的每一行。

`分析/333` 时 `Satellite` 没有 info 面，本次补进 core：

```java
public List<Component> info(Level level)   // 默认：类型对应的物品名
```

`HorizonsSatellite` 覆盖为「Gerald + READY/SPENT」（老 `SatelliteHorizons.getInfo`）。
激光的冷却行与矿工进度行没有移植——端口这两个卫星本身还没有对应状态字段，
等 S5 打磨时一起补。

### 2.5 资产来源

1.0.27 的 jar 里**没有** `satlink.obj` / `satlink.png`（HFR 源码有，发行包缺），
按 `hbm-upstream-assets` 的流程从 `api.github.com` 取回（master 分支），
再按端口命名规范落成 `models/machines/machine_satlink.obj` +
`textures/block/machine_satlink.png`，并用 `gen_group_models.mjs machine_satlink`
生成 `static/`、`animated/machine_satlink/{rotor,dish}.obj` 预切分资产。

### 2.6 配方

老 `AssemblyMachineRecipes`（100 tick / 1000 功率）：
16 `struct_scaffold` + 16 `plate_aluminium` + 3 `magnetron` + 1 `circuit_controller`
→ 1 台。端口写成 `data/hbm1201machine/recipes/assembly_machine_satlink.json`。

## 3. 已修复：模型不显示（2026-11-11 游戏内反馈）

**现象**：地面站放下后没有模型、也没有贴图。

**根因**：`machine_satlink.obj` 从 jar 取回时**没有 `usemtl` 行**。Forge 的
`ObjModel.ModelMesh#addQuads` 第一句就是 `if (mat == null) return;`——没有 `usemtl`
的面在烘焙时被整体丢弃，于是模型为空，日志里**没有任何错误**（客户端 gate 照常 PASS）。

端口其它能正常显示的模型（`radar_screen.obj`、`machine_radar.obj`、`machine_boiler.obj` …）
都带 `usemtl hbm`，这正是差异所在。

**修复**：

- `machine_satlink.obj` 增加 `usemtl hbm`，重新 `gen_group_models.mjs machine_satlink`
  生成预切分文件（static/animated 同样带 usemtl）；
- `audit_render.mjs` 增加守卫：任何 item model / 渲染描述符引用的 OBJ，若有 `f` 行
  却没有 `usemtl`，直接 **FAIL**（`bakes to nothing`），防止再次静默出现。

## 4. 与老版的已知差异

| 项 | 说明 |
|---|---|
| ROR / OpenComputers | 整条外部接口未移植（老版 `IRORInteractive`、`SimpleComponent`） |
| 激光/矿工 info 状态行 | 端口卫星暂无冷却/进度字段 |
| 连接判据 | 1.20.1 高度图会把地面站自身算进去（`getHeight` 返回自身 y+1），因此比较时 `-1`，等价于老版「非不透明方块不抬高度图」 |
| 方块朝向 | 采用端口统一约定（绕主块中心旋转），未逐像素对照老版 `rotate 180 + (dir+rot)*0.5`；2×2 footprint 位置一致，需游戏内确认正面朝向 |

## 5. 验证

| 项 | 结果 |
|---|---|
| core `publish --offline` | BUILD SUCCESSFUL |
| machine `compileJava processResources --offline` | BUILD SUCCESSFUL |
| nuclear / resource / addon `compileJava` | BUILD SUCCESSFUL |
| `dev_gate.sh` | **PASS**（registry=130 implemented=130 skeleton=0，render FAIL=0 WARN=17） |
| `dev_gate.sh --client` | **PASS**（64 个渲染描述符；`machine_satlink` 使用预切分 static/animated） |
| `smoke_satellite_types.sh` | **23/23 PASS**（新增：方块注册、连接 freq 202 的雷达卫星、info 行来自 `Satellite.info`） |

调试命令：`/hbm satellite debug satlink <x> <y> <z>` →
`freq=… connected=… surface=… height=… y=… freqTaken=… info=N`。

## 6. 游戏内确认

见 `分析/待办/2026-11-11_satlink地面站_游戏内验收清单.md`。
