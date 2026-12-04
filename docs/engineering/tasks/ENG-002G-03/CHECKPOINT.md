# ENG-002G-03 检查点

## CP-000

- 状态 IN_PROGRESS。记录日期 2026-12-03（Asia/Shanghai）。
- 仓库 weeleng/car_weight，目标 master-jdk17，任务分支 engineering/eng-002g-03-decision-preparation。
- 起始和前序 SHA e51025c9082cfaa0cea57a9f731875342fad4a9b。
- [完整授权](TASK.md)包含范围、禁止事项和第 18 节 30 项验收。执行顺序先远端核实 CP-000，再完成 G03-00。
- 使用独立新检出。切分支前工作树和暂存区干净，无未跟踪文件和用户改动。目标树仅存在 PLANNED 占位，远端任务 ref 和同头 PR 均缺失。
- 环境须有 Git 和 GitHub 读取及独立任务分支写入权限。实质核查待执行；参见[证据](EVIDENCE.md)。
- 提交时 PUSH_PENDING。以远端 ref、当前文件提交和 GitHub 内容回读确定远端状态。

## CP-00-GOV-CLOSED

- 状态 IN_PROGRESS，记录日期 2026-12-03（Asia/Shanghai）。前序 CP-000 已远端核实，SHA 8c07044e6c5baeb21adfed804cec61c046db208f，五份任务文件均从 GitHub 内容 API 回读。
- 本批为治理记录与证据，详见[核查](governance-closure-verification.md)。后续首步为 G03-01 历史证据基线和定向复验计划。
- 工作树及暂存区仅含本批治理文件。历史证据保留 EVIDENCE_PARTIAL，候选设计与验证待开展。
- 推送前 PUSH_PENDING；以远端 ref 及 GitHub 文件回读确认。通过本目录五份任务文件恢复。

## CP-01

- 2026-12-03（Asia/Shanghai），状态 IN_PROGRESS。上一已核实检查点 `747ce71eb88193947f92bcbc3eadbad7caa47735`，原基线 `e51025c9082cfaa0cea57a9f731875342fad4a9b`。恢复时本地与远端任务分支一致，暂存和工作区为空。
- 完成项目基线修正、[历史证据基线](evidence-baseline.md)、[17 项追踪](approval-traceability-matrix.md)和[定向复验计划](targeted-validation-plan.md)。历史证据 EVIDENCE_PARTIAL。定向实验、真实硬件和正式集成待执行。
- 首个后续阶段为 G03-02 的 DEC-001 候选契约与针对性验证。DEC 均待负责人逐项批准。
- 提交时 PUSH_PENDING。以任务分支 ref 和 GitHub 对应文件 blob 回读确认；恢复入口为本目录五份任务记录。

## CP-02

- 2026-12-03 Asia/Shanghai，状态 IN_PROGRESS，前序已核实 SHA `316c7ad9c8f2a83a40419e22c5df6578190c1bf9`。开始时任务和目标 ref 匹配前序，工作区及暂存区为空。
- [DEC-001 候选契约](DEC-001-candidate-contract.md)与 [V1 报告](targeted-validation-report.md)完成。原始 XML、日志和校验索引入 Git。此前测试环境失败保留并在独立目录恢复；无候选测试断言失败。
- DEC-001 保持 PENDING。真实链路、四端、BLE 时限及正式云接入待验证。后续恢复入口为 G03-03 / DEC-002。
- 提交时 PUSH_PENDING，以实际远端 ref 及任务文件和证据 blob 回读确认。

## CP-03

- 2026-12-03 Asia/Shanghai，状态 IN_PROGRESS。前序远端 `a11dd9116bc7ed43b09eb24a93a04137ffc2ac48`，目标 `e51025c9082cfaa0cea57a9f731875342fad4a9b`，启动时工作树与暂存区干净。
- [DEC-002 候选](DEC-002-candidate-identity-and-security.md)与 [V2 报告](targeted-validation-v2-report.md)入 Git。V2 共 14 PASS，保留旧镜像身份复用反例。实板防回滚保证 BLOCKED，正式历史验证待办。
- DEC-002 保持 PENDING。等待本阶段独立审核，后续入口 G03-04 / DEC-003。
- 提交时 PUSH_PENDING，以远端 ref 及固定提交回读记录、证据和 SHA-256 确认。

## CP-04

