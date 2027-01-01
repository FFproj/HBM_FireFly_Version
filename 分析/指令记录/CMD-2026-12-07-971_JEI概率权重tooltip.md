# CMD-2026-12-07-971 JEI 概率权重 tooltip（916 / E3）

> 日期：2026-12-07
> 关联：`分析/894`、`分析/916`、`905`

## 指令

无人值守队列 E3。

## 完成

- 碎石机/超级计算机/SILEX 的概率产物槽增加 `概率：N%` tooltip；
- 权重归一并做 0 权重防御；
- 中英文键；
- compile + dev_gate PASS。

## 验证

```text
compileJava processResources --offline   BUILD SUCCESSFUL
dev_gate.sh                              PASS
```
