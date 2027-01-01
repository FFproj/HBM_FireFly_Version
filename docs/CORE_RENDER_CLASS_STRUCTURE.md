# core 机器模型/动画类结构建议

- 日期：2026-10-25
- 关联：`docs/CORE_RENDER_ANIMATION_API.md`、`docs/渲染与动画架构长期报告.md`
- 结论：**父类可以有，但父类只负责 BER 管线；动画类型用组合（Controller/Pass），不要为每种动画建子类。**
  附属作者优先写 descriptor/controller；只有“整条渲染管线不同”时才继承 `AbstractMachineRenderer`。

## 1. 先说结论：继承和组合的分工

| 变化点 | 推荐机制 | 原因 |
|---|---|---|
| 一台机器用哪些组/材质/backend | **descriptor（数据）** | 资产型 addon 不写 Java 也能接 |
| 连续旋转/进度/门/液面/条件组 | **AnimationController（组合）** | 一台机器可能同时有旋转+门+发光 |
| 多层叠加/发光/混合 Pass | **RenderPass（组合）** | 融合等离子是多层，不是一种“子类动画” |
| 整条 BER 管线不同（RBMK 批处理/自定义 shader） | **继承 `AbstractMachineRenderer`** | 只有这里是真正的“整台渲染器差异” |
| 静态几何 | **loader + block model** | 不经过 BER/父类 |

**不要**做成：

```java
class RotatingMachineRenderer extends MachineRenderer { ... }
class ProgressMachineRenderer extends RotatingMachineRenderer { ... }
class RotatingWithDoorRenderer extends ProgressMachineRenderer { ... }
```

一台机器可能同时有风扇、门、活塞、等离子；Java 单继承无法组合，最终会出现
`XxxWithYyyRenderer` 爆炸，并把 addon 锁死在 core 内部实现上。

## 2. 推荐类结构

```text
api/render/ (common，稳定 API)
├─ MachineRenderDescriptor        // 数据：backend/model/groups/materials/passes
├─ RenderBackend                  // STATIC | BER | HYBRID | VANILLA_CUBE
├─ AnimationGroupSpec             // group/pivot/axis/parent/mode/state
├─ RenderPassSpec                 // blend/light/emissive/cull/color/uv/...
├─ MachineRenderState             // 语义状态接口（working/progress/...）
├─ AnimationController            // 组合式动画接口
├─ AnimationContext               // pose/partialTick/group/model/light...
└─ MachineRenderRegistry          // descriptor/controller/renderer factory 注册

client/render/ (client-only，引擎)
├─ MachineBerRenderer             // 通用 BER 引擎（final）
├─ AbstractMachineRenderer<T>     // 仅给“整条管线自定义”的 addon 继承
├─ CompositeAnimationController   // List<AnimationController> 顺序执行
├─ controllers/
│   ├─ ContinuousRotationController
│   ├─ ProgressController
│   ├─ DoorController
│   ├─ FluidSurfaceController
│   ├─ TransformTreeController
│   ├─ ConditionalGroupController
│   └─ PlasmaPassController
├─ passes/
│   ├─ OpaquePass / CutoutPass / TranslucentPass
│   └─ AdditivePass / EmissivePass
├─ RbmkBlockRenderer              // 轻量 per-block（不是 master BER）
└─ descriptor/loader/validator
```

### 2.1 `AbstractMachineRenderer<T>`（父类）

只承担 BER 公共管线，`render` 为 `final`（模板方法）：

```java
public abstract class AbstractMachineRenderer<T extends MachineBlockEntity> {
    public final void render(T be, float partialTick, PoseStack pose,
                             MultiBufferSource buffers, int packedLight, int overlay) {
        if (!shouldRender(be, pose)) return;                 // 距离/视锥/状态
        AnimationContext ctx = context(be, partialTick, pose, buffers, packedLight, overlay);
        ctx.pushAnchor(be);                                  // MASTER/CELL/BLOCK
        try {
            renderAnimated(ctx);                             // 子类实现
        } finally {
            ctx.popAnchor();
        }
    }

    protected abstract void renderAnimated(AnimationContext ctx);

    protected boolean shouldRender(T be, PoseStack pose) { ... }
    protected AnimationContext context(...) { ... }

    // 常用 helper（稳定、protected）
    protected final void renderGroup(AnimationContext ctx, String group, RenderPass pass) { ... }
    protected final Matrix4f pivot(PoseStack pose, float... pivot) { ... }
    protected final int lightAt(AnimationContext ctx, BlockPos localPos) { ... }
}
```

- 默认实现 `StandardMachineRenderer`（final）组合 descriptor + controllers，覆盖 95% 机器；
- addon 只在需要 **整条自定义** 时继承父类（如 RBMK 批量、特殊 shader/后处理近似）；
- 父类不包含具体机器 ID，不 `instanceof` 分支；通过 registry 选择。

