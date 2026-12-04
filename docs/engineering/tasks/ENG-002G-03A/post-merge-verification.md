# PR #26 和 CI #12 合并后核查

2026-12-04 Asia/Shanghai。GitHub 返回 PR #26 merged=true、closed，合并时刻 2026-12-04T06:00:37Z。目标远端 HEAD 即合并提交 `50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7`；Git 两父按序为 `e51025c9082cfaa0cea57a9f731875342fad4a9b`、`a316149500dcc17764a763a5af9a1c89763f7a4e`。合并树与第二父树逐路径无差异。Git 的 87 条差异与 PR API 逐项一致，PR 有 13 个原提交。[元数据](evidence/pr-26.json) · [路径](evidence/pr-26-paths.txt)

目标树含 CP-FINAL、最终验收矩阵、两处最小文档修订和 2026-12-04 工程验收接受原文。原矩阵 30 PASS，范围为治理、候选及宿主。原始证据 47/47 SHA-256 匹配。V1～V5 的 125 次执行（35/14/43/15/18）含阶段间重复。历史 108 项仍 REPORTED，原 XML/日志 MISSING，EVIDENCE_PARTIAL 保留。架构目录与第一父无差异，正式 ADR/ACR/DEC/BLOCK 登记保持原状态。[证据校验实际输出](evidence/pr-26-checksums.txt)

CI #12 Run 47278025226、Job 144856448739 对合并 SHA 执行，completed/success，共 9 个步骤成功。固定 SHA 工作流及实际日志一致，JDK 21、Maven 3.9.12，Maven 命令为 `mvn -B -ntp -C package --file pom.xml -Dmaven.test.skip=true`，日志含 BUILD SUCCESS 与 34 条 Tests are skipped.。覆盖默认 Reactor 的构建，单元测试跳过，独立 VWCP 工程及 V1～V5 未执行。Artifact 0，未发布可恢复的 CI 测试报告，日志服务保留期限未核实。[Run](evidence/ci-12-run.json) · [Job](evidence/ci-12-jobs.json) · [Artifact](evidence/ci-12-artifacts.json) · [日志节选](evidence/ci-12-job-excerpt.txt)

## 实际查询与复核

以下查询及断言退出 0。日志通过 GitHub 连接器 fetch_workflow_job_logs（仓库 weeleng/car_weight、Job 144856448739）取得，保留相关行并移除 ANSI 标记。原 CI 日志其余部分可通过连接器重读，命令退出码不适用。

```bash
git ls-remote origin refs/heads/master-jdk17
git show -s --format=%P 50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7
git diff --exit-code a316149500dcc17764a763a5af9a1c89763f7a4e 50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7
git rev-list --count e51025c9082cfaa0cea57a9f731875342fad4a9b..a316149500dcc17764a763a5af9a1c89763f7a4e
gh api repos/weeleng/car_weight/pulls/26
gh api repos/weeleng/car_weight/pulls/26/files --paginate --jq '.[].filename'
git diff --name-only e51025c9082cfaa0cea57a9f731875342fad4a9b 50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7
git show 50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7:.github/workflows/maven.yml
gh api repos/weeleng/car_weight/actions/runs/47278025226
gh api repos/weeleng/car_weight/actions/runs/47278025226/jobs
gh api repos/weeleng/car_weight/actions/runs/47278025226/artifacts
```

在原任务 evidence 及 v1～v5 目录分别运行 `sha256sum -c SHA256SUMS`。本任务证据目录同样用该命令复核。
