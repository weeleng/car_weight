# ENG-002G-17 ChatGPT 工程主控恢复入口

回读固定批准材料、业务 Base、目标和任务远端引用、受测提交、失效与复验记录、私有证据父提交和摘要。按照项目固定规则核对原件、适用授权、57 条业务文件、六份证据和正式门槛。

- 批准材料 [固定原文](https://github.com/weeleng/car_weight_evidence/blob/e2082e620623f3066bbae7885fea6c0a05f630c0/approvals/ENG-002G-17/DESIGN-AND-IMPLEMENTATION-APPROVAL.md)
- 长期规则 [固定规则](https://github.com/weeleng/car_weight_evidence/blob/7223cd4cee0dba698aaeeb78c7625314ec5810e7/recovery/PROJECT_RULES.md)
- CP-00 提交 `ed9cdd3e391ceb2df68d82edd948133f2d6c0501`
- 开发检查点 `00d44b3bcd678951aa8110f0937fffdd34422ce2`
- 实际执行记录见 CHECKPOINT.md、DELIVERY.md、EVIDENCE.md。

独立审核重点是项目与租户隔离、项目及车辆锁顺序、原业务事实保护、可信时间匹配和最新审核重量。保留历史生产阻断和原任务状态，合并、关闭及生产部署等待项目负责人批准。

固定受测 `d0f6fbeeb3092642b5b102c734e83061db291693`，Tree `143ec50b0ea1f4fd7ab804c87ec750ed7dee9b07`。固定证据 [af42e43](https://github.com/weeleng/car_weight_evidence/tree/af42e430e0776a4ae10a3a81d9cfa3f24eb41197/evidence/ENG-002G-17)，Tree `8976635cbf0a3824d00cd9c6820cbe08d9e6c855`，原归档父提交 `e2082e620623f3066bbae7885fea6c0a05f630c0`。优先核查 SHA256SUMS、validation-evidence.zip 的 58 条成员摘要、测试矩阵、固定受测至交付的文档差异和 Draft PR 状态。此轮实际数据来自受控隔离样本，应用 JDK 21 release 17，原生 JDK 17 及生产规模未验收。

交付入口 [Draft PR #49](https://github.com/weeleng/car_weight/pull/49)，状态 REVIEW_PENDING。实际验收 AC-01～30 全部 PASS，归档时 AC-30 快照由交付记录补齐。恢复时实际回读该 PR 的最终 Head 和状态，核对业务目标仍指向固定 Base。
