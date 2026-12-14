# CP-00 只读预检

git ls-remote、git rev-parse、gh api 与 git ls-tree 复核通过。目标与批准 Base/Tree 一致，实施分支和同 head PR 不存在，初始工作区干净。git grep 无任务占用匹配（退出 1）。72 条逐文件检查全部符合 A/M 状态，无重复。正式规则 Blob 与批准锚点一致。

证据仓库 weeleng/car_weight_evidence 为 Private，main 为 ebf8938985b9db119ce992b08b6603b423533480，API push=true，已读取该固定提交两份规则。完整树查询未见本任务归档前缀。未写入证据仓库。Docker 客户端及本地 Unix endpoint 可见，MySQL 隔离验收 NOT_RUN。

## CP-01 恢复前置核查

- GitHub 实际查询目标和任务分支及私有证据 main 均匹配，目标提交 Tree 匹配。任务分支 PR 查询返回空，证据仓库为私有，当前身份具备 push 权限，归档前缀尚不存在。CP-00 相对 Base 仅新增 11 个授权文件，摘要 10/10，白名单 52 A、20 M。
- 在 /home/jimmy/workspace/eng002g12-lab 使用 sha256sum 复算 check.py 和 evidence.log，分别与 67f1e5429d33af9508c0a15c02ea41937c38c954cfbc2b32054e3e9ae12d8965 和 18f9cca0b23199f69bbf5ab005cf9703aa03b77017bffe8cb01d08c82477570e 匹配。run.log 首次复算为 18f9cca0b23199f69bbf5ab005cf9703aa03b77017bffe8cb01d08c82477570e，cmp 结果与 evidence.log 一致。历史日志有 42 次退出 0、4 次启动轮询退出 1，并最终记录 PASS。
- 配置为 workspace-write 与 on-request。在普通沙箱使用 Python os.open(O_CREAT|O_EXCL) 尝试创建 /home/jimmy/.eng002g12-write-probe-79a11142ccb34fd5b723a2aa36c7c5c5，退出 1，Errno 30 Read-only file system，文件未创建。
- Ubuntu 24.04.4 LTS，WSL2，默认 JDK 17.0.21.1，独立 JDK 21.0.13.1，Maven 3.8.7。Docker Engine 29.10.2，Compose v5.8.1，默认 Unix socket，Root Dir /var/lib/docker，945 GiB 和 66,724,547 inode 可用。Windows 注册表确认 WSL 路径在 D 盘，CIM 查询 D 盘可用 140323266560 字节。
- 固定本地镜像与两个运行中容器匹配。SQL 复核两次通过，A 32768 与 UUID 228ca61e-f78b-11f1-b7b7-46c74fa29921，B 32769 与 UUID 22f3a8ac-f78b-11f1-a035-461e336fc1d5。MySQL 8.4.13，独立卷、回环、标签、report_host、UTC、空库及四类账号符合预期。运行账号 USAGE，正式权限与迁移仍待验证。

### CP-01 实际验证及停止

- Maven 3.8.7 / JDK17。默认本地 Maven 缓存不可写的离线尝试退出 1。改用 /tmp/eng002g12-maven-repository 后，独立 Runner 编译及生成实际运行类路径退出 0。Flyway 11.20.3 及 Connector/J 9.7.0 使用原固定版本。
- 历史 DatabaseTest 基线试跑在 BeforeAll 发现没有 ENG002C 独立三库夹具，退出 1，未执行三库验收。
- 使用 python3 script/database/validation/run_eng002g12_lab.py、A 和 B 固定标识、原隔离凭据目录及 /tmp/eng002g12-flyway-classpath。错误 catalog、UUID、3306 端口及历史表各退出 2。随后场景 A migrate 退出 1。保留日志 /tmp/eng002g12-cp01-migration.log。
- 只读复核 Docker exec 退出 0，确认 A 的 sanitation_terminal、sanitation_source_grant、flyway_sanitation_schema_history 均存在，历史行数为 0。B 的表清单为空。日志 /tmp/eng002g12-cp01-stop09-sql.log。
- 只读查询 performance_schema 退出 0。记录失败 SQL 摘要 SELECT * FROM sanitation_lab.flyway_sanitation_schema_history FOR UPDATE。另有迁移账号 ER_TABLEACCESS_DENIED_ERROR 计数，错误统计为聚合数据。日志 /tmp/eng002g12-cp01-stop09-digests.log。
- AC-05 本次实际 FAIL。AC-06 NOT_RUN。AC-07 的四个目标拒绝检查通过，重复迁移及其余正式专项仍未完成。其余正式业务验收尚未完成。

