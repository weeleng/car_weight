# ENG-002G-03 最终验收矩阵

PASS 适用于授权中的工程交付、候选材料及宿主验证范围。正式系统验收与真实硬件缺口见[最终交付 L 节](DELIVERY.md#l-遗留阻断与实机缺口)。

| 编号 | 验收内容 | 状态 | 判定范围及依据 |
| --- | --- | --- | --- |
| AC-G03-01 | 实际起始基线 | PASS | 目标及起始 SHA 与批准一致。 [证据](https://github.com/weeleng/car_weight/blob/8c07044e6c5baeb21adfed804cec61c046db208f/docs/engineering/tasks/ENG-002G-03/EVIDENCE.md) |
| AC-G03-02 | 完整授权 | PASS | 上传授权已逐字归档。 [证据](https://github.com/weeleng/car_weight/blob/8c07044e6c5baeb21adfed804cec61c046db208f/docs/engineering/tasks/ENG-002G-03/TASK.md) |
| AC-G03-03 | CP-000 远端核实 | PASS | 任务 ref 与五份任务记录回读。 [证据](https://github.com/weeleng/car_weight/blob/747ce71eb88193947f92bcbc3eadbad7caa47735/docs/engineering/tasks/ENG-002G-03/CHECKPOINT.md#cp-000) |
| AC-G03-04 | PR #25 合并 | PASS | 合并时间、两父、12 提交、20 路径已复核。 [证据](https://github.com/weeleng/car_weight/blob/747ce71eb88193947f92bcbc3eadbad7caa47735/docs/engineering/tasks/ENG-002G-03/governance-closure-verification.md) |
| AC-G03-05 | CI #11 | PASS | 九步骤成功、34 条跳测提示、零 Artifact；默认 Reactor 跳测构建。 [证据](https://github.com/weeleng/car_weight/blob/747ce71eb88193947f92bcbc3eadbad7caa47735/docs/engineering/tasks/ENG-002G-03/governance-closure-verification.md) |
| AC-G03-06 | APR-GOV-001 原文 | PASS | 逐字归档，来源和批准基线明确。 [证据](https://github.com/weeleng/car_weight/blob/747ce71eb88193947f92bcbc3eadbad7caa47735/docs/engineering/approvals/APR-GOV-001.md) |
| AC-G03-07 | 双治理任务关闭 | PASS | 已批准 CLOSED，待本 PR 合并进入正式目标树。 [证据](https://github.com/weeleng/car_weight/blob/747ce71eb88193947f92bcbc3eadbad7caa47735/docs/engineering/TASK_REGISTER.md) |
| AC-G03-08 | 历史原矩阵保留 | PASS | 四组验收分别登记，原记录保留。 [证据](https://github.com/weeleng/car_weight/blob/747ce71eb88193947f92bcbc3eadbad7caa47735/docs/engineering/tasks/ENG-002G-03/governance-closure-verification.md) |
| AC-G03-09 | G-01/G-02 来源 | PASS | 设计、授权、模型、短期原件缺口已登记。 [证据](https://github.com/weeleng/car_weight/blob/316c7ad9c8f2a83a40419e22c5df6578190c1bf9/docs/engineering/tasks/ENG-002G-03/evidence-baseline.md) |
| AC-G03-10 | 17 项追踪 | PASS | 原编号与四份专项材料、证据和缺口逐项对应。 [证据](https://github.com/weeleng/car_weight/blob/79fbe81c6a3de091a201d3211dd899b2318ab8df/docs/engineering/tasks/ENG-002G-03/approval-traceability-matrix.md) |
| AC-G03-11 | 定向计划 | PASS | V1～V5 最小范围、证据和外部依赖。 [证据](https://github.com/weeleng/car_weight/blob/316c7ad9c8f2a83a40419e22c5df6578190c1bf9/docs/engineering/tasks/ENG-002G-03/targeted-validation-plan.md) |
| AC-G03-12 | DEC-001 候选 | PASS | 帧和线格式、云边界及参数 PENDING。 [证据](https://github.com/weeleng/car_weight/blob/6aefdd72e0312ce9a56ab132060d396fbb7b62a9/docs/engineering/tasks/ENG-002G-03/DEC-001-candidate-contract.md) |
| AC-G03-13 | 黄金向量与非法帧 | PASS | V1 35 JUnit 并通过宿主交叉向量。 [证据](https://github.com/weeleng/car_weight/blob/a11dd9116bc7ed43b09eb24a93a04137ffc2ac48/docs/engineering/tasks/ENG-002G-03/targeted-validation-report.md) |
| AC-G03-14 | 身份与凭据 | PASS | 逐板身份、凭据生命周期及历史授权候选。 [证据](https://github.com/weeleng/car_weight/blob/6d25f9b643030b75fd7b61152568e172b9e271ad/docs/engineering/tasks/ENG-002G-03/DEC-002-candidate-identity-and-security.md) |
| AC-G03-15 | Epoch/Seq 及回滚 | PASS | 宿主复现身份复用，真实防回滚 BLOCKED。 [证据](https://github.com/weeleng/car_weight/blob/6d25f9b643030b75fd7b61152568e172b9e271ad/docs/engineering/tasks/ENG-002G-03/targeted-validation-v2-report.md) |
| AC-G03-16 | 历史和撤销 | PASS | 宿主核对租户/版本及已有历史承诺，正式持久性待验。 [证据](https://github.com/weeleng/car_weight/blob/6d25f9b643030b75fd7b61152568e172b9e271ad/docs/engineering/tasks/ENG-002G-03/targeted-validation-v2-report.md) |
| AC-G03-17 | DEC-003 候选 | PASS | ACK 编码、提交因果与释放边界。 [证据](https://github.com/weeleng/car_weight/blob/127228178541d23124a1e4553d2ae97d77837cec/docs/engineering/tasks/ENG-002G-03/DEC-003-candidate-ack-and-durability.md) |
| AC-G03-18 | T1 证明边界 | PASS | 已定义候选签发边界，真实 T1 与签发隔离 BLOCKED。 [证据](https://github.com/weeleng/car_weight/blob/127228178541d23124a1e4553d2ae97d77837cec/docs/engineering/tasks/ENG-002G-03/DEC-003-candidate-ack-and-durability.md) |
| AC-G03-19 | 签发反例与故障 | PASS | V3 43 项，反例保留；签发后发送前退出独立点 NOT_RUN。 [证据](https://github.com/weeleng/car_weight/blob/127228178541d23124a1e4553d2ae97d77837cec/docs/engineering/tasks/ENG-002G-03/targeted-validation-v3-report.md) |
| AC-G03-20 | 容量复算 | PASS | 6097 理想整除与 3275 宿主模型，物理容量待测。 [证据](https://github.com/weeleng/car_weight/blob/78d4538670ab7da4ec06fb41212fda9c35982ae5/docs/engineering/tasks/ENG-002G-03/nor-capacity-model.md) |
| AC-G03-21 | 满载及未确认保护 | PASS | V4 15 项，覆盖宿主满载、隔离、回收。 [证据](https://github.com/weeleng/car_weight/blob/78d4538670ab7da4ec06fb41212fda9c35982ae5/docs/engineering/tasks/ENG-002G-03/targeted-validation-v4-report.md) |
| AC-G03-22 | 四端候选契约 | PASS | 字段、责任、契约及四端依赖核对。 [证据](https://github.com/weeleng/car_weight/blob/b1c660c5abc433405b8ae01e9ed84c687e217b30/docs/engineering/tasks/ENG-002G-03/cross-end-contract-matrix.md) |
| AC-G03-23 | 兼容与故障验证计划 | PASS | V5 18 项，四端实机 ABI NOT_RUN。 [证据](https://github.com/weeleng/car_weight/blob/b1c660c5abc433405b8ae01e9ed84c687e217b30/docs/engineering/tasks/ENG-002G-03/targeted-validation-v5-report.md) |
| AC-G03-24 | 四份专项审批材料 | PASS | 各 18 章节及三条人审路径。 [证据](https://github.com/weeleng/car_weight/blob/79fbe81c6a3de091a201d3211dd899b2318ab8df/docs/engineering/tasks/ENG-002G-03/G03-decision-approval-package.md) |
| AC-G03-25 | ADR/ACR/DEC 边界 | PASS | 40 Proposed，ACR-001 待导入，正式 DEC 开放。 [证据](https://github.com/weeleng/car_weight/blob/e51025c9082cfaa0cea57a9f731875342fad4a9b/docs/architecture/README.md) |
| AC-G03-26 | BLOCK-001～007 | PASS | 正式登记逐字节相同。 [证据](https://github.com/weeleng/car_weight/blob/e51025c9082cfaa0cea57a9f731875342fad4a9b/docs/architecture/reviews/production-gate-approval-matrix.md) |
| AC-G03-27 | 实机缺口登记 | PASS | 真实链路、终端、读卡器、物理 NOR、可信状态及正式接入均有验收缺口。 [证据](https://github.com/weeleng/car_weight/blob/b1c660c5abc433405b8ae01e9ed84c687e217b30/docs/engineering/tasks/ENG-002G-03/cross-end-contract-matrix.md) |
| AC-G03-28 | 范围和敏感信息 | PASS | 全分支仅授权路径；原始证据检查通过。 [证据](https://github.com/weeleng/car_weight/blob/79fbe81c6a3de091a201d3211dd899b2318ab8df/docs/engineering/tasks/ENG-002G-03/EVIDENCE.md) · [最终核查](final-verification.md) |
| AC-G03-29 | 检查点及远端持久化 | PASS | 已推送并回读 CP-FINAL、最终报告与证据清单，追加 PR 交接。 [CP-FINAL 固定证据](https://github.com/weeleng/car_weight/blob/1aeff0d00c1ef5c6f6ef8a7fdf21fab426a836ae/docs/engineering/tasks/ENG-002G-03/CHECKPOINT.md#cp-final) |
| AC-G03-30 | Draft PR 和人工交接 | PASS | Draft PR #26 已创建，核对正式目标、任务 head、草稿和文件范围。 [送审报告固定版](https://github.com/weeleng/car_weight/blob/1aeff0d00c1ef5c6f6ef8a7fdf21fab426a836ae/docs/engineering/tasks/ENG-002G-03/DELIVERY.md) · [PR #26](https://github.com/weeleng/car_weight/pull/26) |

统计：30 PASS、0 FAIL、0 BLOCKED、0 NOT_RUN、0 N/A。
