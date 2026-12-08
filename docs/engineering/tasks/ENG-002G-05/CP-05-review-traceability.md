# CP-05 遗留、正式约束与审批追踪

| 输入 | 本阶段结论 |
|---|---|
| CP04-R01 | 真实隔离 MySQL COMMIT 确认补证，见补证表 |
| CP04-R02 | 真实独立 Broker 恢复和 Confirm 丢失；组合故障仍待 |
| CP04-R03 | HTTP→MySQL 和 RabbitMQ 分别实测，完整组合链 NOT_RUN |
| CP04-R04 | 20 轮持锁提交、20 次撤销后入口拒绝；真实授权传播待 |
| CP04-R05 | MySQL 1213 与 1205 实证；正式平台重试待 |
| CP04-R06 | HTTP U64 最大值实测，历史发行保留值、发行域及供应商 UID 映射 PENDING |

C-01 技术基线及 Gateway、C-02 时间、C-03 精度、C-04 权威身份和收讫、C-05 T1/T2 分隔及至少一次、C-06 模块所有权沿用现有正式约束。ADR-006/008/012/031/036/037 及 ACR-001 保持原状态。改变身份发行、权威可靠性或事务责权须 ACR_REQUIRED。

DEC-001～004、AUTH-D01～12、IDEM-D01～14、TX-D01～18 均 PENDING。BLOCK-001～007 保留，涉及双暂存、真实设备、正式事务、撤销传播、私有授权、财务及灾备；历史 EVIDENCE_PARTIAL、NOT_RUN、BLOCKED 保持。前序审查开放事项继续追踪。[正式来源](constraint-matrix.md) · [前序](CP-04-review-traceability.md)
