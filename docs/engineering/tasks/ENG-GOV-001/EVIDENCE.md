# ENG-GOV-001 验证证据

## EV-000 启动和前置合并核查

2026-12-02 Asia/Shanghai，Codex Cloud，仓库 `weeleng/car_weight`，起始检出 `b0bf6d29ab254cb209d08209bd47bf3cc20ee185`。运行 `git status --short --branch`、`git remote -v`、`git branch -vv`、`git rev-parse HEAD`、`git log -1 --format=fuller`、`git diff --cached --name-status`、`git fetch --no-tags origin refs/heads/master-jdk17:refs/remotes/origin/master-jdk17`、`git rev-parse origin/master-jdk17`、`git ls-remote origin refs/heads/master-jdk17 refs/heads/engineering/eng-gov-001-persistence refs/heads/engineering/eng-002g-validation`、`git switch -c engineering/eng-gov-001-persistence origin/master-jdk17` 和 `git rev-parse HEAD`，退出 0。目标远端及任务实际起始 SHA 为 `920295206cd143cf56f55d1241119410ec606271`。启动时同名分支和目标树中正式 ENG-GOV-001 记录均无命中。原有未跟踪文档保留，暂存区为空。其他任务历史分支存在，本轮目标 HEAD 未出现未合并的并行提交。

PR #23 为已合并，远端目标 HEAD 等于合并提交，第二父等于历史交付 SHA。用 `git show -s --format='%H %P' origin/master-jdk17` 与 `git diff-tree --no-commit-id --name-only -r b0bf6d29ab254cb209d08209bd47bf3cc20ee185` 核查，交付 27 个文件。GitHub Actions 网页的工作流记录显示 Run 46393240495 完成且成功，关联合并 SHA。工作流跳过测试。108 项全通过属于历史报告。本轮业务测试未执行。[PR #23](https://github.com/weeleng/car_weight/pull/23) · [历史 CI](https://github.com/weeleng/car_weight/actions/runs/46393240495)

完整任务附件经凭证模式初筛并逐字归档，`cmp` 退出 0，脱敏范围 N/A。Git 和 GitHub 链接为持久索引，本地网页快照仅临时可访问。测试数量、业务退出码 N/A。
