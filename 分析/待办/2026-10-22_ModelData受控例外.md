# 2026-10-22 ModelData 受控例外（D15）

- 状态：☐ 待处理（长期）
- 来源：H0 合规审计 & D15
- 相关：D15、`分析/12` §2.2、`要求/代码结构规范.md` §9.2

## 背景/现状
- `SlicedMachinePartBlockEntity`（common）仍 import `net.minecraftforge.client.model.data.ModelData/ModelProperty` 并调用 `requestModelDataUpdate()`。
- 这是 `common → client` 的已知例外；专用服务器冒烟已通过（无 `NoClassDefFoundError`）。

## 为什么暂缓
- Forge 的 per-block model data API 要求 BE 返回 `ModelData`，而 `getQuads` 没有 BlockPos 参数；client 子类/反射/blockstate 索引方案复杂度与风险高。

## 影响/风险
- 违反 §9.2 红线，但仅此一处；若未来 common 再引入 client import，可能破坏 dedicated server。
- 资源重载/模型系统改动时可能暴露 classloading 问题。

## 下一步
- 持续用 `runServer` 冒烟；禁止其他 common 类引用 client。
- 若 Forge 提供位置参数模型 API，或需要彻底清红线，再评估 client 子类/客户侧缓存方案。
