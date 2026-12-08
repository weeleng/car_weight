# 后续路线及环境准备

1. 负责人先决定候选 HTTP 版本、身份有效轮廓、权限、T1/T2、回执边界及必要 ACR；先查现有任务编号和路线。
2. 经授权建设 Spring 正式接入底座、独立 INGEST/BUSINESS 数据源、最小权限、显式本地事务控制及认证。
3. 实现全局身份、稳定原件、Outbox、双 Relay、RabbitMQ、BUSINESS T2 和死信审计；进行跨组件故障及同身份对账。
4. 接入 Android 和 PAD/PDA，复验批次、离线、历史权限撤销和状态查询；供应商提交外部接口和真实样例。
5. 验收组合压力、积压恢复、真实授权及签发隔离、外部设备和生产门槛；由人工逐项批准。

CP-05 Docker VFS 初始约 4.9 GiB 可用，MySQL 启动后仅余 455 MiB，Broker 需顺序运行。宿主 JDK21，Maven 缺失，正式编译应使用 JDK17、Spring Boot 3.5.16 和明确 Maven 工具版本。建议准备同时运行 MySQL/RabbitMQ 的 Linux 专用环境，使用平台支持的存储驱动（可评估 overlay2），留足镜像、工作卷、故障轨迹和日志空间；先测容器与证据峰值再确定规格。CPU、内存、磁盘配置为待测设计参数，现有记录不支持生产预算。使用独立账号、数据源、网络和卷，明确 TLS 受控故障代理并脱敏归档。禁止清理其他任务的资源。

[25 项原始缺口](CP-FINAL-open-acceptance-register.md) · [审批输入](CP-FINAL-decision-review-package.md)
