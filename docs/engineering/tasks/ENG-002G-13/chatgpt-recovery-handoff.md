# 给 ChatGPT 工程主控的独立恢复入口

请恢复 ENG-002G-13 BACKEND 并开展独立审核。业务仓库 weeleng/car_weight，目标 master-jdk17，固定 Base `fc7ef1ba8c43c657d6bee22184cd6600e70cc99a`，任务分支 `engineering/eng-002g-13-weighing`。固定受测提交 `49ff337cf37fd50aaa19a5bd51630df3b5d5ecec`，Tree `9613787be4c0ff4804da7ce1d1c1665e9ce296a0`。本文件所在交付提交为受测提交的直接子提交，差异限工程文档。取远端实际 HEAD、Tree、Draft PR 与 CI 状态复核。[Draft PR 查询](https://github.com/weeleng/car_weight/pulls?q=is%3Apr+head%3Aengineering%2Feng-002g-13-weighing)

回读证据仓库固定工程规则 `ebf8938985b9db119ce992b08b6603b423533480` 下的 PROJECT_RULES.md、RECOVERY_INDEX.md，以及本任务的 [授权](owner-approvals.md)、[白名单](implementation-whitelist.md)、[检查点](CHECKPOINT.md)、[验收](ACCEPTANCE.md) 和 [证据](EVIDENCE.md)。STOP-02 已按负责人追加授权解除，历史来源仍为 UNKNOWN 和 NOT_VERIFIED。私有证据提交 `bf9ffd30a5bd4d4cbf557f9569c3a494a64f8765`，SHA256SUMS 文件摘要 `3eacc7b0ecc7323c5fc575aba5d02a85c8ec1b523c6df5e27e3fe54d1cea7a58`，核查 15 条新增及 archive-manifest.json。[固定证据](https://github.com/weeleng/car_weight_evidence/tree/bf9ffd30a5bd4d4cbf557f9569c3a494a64f8765/evidence/ENG-002G-13/backend)

请核对 38 项 BE-AC、139 项 JDK17 实测、固定原件、两个真实样本结果、真实队列及权限证据。管理端使用批准的隔离身份夹具；OAuth2 登录签发未执行。保持 ENG-002G-13 IN_PROGRESS、BACKEND REVIEW_PENDING、FRONTEND NOT_AUTHORIZED。CP-05、合并、关闭、生产、协议冻结及解除历史 BLOCK 仍需负责人批准。
