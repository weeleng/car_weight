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
