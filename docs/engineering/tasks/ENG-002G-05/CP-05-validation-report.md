# CP-05 隔离综合验证与补证

## 范围、拓扑和环境

基线 `840538d583fd507de74d801610f9fe674191cc7f`，父链、目标 ref、51 条历史路径、关联 PR 和工作区开工已核对。复用 CP-04 MySQL DDL 项和 CP-01～04 语义；HTTP 为独立合成探针，字段与结果为实验夹具，正式 CP-01 路由、批次和全部 Schema 兼容未通过该探针验收。未更改任何历史契约。

Docker 29.9.2 使用 VFS，初始磁盘约 4.9 GiB 可用，MySQL 启动后实测余 455 MiB。为避免同机复现 CP-04 的磁盘耗尽，MySQL 和 RabbitMQ 分开执行。两个实例各用测试专属 Compose 资源及命名卷，端口限 127.0.0.1，密码为临时随机值。MySQL 账户限独立测试库，RabbitMQ 使用测试 broker 独立账户。MySQL 8.4.13、RabbitMQ 4.2.9 使用 CP-04 镜像 digest。运行宿主 Java 21，仓库目标 Java 17、Spring Boot 3.5.16，宿主未发现 Maven。真实 Spring 事务和端到端组合链未执行。[环境](evidence/cp-05/environment.txt) · [配置](validation/cp-05/compose.yaml) · [命令](evidence/cp-05/execution.md)

工作范围为两段实际运行：
1. PAD / Android 独立合成进程 → Gateway HTTP → INGEST HTTP → MySQL T1，另走同入口查权威结果。网关对请求字节做实验 HMAC，INGEST 拒绝伪造头。未执行实际短期 Bearer、可信租户/项目授权链、生产服务身份或防重放。
2. 独立 RabbitMQ 持久交换器、持久 classic 队列、持久消息和命名卷，真实 confirm、mandatory return、异常重启、状态恢复及重投。此段没有 MySQL Relay 或 BUSINESS T2，更未做跨库共享事务。

## 真实 COMMIT 确认与权威查询

协议感知代理仅用于隔离明文 MySQL 连接，其他服务不经过。A 类在代理接到真实 COM_QUERY COMMIT 后不转发即断开，10 轮客户端均收到 MySQL 2013；独立连接未观察到三类记录。C 类转发 COMMIT，读取服务器真实 MySQL OK 包后中断连接，10 轮均收到 2013，零字节 OK 确认被转发；独立连接均看到登记、原件 SHA-256 和 Outbox 逻辑引用。两种情况均以 UNKNOWN 表示客户端观测，无提交记录 ID。按原键重试，前者首次提交，后者返回既有结果，同身份异原件保持冲突且不覆盖。一次零行不能普遍证明事务失败；A 类未提交结论依赖代理的未转发证据。B 类无独立数据库结果证据的状态继续未知；D 类应用响应丢失由 CP-04 执行；E 类在隔离故障回滚证据涵盖。该代理不代表任意 SQL 结果或 TLS 场景。[MySQL/代理原始记录](evidence/cp-05/mysql-probe.log)

## MySQL 并发、授权与恢复

两个真实独立事务用不同加锁顺序构造循环等待，记录错误 1213。另用真实锁超时得到 1205，回滚和独立重试成功。合成授权版本锁行，20 轮持锁先写后撤销竞争、20 次撤销后以旧版本调用候选入口被拒，独立查询无新增原件。该栅栏测试调用数据库候选入口函数，未通过 HTTP 验证权威授权传播或历史绑定链。

对 MySQL 容器实际 SIGKILL 并用原命名卷重启。按具体事件身份、记录 ID、原件字节及摘要和逻辑事件 ID 比较，40 条提交记录全部一致，未提交实验键 999 不存在；重复上报仍复用既有结果。HTTP 测试随后独立增加一条源事件，Android 同原件上报去重，异原件冲突，PAD 查询返回同一记录，真实 U64 最大值无截断。实验 HTTP 使用单条请求，批次、长期本地队列及进程重启后补传未实证。[MySQL 恢复](evidence/cp-05/mysql-recovery.log) · [HTTP](evidence/cp-05/http.log)

## 平台与设备边界

保持九层边界。HTTP/PAD、终端接纳、权威 T1、设备签发及收讫是各自独立的验收点。本阶段未实现权威签发服务或设备释放。历史签名有效且引用非零的反例仍成立。全链路独立对账要求 BUSINESS Inbox、真实合成业务副作用、死信和每个逻辑事件账本同场运行；本阶段只有 MySQL T1 逐身份对账和 RabbitMQ 独立消息 ID 对账。组合压力指标、服务 SLA、HA、财务、真实终端和供应商发行仍待实证。

## 失败保留

首次 Compose 环境变量仍使用 CP04 前缀，退出 1，改用 CP05 后运行。首次 MySQL 恢复脚本查询 payload 列有歧义，退出 1，修正为 original.payload 后重跑；初次启动及重启期间短暂未就绪也保留。最终测试统计不把故障轮次、并发轮次和脚本自检加到 unittest 方法数量。[初次配置失败](evidence/cp-05/mysql-first.txt) · [首次恢复脚本错误](evidence/cp-05/mysql-recovery-first.log)

## RabbitMQ 补证与统计

RabbitMQ 4.2.9 实际确认并验证 mandatory 不可路由。TCP 代理识别服务端 AMQP Basic.Ack 并拦截完整帧，发布客户端收到 StreamLostError。Broker 经实际 SIGKILL 后连接失败，使用同一个命名卷重启。独立取消息证明原已确认及确认被拦截的两条消息均在；再用同一逻辑 ID 重投，收到三条。另验证有序 stop/start 及未 ACK 通道关闭后的真实重投。首次 RabbitMQ 测试在节点 ping 成功但 AMQP 仍未就绪时出错；保留该 ERROR，重跑成功。单节点结果不覆盖集群 HA 或 MySQL Relay/T2。[Broker 原始日志](evidence/cp-05/rabbit-probe.log) · [首次失败](evidence/cp-05/rabbit-probe-first.log) · [Broker 服务日志](evidence/cp-05/rabbit-server.log)

最终 unittest 4 PASS、0 FAIL、0 ERROR、0 SKIPPED，另有 HTTP 和 MySQL 原卷恢复两个独立脚本退出 0。首次 RabbitMQ 运行 1 ERROR。标准库 unittest 保存原始文本，无 JUnit XML。故障及并发轮次不计入方法数。

压力、真实短期 Bearer、跨租户/项目 HTTP、真实签发权限、50 条批次均未执行。仅有分层对账。MySQL 服务日志随机 root 凭据行已脱敏。Docker 输出保留工具行尾空白，局部 Git 属性仅豁免相关原件。任务容器、卷、网络、端口与临时密码已核查清理。[资源清理](evidence/cp-05/cleanup.txt)