### STOP-09 限定恢复核查

- 实际 GitHub 只读查询成功，远端目标、任务分支、目标 Tree 和私有证据 main 与固定提交一致。未见冲突 PR，证据仓库为私有且当前身份具有 push 权限，目标归档前缀为空。
- 固定 CP-00 的 11 条新增文档、10 项摘要和父链匹配，72 条白名单有效。恢复前 41 条路径（27 新增、14 修改）的完整差异与审核包逐字节一致，含 16 个未跟踪文件，35 个快照成员亦逐项比对通过。暂存区为空。
- 审核包 SHA-256 为 19f97d84c0ba75d8f19586a87bddda09d6ebf6db304b1106e369e6a2149e35bd，外层 34 项与原始 8 项通过。原始清单 SHA-256 为 3867a9518f6eab14605ec104e7ac1e624e99badb3faae57493d3017fc44aec9d。
- Ubuntu 24.04.4 LTS、WSL2、OpenJDK 17.0.21.1 和 21.0.13.1、Maven 3.8.7、Docker Engine 29.10.2 与 Compose 5.8.1 实测。Docker default Unix endpoint，Root Dir /var/lib/docker，虚拟文件系统可用 945 GiB，Windows D 盘挂载报告可用 131 GiB，Docker 文件系统可用 inode 66,722,467。现有配置仍为 workspace-write 和 on-request。
- 固定镜像 linux/amd64，本轮 A、B 均以实际 SQL 确认 MySQL 8.4.13、UUID、report_host、数据库和 UTC；实际容器 ID、标签、卷、回环映射和现有 grant 保持。A 三张残留表与 0 历史行，B 0 张表。只读日志 /tmp/eng002g12-stop09-recovery-targets.log。
- FIX-04 发现未明确的协议绑定。参见 C-02、ADR-013 待确认事项、ENG-002G-09 authorization-B.md 的 ID-08/09 和固定源码 OriginalPayload.java、SourceEventOriginal.java、IngressInput.java、EventMetadata.java。当前未执行 FIX-01～05、新实例、授权及迁移复验。

### CP-01 STOP-03 限定恢复后复验

- 脱敏日志、实际首次复验输入摘要及清单保存在 /home/jimmy/workspace/eng002g12-lab/cp01-stop03。8 项完整性核查通过。清单 SHA-256 为 50ee210ce2bb0c26c960c5bdae67f93f37c03fdd248648bb1344f1ba4479662a。此处为本地保存，尚未远端归档。
- A2 eng002g12-a2-4049939ad3，容器 1074dab004daf1c72207b14b41b14dca077656ce92f9ef8eb9bcfa04844fdd93，卷 eng002g12-a2-4049939ad3-data，127.0.0.1:32770，UUID 0757f682-f797-11f1-96d3-f6d289c3d67f。固定镜像 8.4.13，独立于原 A/B。只针对历史表增加 CREATE、UPDATE。实测 A2 的历史为 0001、0002 成功。B 历史为显式 0、0001、0002 成功。两者 validate、重复 migrate 均退出 0，重复执行应用 0 条，业务结构和历史无变化。
- 迁移安全包含错误数据库、UUID、默认端口和历史配置各退出 2。独立缺权夹具意图失败，迁移退出 1，准确诊断为 SQLState 42000、vendor 1142，结构残留保留，随后只读目录验证退出 2。原实例 A 不重试，不修复，不清理，原 JDBC 异常字段仍未知。独立模拟目录校验拒绝失败历史、缺表、错误表形和冲突历史。
- 两个实际实验实例均以 lab_run 锁定终端和来源表、执行回滚式数据验证，拒绝访问历史表或修改/删除原件及删除 Outbox。lab_migrate 无业务终端 UPDATE。合成夹具在实际 MySQL 验证 U64、ASCII 字节差异、UTC 毫秒和 NULL，并确认回滚。正式设备字节格式待证。
- JDK 17.0.21.1 / Maven 3.8.7。定向 TerminalIngressServiceTest 三项与 VerifiedIngressEventTest 三项实际通过，未跳过；Runner SingleSchemaMigrationTest 三项实际通过，未跳过。event-biz 字段映射 compile 退出 0。AC-23 的历史试跑失败保留，三库实际回归待执行。

