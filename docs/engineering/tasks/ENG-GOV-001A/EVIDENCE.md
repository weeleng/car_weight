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

## EV-C 原检查点和历史脚本

Git 2.56.1、Python 3.12.14、gh 2.46.0。时间见 CP-C。验证版本 `6434fb7ad74bb90331aadeff12e9decece877f2b`。原任务分支 `git ls-remote origin refs/heads/engineering/eng-gov-001-persistence`、目标路径 `git log -1 --format=%H origin/master-jdk17 -- docs/engineering/tasks/ENG-GOV-001/CHECKPOINT.md`、两树 blob 的 `git rev-parse`、GitHub Contents API 及 `cmp` 均退出 0。

在匹配版本隔离 worktree 运行 `python3 docs/engineering/tasks/ENG-GOV-001/drill/check-governance.py 920295206cd143cf56f55d1241119410ec606271`，退出 0。计数、复现条件与证据位置见[原验收复核](prior-acceptance-review.md)。业务构建、业务回归及硬件测试均未运行。CI 日志补充尝试 `gh api repos/weeleng/car_weight/actions/runs/46803367776/logs` 退出 1，HTTP 503。

## EV-D 恢复入口及停止点

目标 ref `6434fb7ad74bb90331aadeff12e9decece877f2b` 经 `git ls-remote origin refs/heads/master-jdk17` 再确认。GitHub Contents API 在该 SHA 读取 11 份正式恢复入口及原任务记录，与 `git show origin/master-jdk17:<path>` 逐份用 `cmp` 比对，退出 0。原 G-02 临时目录 `/workspace/eng002g02/delivery` 在本环境不存在，保留历史摘要及校验索引。未执行真实新 ChatGPT 验证。当前交接保留在 Git，见[报告](chatgpt-recovery-handoff.md)。

本阶段无项目台账变更，正式目标树的台账、项目状态、原任务验收、架构和审批文件均未修改。已复核 `git diff --exit-code origin/master-jdk17 HEAD -- docs/architecture docs/engineering/PROJECT_STATUS.md docs/engineering/TASK_REGISTER.md docs/engineering/tasks/ENG-GOV-001`，退出 0。阶段范围限制在当前任务目录，证据复验用 Git、gh 和 Python 3。本检查点的最终远端确认通过同 SHA 的 ref 及文件读回取得，提交内保留 PUSH_PENDING 字段。

## EV-B2 第二阶段恢复与原件补录

目标 head/原 Base `6434fb7ad74bb90331aadeff12e9decece877f2b`，任务 ref/隔离检出 `42d8cc5177f8d0e4c31739de6bc5bef91c349ddd`。Git fetch、ls-remote、merge-base、rev-parse 和差异核查一致；任务分支领先 5、落后 0，暂存区、用户改动和未跟踪项为空。原 TASK.md SHA-256 仍为 EV-000 值。两个附件用 wc、sha256sum 核对字节与授权，Codex 归档另用 cmp 比对，退出 0。标准凭证模式扫描无匹配。[追加授权](authorization-phase-2.md) · [原件处置](ac39-codex-recovery-report.md)

## EV-E 独立会话和远端交接核查

31 个已列 blob 通过 Python 3 调用 `git rev-parse SHA:path` 逐项一致。GitHub Contents API 从 CP-D-HANDOFF 读取五份任务文件，与 Git 对象 `cmp` 5/5 一致，补足 AC-A14。ChatGPT 归档同样通过 cmp、字节数和 SHA-256 核对。18 项逐条复核、CI 原日志读取命令和脱敏结果见 [复核报告](chatgpt-recovery-validation-report.md)。

## EV-H 最终治理核查

在基线与 CP-G 之后的实际交付树上检查 `git status --short --branch`、暂存差异、`git log`、`git diff --name-status`、`git diff --stat`、路径白名单、两份原件直接比对、旧授权、原交付表追加保留、审批及生产范围、凭证模式、文档链接锚点和 38 个唯一任务的依赖图。使用 Python 3 复用原治理脚本的链接与模板函数，按本任务检查新基线与状态。原脚本完整入口绑定旧 28 路径范围及 37/33 历史计数，适配结果不作为原脚本整套复验。原 ChatGPT 附件自带 EOF 空行，分支范围 diff --check 仅在该路径报此提示；逐字节归档优先，其他路径复查通过。原任务会话指令从本对话可见文本转录，未取得独立导出。[证据索引](evidence/README.md)

业务构建、业务单元/集成回归、硬件及生产验证未执行。Run 46803367776 已独立复核的范围见 [CI 摘要](chatgpt-recovery-validation-report.md#ci-job-143195150799-独立复核)。

## EV-FINAL 交付回执

CP-FINAL 初次交付 `de9a1f4e55929f44e1fef04ba776c2fa3142d9b8` 的推送与远端 ref 查询成功。执行 `gh pr create --base master-jdk17 --head engineering/eng-gov-001a-closure --draft` 并带标题与正文，退出 0，返回 [PR #25](https://github.com/weeleng/car_weight/pull/25)。`gh pr view 25` 查询返回 OPEN、Draft、正确基线和该初次 HEAD。包含本回执的最终交付版本由后续实际远端 ref 与 PR headRefOid 核对，GitHub Actions 合并后核查待人工合并后另行进行。
