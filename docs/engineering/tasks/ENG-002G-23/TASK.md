# ENG-002G-23 月度账单交付及线下收款、开票标记

## 正式授权

项目负责人已批准固定设计归档中的《ENG-002G-23 最终技术设计及集中实施批准方案》第七节完整正文及附件 A～E，授权 Codex 从 CP-00 连续实施至 CP-FINAL。最终状态保持 `REVIEW_PENDING`，不自行接受独立验收、合并 PR、关闭任务或执行生产迁移、部署。

## 固定工程锚点

| 项目 | 固定值 |
| --- | --- |
| 业务仓库 | `https://github.com/weeleng/car_weight` |
| 正式目标分支 | `master-jdk17` |
| 任务分支 | `engineering/eng-002g-23-bill-settlement` |
| 固定 Base | `5c82673c3ad8bf2229a2042bdac1958ce83763ac`（Tree `77cd54465586a289f634a1acb8dec5e03d0b52b0`） |
| 固定设计归档 | 私有证据仓库 `26e2bc19620b605c98bc67febf92298f2138f878`（Tree `b1422ee5dc34ae3fb9442a63ce3f146a7f9a95a2`） |
| 固定设计目录 | `design/ENG-002G-23/` |
| 固定设计 SHA256SUMS 摘要 | `9a04df0f30e0c14395429f4cd39bb4aed59fac5691416004ddd2ae13aef636e8` |
| 固定 V0011 DDL 摘要 | `6c89f0f25deb90b233bd3a810476a9e5bc5e67d87b9cd23d446761679bc88d35` |
| 固定白名单摘要 | `9aec59a33784e9f7445f8b51b27f52401c074a6c5377e6b2938684e1b513ae69` |
| 长期工程规则 | `7223cd4cee0dba698aaeeb78c7625314ec5810e7`：`recovery/PROJECT_RULES.md`、`recovery/RECOVERY_INDEX.md` 及已生效追加规则 |

设计材料包括 `DESIGN-AND-IMPLEMENTATION-APPROVAL.md`、`ATTACHMENT-A-V0011.sql`、`ATTACHMENT-B-business-api.md`、`ATTACHMENT-C-paths.tsv`、`ATTACHMENT-D-acceptance-stop.md`、`ATTACHMENT-E-menu.sql` 和 `SHA256SUMS`，均按固定提交读取并校验。

## 实施范围

仅实施 G23-TD-01～05：责任主体专用客户账单授权、产废单位月度账单只读查询、确认正金额账单线下收款标记、独立开票标记与限定纠错，以及对应的数据库、权限和事务扩展。

固定新增 V0011 三表 `sanitation_billing_customer_grant`、`sanitation_billing_bill_settlement`、`sanitation_billing_bill_settlement_log`，不修改 V0001～V0010，不回填原确认账单，不修改 G19/G21 事实。服务复用 `sanitation-billing-biz`、现有认证权限、项目锁、MyBatis-Plus、Flyway、Vue3、Element Plus 与现有请求封装。

明确不实施在线支付、网银或银行 API、自动到账识别、自动核销、部分付款、退款、余额、电子发票或财税平台、自动通知、客户自助注册、G19 计费引擎重设计、G21 应收口径改造及 G24 范围。

## 白名单及验收

- 业务路径 39 条（33A / 6M），私有实施证据 6 条（6A）。
- 6 条允许修改的既有业务路径严格以 `ATTACHMENT-C-paths.tsv` 为准；33 条新增路径均按附件 C 执行。
- 验收条件为固定附件 D 的 AC-01～24，停止条件为 STOP-01～12。保留首次真实失败、修复及复验，不以未运行条件宣示 PASS。
- 继承 G12～G22 已关闭成果、历史限制、未批准技术决定、BLOCK-001～007 和生产边界；不重复历史全量审核或未受影响测试。

## 模型与开发环境

批准模型为 `DeepSeek-V4.1-Flash-1214 Max`（provider `deepseek`、model `deepseek-flash`、reasoning effort `max`）。CP-00 核查当前会话元数据及调用记录：provider 为 `deepseek`，实际 model alias 为 `deepseek-flash`，turn context 和调用参数为 `max`。供应商上游精确 `1214` 后缀无法本机独立观测，按批准规则如实记录，不因此触发 STOP-08。

候选 V0011、权限夹具、合成数据、并发和故障注入只允许进入专用 `settlementlab` 隔离环境；共享开发库仅使用已合并正式结构，不连接生产或真实客户数据。凭据不得进入仓库、日志、ZIP 或交付文档。

## 交付规则

完成必要验证后固定实际受测 Commit/Tree，受测后仅允许修改 `CHECKPOINT.md`、`DELIVERY.md`、`EVIDENCE.md`、`chatgpt-recovery-handoff.md` 四份交付文档。任务分支推送后创建以 `master-jdk17` 为目标的 Draft PR；私有证据仅新增固定六条 `evidence/ENG-002G-23/` 路径。最终状态为 `REVIEW_PENDING`。
