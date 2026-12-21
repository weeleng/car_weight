# G15 CP-01 停止证据

固定业务 Base `d62227c97554393a5191839a863f28659a78e798`，Tree `ab5d1d88e3fbd4521e659a379ccfd99927e7c600`。设计归档 `9c83aab4352894bc8d8988dc85e6d3c529269034`，Tree `95d16faa3b7b74920eb3f603e69104936780497d`。固定设计外层清单 SHA-256 `a480b2b899d456996b0f1fbf26b5e6b80540ab2d328213e67decdc03a78b44ef`。

JDK 21.0.13.1 和 Maven 3.9.12 可用。隔离 MySQL 8.4.13，独立回环端口 32804，UUID `b0b6e827-facc-11f1-8fc0-82f972ba2d07`，marker `eng002g15-isolated`，schema `sanitation_lab`。旧目标到 V0004 成功。同独立数据卷经容器重建，实际 UUID 一致并切换为 review 隔离标识。错误 UUID、默认端口与错误标识均退出 2。V4→V5 前的 review validate 退出 0。

执行命令为 `java -cp <固定隔离 Runner 依赖> cn.iocoder.sanitation.tools.Runner migrate review db/migration`。Flyway 应用 V0005，后置 Flyway validate 已通过。Runner `catalog-after-migrate` 出现 IllegalArgumentException，退出 2。单独只读调用原 Runner 的目录检查，结果 `Unexpected check constraints`。实际 MySQL 信息架构对枚举 CHECK 的字符串常量附带 `_utf8mb4`，与固定 SQL 文本表达不同。常量集合及旧结构保护必须继续纳入复验。后续未执行 migrate、repair 或清理。

原有 17 张环卫业务表的行快照在迁移前与只读复核时 SHA-256 一致 `472cb628cfcb8e1b335eb94cab90b3b71ba1eb2e48dc8cb4d5cfe493cafe68e5`。历史前缀 0～4 的脚本、CRC 与成功标记一致，V0005 已记一条成功记录，CRC `1331733901`。第一次验证的二进制快照采集错误作为独立脚本故障保留。

## Runner 原始失败日志

```text
Dec 18, 2026 6:21:11 PM org.flywaydb.core.FlywayExecutor init
INFO: Database: jdbc:mysql://127.0.0.1:32804/sanitation_lab?sslMode=REQUIRED&connectTimeout=3000&socketTimeout=30000&connectionTimeZone=UTC&preserveInstants=true (MySQL 8.4)
Dec 18, 2026 6:21:11 PM org.flywaydb.core.internal.command.DbValidate validate
INFO: Successfully validated 6 migrations (execution time 00:00.022s)
Dec 18, 2026 6:21:11 PM org.flywaydb.core.FlywayExecutor init
INFO: Database: jdbc:mysql://127.0.0.1:32804/sanitation_lab?sslMode=REQUIRED&connectTimeout=3000&socketTimeout=30000&connectionTimeZone=UTC&preserveInstants=true (MySQL 8.4)
Dec 18, 2026 6:21:11 PM org.flywaydb.core.internal.command.DbValidate validate
INFO: Successfully validated 6 migrations (execution time 00:00.006s)
Dec 18, 2026 6:21:11 PM org.flywaydb.core.internal.command.DbMigrate migrateGroup
INFO: Current version of schema `sanitation_lab`: 0004
Dec 18, 2026 6:21:11 PM org.flywaydb.core.internal.command.DbMigrate doMigrateGroup
INFO: Migrating schema `sanitation_lab` to version "0005 - sanitation weighing review"
Dec 18, 2026 6:21:11 PM org.flywaydb.core.internal.command.DbMigrate logSummary
INFO: Successfully applied 1 migration to schema `sanitation_lab`, now at version v0005 (execution time 00:00.206s)
Dec 18, 2026 6:21:11 PM org.flywaydb.core.FlywayExecutor init
INFO: Database: jdbc:mysql://127.0.0.1:32804/sanitation_lab?sslMode=REQUIRED&connectTimeout=3000&socketTimeout=30000&connectionTimeZone=UTC&preserveInstants=true (MySQL 8.4)
Dec 18, 2026 6:21:11 PM org.flywaydb.core.internal.command.DbValidate validate
INFO: Successfully validated 6 migrations (execution time 00:00.005s)
Input refused: phase=catalog-after-migrate type=IllegalArgumentException SQLState=UNKNOWN vendorCode=UNKNOWN migrationVersion=NOT_AVAILABLE

EXIT=2
```

