# CP-04 历史验收补证

| 原验收 | CP-05 补证状态 | 环境、执行及结果 | 主控复核范围 |
|---|---|---|---|
| AC-G05-04-20，NOT_RUN | SUPPLEMENTARY_EVIDENCE_AVAILABLE | MySQL 8.4.13，拦截 COM_QUERY 与拦截服务器 OK 各 10 轮；客户端 2013，独立主库按原身份核对并重试 | 代理包、客户端及权威查询三者关联；正式部署链和其它未知路径待验 |
| AC-G05-04-26，NOT_RUN | PARTIAL | RabbitMQ 4.2.9，真实 Basic.Ack 丢失、stop 及 SIGKILL、原卷恢复、同 ID 重投及未 ACK 后重新投递 | 复核原卷、镜像及消息 ID；MySQL Relay 重启、积压、BUSINESS T2 和死信对账仍缺 |

原矩阵维持 NOT_RUN，等待独立审核。[CP-04](DELIVERY.md#cp-04-最终交付) · [CP-05 原始记录索引](CP-05-validation-report.md)
