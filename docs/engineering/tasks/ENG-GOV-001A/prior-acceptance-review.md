# ENG-GOV-001 原验收与治理记录复核

## 原交付与补充记录

[原 DELIVERY.md](../ENG-GOV-001/DELIVERY.md) 在交付时点记录 PASS 39、FAIL 0、BLOCKED 0、NOT_RUN 1、N/A 0。AC-39 行记录真实新 Codex 会话待人工触发，真实新 ChatGPT 对话也未实测。本分支保留原授权、验收矩阵和检查点。GitHub 事实为已 MERGED，正式项目台账仍保留原时点内容，负责人关闭批准未取得。

[原 TASK.md](../ENG-GOV-001/TASK.md) 第 17 节 AC-39 原文为「真实新会话｜已验证或明确列为待人工验证」。第 21 节要求核查真实新 Codex 会话，第 9 节及[恢复规范](../../session-recovery.md)分别规定 Codex 和 ChatGPT 恢复步骤。当前授权明确要求两类证据分开跟踪，等待新 ChatGPT 验证及 Codex 原件处置后再核定综合结果。仓库级 H-01～09 为既有演练证据。当前会话的 Git 核查及脚本复验没有产生新的独立会话验证原件。[证据登记](ac39-codex-recovery-report.md) · [原演练](../../ENG-GOV-001-recovery-validation-report.md)

## 原 CP-FINAL 保存证据

- 原检查点提交、原任务分支当前远端 HEAD 和 PR #24 Head 均为 `1c0a7c1c5f7bea41232f971598ac6ebd81c2f131`。原检查点记载此前远端确认的 CP-I 为 `74baa1f66ac7c8cc160f485170912e42c8ee4a69`。
- 合并提交 `6434fb7ad74bb90331aadeff12e9decece877f2b` 保留 CP-FINAL 为第二父。两个树中的检查点 blob 均为 `7b3d954cf95599e6e3df905085d6d4e9d7d7c96a`。已从 GitHub 的目标分支读回并逐字比对。
- 原 `PUSH_PENDING at commit` 属提交时点字段。原检查点经当前远端、PR 和合并证据确认为可恢复。原文件保留。[原任务分支](https://github.com/weeleng/car_weight/tree/engineering/eng-gov-001-persistence) · [PR #24](https://github.com/weeleng/car_weight/pull/24)

## 原脚本范围与本轮复验

[原脚本](../ENG-GOV-001/drill/check-governance.py)要求 37 条台账记录、33 条历史 MERGED，且校验固定的历史允许变更路径，适用于 ENG-GOV-001 的固定验收基线。在隔离 worktree 检出 `6434fb7ad74bb90331aadeff12e9decece877f2b`，执行 `python3 docs/engineering/tasks/ENG-GOV-001/drill/check-governance.py 920295206cd143cf56f55d1241119410ec606271`，退出 0，核得 28 个路径、205 个链接及锚点、37 个唯一条目，并通过原脚本的依赖、模板、审批/生产范围与凭证模式检查。历史脚本保留原状。第二阶段对新增台账使用动态唯一性、链接、状态及依赖验证。

正式目标的 40 份 ADR 仍为 Proposed，历史批准原文及签署待核。ACR-001 待导入可核验批准正文，DEC-001～004 保留 P0-DESIGN，BLOCK-001～007 按各自适用门槛。G-02 隔离验证的 108 项 XML 属历史核读，已有持久报告、源码、复现入口和校验索引，当前未提供原始临时证据。G-03 保持 PLANNED，需独立授权及证据门槛复核。[历史来源](../../historical/source-audit.md) · [原验证证据](../ENG-GOV-001/EVIDENCE.md) · [生产门槛](../../../architecture/reviews/production-gate-approval-matrix.md)
