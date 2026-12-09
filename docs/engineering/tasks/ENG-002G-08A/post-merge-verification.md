# PR #34 合并后核查

2026-12-09（Asia/Shanghai）。GitHub PR API 回读 CLOSED / MERGED。执行 `git ls-remote`、`git fetch`、`git show -s --format='%H %P %T'`，退出 0。

| 对象 | 提交 | Tree |
|---|---|---|
| 正式 HEAD / Merge | e1c696327e2f2bd98b98a2c55e5714bd90bc42e3 | 063a227c609a5e0c4a451e364b01f93a3fbdd725 |
| 第一父 / Base | 0491d4dd1cf0aea9fb6c9d1a3e658b2b432e9c14 | 1cf888cef8fb4aba6aaa1afacf407eeb68955bc5 |
| 第二父 / 任务 HEAD | 2c5f1f8e3e71d1f955ca34e4d3be2d0869cb4423 | 063a227c609a5e0c4a451e364b01f93a3fbdd725 |

`git diff --exit-code <Merge>^2 <Merge>` 退出 0，无内容差异。Base 至 Merge 的60条路径含49条08专属工程材料、2条状态/台账、8条 codec 模块及1条 Reactor 登记。[逐项路径](evidence/pr34-paths.txt)

| 检查点 | SHA |
|---|---|
| CP-000 | c0e005f4c9693810fe6df3d060271364d1731d07 |
| CP-01 | b9bf426b7f64adc08b5ad402369c5fd059395c4d |
| CP-02 | 1d80f3e717b76cde6bcf7a59ea5365b5918ee16b |
| CP-03 | 47d214a59463080c94987da64cd36fc3bdb2368f |
| CP-FINAL | 2c5f1f8e3e71d1f955ca34e4d3be2d0869cb4423 |

CI #20，Run ID 48220886501，build job 148020471689，9个步骤成功，Artifact 0。实际日志显示 JDK21 和 `mvn -B -ntp -C package --file pom.xml -Dmaven.test.skip=true`。本次 CI 结论限跳测构建；JDK17 的60次为原归档记录。

[PR #34](https://github.com/weeleng/car_weight/pull/34) · [CI #20](https://github.com/weeleng/car_weight/actions/runs/48220886501)
