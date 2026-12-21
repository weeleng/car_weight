# 给 ChatGPT 工程主控的恢复入口

ENG-002G-15 处于 CP-01 STOP-05。固定 Base `d62227c97554393a5191839a863f28659a78e798`，Tree `ab5d1d88e3fbd4521e659a379ccfd99927e7c600`。固定设计证据 `9c83aab4352894bc8d8988dc85e6d3c529269034`，清单 SHA-256 `a480b2b899d456996b0f1fbf26b5e6b80540ab2d328213e67decdc03a78b44ef`。

业务分支 `engineering/eng-002g-15-weighing-review`。回读真实远端后，在同一提交读取 CHECKPOINT、EVIDENCE 和 DELIVERY。V0005 应用后，Runner CHECK 目录比较退出 2。检查 MySQL 对枚举 CHECK 字面量的 charset 引入符，并核对固定 DDL 与真实枚举集合。建议仅修正 Runner 对等价目录表达的比较，在新隔离库重验；保留原失败实例及两条固定 SQL 原字节。

后端草稿仅作 WIP 留存。阶段没有正式受测提交、私有最终证据或 Draft PR。

## 最新状态 CP-02 STOP-09

CP-01 STOP-05 已按负责人限定指令解决。整改提交 `687997309f6b364f0a5f1ec496ee6768cb8463e8`，Tree `1b488c8f10ff5258f1fedabf8b57f5d19916d0e6`。请以该任务分支最新的 EVIDENCE.md、CHECKPOINT.md 和 DELIVERY.md 为准。

此后真实并发验收发现，撤权先完成时在途审核仍成功追加，触发 STOP-09。隔离数据库保留发生失败的审核头和成员历史。复核后按批准规则恢复，受测固定、私有最终归档和 Draft PR 尚未执行。

## STOP-09 会话中断后的当前恢复入口

当前为 CP-02，`RECOVERY_INCOMPLETE`，STOP-09 保持打开且必要证据不足触发 STOP-11。读取本目录 CHECKPOINT.md、EVIDENCE.md 及保留历史失败的暂停提交 `94e64e6798fc6e119e286bc4abd4e1884c2508a2`。固定设计证据见 `weeleng/car_weight_evidence@9c83aab4352894bc8d8988dc85e6d3c529269034`。上次报告的 10 项通过暂缺原始证据和对应源码。本次未建立固定受测提交、最终证据归档或 Draft PR。

## CP-FINAL 独立审核入口

业务 Base `d62227c97554393a5191839a863f28659a78e798`，固定受测 `ae2400930c12da4df94a0bf019b04342471f0841`，Tree `1e817f68596a14f6932671fd8dac2a325080e3c6`。指定分支 `engineering/eng-002g-15-weighing-review`，目标 `master-jdk17`。固定受测提交之后只有本任务批准的工程记录。私有证据固定提交 `a7c546467c66942a203f18fa7d2c0fc9b50dcd3b`，Tree `0cf3287647bb449025ab432fab195a3d7f5e8a2f`，在 `evidence/ENG-002G-15/` 读取 `SHA256SUMS`（文件 SHA-256 `918086c2d95ffa141fdef51b6c7373b75ba6595a85d3bca1675f2bd85615f2a2`）、成员清单、验收记录及原始日志。规则继续从固定设计归档 `9c83aab4352894bc8d8988dc85e6d3c529269034` 回读。最终 PR 见本文件后续实际回读记录。

请针对固定代码和原始证据独立审核，保留历史 STOP-05、STOP-09、夹具失败以及原临时证据遗失说明。生产和实机不在本轮范围。负责人验收、合并、关闭均须另行决定。

## 远端审核入口

Draft PR [#47](https://github.com/weeleng/car_weight/pull/47)，目标 `master-jdk17`，源分支 `engineering/eng-002g-15-weighing-review`。以 PR 实际 Head 核对最终交付提交，以 `ae2400930c12da4df94a0bf019b04342471f0841` 核对受测软件。实施复验与最终交付 `PASS` 分项见 DELIVERY。当前 `REVIEW_PENDING`。


## 最新恢复状态：OWNER_ACCEPTED_WITH_LIMITATIONS / CI SUCCESS

负责人已明确批准 ENG-002G-15 限定工程验收及开发环境调整正文。当前状态为 `OWNER_ACCEPTED_WITH_LIMITATIONS`；AC-01～26 接受为 19 PASS、7 PASS_WITH_LIMITATIONS，LIM-01～09 全部接受。历史 STOP-05、STOP-09、STOP-11、历史 FAIL、夹具失败及原临时证据遗失说明均继续保留。

固定交付提交 `511ee87c9adf8b3212eaf589893ff284c21c31de` 的 GitHub Actions [Run #50779088240](https://github.com/weeleng/car_weight/actions/runs/50779088240) 已实际核实为 Java CI with Maven、workflow_dispatch、completed / success。受测分支为 `engineering/eng-002g-15-weighing-review`，Tree `d25c7906ac322035131bb932afcc8dabfc47d6b7`；JDK 21、Maven 3.9.12，唯一 build Job 全步骤成功。

本次归档提交仅可改变本任务已批准的状态文档，不改变软件源码、数据库迁移、菜单 SQL 或前端文件。固定 CI 绑定原固定交付代码提交；恢复时必须分别核对该 CI 证据和本次后续文档提交差异。

当前下一步为合并前独立核查并形成负责人限定合并批准正文。PR #47 保持 OPEN、Draft。未授权合并、关闭、V0005 日常开发库迁移或生产迁移。