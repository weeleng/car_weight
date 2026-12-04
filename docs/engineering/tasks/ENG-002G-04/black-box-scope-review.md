# 设备黑盒接入边界差异

2026-12-04 Asia/Shanghai。依据 [负责人原文](TASK.md#eng-002g-04-研发边界最终补充约束)，核对以下历史候选及当前恢复点。下表的超出范围内容保留为历史输入，后续作为供应商内部职责或实验背景阅读。

| 来源 | 需剥离的内部实现 | 本项目保留的外部契约 |
| --- | --- | --- |
| [G-01 §3、§4、§8](../../ENG-002G-vwcp-protocol-and-device-security-design.md) | 器件及内部总线、ADC 和通道采样、重量计算或板内作业触发 | 重量、原始证据与质量字段，外部计量接口及可复核样本 |
| [G-01 §9](../../ENG-002G-vwcp-protocol-and-device-security-design.md)及[四端候选 RFID 行](../ENG-002G-03/cross-end-contract-matrix.md) | 读卡器内部交互、清缓存/读取时机、左右判定与触发逻辑 | 对外 UID、观察与质量表述，缺失、冲突及不确定性验收 |
| [G-01 §13～14](../../ENG-002G-vwcp-protocol-and-device-security-design.md)及[DEC-002 候选](../ENG-002G-03/DEC-002-candidate-identity-and-security.md) | 安全芯片、物理密钥存储、设备内部计数持久化实现 | 稳定事件身份、凭据隔离、可验证的防回滚/隔离和授权补传行为 |
| [DEC-003 候选](../ENG-002G-03/DEC-003-candidate-ack-and-durability.md) | 设备内部收讫记录格式、写入原子性机制与擦除实现 | 外部可证明的收讫、故障后原件保全和释放条件；真实 T1 与签发权限验收仍适用 |
| [DEC-004 候选](../ENG-002G-03/DEC-004-candidate-offline-storage.md)及[容量模型](../ENG-002G-03/nor-capacity-model.md) | NOR 型号、段/页布局、写放大、磨损均衡、擦除与内部队列算法 | 供应商证明在承诺的离线容量、满载、恢复及补传场景下的外部行为 |
| [四端候选矩阵](../ENG-002G-03/cross-end-contract-matrix.md)及 [CP-01 待审](CP-01-review-issues.md) | 把内部 RAM、具体介质或片上资源作为项目设计要求 | 设备声明并实测可支持帧长、吞吐、时限、恢复和黑盒符合性；Android/PDA 自身队列属于软件侧 |
| [CP-02 会话与权限](CP-02-session-permissions-and-errors.md) | 将清理、串行化和恢复策略延伸为设备内部任务或状态机设计 | 从外部观察旧会话拒绝、重复写幂等、重新认证、响应时序与授权效果 |

CP-03 的半双工仲裁、消息调度、流量控制及断链恢复，只覆盖 Android 软件、外部接口、双端可观察结果和独立黑盒模拟。不就设备内部固件、调度、缓存或工作逻辑制定实现。历史模拟不作为生产固件参考。

C-04 的事件身份、权威确认与保全要求继续用于外部验收。DEC-004 登记中的「硬件设计阶段」及 BLOCK-002 的固件和实机证据继续作为供应商交付与验收依赖，正式登记沿用原状态。DEC-001～004 PENDING，已有 BLOCKED、NOT_RUN、EVIDENCE_PARTIAL 不动。本次只做治理文档核查。