### CP-02 实际命令与结果

- JDK17，Maven 3.8.7。执行 `mvn --batch-mode --no-transfer-progress -o -Dmaven.repo.local=/tmp/eng002g12-maven-repository -pl yudao-server -am -Dtest=SanitationIngressIntegrationTest,TerminalIngressServiceTest,VerifiedIngressEventTest,IngressPersistenceVerificationTest,DatabaseCredentialVerifierTest,DatabaseAuthorizationVerifierTest,DatabaseSourceScopeVerifierTest,IngestServiceTest -Dsurefire.failIfNoSpecifiedTests=false -Dsurefire.disableXmlReport=true test`。隔离参数由受限本地文件通过环境注入。实际退出 0，18 项定向测试通过，零跳过。其中 7 项 Spring 真实 MySQL 集成，3 项设备测试（含 1 项真实 MySQL），8 项可信交接及适配器单元。
- 事务夹具 eng002g12-a2-ad9b28305f，UUID 14f11860-f79b-11f1-8588-06f775c5cc96，回环端口 32773，与 A/A2/B 分离。实测原件与 Outbox 提交、Outbox 唯一冲突回滚、外部事务拒绝、跨终端并发去重、跨租户拒绝、授权从验证到锁定间变化、真实 MySQL 会话断开及缺失 Outbox 拒绝。通过代理模拟数据库已提交而应用未收到成功响应；续次认证、授权、原件和 Outbox 核查后才返回重复成功。
- 真实 JDBC 写读 UTC 毫秒合成时间及 NULL，已验证时间不可用仍可事务保存，重复不覆盖最初记录。原件时间正式解析 BLOCKED_BY_PROTOCOL_EVIDENCE。AC-20 的 U64 最大值、ASCII 大小写、原始字节和 UTC 精确往返实测通过，不推断正式字节解析。
- 基础回归 `mvn --batch-mode --no-transfer-progress -o -Dmaven.repo.local=/tmp/eng002g12-maven-repository -pl sanitation-modules/sanitation-ingress-core -am test` 退出 0。common 54、codec 17、auth 12、ingress 26，共 109 项，零失败、零跳过。
- 历史三库使用仓库 CI 已固定摘要的 Maven 3.9.12 和 JDK21 执行现有 run_lab.py，Docker 命令包装仅强制本地固定镜像和限制本轮历史夹具清理。共 45 项脚本检查通过，实际 DatabaseTest 9 项及 SingleSchemaMigrationTest 3 项通过。保留先前缺失夹具失败。独立历史夹具结束后按原工具清理。
- 本地待归档证据由 /tmp/eng002g12-archive-path 指向，最终远端证据入口见交付记录。首轮集成注错失败和普通沙箱 Mockito 启动失败分开保留。Spring 验证使用 Server 模块专用隔离上下文，未启动无关常驻服务。

## CP-FINAL 私有归档

证据仓库 `weeleng/car_weight_evidence`，提交 `438f36c8b96e66ded63fbe345e3dfdb09717acfb`，父提交 `ebf8938985b9db119ce992b08b6603b423533480`，Tree `ab7ba76236cf0580ca2977f99da1ae43d10031a7`。归档前缀 `evidence/ENG-002G-12/`，共 36 项（含清单）。35 项内容均通过摘要核查。清单 SHA-256 `710e846624596a19032160fa30c9a469d8e2781c3d59706d86775a575b663ea8`。固定恢复规则及历史证据未改。

在业务固定提交 `90be2ec3e3bd472ba432f469fc4c383850cbabbd` 工作区干净时，以 CP-02 同一测试列表执行 JDK17 复验，18 项全部通过，零跳过。见私有证据 final/jdk17-fixed-head.log。补充执行 Runner validate 的错误账号凭据和错误环境标识，均退出 2，前者实测 SQLState 28000、vendor 1045。证据仅收录必要文件，逐文件核对已知隔离凭据和凭据模式，未纳入秘密文件或不必要环境转储。
