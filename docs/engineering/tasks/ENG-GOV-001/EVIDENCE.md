# ENG-GOV-001 验证证据

## EV-000 启动和前置合并核查

2026-12-02 Asia/Shanghai，Codex Cloud，仓库 `weeleng/car_weight`，起始检出 `b0bf6d29ab254cb209d08209bd47bf3cc20ee185`。运行 `git status --short --branch`、`git remote -v`、`git branch -vv`、`git rev-parse HEAD`、`git log -1 --format=fuller`、`git diff --cached --name-status`、`git fetch --no-tags origin refs/heads/master-jdk17:refs/remotes/origin/master-jdk17`、`git rev-parse origin/master-jdk17`、`git ls-remote origin refs/heads/master-jdk17 refs/heads/engineering/eng-gov-001-persistence refs/heads/engineering/eng-002g-validation`、`git switch -c engineering/eng-gov-001-persistence origin/master-jdk17` 和 `git rev-parse HEAD`，退出 0。目标远端及任务实际起始 SHA 为 `920295206cd143cf56f55d1241119410ec606271`。启动时同名分支和目标树中正式 ENG-GOV-001 记录均无命中。原有未跟踪文档保留，暂存区为空。其他任务历史分支存在，本轮目标 HEAD 未出现未合并的并行提交。

PR #23 为已合并，远端目标 HEAD 等于合并提交，第二父等于历史交付 SHA。用 `git show -s --format='%H %P' origin/master-jdk17` 与 `git diff-tree --no-commit-id --name-only -r b0bf6d29ab254cb209d08209bd47bf3cc20ee185` 核查，交付 27 个文件。GitHub Actions 网页的工作流记录显示 Run 46393240495 完成且成功，关联合并 SHA。工作流跳过测试。108 项全通过属于历史报告。本轮业务测试未执行。[PR #23](https://github.com/weeleng/car_weight/pull/23) · [历史 CI](https://github.com/weeleng/car_weight/actions/runs/46393240495)

完整任务附件经凭证模式初筛并逐字归档，`cmp` 退出 0，脱敏范围 N/A。Git 和 GitHub 链接为持久索引，本地网页快照仅临时可访问。测试数量、业务退出码 N/A。

## EV-G01 历史 G-02 证据核读

| 字段 | 结果 |
| --- | --- |
| Evidence ID / Task ID / Subtask ID | EV-G01 / ENG-GOV-001 / GOV-001-G |
| 对象 / SHA | G-02 原报告交付 `b0bf6d29ab254cb209d08209bd47bf3cc20ee185`，历史合并 `920295206cd143cf56f55d1241119410ec606271` |
| 执行时间 / 环境 | 2026-12-02 Asia/Shanghai，Codex Cloud，Python 标准库 XML / hashlib、Git 2.56.1 |
| 命令 / 退出码 | 解析六份 JUnit XML 的 tests、failures、errors、skipped 并求和，断言 `[108,0,0,0]`，退出 0。使用 `sha256sum` 生成以下校验，退出 0 |
| 判定 | 本轮证据完整性检查通过；历史结果 108 项通过，当前治理任务重跑 0 项业务测试 |
| 位置及方式 | 仓库级报告、脚本、用例、候选向量持久；原始 XML/日志位于 `/workspace/eng002g02/delivery/` 和 `/workspace/eng002g02/nor-budget.log`，三级临时 |
| 远程及保留 | 无经验证的远程原始产物链接，到期时间未知。Run 46393240495 页面未发现可下载产物，工作流未配置上传步骤。远程保存的为摘要、索引、源码和复现入口 |
| 复现 / 待验证 | 用报告指定 JDK 21、Maven 3.9.12、隔离依赖，执行 G-02 现有 run.sh，选与 G-03 相关的验证并核验实际 SHA/计数。真机、掉电和部署验证仍待授权 |

以下为本轮读取并计算的原始证据 SHA-256。哈希用于校验取回后的同一文件，重新执行产生的日志通常不同。

