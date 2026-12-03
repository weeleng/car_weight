# G03-07 DEC-001～004 专项审批包

四项均为 **PENDING**。材料来源为 [CP-06 固定任务树](https://github.com/weeleng/car_weight/tree/b1c660c5abc433405b8ae01e9ed84c687e217b30/docs/engineering/tasks/ENG-002G-03)，正式目标基线为 `e51025c9082cfaa0cea57a9f731875342fad4a9b`。审批依据逐项见[17 项追踪](approval-traceability-matrix.md)。

| 材料 | 推荐方向及主要替代 | 负责人须选择 | 主要依赖 |
| --- | --- | --- | --- |
| [DEC-001](DEC-001-approval-brief.md) | 固定 AA55 小端和 MODBUS，按实测选帧长、MTU 及超时；比较 CCITT-FALSE、SPP 与分档上限 | ABI、启用的传输与类型、帧/MTU/时限、UID 展示、云格式 | DEC-002 认证字段，DEC-003 回执，DEC-004 单条容量 |
| [DEC-002](DEC-002-approval-brief.md) | 逐板凭据及稳定事件身份，优先比较非对称；备选受控 HMAC 事件封印、无法证明水位时联网重授权 | 硬件 UID 绑定、算法、代际/水位、撤销和旧事件授权 | 实板资源与可信状态，DEC-001 编码，DEC-003 唯一关联 |
| [DEC-003](DEC-003-approval-brief.md) | 逐事件权威回执及持久收讫；比较批量与独立可验证提交证据 | T1 提交引用和查证、签发权限、编码、Release | INGEST 事务、DEC-002 身份、DEC-004 扇区回收 |
| [DEC-004](DEC-004-approval-brief.md) | 不跨扇区和按实测布局计算；比较更大 NOR、跨扇区和独立介质 | 板/端配额和离线目标、预留、阈值、停收及补录 | DEC-001 原件尺寸、DEC-002 回滚和 DEC-003 持久收讫 |

## 冲突、反例与审批门槛

- 4096 B 是线帧上限，3928 B 是现模型单条原件上限；认证及封装开销会改变可用负载。16 MiB、2048 B 原件时理想整除 6097 条，按段头和不跨扇区约束的宿主实测为 3275。实际容量、终端配额与寿命仍待实测。
- 普通双副本 CRC 可随完整旧镜像回退，导致身份复用。独立模拟锚只证明宿主隔离。硬件防回滚 BLOCKED，受控联网重授权会限制离线发新。
- 有效签名和非零引用无法独立证明真实 T1。正式 INGEST/T1 及签发权限隔离 BLOCKED，签发后发送前退出的独立故障点 NOT_RUN。
- Java/PC C/Python 与双端宿主模型支持候选验证。STM32、RS485、Android/PDA 蓝牙和原生队列、ISO15693、四端真实 ABI、物理 NOR 及生产链路仍 NOT_RUN。[四端矩阵](cross-end-contract-matrix.md)

## 已生效约束核对

| 约束 | 检查结论 |
| --- | --- |
| [C-01](../../../architecture/standards/technology-baseline.md) | 按 JDK 21、Maven 3.9.12、编译目标 17 和 Gateway 独立部署评价。若变更正式技术基线，ACR_REQUIRED。 |
| [C-02](../../../architecture/standards/time-conventions.md) | 设备时刻、质量、接收与提交时刻分开；云 API 时间遵守 ISO 8601，服务与数据库遵守 UTC 规范。更改适用时间边界须审。 |
| [C-03](../../../architecture/standards/weight-conventions.md) | 保留精确克和父子防重；计量规则不在本次审批。改变精度、类型或业务口径时 ACR_REQUIRED。 |
| [C-04](../../../architecture/standards/iot-ack-and-durability.md) | 核验硬件 UID 绑定、T1 后成功 L2 和板端保全。UID 映射含义 PENDING；若放宽身份、提交或保全边界，ACR_REQUIRED。 |
| [C-05](../../../architecture/standards/transaction-boundaries.md) | 保留 INGEST、BUSINESS、TRACK 按数据归属划分的本地事务，原件与完整 Outbox 同提交；变更正式事务边界时 ACR_REQUIRED。 |
| [C-06](../../../architecture/standards/module-boundaries.md) | 模块经公开契约交互，接入、权威事务及签发职责独立；改变正式模块边界时 ACR_REQUIRED。 |

四份材料分别提供维持 PENDING、有条件接受候选方向（仅准后续设计及取证）、触发 ACR 时进入独立审批三条路径。任何路径由负责人逐项明确，协议冻结、正式实施和生产启用均另需现有流程批准。

[正式 ADR](../../../architecture/adr/README.md) 40 份 Proposed、[ACR-001](../../../architecture/acr/README.md) 待导入、[DEC](../../../architecture/reviews/open-decision-register.md) 开放、[BLOCK-001～007](../../../architecture/reviews/production-gate-approval-matrix.md) 保留既有状态。[APR-GOV-001](../../approvals/APR-GOV-001.md) 为治理关闭批准，历史 [EVIDENCE_PARTIAL](evidence-baseline.md) 保留。宿主通过及本审批包均不构成这些门槛的关闭证据。
