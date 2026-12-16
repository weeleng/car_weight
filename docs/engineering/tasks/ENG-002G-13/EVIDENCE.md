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


## CP-05E 正式证据

私有提交 `28999cebab3d6224f6ba41ec61981c14eaf7604d`，Parent `ada3638dae9ac1ef9fbabcbd24c186a680f68f0c`，Tree `8527095bd13947fe41bae436fb8e3c33c0611b63`，相对于固定父提交为 10A／1M，相对于原证据基线 `198d6c55734220157f51efde1c68b58e3f89b993` 为 13A／1M。负责人补充接受父提交中三个实际新增文件。原权限历史及验收快照保留，历史 FE-AC-24 为 BLOCKED。方案 D 证据和 RECOVERY_INDEX.md 均逐字节一致。

固定运行包有 83 个成员、82 条内部摘要和 81 条内部 Manifest 记录。正式导入清单、保护清单、构建日志、HTTP 记录和浏览器记录分别逐字节取自 `cp05a/import.tsv`、`cp05a/protected.tsv`、`validation/fixed-build.log`、`validation/fixed-http.json`、`validation/weighing-browser-final.json`。浏览器 ZIP 收录实际存在的 JSON 与日志，附来源清单及成员摘要。正式审核包没有最终运行截图、录像、HAR、下载原件副本。方案 E 固定原件未重新打包，内外两层 89 条摘要通过。构建日志的 Vite 原始行尾空格按字节保留。凭据检查保留 vendor 格式候选和审核限制。

前端 SHA256SUMS 覆盖新增文件、三个固定文件与方案 E 子目录的摘要入口，自身除外。附加长期规则逐字保留原有部分，唯一修改为 PROJECT_RULES.md。以下 Blob 与长度已从 GitHub Tree 回读，SHA-256 由相同 Git Blob 内容实际计算。

| 属性 | 路径 | 字节 | Git Blob | SHA-256 |
| --- | --- | ---: | --- | --- |
| A | `evidence/ENG-002G-13/frontend/SHA256SUMS` | 1074 | `933185ff71e864e44cc897ddcb10f73cd3f94ec4` | `06746e9fbdf7b151e8c2aa0879f3afd75bc7588471f4ecf4e5cb8e5a8948ac7f` |
| A | `evidence/ENG-002G-13/frontend/browser-evidence.zip` | 6575 | `62a540406ba07c1446061ed9a24449b1346daa2e` | `6e0a1b5eefbcaaad21c9fc8c1cb8f8d22c584927e30ce85d8a7034d0cddcf77f` |
| A | `evidence/ENG-002G-13/frontend/browser-verification.json` | 2720 | `0060fb7875db515a21dbc5961c2fe86aa600f5e6` | `69b586b8aa50709ea034e058a0e885900a6976e8c239f0f0c54eb4877210ac7d` |
| A | `evidence/ENG-002G-13/frontend/environment.json` | 3641 | `ebf588791a0c6236bc7555103b1252528fdfc17e` | `a3e8d2861cbc1094cdcb6b29b8291e1257e870ef632254f08b37a99842b15e8f` |
| A | `evidence/ENG-002G-13/frontend/frontend-build.log` | 29810 | `eb846143d01a292a0bfb95e133b28d7ddcd0db21` | `498430aa48e327c372ef75ebe51d424185e556d8417532a3605fb492f14b6ea4` |
| A | `evidence/ENG-002G-13/frontend/http-verification.json` | 6521 | `9a1bd4f0571ee1c117a6d6af8cc98c00aac1ec49` | `7cc80913e0a766aa60c7483da4d4f7b7cde908a7a1bc65f8ca8fde94aa7275f3` |
| A | `evidence/ENG-002G-13/frontend/official-import-manifest.tsv` | 131496 | `098c1cd213d97a60fe12da10fd36a92f554829bd` | `a9e749007c9415e7cd73baad0614bbf1ceeb22b56f59f7920be2013913ddad61` |
| A | `evidence/ENG-002G-13/frontend/plan-e-validation/SHA256SUMS` | 89 | `262806da338b09142c5e097106ca261e5261ea48` | `1973443cddfd935bb70b78c62474632877831772e0753151946f546553f5c632` |
| A | `evidence/ENG-002G-13/frontend/plan-e-validation/validation-package.zip` | 689369 | `76637a31672388257db2b81ea0b69020757f58cc` | `c89a8c69f22c66001fa8f9774fc573e45bc28eb402e84fda92f130a5ba9004cf` |
| A | `evidence/ENG-002G-13/frontend/protected-files.tsv` | 835 | `dea8b46ab8f80b480b6cd843cc65c0143a54a790` | `eb1878903ed57766f1810c480405099892f792deb8e0b6dc8497ff0bf4631154` |
| M | `recovery/PROJECT_RULES.md` | 14692 | `5ba4a09f1f51876d4180d83a41fc2727d5fb0369` | `56e26cde2356d9a54c56579f7f58e42772be92abeafcb3ab7c241923a71a4e98` |

[固定证据目录](https://github.com/weeleng/car_weight_evidence/tree/28999cebab3d6224f6ba41ec61981c14eaf7604d/evidence/ENG-002G-13/frontend)
