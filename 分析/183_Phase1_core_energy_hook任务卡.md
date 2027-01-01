# 183 Phase 1 任务卡：core 能量端口 hook

- 日期：2026-10-27
- 状态：⬜ 待实施
- 目标：让 machine 模块以后能按端口类型/侧面关闭“能量终端注册”和“能量 capability”，
  **本阶段默认行为完全不变**
- 关联：`分析/181`、`分析/180`、`分析/182`、`CMD-2026-10-27-134`

## 1. 为什么只改 core 的一个文件

`EnergyBlockEntity` 负责：

- `onLoad`：`energy != null` 就无条件 `EnergyNet.register(...)`；
- `setRemoved`：无条件注销；
- `getCapability`：`EnergyStorageProvider` 对所有面暴露能量。

machine 模块无法在不覆盖/复制这些逻辑的情况下按端口类型过滤，所以加两个
`protected` hook，默认保持现状：

```java
protected boolean shouldRegisterEnergyTerminal() { return energy != null; }
protected boolean isEnergySideAllowed(@Nullable Direction side) { return true; }
```

## 2. 精确改动（只改 `EnergyBlockEntity.java`）

文件：
`hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/common/blockentity/EnergyBlockEntity.java`

### 2.1 新增 import

```java
import net.minecraftforge.common.capabilities.ForgeCapabilities;
```

### 2.2 `getCapability`（当前 79–82 行）

```java
@Override
public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap,
                                                  @Nullable Direction side) {
    // 新增：只拦能量 capability；其他 capability 继续走原链
    if (cap == ForgeCapabilities.ENERGY && !isEnergySideAllowed(side)) {
        return super.getCapability(cap, side);
    }
    if (energyProvider == null) return super.getCapability(cap, side);
    LazyOptional<T> provided = energyProvider.getCapability(cap, side);
    return provided.isPresent() ? provided : super.getCapability(cap, side);
}
```

### 2.3 `onLoad`（当前 115–121 行）

```java
@Override
public void onLoad() {
    super.onLoad();
    if (!shouldRegisterEnergyTerminal() || level == null || level.isClientSide) return;
    EnergyNet.register(level.dimension(), worldPosition, false);
}
```

### 2.4 `setRemoved`（当前 124–130 行）

```java
@Override
public void setRemoved() {
    super.setRemoved();
    if (!shouldRegisterEnergyTerminal() || level == null || level.isClientSide) return;
    EnergyNet.unregister(level.dimension(), worldPosition);
}
```

### 2.5 新增 hook 方法（放在 `getCapability` 前或类尾部）

```java
/**
 * Whether this block entity registers itself as an EnergyNet terminal. Default preserves the
 * historical behaviour (any non-passive storage registers). Content modules override this to
 * suppress the master terminal when the master cell is not an energy port.
 */
protected boolean shouldRegisterEnergyTerminal() {
    return energy != null;
}

/**
 * Whether the energy capability is exposed on this face. Default true. Content modules override
 * this to mirror the old HBM per-side {@code canConnect} rules.
 */
protected boolean isEnergySideAllowed(@Nullable Direction side) {
    return true;
}
```

## 3. 本阶段明确不做

- 不改 `AbstractMachineBlockEntity.onLoad`（它仍用 `shouldRegisterTerminal()` 决定是否调用
  `super.onLoad`；默认行为与现在一致）；
- 不在 `MachineBlockEntity` 覆盖任何 hook；
- 不改 `MachineBehavior` / `MachineRole` / 端口表；
- 不新增类型过滤/位置逻辑（Phase 2–4）。

> 注意：`AbstractMachineBlockEntity.onLoad` 在 `shouldRegisterTerminal()==false` 时不会调用
> `super.onLoad`，因此 master 的能量注册目前还受“master 是否是流体端口”的间接影响。
> Phase 3 再重构这个调用顺序，并补 `shouldRegisterFluidTerminal()`；Phase 1 保持现状。

## 4. 验证

```bash
# 1) core
cd hbm1.20.1_core/hbm1201core
./gradlew publish --offline

# 2) machine
cd ../../hbm1.20.1_machine/hbm1201machine
./gradlew compileJava processResources --offline

# 3) 基线审计
cd ../..
node hbm_work/gen/audit_render.mjs
node hbm_work/gen/audit_multiblock.mjs
node hbm_work/gen/audit_machine_coverage.mjs

# 4) 零回归冒烟（至少）
bash hbm_work/gen/smoke_client_render.sh
bash hbm_work/gen/smoke_a5_diesel.sh
bash hbm_work/gen/smoke_a5_large_turbine.sh
```

期望与 `182` 状态卡一致：

```text
compile exit=0
audit_render FAIL=0
audit_multiblock FAIL=0
coverage 61/135
smoke_client_render PASS（29/30 descriptors 口径以当时日志为准）
diesel / large_turbine PASS
```

## 5. 验收标准（DoD）

- [ ] `EnergyBlockEntity` 只新增两个 protected 方法 + 两处条件判断；
- [ ] core publish + machine compile 成功；
- [ ] 全部现有审计 FAIL=0；
- [ ] 至少 3 个现有冒烟 PASS（client + 2 台机器）；
- [ ] `git diff`/文件对比只有 `EnergyBlockEntity.java`（或加 1 个 import）；
- [ ] 181 Phase 1 勾选、CMD-135 记录、记忆 Current step 改为 Phase 2。

## 6. 回滚

- 单文件改动：直接还原 `EnergyBlockEntity.java`；
- 或从 `hbm_work/backup/20261027_interface_refactor_pre/src_snapshot.tar.gz` 取回
  `hbm1.20.1_core/hbm1201core/src/main/java/org/ffp/hbm1201core/common/blockentity/EnergyBlockEntity.java`；
- core 需重新 publish 以覆盖 maven 中的 jar。

## 7. 步骤清单

1. [ ] 打开 `EnergyBlockEntity.java`，确认当前行号与内容；
2. [ ] 加 import；
3. [ ] 加两个 hook 方法；
4. [ ] 改 `getCapability`；
5. [ ] 改 `onLoad` / `setRemoved`；
6. [ ] core publish；
7. [ ] machine compile；
8. [ ] 审计 + 3 个冒烟；
9. [ ] 更新 181/CMD/记忆；
10. [ ] 进入 Phase 2（类型化 `PortCell` + 提取器/审计）。
