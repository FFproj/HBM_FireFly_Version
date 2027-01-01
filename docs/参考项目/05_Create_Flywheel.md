# Create / Flywheel：实例化的工程化实现

- 仓库：`Creators-of-Create/Create`（分支 `mc1.20.1/dev`）、`Engine-Room/Flywheel`
- 许可：Create **代码 MIT / 资产 All Rights Reserved**（`LICENSE.md` 明确分界）；Flywheel **MIT**
- 本轮**没有**逐文件抓取 Create 源码；本文的 Flywheel 部分来自 `hbm_work/tmp/comunity/repos/GemRender-main` 里随附的 Flywheel 源码与 `分析/682` 的核对。

## 它解决什么问题

Create 的齿轮、传送带、机械臂、列车都是"同一模型、大量副本、每副本不同姿态/相位"。
这正好是实例化渲染的适用场景：几何上传一次，每帧只写实例数据。

## 关键结论（已核对）

| 事实 | 出处 |
|---|---|
| Flywheel 按**区块 section** 收集 BlockEntity 并创建 Visual | `GemRender-main/src/flywheel/.../BlockEntityStorage.java:55` |
| Instancer 键 = `(environment, instance type, model)`，同模型所有副本共享一个 instancer | `InstancerKey.java:8`、`InstancedDraw.java:18-27` |
| render origin 与相机距离 > **256 格**时整批 `recreateAll`，所有 Visual 构造函数重跑 | `VisualizationManagerImpl.java:115-118`、`Backends.java:20/29` |
| Iris/Oculus 开启光影包时，instancing 与 indirect 两个后端**都 stand down** | `Backends.java:22/40`、`ShadersModHelper.isShaderPackInUse()` |
| Flywheel 没有"静态方块"路径：仍要每方块一个 BlockEntity + Visual + Instance | `VisualizationHelper.java:140-154` |
| 实例数据量：`TRANSFORMED` 约 64 B、`SKINNED` 约 124 B 每副本 | `GemRenderInstanceTypes.java:34-54` |

## 可借鉴

1. **"几何一次上传，每帧只写实例"** 的思想——但我们已经用更轻的方式实现同一目标：
   静态网格（`分析/社区版借鉴` P0）与区块烘焙。
2. **按模型分组、共享 draw**：如果将来真要做实例化，分组键应是 `(模型, 材质)`，而不是每方块一次 draw。
3. **显式的"每帧变化量"设计**：Create 的动画是"相位 = f(世界时钟, 位置)"，不存状态、不写每帧数据。
   我方 RBMK 的 Cherenkov/液面如果也做成闭式函数，可以完全避开每帧重建顶点。

## 不可借鉴

- **不引入 Flywheel 依赖**：强制客户端依赖、光影下停摆、无静态方块路径、Create 自带版本会顶替、LGPL/MIT 混合依赖管理成本；
- **不复制 Create 资产**（All Rights Reserved）；
- **不学它的"每方块一个 Visual"**：我们的目标是让静态机器连 BE 渲染都不进，方向相反。

## 对我方的落点

| 决策 | 结论 |
|---|---|
| 是否用 Flywheel 做实例化 | **否**（理由见 `分析/682` §5.5、`分析/社区版借鉴` §3） |
| 若将来需要实例化 | 自建 VAO/VBO + 实例流 + 自有 shader，flush 点挂在 `AFTER_BLOCK_ENTITIES` |
| 动画设计 | 优先"闭式函数 + 少量 uniform"，而不是每帧重建顶点 |

## 证据

- `hbm_work/tmp/comunity/repos/GemRender-main/src/flywheel/`（Flywheel 1.0.6 fork 源码）
- `GemRender-main/docs/INTEGRATION.md:1168-1216, 2241-2264`
- `分析/682` §2.6
