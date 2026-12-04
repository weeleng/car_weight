# PR #27 和 CI #13 独立核查

2026-12-04 Asia/Shanghai。GitHub 确认 PR #27 于 2026-12-04T07:31:24Z 合并，3 个提交、23 条路径。目标实际 HEAD 为 `5196f594336c70b00c62c6ea40574593acf07f48`，按序双父为 `50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7` 与 `d7882b2fde4838da3e17eb948cc132ef10b9eceb`。合并树与第二父树均为 `19953edc693df50d635b5e124717a19c5e4bb866`，差异为空。第一父至合并提交的路径与 PR API 清单相同。[PR 元数据](evidence/pr-27.json) · [路径清单](evidence/pr-27-paths.txt)

目标树中 [APR-GOV-002](../../approvals/APR-GOV-002.md)、前置任务 [14 项治理 PASS](../ENG-002G-03A/DELIVERY.md)可读。正式架构目录和 ENG-002G-03 原始证据相对第一父无差异，旧证据清单的 54 项哈希全部匹配。[实际哈希输出](evidence/prior-checksums.txt)

[CI #13](https://github.com/weeleng/car_weight/actions/runs/47289890429) 对上述合并 SHA 执行。Run completed/success，Job 144895472345 success，9 步成功；Artifact 0。读取该 SHA 的 .github/workflows/maven.yml 及实际作业日志，确认 JDK 21、Maven 3.9.12、`mvn -B -ntp -C package --file pom.xml -Dmaven.test.skip=true`、BUILD SUCCESS。本次日志独立计数 34 条 Tests are skipped.。证据范围为默认 Reactor 跳测构建，未发布持久测试报告，日志保留期限未核实。[Run](evidence/ci-13-run.json) · [Job](evidence/ci-13-jobs.json) · [Artifact](evidence/ci-13-artifacts.json) · [日志节选](evidence/ci-13-job-excerpt.txt)

## 查询与判定

Git 与 CLI 检查退出 0。日志由 GitHub 连接器 fetch_workflow_job_logs 获取，参数为 weeleng/car_weight 和 144895472345，执行成功；归档仅选相关行并去除 ANSI 颜色。原件可通过连接器按 Job ID 再读取。

```bash
git ls-remote origin refs/heads/master-jdk17
git show -s --format='%H %P %T' 5196f594336c70b00c62c6ea40574593acf07f48
git diff --exit-code d7882b2fde4838da3e17eb948cc132ef10b9eceb 5196f594336c70b00c62c6ea40574593acf07f48
git diff --name-only 50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7 5196f594336c70b00c62c6ea40574593acf07f48
gh api repos/weeleng/car_weight/pulls/27
gh api repos/weeleng/car_weight/pulls/27/files --paginate --jq '.[].filename'
gh api repos/weeleng/car_weight/actions/runs/47289890429
gh api repos/weeleng/car_weight/actions/runs/47289890429/jobs
gh api repos/weeleng/car_weight/actions/runs/47289890429/artifacts
git show 5196f594336c70b00c62c6ea40574593acf07f48:.github/workflows/maven.yml
```

原任务各证据目录及本任务证据目录用 `sha256sum -c SHA256SUMS` 核对。真实硬件、正式集成、历史 108 项及 V1～V5 均为本轮 NOT_RUN。
