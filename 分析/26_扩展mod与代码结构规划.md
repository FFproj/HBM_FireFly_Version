# 26 扩展 Mod 与代码结构规划

> 2026-10-22。用户目标：后期可能开发**基于 core 的扩展 mod**。本文给出模块边界、API 策略、扩展 mod 目录模板、版本/通道规则和近期要补的接缝。
>
> 机器基类/多方块渲染是否下沉 core 的单独评估见 `分析/27_机器框架下沉core评估.md`（D23）：**可下沉，但要分 `api/machine` / `common/machine` / `client/machine`；第一方内容数据留在 machine。**

## 0. 先澄清“coremod”

这里有两种完全不同的东西：

1. **Forge coremod / ASM transformer**：在类加载期改字节码。
2. **基于本项目的 core 模块（`hbm1201core`）的普通扩展 mod**。

**建议只做第 2 种。** Forge coremod/ASM 对 1.20.1 脆弱、与混入/重映射强耦合，不适合作为长期扩展契约。若确实需要底层钩子，应在 core 里加**显式事件/扩展点**，而不是让扩展 mod 改 core 字节码。

## 1. 当前模块边界

| 模块 | 角色 | 依赖 |
|---|---|---|
| `hbm1201core` | 引擎/API：能量、流体、网络、材料、辐射/爆炸契约、GUI 基类、配置 | Forge |
| `hbm1201resource` | 共享材料/矿石等内容 | core |
| `hbm1201machine` | 第一方机器框架与机器内容（FE 机器、端口、电缆/管道、GUI） | core + resource |
| `hbm1201nuclear` | 核能内容 | core + resource + machine |

原则：

- **core 不含内容注册**（block/item 内容），只提供引擎和契约。
- 第一方内容模块可以依赖 core 的具体实现；**第三方扩展只应依赖 core 的稳定 API**。
- 扩展 mod **不要**把类放进 `org.ffp.hbm1201*` 包；使用自己的根包和 modid。

## 2. 扩展 mod 的两档定位

### Tier 1：core-only 扩展（推荐默认）

- 依赖：`hbm1201core`（必需）。
- 适合：新机器/方块/物品、能量/流体参与者、自己的网络参与者。
- 使用：
  - `api/energy`（`HbmEnergyStorage`、`EnergyStorage64`、`EnergyPriority`）
  - `api/fluid`（`HbmFluidStorage`、`HbmFluidTank`、`FluidTier`、`FluidPriority`、`FluidIds`）
  - `api/network`（`NodeKind`、`NetworkKey`、`ItemEndpoint`）
  - `common/network/nodes/{EnergyNet,FluidNet,ItemNet}` 门面（见 §4 的 API 例外）
  - `api/world`、`api/material`、`api/heat` 等纯契约
- 不依赖 machine/resource；可以单独运行。

### Tier 2：machine-framework 扩展

- 依赖：`hbm1201core` + `hbm1201machine`。
- 适合：复用 `MachineBlock`/`MachineBlockEntity`/`MachineBehavior`/切片多方块框架的 HBM 风格机器。
- 代价：与 machine 模块版本强绑定；machine 目前没有稳定的行为注册 API（`MachineBehaviors` 是静态硬编码表），需要先补注册接缝。
- 建议：只有确实要复用第一方机器框架时才走 Tier 2；否则优先 Tier 1。

## 3. 扩展 mod 目录/构建模板

```
myaddon/
├── gradle.properties          # mod_id=myaddon, core_version=...
├── build.gradle               # implementation fg.deobf("org.ffp:hbm1201core:...")
├── src/main/java/com/example/myaddon/
│   ├── MyAddon.java           # @Mod：只挂载/注册
│   ├── common/
│   │   ├── init/              # ModBlocks/ModItems/ModBlockEntities/ModMenus/ModCreativeTabs
│   │   ├── block/
│   │   ├── blockentity/
│   │   ├── item/
│   │   ├── menu/
│   │   ├── network/           # 自己的包（不要复用 core 的 SimpleChannel，见 §6）
│   │   ├── config/
│   │   └── event/
│   ├── client/                # screen/renderer/粒子/按键
│   └── compat/                # 可选模组兼容，按模组分文件
├── src/main/resources/
│   ├── META-INF/mods.toml     # 依赖 hbm1201core，版本区间
│   └── assets/myaddon/...
└── src/main/resources/data/myaddon/...
```

`mods.toml` 依赖示例：

```toml
[[dependencies.myaddon]]
modId = "hbm1201core"
mandatory = true
versionRange = "[0.1,0.2)"
ordering = "AFTER"
side = "BOTH"
```

Tier 2 再加：

```toml
[[dependencies.myaddon]]
modId = "hbm1201machine"
mandatory = true
versionRange = "[0.1,0.2)"
ordering = "AFTER"
side = "BOTH"
```

构建示例：

```gradle
repositories { maven { url "file:///.../maven" } } // 或正式 maven
dependencies {
    implementation fg.deobf("org.ffp:hbm1201core:${core_version}")
}
```

## 4. API 允许清单（现在就要守住）

**稳定/可依赖：**

- `api/**` 全部（能量、流体、网络契约、材料、世界、爆炸、辐射、热）。
- `common/network/nodes/{EnergyNet,FluidNet,ItemNet}`：无状态门面，作为**公开引擎入口**；虽然包名在 `common`，按 API 对待，改动要兼容。
- `common/network/nodes/{NodeKind,NetworkKey,ItemEndpoint}`（`api/network` 已有）。
- 标准 Forge capability：`IEnergyStorage`、`IFluidHandler`、`IItemHandler`。

**内部实现，不应被扩展 mod 依赖：**

