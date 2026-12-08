# CP-000 实际核查

| 核查 | 实际结果 |
| --- | --- |
| git status --short --branch、git ls-remote、gh pr list、git grep 台账 | 工作区干净，目标与批准 SHA 一致；G05 编号、远端分支及同名 PR 缺失。台账搜索无匹配（grep 退出 1）。 |
| gh api repos/weeleng/car_weight/pulls/28、git show -s --format='%H %P %T'、git diff --exit-code HEAD^2 HEAD | PR merged=true，目标即 Merge Commit，同审核任务树，82 路径。 |
| gh api repos/weeleng/car_weight/actions/runs/47309434050 | 同 SHA，run 14 success。读取固定工作流含 -Dmaven.test.skip=true，历史合并后日志核查仅有跳测构建。 |
| git ls-tree -r --name-only、rg 入口类、核对 POM/迁移及现有报告 | [软件现状](system-inventory.md)。对原生客户端与正式环卫源码的搜索未发现对应入口，结论限当前固定仓库。 |
| git diff --check、暂存路径/链接/凭据模式 | 仅任务及必要治理索引，原批准、候选证据、代码和正式技术登记无新增差异。 |
| GitHub 固定回读 | 推送后用 git ls-remote 及 gh api repos/weeleng/car_weight/contents/<path>?ref=<sha>，逐项比对。 |

本轮未执行 Maven、JUnit、HTTP 功能、设备或生产测试（NOT_RUN）。正式结论和生产门槛保持既有状态。
