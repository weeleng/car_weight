# ENG-002G-22 运营异常中心及事件处置闭环

## 正式授权

项目负责人已批准固定归档中的《ENG-002G-22 限定集中实施批准》第七节完整正文及全部限定实施材料，授权 Codex 从 CP-00 连续实施至 CP-FINAL。最终状态保持 `REVIEW_PENDING`，不自行合并、关闭任务、批准生产或部署。

## 固定工程锚点

| 项目 | 固定值 |
| --- | --- |
| 业务仓库 | `https://github.com/weeleng/car_weight` |
| 正式目标分支 | `master-jdk17` |
| 任务分支 | `engineering/eng-002g-22-exception` |
| 固定 Base | `8127be05baa5651cda584f64fae85cc79de19e20`（Tree `b6af0c479aa70abb0537072a27430469d81731ff`） |
| 固定设计归档 | 私有证据仓库 `731aea5b5f210bb49c8600a549dee177272a797c`（Tree `f474ccc1a9a7277023680d248965b74f61a05d4c`，Parent `a516b031a0f1930d50be3988e5329d6e1a0c51c8`） |
| 固定设计目录 | `design/ENG-002G-22/` |
| 固定 V0010 SHA-256 | `45d8ceaa423095e72ae52d76d0265dec7b1bb8319b776b57a041575dbafb39de` |
| 固定设计 SHA256SUMS SHA-256 | `d7501921923ea172bdcacef9d26fbd53c635f8edc85144ad4e63ae9ffc365004` |
| 长期恢复规则 | `7223cd4cee0dba698aaeeb78c7625314ec5810e7`：`recovery/PROJECT_RULES.md`、`recovery/RECOVERY_INDEX.md` |

设计材料包括 `DESIGN-AND-IMPLEMENTATION-APPROVAL.md`、`ATTACHMENT-A-V0010.sql`、`ATTACHMENT-B-business-api.md`、`ATTACHMENT-C-paths.tsv`、`ATTACHMENT-D-acceptance-stop.md`、`PHASE1-BILLING-SCOPE.md` 和 `SHA256SUMS`，全部按固定提交读取并校验。

## 实施范围

实现运营异常候选发现与事件处置闭环：

1. 按附件 B 对 G15 称重、G17 任务/点位、G18 交付执行按需只读候选发现，并支持授权人员人工登记现场运营问题。
2. 新增固定 V0010 两张表 `sanitation_operation_exception`、`sanitation_operation_exception_log`，提供状态机、活动事件防重复、请求幂等、项目锁后重授权、同事务追加历史和完整回滚。
3. 复用 `sanitation-event-biz`，通过公开 `OperationExceptionSourceApi` 读取 operation 领域事实，不跨模块访问内部 Mapper、DO 或 Biz 实现。
4. 提供六个固定接口：`GET /sanitation/exception/candidates`、`GET /page`、`GET /get`、`GET /logs`、`POST /create`、`POST /transition`。
5. 实现两个真实 Vue3 页面（异常待办、异常事件管理）、详情/处置/历史/来源追溯组件及菜单权限种子 `341210～341216`。
6. 为 V0010 增加 `exceptionlab` 隔离迁移目标及 `ENG002G22_`/`eng002g22-isolated` 校验，保持既有目标版本上限与全部历史迁移字节不变。

明确不实施：通用规则引擎、全量自动扫描/自动工单、BPM/Flowable、第三方通知、电子围栏、设备健康诊断、智能调度、新微服务/数据库/数据源/消息基础设施、G23 月度账单及支付/开票/银行财税对接。

## 白名单及验收

- 业务路径 34 条（29A / 5M），私有实施证据 6 条（全部 A）。
- 仅允许修改以下 5 条既有业务文件：`db/migration/sanitation/README.md`、`script/database/migration-runner/README.md`、`Runner.java`、`Target.java`、`sanitation-event-biz/pom.xml`。
- 严格按附件 C 路径实施；任何白名单缺口按 STOP-04 仅提交精确路径和最小方案。
- 验收 AC-01～22、停止条件 STOP-01～12 以固定 `ATTACHMENT-D-acceptance-stop.md` 为准；首次真实失败、修复及复验必须保留。
- 继承 G12～G21 关闭成果、历史限制、BLOCK-001～007、未批准技术决定与生产边界；不重复历史全量审核或未受影响测试。

## 模型与开发约束

负责人批准使用 `DeepSeek-V4.1-Flash-1214 Max`（provider `deepseek`、model `deepseek-flash`、effort `max`）。CP-00 实际核查当前会话运行元数据、模型目录与配置：后续 token 记录模型为 `deepseek-flash`，`turn_context` 为 `deepseek-flash`/`max`，`session_meta` provider 为 `deepseek`。供应商上游精确版本后缀无法本机独立观测，按批准方式如实记录，不因此触发 STOP-08；若实际 provider/model/effort 不符则执行 STOP-08。

验证使用独立隔离 MySQL 8.4 环境；候选 V0010、并发、故障注入和可能污染数据的操作不得运行在共享开发库或生产库。凭据不写入仓库、日志或证据。

## 交付规则

固定实际受测 Commit/Tree 后，仅允许修改 `CHECKPOINT.md`、`DELIVERY.md`、`EVIDENCE.md`、`chatgpt-recovery-handoff.md` 四份文档；最终推送任务分支并创建以 `master-jdk17` 为目标的 Draft PR，状态固定为 `REVIEW_PENDING`。私有证据仅写入固定六条 `evidence/ENG-002G-22/` 路径。