- `common/network/nodes/{NodeGraph,NetworkRegistry,Node,EnergyNetwork,FluidNetwork,*Scratch,CapabilityLookup}`
- `common/blockentity/EnergyBlockEntity`（实现基类；扩展自己实现 BE 或等 `api/machine` 稳定）
- `hbm1201machine` 的 `MachineBlockEntity`/`MachineBehavior`/`MachineRegistry`/`MachineDef`（Tier 2 除外）
- 任何 `client/` 包（扩展自己写 client 包）

> 当前 `EnergyNet`/`FluidNet` 门面在 `common`，与“api 只放契约”的规范有张力。短期用**允许清单 + 兼容承诺**解决；长期若 addon 生态变大，再评估拆 `hbm1201core-api` 轻量 artifact，或把门面做成 `api` 接口 + `common` 实现。

**近期要补：**

- 给 `common/*` 非 API 类加 `@ApiStatus.Internal`（JetBrains annotations 已可用）。
- 在 core 里加 `API_VERSION` 常量（与 `mod_version` 分开），并在 `mods.toml`/manifest 暴露。
- 写 `docs/API.md` 允许清单并纳入审计脚本。

## 5. 注册与生命周期

- 扩展 mod 用自己的 `DeferredRegister`，modid 自己的命名空间；**不要**往 core 的 `ModBlocks/ModItems` 里塞内容。
- 扩展的 BE 自己实现 `onLoad/setRemoved`，通过 `EnergyNet`/`FluidNet` 注册/注销；不要直接碰 `NetworkRegistry`。
- 扩展不要依赖 core 的静态 `INSTANCE` 之外的可变状态；网络状态必须随 world unload 清理。
- 配置：扩展自己的 `ForgeConfigSpec`，不修改 core `Config`。
- 数据/资源：`assets/myaddon`、`data/myaddon`；共享 tag 用 `forge:`/`c:` 约定，不要写 core 命名空间。

## 6. 网络通道策略

- **每个扩展 mod 用自己的 `SimpleChannel`**（`new ResourceLocation(MODID, "main")`）。
- 不要把自己的包注册到 core 的共享 `Network.CHANNEL`：
  - Forge `SimpleChannel` 的 message id 是**注册顺序**；可选 mod 在不同客户端/服务端组合下顺序不一致会错包。
  - 只有“永远一起加载”的第一方模块（core/machine/nuclear）才共享通道。
- 包类放扩展自己的 `common/network`；客户端处理用 `DistExecutor.unsafeRunWhenOn`，common 不引用 client（规范 §9.3 的标准写法）。
- 服务端收包校验玩家/距离/权限。

## 7. 版本与兼容

- core 用语义化版本：`0.1.x` 补丁兼容，`0.2.0` 可破坏。
- 扩展 `versionRange` 锁 `[0.1,0.2)`；core 破坏性改动提升次版本并写迁移说明。
- 扩展发布时声明 `displayTest`；core-only 扩展通常 `MATCH_VERSION`（有服务端逻辑时不要 `IGNORE_ALL`）。
- 不要在扩展里 mixin core；需要新钩子时向 core 提**显式事件/注册 API**。
- 可选模组兼容用 `ModList.get().isLoaded` + 独立 `compat/` 类，禁止在公共路径直接 import 可选模组类。

## 8. 需要补的扩展接缝（按优先级）

1. **API 允许清单 + `@ApiStatus.Internal` + `API_VERSION`**（core，低成本，先做）。
2. **MachineBehavior 注册 API**（machine）：把 `MachineBehaviors` 的静态表改成可注册：
   ```java
   MachineBehaviors.register(String machineId, Supplier<MachineBehavior> factory);
   ```
   并在 `FMLCommonSetupEvent` 允许扩展调用；Tier 2 扩展才能接入。
3. **机器定义注册**（machine）：若扩展要新增 `MachineDef`，需要 `MachineRegistry` 可注册或提供 addon 自己的 `MachineBlock` 构造路径；目前是静态内容表，需评估。
4. **稳定机器框架契约**（长期）：把 `MachineBehavior`/`MachineRole`/端口定义抽到 core `api/machine`，machine 实现；这样 Tier 2 不必依赖整个 machine 内容模块。
5. **网络扩展点**：`NodeKind.GAS` 已预留；若扩展要新网络类型，用 `NodeKind.CONNECTIVITY` + channel，或新增枚举并走版本升级。
6. **Addon 模板**：单独仓库/模块 `hbm1201addon-template`，含 Gradle、mods.toml、示例 FE 机器、示例 client 包、CI 构建。
7. **测试矩阵**：core-only、core+machine、core+resource+machine+nuclear、专用服务器、客户端、卸载重载、可选模组缺失。

## 9. 反模式（扩展 mod 禁止）

- 把类放进 `org.ffp.hbm1201core` / `org.ffp.hbm1201machine`。
- 直接 new/反射 core 内部 `NodeGraph/NetworkRegistry`。
- 往 core 的 `Network.CHANNEL` 注册可选包。
- 在 `common` 里 import `client`。
- 用 mixin/ASM 改 core 内部；需要钩子先加 API。
- 依赖 `MachineBlockEntity` 的 protected 字段；只走公开 API。
- 在 core 配置文件里塞扩展配置。

## 10. 结论

- **扩展 mod 以 core 为唯一稳定契约**；第一方 machine/nuclear 是“内容模块”，不是第三方 API。
- 短期先补 **API 允许清单 + API_VERSION + MachineBehavior 注册**；这三项做完，Tier 1/Tier 2 扩展都有清晰入口。
- 长期若 addon 数量上来，再考虑拆 `hbm1201core-api` 或把机器框架契约迁到 `api/machine`。
