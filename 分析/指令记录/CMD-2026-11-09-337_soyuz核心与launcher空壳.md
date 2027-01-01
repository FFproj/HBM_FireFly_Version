# CMD-2026-11-09-337 soyuz 结构核心 + launcher 空壳

- 日期：2026-11-09
- 状态：✅ 完成；soyuz 冒烟 5/5、gate/client PASS
- 关联：`分析/307`、`分析/309`、`分析/310`

## 指令
> 继续 soyuz：实现 struct_soyuz_core 的精确校验/建造 + soyuz_launcher 空壳（27 槽/GUI/能量/流体，先不做火箭）。

## 产出
1. `StructSoyuzCoreBehavior`：逐字转录 1.0.27 结构校验（13×13 平台、y+38/+51 平台、混凝土腿、
   5..50 层脚手架），通过后清除结构并在 y+4 放置 `soyuz_launcher[facing=east]`。
2. `/hbm machine buildsoyuz <pos>` dev 建造命令（同一几何），供冒烟/调试。
3. `SoyuzLauncherBehavior`：27 槽、煤油/液氧 128k INPUT、1M FE、176×222 GUI、罐/能量显示、NBT。
4. 注册：菜单/屏幕/行为、`MachineDef` 改 CONSUMER 1M、`MachineGuiTextures.SOYUZ`。
5. `hbm_work/gen/smoke_soyuz_core.sh` + `分析/310`。

## 验证
- `compileJava processResources`：BUILD SUCCESSFUL。
- `smoke_soyuz_core.sh`：**5/5 PASS，0 failure**。
- `dev_gate.sh`：**PASS**（重生成 coverage/render_policy）。
- `smoke_client_render.sh`：**PASS**。
- 覆盖：125 → **127/129**（剩 soyuz_capsule、conveyor_press）。

## 备注
- launcher 仍是单块空壳；火箭/倒计时/载荷/多块代理/渲染未做。
- 结构核心的 launcher 掉落规则待做（旧版不掉落）。
