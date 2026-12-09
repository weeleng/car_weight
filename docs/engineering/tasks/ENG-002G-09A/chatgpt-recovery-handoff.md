# 0. ENG-002G-09A 新会话恢复

垃圾车载称重系统，weeleng/car_weight，master-jdk17 正式基线 7cd70dea523303f18acd8b0a19619c7e77974821，任务分支 engineering/eng-002g-09a-closure。先实查目标、任务分支及 PR，核对 [检查点](CHECKPOINT.md)、[证据](EVIDENCE.md) 与 [A/B/C 授权](TASK.md)。09 获批准 CLOSED，09A 负责归档。保留 48 项 PENDING、正式 DEC、生产门槛、历史 NOT_RUN 和缺口。漂移、权限异常或证据不一致时暂停。

CP-000 远端 35cb47529fceda6560f8a73553315e67a798eae8；CP-01 核查见 [证据](post-merge-verification.md)。GOV-REC-01 在正式基线已生效。09A 待最终交付，09 关闭记录尚待合入。真实双会话恢复与 L3～L7 为 NOT_RUN，10 未授权。

CP-01 已回读 cb02fbdf2e15c21228b2d827ef758437fc2e1239。CP-FINAL 为 REVIEW_PENDING，必须通过 git ls-remote 与 PR API 查最终远端 SHA，再固定回读 [矩阵](acceptance-matrix.md) 和 [哈希](SHA256SUMS)。下一步仅独立审核。09 CLOSED 批准见 [APR-GOV-009](../../approvals/APR-GOV-009.md)，归档记录尚待合入。
