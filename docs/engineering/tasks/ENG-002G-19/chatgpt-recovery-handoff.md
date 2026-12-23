# ENG-002G-19 ChatGPT 工程主控恢复入口

从固定 TASK.md、实施批准、附件 A～C、SHA256SUMS 及长期规则读取必要契约。业务 Base 和保护路径按附件 C 核查，完整闭环通过实际测试及固定私有证据复核。

## CP-FINAL 独立审核

回读业务远端目标 master-jdk17、任务分支 engineering/eng-002g-19-billing，以及固定设计归档 `a6a94354ece43f8f290a635ccf49556a5171b461` 和长期规则 `8ef39cd22a5737c6fe61fd0ffd3345af0be8acff`。业务 Base `9573d4424aab1be4069e35f782739aec3095caec`，Tree `99faaabdf266aadb6806d4c60f7d174b520fb87a`。

受测提交 `32d34fa6795d04088277ffc3dd74bfd4ec10cac0`，Tree `7183393a3b2c2a6b5ecf53c921948c42f8cf9db7`。固定私有证据 `8bec4058570c58f77553a4c1afd41f834c65a7e0`，Tree `c963aab38f1d46b357e07d0500668f43131980da`。核对 51 条白名单、历史保护、证据包及逐项验收。受测后允许差异为 CHECKPOINT、DELIVERY、EVIDENCE 及本恢复入口。[Draft PR #51](https://github.com/weeleng/car_weight/pull/51) 远端已回读，状态 OPEN、DRAFT，交付状态 REVIEW_PENDING。独立审核重点为历史计量、累计舍入、补充及调整、项目锁后重授权和完全回滚。

[固定私有证据](https://github.com/weeleng/car_weight_evidence/tree/8bec4058570c58f77553a4c1afd41f834c65a7e0/evidence/ENG-002G-19)