| 临时路径（相对 /workspace/eng002g02） | SHA-256 |
| --- | --- |
| `delivery/junit-xml/TEST-lab.vwcp.HandoffTest.xml` | `6b40a7052dfc9b266b8758112bf6f3372406a93e97509d55523ad8022cdf4745` |
| `delivery/junit-xml/TEST-lab.vwcp.IdentityAuthTest.xml` | `028ce0fdb1808d54dbb68e18fdf898d18914962e304a875f9f222d70788a2391` |
| `delivery/junit-xml/TEST-lab.vwcp.NorMeasurementTest.xml` | `c4cc02a446d86e051a19170154e4b905d447f62a02d0bef1d923d4b89b6d98f0` |
| `delivery/junit-xml/TEST-lab.vwcp.ScenariosTest.xml` | `88c405d861b3f31dec61eb0abadb906b212c31f933e64b2230fd004334829e95` |
| `delivery/junit-xml/TEST-lab.vwcp.SignatureEncodingTest.xml` | `8ef5735a8e9ac9e67eab0996fd2992f93d54630d067a9a2050136c50e242613b` |
| `delivery/junit-xml/TEST-lab.vwcp.WireTest.xml` | `0c24a8a07bc5e59d050ed35762b3eeda5ac3f920ab9622ce457bd8247ae2ea0e` |
| `delivery/junit.log` | `71f25ba0d420957b87805bf199cb7c24ee84862d77698d264c33500193eb1e88` |
| `delivery/vectors.log` | `cd5fadbe8abfccb7fc004fdee178c48cde451a87fab3c664c2ce4c69d0dc35ed` |
| `nor-budget.log` | `ada5267fe5f1d4c88048948197cd01309d4027b2ab4c2a45218389d6e0eca399` |

## EV-H01 仓库级远程恢复

2026-12-02 Asia/Shanghai，Git 2.56.1、Python 3 标准库。两个从 GitHub HTTPS 独立取回 SHA 及 H-01～09 的实际命令、结果、验证对象见[恢复演练报告](../../ENG-GOV-001-recovery-validation-report.md)。9 个场景断言通过。H-05 脚本退出 2 为预期拒绝，外层校验退出 0。夹具校验与恢复入口随提交持久化，临时日志可由复验重建。真实独立会话未执行。

## EV-I01 治理验收核查

2026-12-02 Asia/Shanghai，Git 2.56.1、Python 3 标准库。本轮对基线 `920295206cd143cf56f55d1241119410ec606271` 运行 `python3 docs/engineering/tasks/ENG-GOV-001/drill/check-governance.py 920295206cd143cf56f55d1241119410ec606271`。检查 28 个获准路径、183 个本地链接与锚点、37 个唯一任务条目、依赖无环、模板字段，以及四个既有文件只追加。扫描变更文本凭证模式，未命中。原始授权按附件 SHA/逐字校验，历史插图路径与占位符排除出 Markdown 导航验收。执行 `git diff --check <base>...HEAD`、`git diff --cached --check`、`git diff --stat <base>...HEAD`、`git diff --name-status <base>...HEAD`、`git status --short --branch`、`git log --oneline <base>..HEAD`，退出 0。原有未跟踪文档仍在工作区。需在最终提交后复扫并核实实际远程。业务构建和业务回归本轮未运行。

## EV-I02 Draft PR 状态

`gh pr create --repo weeleng/car_weight --base master-jdk17 --head engineering/eng-gov-001-persistence --draft --title <任务标题> --body-file <PR正文>` 实际退出 0，返回 PR #24。CLI 提示有 1 项未提交工作，源于本任务排除的既有未跟踪文档。`gh pr view 24 --repo weeleng/car_weight --json number,isDraft,state,url,baseRefName,headRefName,headRefOid` 返回 OPEN、isDraft=true、正确目标和任务分支。比较页 HTTP 200。最终提交后按同一命令和 `git ls-remote` 复核 PR head。[Draft PR #24](https://github.com/weeleng/car_weight/pull/24)
