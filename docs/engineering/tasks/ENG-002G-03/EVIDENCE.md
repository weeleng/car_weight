# ENG-002G-03 证据

| 编号 | 对象和方法 | 实际结果 |
| --- | --- | --- |
| EV-G03-000A | Git ls-remote 查询目标及任务 ref；git rev-parse HEAD；git status --porcelain=v1；git diff --cached --exit-code | 成功。目标及本地均为 e51025c9082cfaa0cea57a9f731875342fad4a9b，任务 ref 缺失，工作树与暂存区干净。 |
| EV-G03-000B | cmp 上传件与 TASK.md；sha256sum TASK.md | 成功。完整授权 SHA-256 6a6716e242f2144f77185edfcd7a2b5ff3ed3f6a58f66ea4362d09dce2255966。 |

证据保存在 Git。业务、硬件、定向 JUnit 均未执行。

EV-G03-00：核查对象 e51025c9082cfaa0cea57a9f731875342fad4a9b。执行环境 Cloud Linux，工具 git version 2.56.1，gh version 2.46.0 (2025-01-13 Debian 2.46.0-3)。实际命令、结果、证据范围和可恢复入口见[合并后核查](governance-closure-verification.md)及[校验索引](evidence/SHA256SUMS)。CP-000 GitHub 回读确认 8c07044e6c5baeb21adfed804cec61c046db208f。

## EV-G03-01

[基线与原件查找](evidence-baseline.md) · [17 项矩阵](approval-traceability-matrix.md) · [定向计划](targeted-validation-plan.md)。2026-12-03 Asia/Shanghai，Cloud Linux，复核对象为任务恢复 SHA 及原基线。执行 `git status --short --branch`、`git diff --cached --name-only`、`git ls-remote origin refs/heads/master-jdk17 refs/heads/engineering/eng-002g-03-decision-preparation`、`git rev-list --left-right --count e51025c..HEAD`（0/2）、`git rev-parse b0bf6d29:script/vwcp/validation HEAD:script/vwcp/validation`、`git ls-files '*TEST-lab.vwcp.*.xml' '*nor-budget.log' '*junit.log' '*vectors.log'`、`gh api 'repos/weeleng/car_weight/actions/artifacts?per_page=100' --paginate --jq '.total_count'`（0）。以上退出 0。另 `find /workspace` 按原件文件名查找退出 0、匹配 0；扩至 `/tmp` 时有一处访问限制。JUnit、实机和正式集成均为 NOT_RUN。

## EV-G03-02

[V1 执行报告](targeted-validation-report.md)记录被测 SHA、工具、完整命令、退出码、前置环境失败及结果。[V1 SHA-256 清单](evidence/v1/SHA256SUMS)索引原始 XML 和日志。本轮 35 项 JUnit 与历史 108 项独立。

## EV-G03-03

[V2 原始结果与命令](targeted-validation-v2-report.md) · [V2 SHA-256](evidence/v2/SHA256SUMS)。本轮原件与 G-02 历史结果及 V1 证据分开。主控独立审核确认 CP-02 的 18 项文件和清单可读；V1 下载后逐项校验记录由 Codex 执行，复核可在固定提交的 evidence/v1 下运行 `sha256sum -c SHA256SUMS`。

## EV-G03-04

[V3 报告](targeted-validation-v3-report.md)及[原件索引](evidence/v3/SHA256SUMS)。执行 43 项，保留签发反例；宿主与正式 T1 验收分列。

## EV-G03-05

[V4 报告](targeted-validation-v4-report.md)记录被测 SHA、实际复验命令、退出码、环境、容量及资源。[证据哈希](evidence/v4/SHA256SUMS)包含宿主原始 XML 和日志，独立于历史原件。CP-04 独立审核确认 V3 五项证据可读，哈希逐项复算由执行方完成。真实器件、终端和生产验证仍待执行。

## EV-G03-06

[V5 执行报告](targeted-validation-v5-report.md)记录被测 SHA、命令、环境、退出码和缺口。[证据清单](evidence/v5/SHA256SUMS)可逐文件核对。CP-05 主控审核确认 V4 九项原件与清单可读，逐字节哈希匹配由执行方核算。

## EV-G03-07

2026-12-03 Asia/Shanghai，源任务树 `b1c660c5abc433405b8ae01e9ed84c687e217b30`、正式目标 `e51025c9082cfaa0cea57a9f731875342fad4a9b`。以 `git ls-remote origin` 精确查询目标及任务 ref，`git status --short --branch`、`git diff --cached --name-only` 与 `git rev-list --left-right --count e51025c..HEAD` 核查起始状态。CP-06 主控确认 V5 六项文件可读，原哈希匹配由执行方计算。

- Python 3 校验四份专项材料各 18 节、三条可选审批路径、17 项新映射逐项且唯一、材料自身链接完整。提交前执行 `git diff --check` 与 `git diff --cached --check`。
- 在 `evidence/` 和 `evidence/v1` 至 `v5` 验证各目录 `sha256sum -c SHA256SUMS`，共 47 项校验匹配。文档期未新增运行测试。
- `git diff --exit-code <目标> <CP-06> -- docs/architecture` 及 `git diff --exit-code <CP-06> -- docs/engineering/approvals` 均退出 0。CP-06 相对目标的批准目录差异只有经授权归档的 APR-GOV-001；本批变更限定审批包、追踪和任务记录。正式登记与历史来源均沿既有状态。

## EV-G03-FINAL

[最终校验](final-verification.md)记录 Git 查询、文档、范围、敏感信息及 47 项证据校验。正式硬件及生产验证另有待办。

[Draft PR #26](https://github.com/weeleng/car_weight/pull/26)创建时 head 为 `1aeff0d00c1ef5c6f6ef8a7fdf21fab426a836ae`。初次 `gh pr view --json baseRefOid` 因该 CLI 字段不可用退出 1，随后使用 `gh api repos/weeleng/car_weight/pulls/26` 验证 head/base SHA、草稿状态和空自动合并设置，文件路径通过分页 PR API 核查。

## 2026-12-04 合并与关闭补记

PR #26 已人工合并，最终原任务 head `a316149500dcc17764a763a5af9a1c89763f7a4e`、合并提交 `50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7`。项目负责人通过 [APR-GOV-002](../../approvals/APR-GOV-002.md) 批准 ENG-002G-03 为 CLOSED。CI #12 默认 Reactor 跳测构建成功。历史证据 EVIDENCE_PARTIAL，技术状态保留。合并事实与 CP-FINAL 已在目标树；本关闭补记在 ENG-002G-03A 任务分支等待评审合并。[核查](../ENG-002G-03A/post-merge-verification.md) · [下一阶段审查入口](../ENG-002G-03A/DEC-001-review-handoff.md)
