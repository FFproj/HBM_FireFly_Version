# CMD-2026-10-23-015 machine_wood_burner

- 状态：✅ 完成；待用户启动测试
- 时间：2026-10-23

## 指令原文
> 可以推进吧

## 理解 / 范围
- 按上一轮建议实现 `machine_wood_burner`（第一台真正 FE 电源）。
- solid mode 首版；液体木油模式暂缓。
- 推到可进游戏测试。

## 实际动作
- `WoodBurnerBehavior`：6 槽、100k FE、100 FE/t、固体燃料、灰、电池输出、ON/OFF。
- `WoodBurnerMenu/Screen`：老 `gui_wood_burner_alt.png`。
- 注册菜单/屏幕/行为；角色 SOURCE 100k/1k。
- 审计 `audit_woodburner.sh`。

## 结果 / 证据
- 构建：`woodburner-compile/machine-publish/nuclear-compile` ✅。
- 客户端 BUILD SUCCESSFUL，资源缺失 0；服务器 `Done (7.767s)`，0 错误。
- devmonitor：byException=0、findings=0、neverFired=0。
- 审计 FAIL=0；报告 `分析/69`/`70`。

## 用户测试
- 直接放 wood burner → GUI 点击 ON → 燃料槽放木头。
- 看燃烧/能量条；电池槽充电；用电缆供电弧炉。
- 长时间燃烧产出木灰。

## 遗留
- 液体木油模式/流体槽未做；灰只有 wood 类型；无粒子/声音。