## 只读实际 CHECK 与 Flyway 历史

```text
sanitation_weighing_review	ck_review_decision	(`decision` in (_utf8mb4\\'CONFIRMED\\',_utf8mb4\\'CORRECTED\\',_utf8mb4\\'EXCLUDED\\',_utf8mb4\\'NEEDS_EVIDENCE\\'))
sanitation_weighing_review	ck_review_deleted	(`deleted` = 0x00)
sanitation_weighing_review	ck_review_revision	(`revision` > 0)
sanitation_weighing_review	ck_review_weight	((`reviewed_net_weight` is null) or (`reviewed_net_weight` >= 0))
sanitation_weighing_review_detail	ck_review_attr_origin	(`attribution_origin` in (_utf8mb4\\'SOURCE_SNAPSHOT\\',_utf8mb4\\'MANUAL_EVIDENCE\\',_utf8mb4\\'NONE\\'))
sanitation_weighing_review_detail	ck_review_attr_state	(`attribution_state` in (_utf8mb4\\'CONFIRMED\\',_utf8mb4\\'UNRESOLVED\\'))
sanitation_weighing_review_detail	ck_review_detail_deleted	(`deleted` = 0x00)
sanitation_weighing_review_detail	ck_review_detail_weight	((`reviewed_net_weight` is null) or (`reviewed_net_weight` >= 0))
1	0	<< Flyway Baseline >>	NULL	1
2	0001	V0001__sanitation_device.sql	-1046717372	1
3	0002	V0002__sanitation_ingest.sql	1353495242	1
4	0003	V0003__sanitation_weighing.sql	1700484054	1
5	0004	V0004__sanitation_base.sql	45781620	1
6	0005	V0005__sanitation_weighing_review.sql	1331733901	1
readonly-catalog-diagnostic=IllegalArgumentException: Unexpected check constraints
```

## 本地故障证据摘要

```text
15c2db6017af885e4d9692c63cbcba23b353dd72379c4b878df817b0f70f04fd  review-migrate.log
2127ee29de8cbc9c8603992043f80ca08e7409c1c05ec7ac1e9820de2e37cc58  review-readonly-checks.tsv
83c5aab648749a474bbeb5de3768f2e02492d69419ee7ac91672c1aef68d4534  review-readonly-history.tsv
5553ba8996025cddc0f966653ba3e15289527d0bbf2fbce21147a7957e18eafb  review-readonly-ddl.tsv
60fa16887dd0b170f9426df56bbb3f57ba94104060627ae4b6325b20343566e6  review-catalog-reason.log
7d90f60724b3b12d39b9dfc102b0210d65daa088df792eb0678670936db4f7c0  review-readonly-old-records.sha256
59e318248eacb0cab35b5c850db49533ffe920f815b8ee938b3cfb026edb937f  db-snapshot-harness-failure.log
```

## STOP-05 恢复证据

新隔离库迁移及 Flyway／Runner 校验退出 0，重复应用 0 条。lab、weighing、base 独立真实环境首次分别应用 2、3、4 条且重复应用 0。原 V0005 DDL 与 seed 按批准字节复算。

保留原始失败记录及本轮两类诊断。MySQL 枚举 CHECK 的目录字段包含真实反斜杠字节，限定匹配已通过。另有首轮结构夹具的 mysql CLI 默认 latin1，Runner 正确拒绝该改变；后续夹具显式使用 utf8mb4 并通过正确等价表达和全部负例。并行启动碰到宿主原生 AIO 配额，新隔离容器使用 innodb-use-native-aio=OFF 后通过，宿主配置及历史实例保持原状。

