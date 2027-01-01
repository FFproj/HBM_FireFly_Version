# HBM 1.20.1 开发快速入口

详细文档：`分析/184_开发环境与仓库配置.md`；连续性与当前步骤：`分析/182`、`分析/181`、`分析/183`。

## 环境

- JDK：`C:/Users/Administrator/.jdks/ms-17.0.20.1`（脚本会自动导出）
- Git 分支：`interface-refactor`（基线 `main`，标签 `pre-interface-refactor`）
- 首次/换机后执行一次：

```bash
bash hbm_work/gen/dev_bootstrap.sh
```

会设置本地 git 配置（中文路径、LF、hooks、提交模板）并检查 Java/覆盖率。

## 日常

```bash
bash hbm_work/gen/dev_status.sh     # 分支/HEAD/工作区 + 覆盖率 + 最新 CMD
bash hbm_work/gen/dev_gate.sh       # 编译 + 静态审计
bash hbm_work/gen/dev_gate.sh --client   # 追加客户端渲染冒烟
bash hbm_work/gen/dev_resume.sh     # /clear 后续接：第一个未勾选任务 + 下一份文档
bash hbm_work/gen/dev_snapshot.sh phase1_pre   # core/machine/resource src 快照
```

## 构建

```bash
# core（API 变化时）
cd hbm1.20.1_core/hbm1201core && ./gradlew publish --offline
# 内容模块（2026-11-12 起 resource / nuclear 已并入 machine，一个 jar）
cd hbm1.20.1_machine/hbm1201machine && ./gradlew compileJava processResources --offline
```

> 合并说明：`hbm1201resource` / `hbm1201nuclear` 不再是独立 mod，但**注册表与资源命名空间
> 保持原样**（`hbm1201resource:` / `hbm1201nuclear:`），存档与数据包兼容。
> 入口：`Hbm1201machine` 构造函数依次调用 `Hbm1201resource.init` / `Hbm1201nuclear.init`。

## 提交

- 只提交源码/资源/文档/脚本；`build/`、`run/`、`maven/`、日志、快照、`_old-hbm-src/` 已忽略；
- 提交前 `dev_gate.sh` 必须 PASS；
- 模板 `.gitmessage`；格式 `type(scope): summary`；
- pre-commit 会拦截生成目录、>20 MB 文件和空白错误；
- 每个 Phase 结束提交一次，合并回 `main` 前跑 `dev_gate.sh --client`。

## /clear 后续接

1. `memory/MEMORY.md` → `hbm-interface-refactor` / `hbm-dev-repo`；
2. `bash hbm_work/gen/dev_resume.sh`；
3. 读 `分析/181` §4 第一个未勾选项；
4. 按 `分析/183` 继续 Phase 1。
