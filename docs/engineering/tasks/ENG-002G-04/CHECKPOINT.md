# ENG-002G-04 / CP-000

2026-12-04 Asia/Shanghai。起始目标与批准基线均为 `5196f594336c70b00c62c6ea40574593acf07f48`，独立分支 `engineering/eng-002g-04-dec-001`。原检出与前置任务 worktree 干净，新任务远端及同头 PR 缺失，任务台账存在唯一 PLANNED 占位，APR-GOV-003 未占用。

[授权](TASK.md) · [证据](EVIDENCE.md) · [交付](DELIVERY.md) · [议题](decision-working-register.md)。提交时 PUSH_PENDING，推送后以实际 ref 与 GitHub 固定版本回读核实。任务 IN_PROGRESS，检查点 PAUSED。恢复后先复核基线和批准，等待主控明确决定及执行指令再进入 CP-01。

## CP-000 研发边界补记

原 CP-000 远端 SHA `00d5c22a737be851d90e3064977c90d35ba0ba1a`，追加[研发边界授权](TASK.md#eng-002g-04项目研发边界补充约束)、[更新后的任务计划](decision-working-register.md)与[正式约束核对](EVIDENCE.md#2026-12-04-研发边界核对)。恢复时按软件与接入规范职责评审；供应商内部实现由供应商负责。检查点仍 PAUSED，先等待主控 CP-01 技术决定及执行指令。

## CP-01

2026-12-04 Asia/Shanghai。恢复 SHA `c87ae316771e8627e356034faa29c7ea61a86acb`，父为 CP-000 `00d5c22a737be851d90e3064977c90d35ba0ba1a`，目标 `5196f594336c70b00c62c6ea40574593acf07f48`。远端一致，开工工作树及暂存区干净。

[批准原文](TASK.md#eng-002g-04--cp-01-正式执行指令) · [交付](DELIVERY.md#cp-01-最终交付) · [验证](CP-01-validation-report.md)。任务 IN_PROGRESS，检查点 PAUSED；推送前 PUSH_PENDING，随后按远端 ref 及固定提交回读。下一步仅为主控独立审核，CP-02 需单独技术决定及执行授权。

## CP-02

2026-12-04 Asia/Shanghai。起始 `77486c1fd57babf99a85a89f0b005fc28fd03c81`，目标 `5196f594336c70b00c62c6ea40574593acf07f48`。开工远端与本地一致，工作树、暂存区及未跟踪文件核对无异常。

[授权](TASK.md#eng-002g-04--cp-02-正式执行指令) · [交付](DELIVERY.md#cp-02-最终交付) · [宿主证据](CP-02-validation-report.md)。任务 IN_PROGRESS，检查点 PAUSED。提交时 PUSH_PENDING，以实际远端 ref 和固定文件回读确认。下一步须先完成主控审核，再获 CP-03 专项技术决定及执行授权。

### CP-02 后研发边界补记

2026-12-04 Asia/Shanghai，在已核实 CP-02 `38aced1a3e06bcfe0e6138eb2ebab0d07d239902` 后追加[负责人原文](TASK.md#eng-002g-04-研发边界最终补充约束)、[黑盒差异](black-box-scope-review.md)和[工作台账](decision-working-register.md)。CP-02 保持 PAUSED。恢复 CP-03 时核对专项执行指令，按最终补充约束限制设备侧工作为外部契约和黑盒验收；CP-03 完成后暂停待审核。

## 研发范围纠偏与暂停

2026-12-04 Asia/Shanghai。目标 `5196f594336c70b00c62c6ea40574593acf07f48`，起始分支 HEAD `b7442ebfd5c2f71ed7e1176da00bd5a50f13a0e4`。原 CP-03 暂停，未发现其提交、工作区改动或验证证据；CP-04 未启动。CP-000～02 保留。任务 PAUSED，恢复先读[负责人最新指令](TASK.md#eng-002g-04研发边界重大纠偏及暂停指令)及[A～I 分析](http-scope-impact-and-replan.md)，等待主控审议和负责人重新批准计划。此记录不登记新的技术检查点。推送及回读以后续实际远端为准。

## 硬件技术资产归档补记

2026-12-04 Asia/Shanghai。起始任务 SHA `db706c93bbe1555fa8872cadda3cc2da1277b883`，正式目标 `5196f594336c70b00c62c6ea40574593acf07f48`。查无 CP-03 成果；历史 CP-000～02 保留。归档材料见[恢复入口](../../../archive/hardware-project/README.md)与[验收记录](../../../archive/hardware-project/ARCHIVE_VERIFICATION.md)。提交前 PUSH_PENDING，按实际任务 ref、固定提交文件回读及 SHA-256 校验确认。任务 PAUSED，等待主控独立审核。

## 范围调整治理收尾

2026-12-04 Asia/Shanghai。起始 `43eb2e8f41ef9f9ae633b648ac1cc84d8acdf13c`，目标 `5196f594336c70b00c62c6ea40574593acf07f48`。旧检查点按[处置](checkpoint-disposition-matrix.md)保留或停止；本次为治理追加，任务 PAUSED。提交前 PUSH_PENDING，以实际任务 ref 与固定回读核实。恢复入口为[收尾报告](scope-closure-report.md)，等待主控审核及负责人另行审批。

## 治理取消批准与评审交接

2026-12-04（Asia/Shanghai）。负责人以 [APR-GOV-004](../../approvals/APR-GOV-004.md) 接受 15 项治理验收，任务最终状态 CANCELLED，原因 SCOPE_SUPERSEDED。CP-000～02 历史成果保留，CP-03～06 和原技术 CP-FINAL 为 NOT_RUN。批准基线为 `383cc31f8ad7ad9c456a278d6949f1540124024c`，目标 `5196f594336c70b00c62c6ea40574593acf07f48`。任务记录位于独立分支，正式目标树待独立审批合并。

流程状态为 PAUSED，等待主控核对 Draft PR、远端提交、CI 与合并条件。ENG-002G-05 仅原则同意独立规划，启动另行批准。

[Draft PR #28](https://github.com/weeleng/car_weight/pull/28) 已创建，初始送审 SHA 为 `ad719eafe0a1cd24b2e0f1c0e4c56d93e780a99b`。追加交接后以实际 PR head 及任务远端 ref 核对。治理流程 PAUSED，禁止自动合并。