定向复验日志 SHA-256

```text
fde19ea5c23cf9806c616a8b6e82f68389cff738650ee1d058c9670002f18d2c  review-migrate.log
417e0e8ce065edbf90ac1111a99bdb21c9716e2f6a7ddf72ce82d70aea2c59b1  review-post-validate.log
95f2f65d2a635cdf802d82272abd37f9cc96994b5a56f1d9a0346dc11b6ee0d8  review-repeat.log
b878e38e144f879285fbb46b16efc8cec8f3c07b1e00c49883db742c40c95753  enum-reordered.log
7750c7b48ff650488fffa0a2eadf54290f12f5716ad4cdbc724a39e999173d3c  enum-removed.log
7750c7b48ff650488fffa0a2eadf54290f12f5716ad4cdbc724a39e999173d3c  enum-added.log
7750c7b48ff650488fffa0a2eadf54290f12f5716ad4cdbc724a39e999173d3c  enum-replaced-case.log
7750c7b48ff650488fffa0a2eadf54290f12f5716ad4cdbc724a39e999173d3c  disabled-check.log
7eece64e0f31b6fec1bfcdd33c41bd5ece6978ab10d4dc6f30f5b4708a325466  review-final-validate.log
596c14d2e296eab6551c823859b5846c281d9698226438ed0c37e2f475bcff4c  history-before.tsv
83c5aab648749a474bbeb5de3768f2e02492d69419ee7ac91672c1aef68d4534  history-after.tsv
e24e433193bbe0002d7d0ff5d635c11dfe06810d8bf71979320effbdee42c8cb  upgrade-old-before.tsv
e24e433193bbe0002d7d0ff5d635c11dfe06810d8bf71979320effbdee42c8cb  upgrade-old-after.tsv
```

## CP-02 STOP-09 只读对照

独立 G15 回环 MySQL 的 UUID `7e5465d6-fad0-11f1-ad8e-464e000f6299`、报告主机 `eng002g15-isolated`、库 `sanitation_lab`。测试账号、项目及记录均为隔离夹具。撤权与审核两个真实 HTTP 请求均返回业务码 0。只读回查关联了相同租户、项目和审核人，成员结束时间早于审核时间 28 毫秒。以下记录为原只读输出。

```text
7e5465d6-fad0-11f1-ad8e-464e000f6299	eng002g15-isolated	sanitation_lab
190012	13403	2026-12-18 11:02:40.208	2026-12-18 10:49:22.218	2026-12-18 11:02:40.180	-28000
```

G15 Java 单元 2 项通过，首轮 HTTP 集成 7 项中 6 项通过且 1 项登录超时。权限套件单独复验 2 项通过。独立撤权竞争随后揭示 STOP-09，与先前同版本提交及同 token 竞争通过的证据分别保留。MySQL 子行故障注入后头/明细无残留，夹具 trigger 已移除；runtime 审核 UPDATE/DELETE 均被数据库拒绝。该故障验证前后的受保护合成原数据快照 SHA-256 相同。

Chromium 已实际打开审核详情、查询原件、以字符串 12.345 提交并查看版本。另一个会话将版本推进后，当前窗口收到 423 并提示重新载入，未自动重提。只读角色路径的定位等待超时，浏览器整体验收未通过。固定 MOBA 样本回归尚有 HTTP 503。主要日志保持各次实际结果。

暂停证据摘要

```text
8fd5cbaf98e3a8d43782289c313579cb558cdbe23457689f0cc58b3d5f0dc922  revocation-race.log
18c68e593c70f86b072b18f6d38cc2fbf357bdb9be3b1beae1717ead50aa3b92  revocation-order-first.tsv
83cf08bb03596ba1291c0570caef4ae6d2ab031b87eef144e88dcb7c32c55682  g15-tests-first.log
db6074cf3fc12eb7bbc595f0f67d6200ea08fd3d1ea683ab68779c99f10534db  g15-security-recheck.log
5aa9297d086795262cac5d81885f5cbb677845d4e6ddd8785a7ec80a362b288f  review-native-verification.json
4c4ac33cee428a09e2472c222f25b4b2b959893f5886693dc30cc32a0b9ea7dd  browser-g15.json
fc687a9697dc0d6a65a145984d58ebe9c81e661066f234f1c05b54569c9569e3  moba-verification.json
```

