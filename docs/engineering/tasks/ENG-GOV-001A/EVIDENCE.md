# ENG-GOV-001A 验证证据

## EV-000 初始化

原 CP-000 提交 `89c9f3f185f0b88a5d9729160d9775005d3e2fa3` 已推送。以 `git ls-remote origin refs/heads/engineering/eng-gov-001a-closure` 比对，并通过 GitHub Contents API 在该 SHA 读回五份文件，逐份以 `cmp` 比对，均退出 0。初版证据的未引用 heredoc 误展开 Markdown 反引号，证据正文的命令及哈希显示有缺项。本记录补齐原始执行记录，原提交保留。

从 HTTPS 克隆后，`git status --short --branch`、`git status --porcelain=v1`、`git fetch --no-tags origin refs/heads/master-jdk17:refs/remotes/origin/master-jdk17`、`git ls-remote origin 'refs/heads/*gov-001a*' refs/heads/master-jdk17`、`git rev-parse HEAD` 均退出 0。首次查询仅命中目标分支 `6434fb7ad74bb90331aadeff12e9decece877f2b`。`git grep -n ENG-GOV-001A` 在目标基线无匹配，任务目录不存在。工作区及暂存区干净。检查根 AGENTS、架构入口、C-01、工作流、验证矩阵、恢复规范、项目状态、台账、任务规则及三个模板。原任务和审批文档见 [授权第 2 节](TASK.md)。

`cmp /workspace/attachments/*/*.txt docs/engineering/tasks/ENG-GOV-001A/TASK.md` 退出 0。授权 SHA-256 `fdc49342638fae84f32467f9083512100ed5addefa752a2ea58b5055a18e0c68`，一级 Git 证据。测试数量 N/A。

## EV-A 合并、路径与 CI

对象为基线及被测 SHA `6434fb7ad74bb90331aadeff12e9decece877f2b`，Codex Cloud，Git 2.56.1、gh 2.46.0、Python 3.12.14。查询时点见 CP-A 的检查点时间。命令及结果如下，详细计数、工作流和访问边界见 [证据](post-merge-verification.md)。

- `gh api repos/weeleng/car_weight/pulls/24` 及其 `/commits`、`/files`，退出 0。分别比较 SHA、路径集合与 Git 对象，`diff` 均退出 0。
- `git show -s --format='%H %P' origin/master-jdk17`、`git merge-base --is-ancestor 6434fb7ad74bb90331aadeff12e9decece877f2b origin/master-jdk17`、`git rev-list --count 6434fb7ad74bb90331aadeff12e9decece877f2b..origin/master-jdk17`、`git show origin/master-jdk17:.github/workflows/maven.yml` 均退出 0。
- `gh api repos/weeleng/car_weight/actions/runs/46803367776` 及其 `/jobs`、`/artifacts`，最终均退出 0。CI 运行一次、1 Job 成功、9 Steps 成功。日志查询退出码及限制见上报，测试未运行。
- 一级持久化为本节与核查报告，GitHub 原入口在报告末端各条对应位置。日志服务保留期限未知，复验使用同 SHA 和 Run ID。临时 API 数据只用于本轮核查。

## EV-B AC-39 原件访问

`find /workspace/attachments /workspace/library-files -type f` 退出 0，仅找到本轮授权附件。[AC-39 缺失登记](ac39-codex-recovery-report.md)为一级 Git 记录。未取得独立会话及审核原件，无原始 SHA、命令、退出码或校验值可归档。EVIDENCE_PARTIAL，其他不依赖原件的核查继续。