### 2.2 `AnimationController`（组合）

```java
public interface AnimationController {
    void render(AnimationContext ctx);
    default void tick(MachineRenderState state) {}
}
```

内置实现均为 `final`：

- `ContinuousRotationController(group, axis, speedKey)`
- `ProgressController(group, axis, distance, progressKey)`
- `DoorController(group, pivot, stateKey)`
- `FluidSurfaceController(tankKey)`（动态纹理/液面）
- `TransformTreeController(descriptor.groups)`（Rotor→Arm→Striker→Piston 层级）
- `ConditionalGroupController(predicate, groups)`（连接/螺栓/激活层）
- `PlasmaPassController(passes)`（additive/emissive 多层）

一台机器 = `CompositeAnimationController(List.of(rotation, door, plasma))`。
组合顺序即绘制顺序；每个 controller 只读 `MachineRenderState`，无网络/无世界修改。

### 2.3 `RenderPass`（组合）

- `OpaquePass` / `CutoutPass` / `TranslucentPass`；
- `AdditivePass`（`SRC_ALPHA, ONE`，关闭光照/alpha test，颜色/alpha 由状态驱动）；
- `EmissivePass`（fullbright/自发光）；
- 自定义 `RenderType`：addon 注册，descriptor 引用；
- `cull`、`lighting`、`depthWrite`、`color/alpha/uv_scroll/pulse` 在 `RenderPassSpec` 中声明。

### 2.4 Anchor / per-block

- `MASTER`：普通多格机器；`MachineBerRenderer` 挂在 master BE；
- `CELL`：动画组在某个 part cell（控制棒驱动、局部转子）；descriptor 指定 cell；
- `BLOCK`：RBMK 这类每格独立 BE；用轻量 `RbmkBlockRenderer`，不要每格挂重型通用 BER；
- `AbstractMachineRenderer` 的 `pushAnchor` 统一处理坐标/旋转/light。

## 3. 附属作者的三条接入路径

1. **纯资产**（首选）：OBJ/贴图/descriptor，无 Java。
2. **自定义动画**：实现 `AnimationController` 并注册：

   ```java
   MachineRenderRegistry.registerController(
       new ResourceLocation("addon", "my_reactor_ctrl"),
       MyReactorController::new);
   ```

   descriptor 里 `"controller": "addon:my_reactor_ctrl"`。

3. **整台管线自定义**（少见）：继承 `AbstractMachineRenderer<T>`，注册 factory：

   ```java
   MachineRenderRegistry.registerRenderer(
       new ResourceLocation("addon", "my_renderer"), MyRenderer::new);
   ```

   descriptor `"backend": "CUSTOM"`, `"renderer": "addon:my_renderer"`。
   只看 protected helper，不依赖 core 内部类。

## 4. API 稳定性规则

- `MachineBerRenderer` / `StandardMachineRenderer` 内部实现，**不暴露**；
- `AbstractMachineRenderer` 的 `render` 为 final；protected helper 作为稳定 API；新增 helper 不改签名；
- `AnimationController`/`RenderPass`/`MachineRenderState` 用接口/record，字段只增不删；
- descriptor `schema_version`；未知字段忽略并 warning，未知版本拒绝；
- 不在 core 中引用内容模块类（machine/nuclear）；
- 所有动画/渲染类 client-only；common 只放 descriptor/state/registry 接口；
- 性能：controller/renderer 单例无状态；每 BE 状态存 BE/客户端缓存，按 chunk unload 清理；
  不做每帧分配、不重建 chunk。

## 5. 反模式清单

- 为每种动画建一个 `MachineRenderer` 子类；
- 用 `instanceof MyMachine` / 机器 ID switch 选择动画；
- 在 renderer 里改 world/BE/网络；
- 在 tick/render 中注册事件/新建大对象；
- 把粒子/声音/辐射塞进 BER；
- 让 addon 依赖 `hbm1201machine` 的 `MachineBlockEntity`（应依赖 core 的通用 BE/API）；
- 把机器 OBJ/贴图放进 core。

## 6. 结论

你的“一个父类 + 子类处理不同动画”方向**对一半**：

- **父类**用于 BER 公共管线（cull/距离/light/anchor/渲染循环），适合作为稳定的模板方法；
- **不同动画情况不要用子类**，用 `AnimationController`/`RenderPass` **组合**；
- 附属作者优先 descriptor/controller；只有整条管线不同时才继承父类；
- RBMK/融合等反应堆族用同一套接口 + 各自的 controller/Pass/anchor，core 不感知内容。

这样既保留“有父类、可继承”的扩展性，又不会出现子类爆炸和 addon 与 core 内部强耦合。