- 2026-12-03 Asia/Shanghai，任务 IN_PROGRESS，阶段交付后暂停待独立审核。恢复点 `6d25f9b643030b75fd7b61152568e172b9e271ad`，目标 `e51025c9082cfaa0cea57a9f731875342fad4a9b`；远端匹配，起始工作区和暂存干净。
- [DEC-003 候选](DEC-003-candidate-ack-and-durability.md)、[V3 结果](targeted-validation-v3-report.md)及[故障矩阵](DEC-003-fault-injection-matrix.md)归档。宿主 43 PASS，签发信任反例保留。真实 T1、签发权限验收与实机仍待执行。
- 提交时 PUSH_PENDING，远端 ref、固定提交回读和 SHA-256 用于核实。独立审核后恢复 G03-05。

## CP-05

- 2026-12-03 Asia/Shanghai，前序远端 `127228178541d23124a1e4553d2ae97d77837cec`，目标 `e51025c9082cfaa0cea57a9f731875342fad4a9b`，起始差异 0/7，工作区与暂存区干净。
- [DEC-004 候选](DEC-004-candidate-offline-storage.md)、[容量表](nor-capacity-model.md)和 [V4 报告](targeted-validation-v4-report.md)完成。关键受保护数据、满载拒收及恢复边界随证据保留。
- DEC-001～004 PENDING，正式器件、终端和运营验收待办。阶段 PAUSED 等待主控独立审核，后续恢复入口 G03-06。
- 提交时 PUSH_PENDING，以远端 ref、固定提交内容回读与证据清单校验确认。

## CP-06

- 2026-12-03 Asia/Shanghai。前序远端 `78d4538670ab7da4ec06fb41212fda9c35982ae5`，目标 `e51025c9082cfaa0cea57a9f731875342fad4a9b`，起始差异 0/8，工作树与暂存区干净。
- [四端候选矩阵](cross-end-contract-matrix.md)与 [V5 结果](targeted-validation-v5-report.md)已记录。宿主 18 PASS；正式硬件、业务和兼容性验收缺口保留。阶段 PAUSED 等待主控独立审核，后续入口 G03-07。
- 提交时 PUSH_PENDING，以远端 ref、固定提交内容及 SHA-256 核实。

## CP-07

- 2026-12-03 Asia/Shanghai。恢复来源 `b1c660c5abc433405b8ae01e9ed84c687e217b30`，目标 `e51025c9082cfaa0cea57a9f731875342fad4a9b`。起始 ahead 9 / behind 0，工作树与暂存区干净。
- [审批包](G03-decision-approval-package.md)、四份独立材料及[17 项映射](approval-traceability-matrix.md)已完成，所有选择保留 PENDING。
- 提交时 PUSH_PENDING。用实际远端 ref 与固定提交逐文件回读核实。阶段 PAUSED 等主控独立审核。后续入口 CP-FINAL，并在授权继续后处理最终检查及 Draft PR。

## CP-FINAL

- 2026-12-03 Asia/Shanghai。基线 `e51025c9082cfaa0cea57a9f731875342fad4a9b`。从已审核 CP-07 `79fbe81c6a3de091a201d3211dd899b2318ab8df` 恢复。
- [最终报告](DELIVERY.md#eng-002g-03-最终交付)、[验收矩阵](final-acceptance-matrix.md)、[最终校验](final-verification.md)。当前先持久化内容，随后复核远端并创建 Draft PR。
- 提交时 PUSH_PENDING。预定交接状态 REVIEW_PENDING，不自动合并。

### Draft PR 交接

- CP-FINAL 内容已远端核实于 `1aeff0d00c1ef5c6f6ef8a7fdf21fab426a836ae`，父为 CP-07。已创建 [Draft PR #26](https://github.com/weeleng/car_weight/pull/26)，目标 master-jdk17，阶段 REVIEW_PENDING。
- 本交接提交的父为 CP-FINAL；用远端 ref、PR head、固定提交内容及证据 blob 逐项核实。下一步为主控独立审核和负责人逐项审批。

## 2026-12-04 合并与关闭补记

PR #26 已人工合并，最终原任务 head `a316149500dcc17764a763a5af9a1c89763f7a4e`、合并提交 `50c7f6eef6b4ecd3d687dd3d0bc9531ac1367ce7`。项目负责人通过 [APR-GOV-002](../../approvals/APR-GOV-002.md) 批准 ENG-002G-03 为 CLOSED。CI #12 默认 Reactor 跳测构建成功。历史证据 EVIDENCE_PARTIAL，技术状态保留。合并事实与 CP-FINAL 已在目标树；本关闭补记在 ENG-002G-03A 任务分支等待评审合并。[核查](../ENG-002G-03A/post-merge-verification.md) · [下一阶段审查入口](../ENG-002G-03A/DEC-001-review-handoff.md)
