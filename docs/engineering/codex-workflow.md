# 网页版 Codex 开发工作流

## 开始任务

使用当前云任务的现有检出。检查 `git status --short --branch` 和相关 `AGENTS.md`，保留已有改动。新任务从开发远程的目标分支派生，例如：

```bash
git fetch --no-tags origin refs/heads/master-jdk17:refs/remotes/origin/master-jdk17
git switch -c <任务分支> origin/master-jdk17
git rev-parse HEAD
```

将示例中的占位符替换为实际任务分支名，记录起始 SHA。若已有改动会被切换覆盖，先保护已有工作。上游同步须在任务范围内另行核对官方分支和提交关系。

## 实施和验证

1. 阅读[技术基线](../architecture/standards/technology-baseline.md)和相关决策原文。仅有索引时，将缺失决策记入待确认项。
2. 按授权修改，并根据[验证矩阵](validation-matrix.md)选择针对性检查。设备 ACK、重量精度、幂等和计费变更必须随附针对性测试。
3. 报告记录被验证的完整 SHA、工具版本、命令、退出码、测试数量或行为结果，以及跳过和待验证项。区分默认 Reactor、IoT Reactor、Gateway 启动及端到端场景。
4. 提交前检查 `git diff --check`、`git diff --cached --check` 和 `git status --short`，逐项确认提交范围及日志无凭证。

## 提交审查

只推送独立任务分支。创建 Draft PR，目标为 `master-jdk17`，说明范围、执行证据、待验证项和生产阻断。提交后报告文件清单、分支完整 SHA 和可验证的 PR 地址，等待人工审查。若受权限或网络阻断，记录实际错误及分支推送状态。禁止直接向 `master` 或 `master-jdk17` 提交和自动合并 PR。

## 任务记录与中断交接

从[项目状态](PROJECT_STATUS.md)与[任务台账](TASK_REGISTER.md)确认唯一任务编号和是否已经存在。新任务在开始实施前按[任务持久化规则](tasks/README.md)归档完整授权，完成初始检查点并核实远端。已有任务按[跨会话恢复](session-recovery.md)从原任务分支继续。目标分支变化时比对旧基线、当前目标和验证范围，按现有授权流程决定是否同步。

在子任务、重要验证和阻断等节点持续保存检查点，WIP 明确完成内容、未执行及下一步。证据以被测版本为索引，临时日志补充到可复现命令及持久摘要。云环境切换、会话结束或上下文不足时先保存和远程核实，无法保存则明确失败与不可恢复范围。权限和生产风险按现有审批规则处理。

## 人工合并后核查与关闭

经授权执行合并后核查时，验证 PR 状态、合并 SHA 在最新目标中的位置、CI 被测 SHA 及测试开关、实际变更与文件可读性、后续复验、技术批准和生产门槛。MERGED 只表示取得合并证据。全部规定关闭条件及人工验收成立后才进入 CLOSED。状态汇总通过受审查的独立任务分支，未合并实时进度保留在各自分支。
