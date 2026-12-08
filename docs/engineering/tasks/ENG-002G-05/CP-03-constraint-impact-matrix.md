# CP-03 正式约束影响

[正式来源](constraint-matrix.md) · [认证前序影响](CP-02-constraint-impact-matrix.md)。保持原状态。

| 项 | 影响 |
|---|---|
| C-01、ADR-012 | Gateway 独立、权威去重在 INGEST，缓存辅助 |
| C-02 | 源、收讫、重放、提交时间分离 |
| C-03 | 业务投影与原件分开，不变更重量精度或计费 |
| C-04、DEC-001～004 | 四元组及权威收讫延续原有要求，发行真实性及设备释放外部待验，四项 PENDING |
| C-05、DEC-006/016 | 本地真实 T1 与 Outbox 责任不变，容量及故障待验 |
| C-06、ADR-027 | Gateway/终端与 INGEST 分责，禁止普通服务跨租户读取 |
| ADR-008/031、DEC-008/017 | 版本和请求关联候选、可信租户映射；正式认证与 API 仍待 |
| ACR-001 | 既有核对及约束保留；改变源身份权威、终端代发行、INGEST 权威责任、T1/Outbox、接纳替代权威证明、设备原件保全/释放均 ACR_REQUIRED |
| BLOCK-001 | Gateway 双暂存冲突原阻断 |
| BLOCK-002 | 源真实性、权威回执与设备收讫继续待验 |
| BLOCK-003 | 真实 T1 和 Outbox/Inbox 仍阻断 |
| BLOCK-004 | 真实认证、撤销和授权状态变化仍未实证 |
| BLOCK-005 | 私有附件权限约束继续 |
| BLOCK-006 | 计费财务门槛继续 |
| BLOCK-007 | 高可用及灾备边界继续 |
| CP-01 R-01～06、CP02-R01～04 | [逐项开放追踪](CP-03-review-traceability.md) |
| AUTH-D01～12 | [原审批问题](CP-02-review-issues.md) 均 PENDING；本阶段依赖当前终端授权和历史范围，不先行选型 |
