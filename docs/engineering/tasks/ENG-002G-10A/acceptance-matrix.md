# GOV-AC-01～16

固定被核查基线 473dce02342b2304f702852e3acefac96d516fa4。原测试未重跑；本表为 Codex 治理自检。

| 编号 | 实际结果 | 核查方式及证据 |
|---|---|---|
| GOV-AC-01 | PASS | git ls-remote、ls-tree、gh pr list [开工](evidence/preflight.txt) |
| GOV-AC-02 | PASS | 附件按三个正文块转录与摘要核对 [来源](evidence/authorization-source.txt)，原始会话字节未独立验证 |
| GOV-AC-03 | PASS | gh api pulls/38 [响应](evidence/pr-38.json) |
| GOV-AC-04 | PASS | gh api git/commits、git show [对象](evidence/merge-tree.txt) |
| GOV-AC-05 | PASS | git log、git diff 与 gh api 分页清单 cmp [路径](evidence/changed-paths.txt) |
| GOV-AC-06 | PASS | Actions API 与 gh run view [日志摘录](evidence/ci-log-excerpt.txt) |
| GOV-AC-07 | PASS | 实际跳测参数及 [Artifact API](evidence/ci-artifacts.json) |
| GOV-AC-08 | PASS | [证据分类](evidence/evidence-classification.md)，保留两次独立记录 |
| GOV-AC-09 | PASS | [负责人豁免与 REPORTED](evidence/supplemental-verification-disposition.md) |
| GOV-AC-10 | PASS | Git Blob 比较、[追加事实](evidence/auth-b12-append-only-review.md) |
| GOV-AC-11 | PASS | [关闭记录](../ENG-002G-10/closure-review.md)及台账差异 |
| GOV-AC-12 | PASS | git diff、rev-parse [保护核查](evidence/history-protection.txt) |
| GOV-AC-13 | PASS | git grep 与保护范围 diff [保护核查](evidence/history-protection.txt) |
| GOV-AC-14 | PASS | git diff、白名单及 sha256sum -c [清单](SHA256SUMS) |
| GOV-AC-15 | PASS | [主控恢复模板](chatgpt-recovery-handoff.md)与固定入口静态检查；双会话实测 NOT_RUN |
| GOV-AC-16 | NOT_RUN（提交前快照） | 提交后核对远端父链、最终 SHA、Draft PR 及文件 |
