# 给 ChatGPT 工程主控的恢复入口

ENG-002G-15 处于 CP-01 STOP-05。固定 Base `d62227c97554393a5191839a863f28659a78e798`，Tree `ab5d1d88e3fbd4521e659a379ccfd99927e7c600`。固定设计证据 `9c83aab4352894bc8d8988dc85e6d3c529269034`，清单 SHA-256 `a480b2b899d456996b0f1fbf26b5e6b80540ab2d328213e67decdc03a78b44ef`。

业务分支 `engineering/eng-002g-15-weighing-review`。回读真实远端后，在同一提交读取 CHECKPOINT、EVIDENCE 和 DELIVERY。V0005 应用后，Runner CHECK 目录比较退出 2。检查 MySQL 对枚举 CHECK 字面量的 charset 引入符，并核对固定 DDL 与真实枚举集合。建议仅修正 Runner 对等价目录表达的比较，在新隔离库重验；保留原失败实例及两条固定 SQL 原字节。

后端草稿仅作 WIP 留存。阶段没有正式受测提交、私有最终证据或 Draft PR。