## STOP-09 中断后证据回读

`targeted-tests.log` 前次工具输出显示 `WeighingReviewRulesTest` 2 项、`SanitationWeighingReviewSecurityTest` 2 项、`SanitationWeighingReviewConcurrencyTest` 3 项、`SanitationWeighingReviewIntegrationTest` 3 项通过。原始日志、JUnit XML 及受测 WIP 本次均未找到，证据状态为 `NOT_VERIFIED`。本次可核对的 MySQL 复验容器 ID 前缀为 `c55f14b6bd13`，状态为 `Exited (255)`。容器清单不能证明 Maven 测试结果。未归档替代日志或伪造摘要。

## STOP-09 重建版定向证据

固定受测输入 `ae2400930c12da4df94a0bf019b04342471f0841`，Tree `1e817f68596a14f6932671fd8dac2a325080e3c6`。两项规则测试、两项真实权限测试、三项并发、三项集成共 10 项通过。原始结果与校正夹具前失败分开保存在持久目录 `/home/jimmy/workspace/eng002g15-stop09-evidence`，摘要见 `STOP09-targeted-SHA256SUMS`。MySQL 锁等待目录分别证实项目先由撤权事务和审核事务持有时的真实阻塞关系。

使用同版本 MyBatis 与 Spring JDBC 在该隔离库执行只读事务探针。在 SESSION 缓存及 READ COMMITTED 下，物理连接 43 值及事务 SqlSession 保持相同，锁前映射时间为 UTC 08:17:53.217，锁后实际数据库时间为 08:17:53.235，清缓存前映射仍是 08:17:53.217，清理后映射为 08:17:53.236。探针复现缓存机制；应用授权行为由固定修复构建上的真实 HTTP 和锁等待独立验证。

本次 MOBA 隔离回归实际应用固定样本 SHA-256，两个样本均由可靠 INGEST 接收且 Outbox 为 PUBLISHED、Inbox 为 RECORDED。投影上报净重 60.000／0.000，时间仍为 UNVERIFIED_SOURCE_ZONE，无可信事件时间，原件 HTTP 回读原始字节一致，重复提交返回 DUPLICATE_COMMITTED 且未产生额外投影。使用过往独立隔离账号的终端行锁所需权限，本次实验的成功不替代旧 HTTP 503 原始诊断。保留旧 FAIL。探针及 MOBA 结果摘要见 `root-and-moba-SHA256SUMS`。

## CP-FINAL 私有正式证据

私有证据 `weeleng/car_weight_evidence@a7c546467c66942a203f18fa7d2c0fc9b50dcd3b`，Parent `9c83aab4352894bc8d8988dc85e6d3c529269034`，Tree `0cf3287647bb449025ab432fab195a3d7f5e8a2f`，6A。目录为 `evidence/ENG-002G-15/`，外层 `SHA256SUMS` 摘要 `918086c2d95ffa141fdef51b6c7373b75ba6595a85d3bca1675f2bd85615f2a2`，覆盖其余五件。运行 ZIP 246400 字节，114 个成员，其中 113 条成员摘要和 1 份清单。检验了 ZIP 全部原始字节及成员完整性，已对当前隔离凭据值和常见密钥格式扫描。私有服务器原日志、凭据文件以及含会话数据的调试材料排除在归档之外。

证据成员包括原始 Maven/Surefire、MySQL 约束与锁目录验证、时钟探针、固定样本、前端及浏览器结果，以及首次夹具和浏览器定位失败。历史临时文件遗失由固定 Git 快照、当时已有摘要及新的独立运行结果如实说明。
