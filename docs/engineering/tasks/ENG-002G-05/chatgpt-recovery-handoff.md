# 独立恢复与人工评审

仓库 weeleng/car_weight，目标 master-jdk17（预期 93e9b988a9c566c9ac76aa07a8e73cd9b19e1283），任务分支 engineering/eng-002g-05-http-ingest。CP-05 固定为 34992eb0d7f6fdf9b5314c8f6b98dc1f8499e0e3。CP-FINAL 内容提交为其直接子提交，远端核查后如另有交接提交，按 PR head 和父链定位。实际 PR 从任务分支的开放 Draft 查询，基线上不依赖旧对话。[完整祖先](CP-FINAL-checkpoint-chain.md) · [交付](DELIVERY.md#cp-final-最终交付)

独立审核顺序：

1. 读目标/任务 refs 及 PR 元数据，核对 CP-FINAL、CP-05 父链、Draft 状态、验收矩阵、差异和文件范围。
2. 读 TASK 末尾授权并复核历史日志、补证和失败记录。检出核实的固定 SHA 后在任务目录执行下列命令。
3. 复核 25 项 NOT_RUN、48 项 PENDING、正式约束和生产阻断，随后交负责人决定材料接受、补证及审批顺序。
4. 仅在单独批准合并后核对实际 merge 对象、双父提交、树、目标 refs、CI 实际日志和跳测情况，复核交付文件以及全部正式状态。关闭须另行验收。

```sh
for p in evidence/cp-01 evidence/cp-02 evidence/cp-03 evidence/cp-04 evidence/cp-05 evidence/cp-final; do
  (cd "$p" && sha256sum -c SHA256SUMS) || exit
done
```

DEC-001～004、AUTH-D01～12、IDEM-D01～14、TX-D01～18 PENDING，BLOCK-001～007 保持，历史 EVIDENCE_PARTIAL、BLOCKED、NOT_RUN 保持。仅人工工程评审，无自动合并、Ready、关闭、生产准入、冻结或新任务启动。[待决](CP-FINAL-decision-review-package.md) · [闸门](CP-FINAL-production-gate-review.md)

## 已核实交接

任务为 **REVIEW_PENDING**。内容提交和实际 Draft PR #29 见[远端交接](CP-FINAL-remote-delivery.md)。

## CP-FINAL-A 双会话交接

**REVIEW_PENDING**。主控接受原 CP-FINAL 受限工程材料，记录见[主控审核](CP-FINAL-A-controller-review.md)。FINAL-REVIEW-R01 的补充材料状态为 REMEDIATED_PENDING_REVIEW。[修复](CP-FINAL-A-review-closure.md) · [ChatGPT 新会话](chatgpt-new-session-prompt.md) · [Codex 新会话](codex-new-session-prompt.md) · [上下文预警与暂停](CP-FINAL-A-context-continuity.md)

Draft PR #29 待主控复核、真实新会话演练及负责人另行决定合并。新会话实际核对 PR HEAD 与固定祖先；继续保留原证据复算及合并后核查。
