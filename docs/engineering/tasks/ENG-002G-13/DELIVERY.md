# ENG-002G-13 BACKEND 限定交付

ENG-002G-13 IN_PROGRESS，BACKEND REVIEW_PENDING，FRONTEND NOT_AUTHORIZED。CP-00～CP-04 已达 Codex 提交审核条件。独立工程审核与负责人验收待进行。

| 核查项 | 固定记录 |
| --- | --- |
| 正式目标 | master-jdk17 · Base `fc7ef1ba8c43c657d6bee22184cd6600e70cc99a` · Tree `16f1298eb118940ae4a24db8d4331af8b063c2a2` |
| 任务分支 | `engineering/eng-002g-13-weighing` |
| CP-00 | `46993e2987b0bd9c9dc889fedb59df3b090b734a` |
| CP-01 | `4a9efe27ad7b80a3d82d55934fd9501abf0436c5` |
| CP-02 | `a11487e0d2f5c730e26922127feb77232ff32138` |
| CP-03 | `8868ccf4095b7ccb5ae5ea80d3b5eed06f75efe9` |
| CP-04 受测 | `49ff337cf37fd50aaa19a5bd51630df3b5d5ecec` · Tree `9613787be4c0ff4804da7ce1d1c1665e9ce296a0` |
| CP-04 最终交付 | 含本文件的受测提交直接子提交，仅任务记录和工程入口变更 |
| 私有证据 | `bf9ffd30a5bd4d4cbf557f9569c3a494a64f8765` · Tree `808b301f7a10b7fa864cf9fbcf733f2ef46d3b91` · 15 条新增 |
| 累计业务范围 | 82 条，69A、13M、0D、0R |
| 未用白名单 | WeighingQueryServiceTest.java、WeighingProjectAccessServiceTest.java，已由 SanitationWeighingSecurityTest 覆盖核心查询及授权行为 |
| 审核入口 | [任务 Draft PR 查询](https://github.com/weeleng/car_weight/pulls?q=is%3Apr+head%3Aengineering%2Feng-002g-13-weighing) |

两个固定样本形成两条称重记录，上报净重分别 60 kg 和 0 kg，合计 60 kg，有效计量 0。WEIGHING_RECORDED 可靠持久化。实际 JDK17、MySQL 8.4.13 和 RabbitMQ 4.2.9，139 项通过，零跳过。具体覆盖及未执行事项见 [验收矩阵](ACCEPTANCE.md)。生效授权来源与历史限制见 [授权归档](owner-approvals.md)。工程生产阻断继续有效。

[固定私有证据](https://github.com/weeleng/car_weight_evidence/tree/bf9ffd30a5bd4d4cbf557f9569c3a494a64f8765/evidence/ENG-002G-13/backend)


## FRONTEND CP-05E

正式 Base `f2f9d12a3cf72e294198136a87d1e42aa6bcaf96`，Tree `e83428b7be9536593d2d3c7f34004e5f77c1eb2d`。固定受测 `ffcbd6d865d1b54751992b483f0aaae6f49dc727`，Tree `70a4c5101f59becca3e5b25010e8e5988a9069e0`。官方前端 `283486dbcb8b05519c1c9ce50d9a797b86ff3e2c`，Tree `ff26feaf04cd092839b0647e87d8fbd977f9576d`。正式任务分支为 `engineering/eng-002g-13-frontend`。固定受测后的业务变更限于 11 条批准的工程文档。

私有证据 `28999cebab3d6224f6ba41ec61981c14eaf7604d`，Tree `8527095bd13947fe41bae436fb8e3c33c0611b63`。固定运行包 SHA-256 为 `6f95b2b2cec4f13d9027354e9a73923c27ba181e898b86494b7b07e480a23e1c`，方案 E 原件 SHA-256 为 `c89a8c69f22c66001fa8f9774fc573e45bc28eb402e84fda92f130a5ba9004cf`。正式前端归档目录保留实际浏览器日志和源映射。FE-AC-01～23 Codex 实测通过，ChatGPT 归档前独立审核为 9 PASS、14 PASS_WITH_LIMITATIONS，FE-LIM-01～07 待最终独立审核及负责人验收。

[固定私有证据](https://github.com/weeleng/car_weight_evidence/tree/28999cebab3d6224f6ba41ec61981c14eaf7604d/evidence/ENG-002G-13/frontend) · [恢复入口](chatgpt-recovery-handoff.md#frontend-恢复入口) · [逐项验收](ACCEPTANCE.md#chatgpt-归档前独立验收判定)


[Draft PR #45](https://github.com/weeleng/car_weight/pull/45) 已创建并核实。CP-05E 为 COMPLETED，FRONTEND 为 REVIEW_PENDING，ENG-002G-13 为 IN_PROGRESS。最终交付 SHA 和 Tree 由实际 Git 回读提供。
