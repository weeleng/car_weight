# CP-04 隔离验证

被测基线 `210a36c5e53f702703a681fa7f16127df1765f1e`，CP-04 文件由清单固定。Linux x86_64，Docker 29.9.2、Compose 2.40.3、SQLite 3.53.1，MySQL 8.4.13 / InnoDB，RabbitMQ 4.2.9，客户端仅连接本机隔离端口。镜像 digest 见拉取证据。测试账户限独立数据库，随机凭据未归档。Broker 和 MySQL 分别执行。初次组合启动因磁盘不足退出 1，单独 MySQL 创建超过 100 秒退出 124，容器随后 Created，启动成功。首轮 MySQL 测试因 SQL 注释被分号拆开而在 setUpClass 失败，保留原日志；修正顺序为先剥注释再拆语句，重跑通过。`mysql-readiness.txt` 也保留初始连接失败。测试资源及临时凭据已清理。

| 层级 | 实际结果 |
|---|---|
| V1 机器契约 | 1 个方法 PASS，非法 UNKNOWN 带提交 ID 和无证据 COMMITTED 被拒 |
| V2 MySQL 字段 | 0、2^53 前后、最大 U64 5 个往返，2^64 拒绝，全局键跨租户不给出旧结果 |
| V3 MySQL 竞争 | 同身份 2/10/50、异原件 10、不同身份 10，共 5 组×20 轮；READ COMMITTED 与 REPEATABLE READ；另 2 进程 1 轮。同身份限一新增，异原件 100 冲突 |
| V4 原子性 | MySQL 三处显式回滚、提交前连接关闭、独立进程中断、提交后应用丢响应各 1，另真实锁等待 1205 后回滚与重试；SQLite 另有 7 个故障点。MySQL 最终 (290,290,290,0)，四元为登记、原件、Outbox、缺项 |
| V5 权威查证 | 应用响应丢失复用已有记录及 UNKNOWN 规则通过；真正 COMMIT 确认丢失 NOT_RUN |
| V6 栅栏 | MySQL 合成版本行锁和 SQLite 写事务分别执行；正式授权、时态链、服务互认 NOT_RUN |
| V7 Outbox | SQLite 两发布者竞争，过期后续领，旧租约不能标记成功 |
| V8 Broker | RabbitMQ 真实确认 2、不可路由 1；模拟 Relay 未更新 SQL 后同一 ID 重投，实际消费通道关闭触发一次重投；真实 Broker 宕机、确认丢包和节点重启 NOT_RUN |
| V9 T2 | SQLite 回滚及提交未 ACK、4 次重复调用；Broker 交叉验证，两次重复消费仍只有 1 条合成副作用 |
| V10 批次 | SQLite 预检、异原件/非法/未授权拒绝、部分结果未知及重排重试，最终 (3,3,3,0)；正式 HTTP 未执行 |

最终 17 个测试方法 PASS，0 FAIL、0 ERROR、0 SKIPPED；首轮 MySQL 初始化错误单列，0 个方法运行。子用例未独立统计。数据库崩溃/重启、真正死锁、Broker 停机/确认丢包、生产 Spring 数据源、真实认证/设备/财务及签发权限隔离均未验证。

[命令与退出码](evidence/cp-04/execution.txt) · [版本](evidence/cp-04/tool-versions.txt) · [环境](evidence/cp-04/environment.txt) · [镜像 MySQL](evidence/cp-04/pull-mysql.txt) · [镜像 RabbitMQ](evidence/cp-04/pull-rabbitmq.txt) · [首次启动](evidence/cp-04/compose-up.txt) · [MySQL 首轮错误](evidence/cp-04/mysql-first.log) · [MySQL 最终](evidence/cp-04/mysql.log) · [故障](evidence/cp-04/mysql-faults.log) · [Broker](evidence/cp-04/broker.log) · [SQLite](evidence/cp-04/validation.log) · [契约](evidence/cp-04/contract.log) · [清理](evidence/cp-04/mysql-final-cleanup.txt) · [SHA-256](evidence/cp-04/SHA256SUMS)

提交前使用 git status、git diff --check、git diff --cached --check、git diff --cached --name-status，另做追加保护、相对链接和常见凭据模式扫描。Docker 进度和监听探针三个原始文本保留工具行尾空白，局部 Git 属性仅豁免这三份原件的空白检查。所有证据仍以实际原字节复算。
