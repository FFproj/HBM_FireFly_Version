# hbmaddontemplate — 渲染 addon 模板（R0.6）

最小可编译的第三方渲染扩展示例。只依赖 `FireFlyTechCore` (mod id `fireflytechcore`)，不依赖 `hbm1201machine`。

## 内容

```text
src/main/java/org/ffp/hbmaddontemplate/
  AddonTemplate.java              # @Mod + 方块/物品注册 + 形状注册
  DemoNukeItem.java               # 核爆/辐射/污染调用示例
  DemoNukeShape.java              # 自定义 BlastShape + BlastJob
  client/AddonTemplateClient.java # Dist.CLIENT，注册 controller
  client/DemoRotorController.java # AnimationController 示例
src/main/resources/
  META-INF/mods.toml
  assets/hbmaddontemplate/
    blockstates/demo_machine.json
    models/block/demo_machine.json        # 当前用 forge:obj 静态加载
    models/item/demo_machine.json
    models/item/demo_nuke.json
    models/machines/demo_machine.obj|mtl  # Base + Rotor 两个组
    render/machines/demo_machine.json     # RenderDescriptor v1
    textures/block/demo_machine*.png
```

## 核爆 / 辐射 / 污染示例（API 2）

`DemoNukeItem`（创造模式“工具与实用物品”页）右键方块：

1. `ExplosionEngine.detonateScheduled` 用 `DemoNukeShape`（水平空心环）分帧挖地形；
2. `RadiationSystem.pulseArea` 追加辐射；
3. `PollutionSystem.add` 追加 soot。

`DemoNukeShape` 实现 `BlastShape` + `BlastJob`，只保存游标 `x/z`；调度、chunk ticket、
每 tick 推进和存档全部由 core 负责。core-only 环境即可运行，不需要 machine/nuclear。

## 构建

```bash
# 先发布 core 到项目本地 maven（只需在 core 改动后执行）
cd ../../hbm1.20.1_core/hbm1201core && ./gradlew publish --offline

cd ../../hbm1.20.1_addon_template/hbmaddontemplate
./gradlew build --offline
```

产物：`build/libs/hbmaddontemplate-0.1.0.jar`。

## 审计

项目根目录：

```bash
node hbm_work/gen/audit_render.mjs
```

审计会扫描本模板的 `render/machines/demo_machine.json`，检查 schema、组名、材质和贴图是否存在。

## 说明

- 当前 `models/block/demo_machine.json` 使用 `forge:obj`，所以方块按静态模型渲染；
- `render/machines/demo_machine.json` 是给 R1/R2 的统一 loader / BER 用的目标描述；
- `DemoRotorController` 演示“内容侧只写 controller、不接管整条渲染管线”；
- 真实 addon 需要自己的 `MachineBlockEntity` 实现 `MachineRenderState`，并在 R2 后接入 BER。
