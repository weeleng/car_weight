# GOV09A-AC-01～16

核查基线 7cd70dea523303f18acd8b0a19619c7e77974821。结果限治理验收；测试及真实双会话未重跑。

| 编号 | 实际结果 | 方法与证据 |
|---|---|---|
| GOV09A-AC-01 | PASS | git status、remote、ls-remote、fetch、ls-tree 核对基线及空闲编号 [开工核查](evidence/preflight.txt) |
| GOV09A-AC-02 | PASS | 负责人本次签署消息 A 完整对照 [合并授权](authorization-merge.md) |
| GOV09A-AC-03 | PASS | 负责人本次签署消息 B 完整对照 [关闭授权](authorization-closure.md) |
| GOV09A-AC-04 | PASS | 负责人本次签署消息 C 与治理范围对照 [实施授权](authorization-implementation.md) · [APR](../../approvals/APR-GOV-009.md) |
| GOV09A-AC-05 | PASS | git show、rev-parse、diff --exit-code 核对双父同树 [对象](evidence/merge-objects.txt) |
| GOV09A-AC-06 | PASS | git log、rev-list、diff --name-only 与 PR API 分页列表 cmp [路径](evidence/pr36-paths.txt) |
| GOV09A-AC-07 | PASS | GitHub Actions Run/Jobs API，9步成功 [CI](post-merge-verification.md#ci-22) |
| GOV09A-AC-08 | PASS | gh run view 日志，Artifacts API [日志摘录](evidence/ci22-log-excerpt.txt) |
| GOV09A-AC-09 | PASS | 固定归档报告及 XML 统计与原矩阵只读对照，主控验收限制保留 [复核](post-merge-verification.md#历史证据) |
| GOV09A-AC-10 | PASS | Git diff 确认正式基线及范围 [状态](../../PROJECT_STATUS.md) |
| GOV09A-AC-11 | PASS | Git diff 核查 09 CLOSED 与 09A 待审 [台账](../../TASK_REGISTER.md) |
| GOV09A-AC-12 | PASS | 白名单及保护路径 Git 差异为空 [检查记录](evidence/final-checks.txt) |
| GOV09A-AC-13 | PASS | 恢复链接与实际检查点静态核对，真实会话仍 NOT_RUN [交接](chatgpt-recovery-handoff.md) |
| GOV09A-AC-14 | PASS | git diff --name-status、git diff --check 及白名单比对 [检查记录](evidence/final-checks.txt) |
| GOV09A-AC-15 | PASS | sha256sum -c 与历史 Git 对象保护 [校验](SHA256SUMS) |
| GOV09A-AC-16 | NOT_RUN（提交前快照） | 推送后实际回读完整提交链、文件和 Draft PR |
