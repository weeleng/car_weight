# ENG-002G-23 检查点

## CP-00 固定基线及直接依赖检查（PASS）

核查日期：2026-12-25（Asia/Shanghai）。

| 项目 | 实际结果 |
| --- | --- |
| 当前会话实际模型 | `session_meta.model_provider=deepseek`；G23 当前 turn context 与最近 Token 记录为 `model=deepseek-flash`、`effort=max`。供应商上游精确 `V4.1-Flash-1214` 后缀无法本机独立观测，按批准方式如实记录；未触发 STOP-08，未记录凭据。 |
| 业务远端基线 | `origin/master-jdk17` = `5c82673c3ad8bf2229a2042bdac1958ce83763ac`，Tree `77cd54465586a289f634a1acb8dec5e03d0b52b0`；任务分支不存在，已从固定 Base 创建 `engineering/eng-002g-23-bill-settlement`。 |
| 设计归档 | Commit `26e2bc19620b605c98bc67febf92298f2138f878`，Tree `b1422ee5dc34ae3fb9442a63ce3f146a7f9a95a2`；设计目录七份材料 `SHA256SUMS` 全部校验通过。 |
| 固定摘要 | `SHA256SUMS` 文件 SHA-256 `9a04df0f30e0c14395429f4cd39bb4aed59fac5691416004ddd2ae13aef636e8`；V0011 DDL `6c89f0f25deb90b233bd3a810476a9e5bc5e67d87b9cd23d446761679bc88d35`；附件 C `9aec59a33784e9f7445f8b51b27f52401c074a6c5377e6b2938684e1b513ae69`。 |
| 白名单 | 业务 39 条（33A / 6M），私有证据 6A。33 条 A 在固定 Base 均不存在；6 条 M 的 path/mode/Base Blob 全部一致。 |
| 保护路径 | 固定 Base 中白名单外全部 12,404 条路径已生成 path/mode/blob 清单，供固定受测和最终交付逐项核查。 |
| 菜单与路由 | 候选菜单 `341220～341227` 在 Base 无冲突；父菜单 `341000` 存在，G19 台账菜单 `341173` 存在。Vue 动态路由覆盖 `views/sanitation/**/*`，附件 E 组件路径可解析。 |
| 模块与依赖 | 复用 `sanitation-billing-biz` 及现有 `ProjectAccessApi`、`SecurityFrameworkService`、`AdminUserApi`；POM 仅允许声明项目内现有 `yudao-module-system`，不新增外部依赖或跨 Biz 循环依赖。 |
| 账单复用契约 | 固定 Base 已有 `BillingBillDO/Mapper`、`BillingRunDO/Mapper`、`BillingLineDO/Mapper`、`BillingSql`、`BillingLedgerService`、`BillingRunService` 与 `BillingCommandSupport`；G23 新增独立状态/日志，不修改 G19 账单、规则、依据、命令及原 Excel。 |
| 迁移 Runner | 固定 Base 支持 V0001～V0010及既有目标；G23 仅新增 `settlementlab`（`ENG002G23_*`、`eng002g23-isolated`、版本上限 11）并增加 V0011 三表结构/历史校验，旧目标上限保持不变。 |
| 工具链 | JDK `17.0.21.1` 运行、Maven `3.8.7`、Node `v24.24.0`、pnpm `10.33.2`；已存在 MySQL 8.4、Redis 7.4、RabbitMQ 隔离镜像。 |
| 隔离边界 | 尚未创建 G23 隔离容器；共享开发配置不写入仓库，共享库与生产库未连接或写入。G23 全部候选迁移、权限及污染性验证仅使用独立 `settlementlab` 环境。 |

CP-00 未触发 STOP-01～12。下一步进入 CP-01，按附件 A 原字节新增 V0011，扩展 `settlementlab`，实现授权、账单读取和独立状态/日志事务。
