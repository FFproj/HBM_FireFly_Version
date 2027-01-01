# 131 动画 pivot 平移修复（Fan/Door 位置偏移）

- 日期：2026-10-26
- 现象（用户验收）：
  - compressor Fan 位置高了一格，但旋转轴正确；
  - firebox Door 向前多了一格，但旋转轴正确。
- 结论：不是 pivot 数据错，是控制器把 pivot 平移留在了渲染时。

## 根因

`AnimationContext.pushPivot(x,y,z)` 会 `pushPose` 并 `translate(x,y,z)`。

旧控制器：

```text
pushPivot(p)            -> pose = T(p)
rotate(axis, degrees)   -> pose = T(p) * R
renderGroup(group)      -> 组在 T(p) 下绘制，整体偏移 p
popPose()
```

所以：

- Fan pivot y=1.5 → 扇叶被抬高 1.5；
- Door pivot x/z → 门被向前/侧向平移。

旋转本身是绕 p 的，所以“轴对、位置错”。

## 修复

绘制前把 pivot 平移回来：

```text
pushPivot(p)            -> T(p)
rotate(axis, degrees)   -> T(p) * R
translate(-p)           -> T(p) * R * T(-p)
renderGroup(group)      -> 正确绕 p 旋转，几何回到原位
popPose()
```

修改：

- `ContinuousRotationController`
- `DoorRotationController`
- `ControllerUtil.rotate(...)`（只做旋转，pivot 序列由控制器负责）
- `AnimationContext.pushPivot` Javadoc 明确要求调用方 translate 回来。

`Progress`/`Oscillate` 用 `pivot=(0,0,0)`，不受影响；`CustomGroupController` 的 template
（`DemoRotorController`）本来就是 push → rotate → translate(-p) → render，正确。

## 验证

- core `compileJava publish --offline`：BUILD SUCCESSFUL；
- machine `compileJava --offline`：BUILD SUCCESSFUL；
- 待用户游戏内复查：
  - Fan 是否回到机体前部正确高度；
  - Door 是否回到门框位置；
  - 旋转轴仍正确。

## 记录

- CMD-2026-10-26-089
