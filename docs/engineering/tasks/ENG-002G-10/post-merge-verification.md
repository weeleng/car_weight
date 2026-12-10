## 0. 新会话恢复提示词

核对 weeleng/car_weight 的 master-jdk17、PR #38 与 10A 分支，再读[恢复交接](../ENG-002G-10A/TASK.md)。负责人审批，Codex 核查归档，ChatGPT 主控独立审核。

## 合并及证据

本轮独立查询 PR CLOSED / MERGED。Merge 473dce02342b2304f702852e3acefac96d516fa4；双父依次为 88b7a0bd07338531b029be3aad65d414d7c799cc、cf122218458a612e2b265c10c16001041b49f0dd；同树 56a7c9a8d0624ec193962bf0c90ce8892b07ee71。9 个任务提交，含合并提交为 10 个，115 路径（111新增、4修改、30软件），与 PR 清单一致。CP-FINAL 到 Merge 内容相同。

CI #24 Run 48455817084、Job 148843491871，completed / success，9 步成功，0 Artifact。Eclipse Temurin 21.0.13.1、Maven 3.9.12，实际 `mvn -B -ntp -C package --file pom.xml -Dmaven.test.skip=true`，BUILD SUCCESS。合并时 Codex 观察为 IN_PROGRESS，其后主控报告 SUCCESS，本轮回读成功。覆盖限跳测打包。

主控前序独立核查（执行指令 §4，摘要）确认同树、路径、CI 与原67项证据摘要匹配；未重跑 JUnit。AUTH-B12 原 NOT_RUN 快照保留，提交后 CP-FINAL、Draft PR #38 和 Merge 已实际回读，主控后续合并核查获负责人接受。

[PR](https://github.com/weeleng/car_weight/pull/38) · [CI](https://github.com/weeleng/car_weight/actions/runs/48455817084) · [本轮证据目录](../ENG-002G-10A/evidence/)
