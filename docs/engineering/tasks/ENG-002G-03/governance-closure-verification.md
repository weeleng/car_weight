# G03-00 治理关闭与合并后核查

## 批准与关闭

[APR-GOV-001](../../approvals/APR-GOV-001.md) 原文逐字摘录自[完整任务授权](TASK.md)。项目负责人于 2026-12-02 批准 ENG-GOV-001 和 ENG-GOV-001A 为 CLOSED，基线为 `e51025c9082cfaa0cea57a9f731875342fad4a9b`。关闭已登记在[项目状态](../../PROJECT_STATUS.md)、[任务台账](../../TASK_REGISTER.md)以及两项历史交付的追加记录，随 ENG-002G-03 PR 合并进入正式目标树。

| 验收来源 | 保留结论 |
| --- | --- |
| [ENG-GOV-001 原交付](../ENG-GOV-001/DELIVERY.md) | 39 PASS、1 NOT_RUN |
| [后续 AC-39 综合验收](../ENG-GOV-001A/closure-review.md) | PASS |
| [ChatGPT 原始验收矩阵](../ENG-GOV-001A/evidence/ENG-GOV-001A-ChatGPT-Recovery-Acceptance-2026-12-02.md) | 17 PASS、1 BLOCKED |
| [ENG-GOV-001A 原交付](../ENG-GOV-001A/DELIVERY.md) | 29 PASS |
| [历史材料完整性](../ENG-GOV-001A/evidence/README.md) | EVIDENCE_PARTIAL；负责人接受保留缺口 |

40 份 ADR 为 Proposed，ACR-001 待导入，DEC-001～004 及其他 DEC 保持开放。BLOCK-001～007 保留原状。技术选择、协议冻结、正式实施和生产准入均须另行走适用审批。

## PR #25

GitHub REST 独立确认 PR #25 已于 2026-12-02T08:53:30Z 合并至 master-jdk17，合并 SHA 为 `e51025c9082cfaa0cea57a9f731875342fad4a9b`，等于 CP-000 实查目标 HEAD。Git 对象的第一父为 `6434fb7ad74bb90331aadeff12e9decece877f2b`，第二父为 `3dc06ff39df45062367df62b8ce9adc8cd177b15`。第一父至第二父独有 12 个提交。PR API 的 20 个路径与第一父至合并提交差异逐项相同，每项在目标树解析至 blob。见[PR 元数据](evidence/pr-25.json)、[目标树 blob 清单](evidence/pr-25-target-blobs.txt)及 [PR #25](https://github.com/weeleng/car_weight/pull/25)。

## CI #11

GitHub REST 独立确认 push Run 46845558645、Job 143336808795 对上述合并 SHA 执行，状态 completed / success，最后更新 2026-12-02T08:54:19Z。九个步骤成功，Artifact 数为 0。读取该 SHA 的 [.github/workflows/maven.yml](https://github.com/weeleng/car_weight/blob/e51025c9082cfaa0cea57a9f731875342fad4a9b/.github/workflows/maven.yml)，确认 JDK 21、Maven 3.9.12、工具链检查和 Maven 跳测命令。匿名执行环境下载日志的重定向遇到代理 403，GitHub 连接器随后直接返回已解码的作业日志。原始日志中 OpenJDK 21.0.13.1、Apache Maven 3.9.12、`mvn -B -ntp -C package --file pom.xml -Dmaven.test.skip=true`、34 条 `Tests are skipped.` 和 `BUILD SUCCESS` 与主控会话先前核读相符。[CI 元数据](evidence/ci-11.json)与[日志节选](evidence/ci-11-job-excerpt.txt)归档于 Git；节选仅保留相关行并去除 ANSI 颜色标记。[CI #11](https://github.com/weeleng/car_weight/actions/runs/46845558645) · [Job](https://github.com/weeleng/car_weight/actions/runs/46845558645/job/143336808795)

覆盖范围为默认 Reactor 跳测构建。业务测试、设备与实机、生产验证本阶段均未运行。GitHub 原始日志保留期限未核实，Git 节选及元数据可按 [SHA-256 清单](evidence/SHA256SUMS)核对。

## 复核入口

Cloud Linux 执行。以下 Git/GitHub 查询成功，退出码 0；GitHub 连接器日志读取成功，退出码不适用。

```bash
git ls-remote origin refs/heads/master-jdk17
git show -s --format='%H %P' e51025c9082cfaa0cea57a9f731875342fad4a9b
git rev-list --count e51025c9082cfaa0cea57a9f731875342fad4a9b^1..e51025c9082cfaa0cea57a9f731875342fad4a9b^2
git diff --name-only e51025c9082cfaa0cea57a9f731875342fad4a9b^1 e51025c9082cfaa0cea57a9f731875342fad4a9b
git show e51025c9082cfaa0cea57a9f731875342fad4a9b:.github/workflows/maven.yml
gh api repos/weeleng/car_weight/pulls/25
gh api repos/weeleng/car_weight/pulls/25/files --paginate --jq '.[].filename'
gh api repos/weeleng/car_weight/actions/runs/46845558645
gh api repos/weeleng/car_weight/actions/runs/46845558645/jobs
gh api repos/weeleng/car_weight/actions/runs/46845558645/artifacts
(cd docs/engineering/tasks/ENG-002G-03/evidence && sha256sum -c SHA256SUMS)
```

作业日志入口为 GitHub 连接器 `fetch_workflow_job_logs`，参数仓库 `weeleng/car_weight`、Job ID `143336808795`。
