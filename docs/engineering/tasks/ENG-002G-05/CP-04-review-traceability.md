# CP-04 审查追踪及约束

| 来源 | 处理与遗留 |
|---|---|
| CP03-R01 | [U64 差异](CP-04-identity-compatibility.md)，历史发行保留值与 HTTP 表示不同，正式选择 PENDING |
| CP03-R02 | MySQL 独立多连接及多进程实证；正式 Gateway/INGEST 多实例仍未执行 |
| CP03-R03 | 合成授权锁行，真实服务间传播和授权栅栏仍开放 |
| CP03-R04 | SQLite 部分结果和响应丢失，正式批量及契约待验 |
| CP-01 R-01～06 | R-01 供应商、R-02 正式 T1、R-03 正式跨服务去重、R-04 实际认证、R-05 真实批次关联、R-06 来源与投影真实性仍开放 |
| CP02-R01～04 | R01 真实时态关系、R02 签名/受众/防重放、R03 实际令牌及撤销、R04 真实批次副作用仍开放 |
| AUTH-D01～12 / IDEM-D01～14 | [认证](CP-02-review-issues.md) · [幂等](CP-03-review-issues.md)，各项继续 PENDING |
| C-01 | 独立 Gateway；生产数据库基线与容器候选分开 |
| C-02 | UTC 毫秒，区分来源、接收与事务时点 |
| C-03 | 原件和投影分层，重量精度及计费不变 |
| C-04 | 权威原件和 Outbox 同事务；设备收讫与 HTTP 分层 |
| C-05 | 两个本地事务及至少一次，禁止跨库原子性假设 |
| C-06 | INGEST 与 BUSINESS 所有权分离 |
| ADR-006/008/012/031/036/037 | 数据库、HTTP、接入、授权、异步、恢复提案仅供追踪 |
| ACR-001 | 已核对；若改变权威来源、主库事务或 ACK 责任，ACR_REQUIRED |
| DEC-001～004 | PENDING，设备协议外部；来源、回执和保全继续开放 |
| DEC-006/008/016/017 | 可靠消息、租户、容量/HA、HTTP 映射待审批 |
| BLOCK-001 | 双暂存正式启用仍阻断 |
| BLOCK-002 | 真实来源、L2、设备收讫与释放待验 |
| BLOCK-003 | 隔离 MySQL 属候选，实际集成及部署 T1 未验，维持 BLOCKED |
| BLOCK-004 | 正式认证及撤销传播待验 |
| BLOCK-005 | 私有资源授权继续 |
| BLOCK-006 | 财务结算继续受约束 |
| BLOCK-007 | 实际 HA、灾备、恢复待验 |

[正式约束索引](constraint-matrix.md) · [前序追踪](CP-03-review-traceability.md) · [历史 ACK 反例](../ENG-002G-03/DEC-003-candidate-ack-and-durability.md) · [历史离线保全](../ENG-002G-03/DEC-004-candidate-offline-storage.md)
