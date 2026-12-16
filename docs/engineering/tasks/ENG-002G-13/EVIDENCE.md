# CP-00 证据

- 远端目标 fc7ef1ba8c43c657d6bee22184cd6600e70cc99a、私有证据 main 25175e6d01838fcdb34877b9555d0a11fc9bce0b 和固定树一致。GitHub API 查询无任务 PR，检查前本地及远端均无任务分支。私有证据为 private 且当前身份具备 push。
- 精确业务 84 条、证据 15 条逐项按固定树检查，无重复或错误 A/M。BE-AC-01～38 和 STOP-01～18 连续齐全。
- 从固定证据提交读取原始字节。样本 A 747 字节，SHA-256 cc195cd9753b944bfe3e3d2350eba8dc60904e5a68a29241c5fbc8fbdeb7b5d7；B 516 字节，SHA-256 4cba112440095068ee182c970213f7f7fb6b7aad8c617a1c85013faacb05a725。两份 Git Blob 匹配批准。B 保留 B88C; 及 LF。
- 历史 V0001 摘要 a0fa3cb98a1e7bf433e7266ab12805ae229f884d65e3249f7aedd6fca1dec443，V0002 摘要 0247a5660bbd8571ebbaadc315e85dbbd3386b04a336a673cd9214e2abff68cf。
- OpenJDK 17.0.21.1、Maven 3.8.7，以及现有隔离构建工具 Maven 3.9.12 实际复核。Docker 29.10.2、Compose v5.8.1、Unix endpoint /var/run/docker.sock。Docker 文件系统 943 GiB 可用、约 64M inode 可用，Windows D 挂载约 130 GiB 可用。
- 固定 MySQL 8.4.13、历史 RabbitMQ 4.2.9 均实际启动，回环探测通过。MySQL 实际 UUID、marker、sanitation_lab、UTC、root@localhost、零张表均验证。证据 /tmp/eng002g13-cp00-environment.log，SHA-256 5d30f9d68c2c9f997215bda81c7a8bfb983908b2ecb95fe6a2c57365163d9cd4。预检脚本退出 0，仅清理本轮自建临时容器和其匿名卷。未执行业务迁移或消息验收。

## CP-01 实际测试

使用 JDK17、Maven 3.9.12，以固定 Git 对象提取原件到独立目录。执行受影响两模块 reactor 的 MobaEnvelopeParserTest、MobaTestIngressServiceTest、MobaWeighingAdapterTest、StandardWeighingEventTest，命令退出 0，5 项通过，无跳过。证据 /tmp/eng002g13-cp01-targeted.log。入口定向测试使用委托夹具，真实 SQL 可靠性和 RuoYi 验证安排在隔离集成阶段。

## CP-02 实际证据

- run_eng002g13_lab.py --new-private-dir /tmp/eng002g13-lab-main --classpath-file /tmp/eng002g12-flyway-classpath 退出 0。MySQL UUID 1473d8d3-f842-11f1-96a2-4aa35d2935e3，127.0.0.1:32779。RabbitMQ 4.2.9，127.0.0.1:32778。迁移 applied=3，validate 通过，重复 applied=0。/tmp/eng002g13-cp02-migration.log。
- JDK17/Maven 3.9.12，独立 Server 夹具 SanitationWeighingIntegrationTest 执行两项，退出 0、零失败、零跳过。实际覆盖跨终端伪造、同身份异原件、两个样本、并发、业务回滚和持久拒绝。/tmp/eng002g13-cp02-integration-final.log。夹具含故障注入专用行，测试固定样本按原件 ID 核对。

## CP-03 实际证据

独立 Relay 夹具 UUID fe2b406e-f847-11f1-a5d8-3a03cb2d383d，MySQL 回环 32781、RabbitMQ 回环 32780，固定隔离镜像对应 MySQL 8.4.13、RabbitMQ 4.2.9。先后运行 SanitationRelayIntegrationTest，及连同 IngestOutboxRelayTest、IngestOutboxPublisherTest、IngestEventApiTest、OriginalIngestedConsumerTest 的 JDK17 验证，退出 0。原始日志 /tmp/eng002g13-cp03-integration.log 和 /tmp/eng002g13-cp03-verified.log。后者同时记录精确队列的至少一次死信策略。Confirm 丢失为实际发送后的模拟响应丢失。

## CP-04 固定证据

私有证据提交 `bf9ffd30a5bd4d4cbf557f9569c3a494a64f8765`，父提交 `25175e6d01838fcdb34877b9555d0a11fc9bce0b`，Tree `808b301f7a10b7fa864cf9fbcf733f2ef46d3b91`。前缀 `evidence/ENG-002G-13/backend/`，15 条新增。SHA256SUMS 文件摘要 `3eacc7b0ecc7323c5fc575aba5d02a85c8ec1b523c6df5e27e3fe54d1cea7a58`。读取固定证据提交下的 archive-manifest.json 可核查两包成员字节长度、SHA-256、JUnit 原始与归档摘要。JUnit 副本移除 properties 及控制台字段，实际日志独立保存；对已知隔离秘密值及常见凭据模式逐文件检查。

受测批次退出 0，合计 139 项，包括 119 项 G12 回归。两套 G13 隔离夹具均走 V0001～V0003，G12 独立夹具验证 V0001～V0002。SQL 回读、命令、故障注入、初次编译失败、通过重试及执行日志均可在固定证据复核。

[固定证据目录](https://github.com/weeleng/car_weight_evidence/tree/bf9ffd30a5bd4d4cbf557f9569c3a494a64f8765/evidence/ENG-002G-13/backend)

## CP-05B 本地证据

本轮保留历史 FE-STOP-06 失败包。新实例的 `db-gate.json`、`DB-RC-SHA256SUMS`、Runner 原始日志及迁移前后快照可复核 12 项数据库恢复条件。认证记录为 `auth-http.json` 和 `browser-auth.json`。保留最先观察到的 OAuth2 退出授权错误及租户名称编码错误。证据扩展归档按 CP-05E 限定授权处理。

## CP-05D 固定受测材料

真实 HTTP 记录 `weighing-http-final.json`，Chromium 页面及原件下载记录 `weighing-browser-final.json`，仅查询账号记录 `browser-query-only.json`，实际大整数往返 `browser-big-id.json`，只读 MySQL 与 RabbitMQ 记录 `final-db-rabbit.tsv`。保留 `weighing-http-before-relay.json` 作为首次端到端失败证据。本地包包含成员长度与 SHA-256；扩展归档等待精确授权。
