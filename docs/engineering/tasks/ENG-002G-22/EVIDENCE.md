# ENG-002G-22 实施证据与复验记录

## 固定锚点与私有归档

- 固定设计：`731aea5b5f210bb49c8600a549dee177272a797c`，Tree `f474ccc1a9a7277023680d248965b74f61a05d4c`。
- 固定受测 Commit：`bb4d7f2b356135a281702bd2c09c873ed8f57ac1`，Tree `41d31ff64eed56d7de466aa3eb9e4ca33eda9083`。
- 固定受测后允许差异：仅 `CHECKPOINT.md`、`DELIVERY.md`、`EVIDENCE.md`、`chatgpt-recovery-handoff.md`。
- 私有证据 Commit：`ee95eb146edba5fe4b859dc9023620b780940868`，Tree `a335d25afdc33ea361add874241269173ba40d84`。
- 私有证据目录：[evidence/ENG-002G-22](https://github.com/weeleng/car_weight_evidence/tree/ee95eb146edba5fe4b859dc9023620b780940868/evidence/ENG-002G-22)。
- `SHA256SUMS` SHA-256：`4b528368f23af736cf1fc06700d1cdee3d58c7dce27f0ad3e1cc3860103b92c4`；`validation-evidence.zip` SHA-256：`bc9dc1976eb7220ac19e84cf9c15532df17f08facf7aa2a9850bd50e82d429ae`；ZIP 成员（含 `members.json`）：`82`。
- 外层 6 条证据路径均按附件 C 新增；ZIP 内保存真实请求响应、测试/失败/复验日志、迁移结果、前后保护快照、INGEST 原件摘要、独立 Spring 验证、浏览器截图/网络记录、验证脚本及 `members.json`，不含口令、Token、API Key 或原始 Spring 调试日志。

## 自动化和真实运行结果

| 验证 | 实际结果 | 证据定位 |
| --- | --- | --- |
| 模块单元测试 | 10/10 PASS（规则 5、领域 API 5） | `junit-unit-attempt-01.log`、模块 Surefire XML |
| 集成测试 | 6/6 PASS | `junit-integration-attempt-03.log`、`SanitationExceptionIntegrationTest.xml` |
| 权限隔离测试 | 4/4 PASS | `junit-security-attempt-03.log`、`SanitationExceptionSecurityTest.xml` |
| 一致性/并发/故障/保护/规模 | 7/7 PASS | `junit-consistency-attempt-04.log`、`SanitationExceptionConsistencyTest.xml` |
| 真实 Spring 领域 API | 14/14 PASS，实际 CGLIB 代理与事务隔离 | `validation/g22-domain-auth.json`、`scripts/java/G22ExceptionDomainAuthVerifier.java` |
| 真实 HTTP 固定受测证据 | 候选 8/3/1/5；来源事件 5 条日志；原领域查询 11/6/15 行 | `validation/fixed-commit-http.json` |
| 保护事实 | 42 张既有表前后摘要一致；INGEST 87 字节，SHA-256 `e4adb10c…a0872` | `validation/protected/before-tables.tsv`、`after-tables.tsv`、原件前后 bin 与摘要 JSON |
| 真实浏览器 | Windows Microsoft Edge 125.0.2535.67；两菜单、筛选分页、登记、状态/历史、403 全通过 | `browser/browser-summary.json`、4 张截图、授权/受限网络记录 |
| 后端构建 | 定向 44 模块 BUILD SUCCESS，JDK 17.0.21.1 / Maven 3.8.7 | `logs/final-maven-package.log` |
| 前端检查/构建 | `pnpm ts:check` 与 `pnpm build:local` 退出 0 | `logs/final-frontend-ts-check.log`、`final-frontend-build.log` |
| 迁移 | 空库 baseline0→10 条、validate、重复 migrate 0；V0009 升级只应用 V0010 | `validation/upgrade-verification.json`、Runner 日志、升级前后快照 |

## 首次失败、真实返工与复验

1. 隔离环境在建表前授权领域表出现 `ERROR 1146` 两笔失败；调整为先真实迁移再授权。
2. MySQL 8.4 CHECK 字符集/转义表示与 Runner 校验不一致，首次 migrate 后结构校验退出 2；仅规范化表示形式，未弱化列/操作符/值/顺序校验，随后重复迁移与 V0009 升级通过。
3. operation SQL 注解非常量导致首次编译失败，改为编译期常量拼接后通过；单元测试首次受 Mockito self-attach 限制，改显式 Stub 后 10/10。
4. Integration attempt-01 因隔离运行账号缺少 `FOR UPDATE` 所需 MySQL UPDATE 权限出现 3 个 500；恢复最小锁读权限后 attempt-02 暴露 2 个测试驱动断言问题，修正后 attempt-03 6/6。
5. Security attempt-01/02 的 4 个失败均为测试驱动（合法 DISMISS 误判、错误租户请求头、重复解包、MANUAL 误要求来源权限）；attempt-03 4/4。
6. Consistency attempt-01～03 的失败来自触发函数隔离配置、调拨项目参数、标准 EXPLAIN 读取和逗号候选索引解析；attempt-04 7/7。故障注入真实返回 500 且主表/状态回滚、同请求复验成功均保留。
7. 浏览器前四轮失败来自自动化选择器/严格模式/自定义 Dialog 关闭方式；第五轮真实 Edge 全流程成功。领域验证首轮因本地 fat-jar 路径错误未编译，修正后 14/14。
8. 根工程全量离线 Maven 因缓存缺少无关 BOM 元数据提前失败；授权范围对应的 `yudao-server -am` 44 模块构建成功，未扩展修复无关依赖。

原始失败与通过日志保留在 ZIP 的 `logs/junit-*`；未把成功日志伪装为首次失败，未删除失败记录。

## 耗时、Token 与费用

- G22 实施起点：`2026-12-24T14:33:33.450Z`（当前会话 turn_context）。证据打包快照：`2026-12-25T04:51:15.364Z`，实际墙钟耗时约 `51461 秒（857.7 分钟，约 14 小时 17 分 41 秒）`。
- 截至快照的累计 Token：input `183408379`，cached input `182235008`，cache write `0`，output `618806`，reasoning output `355281`，total `184027185`。该值来自当前会话累计 `turn_token_usage` 的最后可观测记录，后续编排轮次未计入。
- 实际费用：`UNKNOWN`。本地运行环境与已读取会话记录未提供账单/计费金额，不作估算。

## 结果边界

- 全部运行验证使用隔离合成数据；不构成生产容量、性能 SLA、生产硬件或生产部署结论。
- AC-20 的真实 EXPLAIN 显示 10,000 称重查询使用 `ix_received_time`；约 1,000 行的任务/交付/事件查询具备候选索引，但 MySQL 8.4 优化器选择约 1,000 行项目范围扫描。系统以显式租户/项目条件及 `LIMIT` 保持应用侧有界读取，未将合成结果外推为生产容量承诺。
- 供应商上游精确模型版本后缀不可独立观测；只确认实际会话 provider=`deepseek`、model=`deepseek-flash`、effort=`max`。
- 继承 G12～G21 限制、BLOCK-001～007、未批准技术决定与全部生产边界。CI、独立审核、验收、合并、关闭和生产部署均不在本归档授权内。
