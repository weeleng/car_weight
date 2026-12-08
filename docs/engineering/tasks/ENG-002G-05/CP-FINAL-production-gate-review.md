# 正式架构与生产阻断

[正式闸门](../../../architecture/reviews/production-gate-approval-matrix.md) · [C-01～06](constraint-matrix.md) · [ACR 核对](../../../architecture/acr/ACR-001-reconciliation.md)

正式基线 JDK17，根 POM Spring Boot 3.5.16。C-01 独立 Gateway 与模块化单体，C-02 时间与 UTC，C-03 重量整数精度，C-04 稳定身份/持久收讫/至少一次，C-05 INGEST T1 和 BUSINESS T2 本地事务、禁止跨库依赖，C-06 模块所有权及开放 API。隔离测试宿主 JDK21 不改变正式基线。租户由可信平台上下文决定，正式链未验。ADR-006/008/012/031/036/037 仍为 Proposed，ACR-001 仍按原核对来源，正式 DEC 和批准记录未修改。

| 闸门 | 原始批准状态 | 当前证据 | 正式解除条件、角色及待补证（原登记） |
|---|---|---|---|
| [BLOCK-001](../../../architecture/reviews/production-gate-approval-matrix.md#block-001) | 待人工确认；角色、时间及证据待填写 | 隔离 Broker 有效，Gateway 双暂存未验 | 真实 RabbitMQ，测试启动、路由返回、Confirm 丢失、积压、容量、故障、库重放；对账记录与接管实现；Gateway、消息、验收。证明唯一接管、真实路由、重放无重复副作用，L2 ACK 条件保留，人工签署适用配置 |
| [BLOCK-002](../../../architecture/reviews/production-gate-approval-matrix.md#block-002) | 待人工确认；角色、时间及证据待填写 | 合成终端、隔离 T1，设备安全仍缺 | Android RS485、PDA 蓝牙两类真机；认证、重放、异载荷、断电、满载、ACK 三阶段与重试；固件、终端、平台及安全。批准协议，硬件证明未确认记录继续保护，人工签署 |
| [BLOCK-003](../../../architecture/reviews/production-gate-approval-matrix.md#block-003) | 待人工确认；角色、时间及证据待填写 | MySQL T1、SQLite T2 及分开 Broker，组合缺 | MySQL 8.4、真实 broker；原始+Outbox 和 Inbox+业务+必要 Outbox 两个事务，确认丢失、路由、并发、回滚及对账；数据库、消息、质量。实证无提前成功 ACK 与重复副作用，人工确认 |
| [BLOCK-004](../../../architecture/reviews/production-gate-approval-matrix.md#block-004) | 待人工确认；角色、时间及证据待填写 | 合成撤销版本，无正式服务传播 | 目标多节点，在批准窗口内验证停用与撤销、并发回填、授权变更及订阅拒绝，保留审计证据；身份、安全、业务。各路径满足拒绝时效，人工确认范围 |
| [BLOCK-005](../../../architecture/reviews/production-gate-approval-matrix.md#block-005) | 待人工确认；角色、时间及证据待填写 | 未验证私有附件链 | 实际反代/存储测试匿名、跨项目/租户、签名失效、撤销和下载审计；安全、数据保护、业务。授权矩阵与负例证据齐备，人工确认 |
| [BLOCK-006](../../../architecture/reviews/production-gate-approval-matrix.md#block-006) | 待人工确认；角色、时间及证据待填写 | 合成副作用，实际财务未验 | 参考秤、财务金样，授权沙箱回调、重复、未知结果、红冲、税额及对账；财务、运营、集成。规则、资质、实测及受控发布齐备，按功能签署 |
| [BLOCK-007](../../../architecture/reviews/production-gate-approval-matrix.md#block-007) | 待人工确认；角色、时间及证据待填写 | 单节点原卷恢复，无等效 HA | 形态等效环境，复制确认、Fencing、节点切换、跨库恢复、已提交及确认对账、测量 RPO/RTO；SRE、数据、质量与业务。按批准故障域和形态实证后签署 |
