# GOV-REC-01 工程主控交接

复核 weeleng/car_weight 的 master-jdk17 固定 Base affef811731ee0e626af59cd7ff25a20db01aa60 和任务分支 engineering/eng-002g-12-reliable-ingest；实际读取证据仓库 ebf8938985b9db119ce992b08b6603b423533480 下 recovery/PROJECT_RULES.md 与 recovery/RECOVERY_INDEX.md。授权及 72 路径见 [TASK](TASK.md) 与 [白名单](implementation-whitelist.md)，实际阶段见 [检查点](CHECKPOINT.md)。ChatGPT 负责独立审核，Codex 实施，负责人保留验收、合并、关闭和生产批准。

时间限定批准及 STOP-09 限定恢复见 owner-approvals.md。CP-01 证据固定在 EVIDENCE.md 对应实验子目录。保留原 A 初次 FAIL，A2 和 B 完成独立复验。本轮 FIX-04B 为 BLOCKED_BY_PROTOCOL_EVIDENCE，原件时间不可用时可以保留原件。正式协议、L2 ACK 和生产边界保持。AC-23 本次继续原验收，完成后历史三库仅定位为历史验证工具。

## CP-FINAL 工程主控恢复入口

从实际 Draft PR 核查交付头和目标，回读固定证据规则提交 ebf8938985b9db119ce992b08b6603b423533480。固定受测 CP-02 90be2ec3e3bd472ba432f469fc4c383850cbabbd，Tree 1ccb4a1e0e2eb697d99e32a3de2c88723144851a。固定私有验收证据提交 438f36c8b96e66ded63fbe345e3dfdb09717acfb，前缀 evidence/ENG-002G-12/。以 [验收](ACCEPTANCE.md) 和 [证据](EVIDENCE.md) 独立核对；正式设备协议时间解析仍缺证，保留历史 A FAIL、后续 A2 复验及 AC-23 已完成记录。等待负责人验收，审批边界不变。
