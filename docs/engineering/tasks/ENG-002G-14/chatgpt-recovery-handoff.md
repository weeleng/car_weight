# 给 ChatGPT 工程主控的恢复入口

工程 ENG-002G-14。业务目标 `master-jdk17`，任务分支 `engineering/eng-002g-14-business-base`。Base `fa77e18a882a61ddc8444f6f256fce0513b85255`，Tree `4bb0b8b6ceb65887a8353fe97af9ff281b60042a`。固定受测 `5d11a9f489013525afe29c02b320f2b56a44e539`，Tree `a8f73aeedd5367a689472da5e241b689f256efc3`。设计证据提交 `5fb3dd6a71eb4fca8b2acd0beeb35aaf8b564fd6`。

从固定证据读取原最终附件 A～G、CP00-SUPPLEMENT 和 136 条精确白名单。核对实际远端、CP-00、CP-01、固定受测及最终文档提交父链。按 DELIVERY.md 给出的精确证据提交读取恢复规则、独立复算 `evidence/ENG-002G-14/SHA256SUMS`、各 ZIP 内部成员并审查逐项验收。明确区分十项集成专项、三个跳过的历史定向分支、真实 MOBA 及合成 RFID。另复核保留失败、实际局限及未使用白名单。

Draft PR 与最终证据 SHA 见 DELIVERY.md。仅执行独立审核，等待负责人正式验收；后续处置按工程权限执行。

最终私有证据提交 `aed3a992ff6e2ff6f58b6a85c1a0f4bb95e4132f`，Tree `a75c07d62896fcc7c90446c5ab3b121cdc6dd0db`。[Draft PR #46](https://github.com/weeleng/car_weight/pull/46)。先从 PR 读取最终业务 Head，核查受测代码以后只有本任务文档差异。原归档验收表描述 Draft 前时点，AC-40 的最终状态见 DELIVERY.md。
