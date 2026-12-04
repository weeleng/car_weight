# DEC-001 专项技术审批交接

**DEC-001 PENDING，ENG-002G-04 PLANNED**。待主控从治理闭环及固定版本恢复，再由负责人单独授权。正式登记见[开放决策](../../../architecture/reviews/open-decision-register.md)；工程约束见[架构索引 C-01～06](../../../architecture/README.md)。

以下材料固定于 PR #26 合并 SHA `50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7`。

- [DEC-001 审批材料](https://github.com/weeleng/car_weight/blob/50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7/docs/engineering/tasks/ENG-002G-03/DEC-001-approval-brief.md) · [候选契约](https://github.com/weeleng/car_weight/blob/50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7/docs/engineering/tasks/ENG-002G-03/DEC-001-candidate-contract.md)
- [G-01 设计](../../ENG-002G-vwcp-protocol-and-device-security-design.md) · [G-02 宿主验证](../../ENG-002G-vwcp-validation-report.md) · [17 项追踪](../ENG-002G-03/approval-traceability-matrix.md)
- [V1 报告](../ENG-002G-03/targeted-validation-report.md)及[原件](../ENG-002G-03/evidence/v1/SHA256SUMS) · [V5 报告](../ENG-002G-03/targeted-validation-v5-report.md)及[原件](../ENG-002G-03/evidence/v5/SHA256SUMS) · [四端矩阵](../ENG-002G-03/cross-end-contract-matrix.md)

主控先核对 C-01 工具链、C-02 时间、C-03 重量、C-04 ACK 持久性、C-05 事务、C-06 模块，再按追踪 1～5、15～17 逐项审议。待选项为帧字段/CRC/端序、类型及权限、MTU/时限、独立云包络与版本策略。DEC-002 提供身份与认证域，DEC-003 提供权威回执语义，DEC-004 约束原件与帧长预算；DEC-005 计量、DEC-007 RFID 归属、DEC-017 外部 API 格式保留各自审批。

真实 STM32、RS485、BLE/SPP、ISO15693、独立云接口及真实四端 ABI 均待实机和联调证据。MTU 23 的 512 片时限、硬件实际资源和终端支持须实测。本入口供负责人选择补证、有限接受候选方向或独立 ACR 评审。
