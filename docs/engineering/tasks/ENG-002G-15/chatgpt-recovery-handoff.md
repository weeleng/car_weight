# 给 ChatGPT 工程主控的恢复入口

ENG-002G-15 处于 CP-01 STOP-05。固定 Base `d62227c97554393a5191839a863f28659a78e798`，Tree `ab5d1d88e3fbd4521e659a379ccfd99927e7c600`。固定设计证据 `9c83aab4352894bc8d8988dc85e6d3c529269034`，清单 SHA-256 `a480b2b899d456996b0f1fbf26b5e6b80540ab2d328213e67decdc03a78b44ef`。

业务分支 `engineering/eng-002g-15-weighing-review`。回读真实远端后，在同一提交读取 CHECKPOINT、EVIDENCE 和 DELIVERY。V0005 应用后，Runner CHECK 目录比较退出 2。检查 MySQL 对枚举 CHECK 字面量的 charset 引入符，并核对固定 DDL 与真实枚举集合。建议仅修正 Runner 对等价目录表达的比较，在新隔离库重验；保留原失败实例及两条固定 SQL 原字节。

后端草稿仅作 WIP 留存。阶段没有正式受测提交、私有最终证据或 Draft PR。

## 最新状态 CP-02 STOP-09

CP-01 STOP-05 已按负责人限定指令解决。整改提交 `687997309f6b364f0a5f1ec496ee6768cb8463e8`，Tree `1b488c8f10ff5258f1fedabf8b57f5d19916d0e6`。请以该任务分支最新的 EVIDENCE.md、CHECKPOINT.md 和 DELIVERY.md 为准。

此后真实并发验收发现，撤权先完成时在途审核仍成功追加，触发 STOP-09。隔离数据库保留发生失败的审核头和成员历史。复核后按批准规则恢复，受测固定、私有最终归档和 Draft PR 尚未执行。

## STOP-09 会话中断后的当前恢复入口

当前为 CP-02，`RECOVERY_INCOMPLETE`，STOP-09 保持打开且必要证据不足触发 STOP-11。读取本目录 CHECKPOINT.md、EVIDENCE.md 及保留历史失败的暂停提交 `94e64e6798fc6e119e286bc4abd4e1884c2508a2`。固定设计证据见 `weeleng/car_weight_evidence@9c83aab4352894bc8d8988dc85e6d3c529269034`。上次报告的 10 项通过暂缺原始证据和对应源码。本次未建立固定受测提交、最终证据归档或 Draft PR。
