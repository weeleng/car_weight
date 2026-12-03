# ENG-GOV-001 交付与验收

状态 **REVIEW_PENDING**。从 `920295206cd143cf56f55d1241119410ec606271` 派生 `engineering/eng-gov-001-persistence`。Draft PR #24 目标 `master-jdk17`。最终完整 SHA 以含 CP-FINAL 的 Git 历史及 PR 的 headRefOid 为准。只申请人工审查。原有未跟踪 `docs/engineering/repository-baseline.md` 排除在交付外。[Draft PR #24](https://github.com/weeleng/car_weight/pull/24) · [Git 比较](https://github.com/weeleng/car_weight/compare/master-jdk17...engineering/eng-gov-001-persistence?expand=1)

## 子任务与检查点

| 子任务 | 结果 | 交付 |
| --- | --- | --- |
| GOV-001-A · CP-A | 完成 | [治理审计](../../ENG-GOV-001-governance-audit.md) |
| GOV-001-B · CP-B | 完成 | [项目状态](../../PROJECT_STATUS.md) · [台账](../../TASK_REGISTER.md) |
| GOV-001-C · CP-C | 完成 | [任务规则与模板](../README.md) |
| GOV-001-D · CP-D | 完成 | [跨会话恢复](../../session-recovery.md) |
| GOV-001-E · CP-E | 完成 | [AGENTS](../../../../AGENTS.md) · [工作流](../../codex-workflow.md) · [架构入口](../../../architecture/README.md) |
| GOV-001-F · CP-F | 完成 | [历史与审批来源](../../historical/source-audit.md) · [G-02 原文](../../historical/ENG-002G-02-task-original.md) |
| GOV-001-G · CP-G | 完成 | [验证矩阵](../../validation-matrix.md) · [实际证据](EVIDENCE.md) |
| GOV-001-H · CP-H | 完成仓库级演练 | [9 项演练结果](../../ENG-GOV-001-recovery-validation-report.md)，真实会话待人工 |
| GOV-001-I · CP-I | 完成治理验证及交付 | [进度](PROGRESS.md) · [当前检查点](CHECKPOINT.md) |

11 个规定检查点加 2 个演练检查点。下表记录在创建 CP-FINAL 前已核实的 GitHub 远端检查点版本。最终 CP-FINAL 由其后的实际 ref 查询和 PR 元数据确认。

| 检查点 | 推送后与远端比对的完整 SHA |
| --- | --- |
| CP-000 | `5810fd7eda173e17be9ed855218d29744781806b` |
| CP-A | `9fb727dde1c879986375df5e7bdfe8be041333c2` |
| CP-B | `3cc8765e90d1f1d7f22270c75cb3595a11a76be9` |
| CP-C | `d8fad85fa9c8da930eca7f1d9cb1540a85b23df6` |
| CP-D | `6695800aefb6fc773347973a89e354b1816fe3dd` |
| CP-E | `64d475bd5d6e1bc65c75231984f874d0afdb056f` |
| CP-F | `6a71e5291be45f8c708cc9cfcfabd945ec5936d2` |
| CP-G | `3716d8a90da38a23c7951c2bf1ade71c775df938` |
| CP-H-DEMO-A | `81a7861f3189b64d7a316097595cb14ed222c0bf` |
| CP-H-DEMO-B | `a7752d5106b09b8e27d073501afbdb37424621c1` |
| CP-H | `7c961aa95a79070e58fceef41d17e7383105abba` |
| CP-I | `74baa1f66ac7c8cc160f485170912e42c8ee4a69` |

## 文件范围

共 28 个文件，新增 24、追加修改 4、删除 0。

- 追加原规则入口和治理要求的 4 份文件为 `AGENTS.md`、`docs/architecture/README.md`、`docs/engineering/codex-workflow.md`、`docs/engineering/validation-matrix.md`。保留独立分支、保护目标分支、Draft PR、人工审批/合并、技术基线、模块边界、版本迁移、凭证保护、专项测试和阻断约束。
- `docs/engineering/` 新增项目状态、任务台账、会话恢复、治理审计和恢复演练报告，共 5 份。
- `docs/engineering/historical/` 新增 G-02 完整授权及历史来源审计 2 份。历史台账引用现有报告，复用已有 ADR/ACR 与 DEC/BLOCK 登记。
- `docs/engineering/templates/` 新增任务、检查点、证据模板 3 份。任务模板同时覆盖进度与交付的字段。
- `docs/engineering/tasks/` 新增目录规范 1 份、本任务 TASK、PROGRESS、CHECKPOINT、EVIDENCE、DELIVERY 5 份，以及 drill 下 TASK、PROGRESS、CHECKPOINT、EVIDENCE、draft、result、verify.py、check-governance.py 8 份。脚本只用于治理验证。

35 条历史记录中，33 条有 Git/PR 合并记录，33 条取得可读原始作者指令，34 条摘要基于可定位记录重建。缺失清单有 7 类。未经核实的完整历史批准原文为 40 项 ADR 及 ACR-001。当前 40 份 ADR 为 Proposed，ACR-001 待导入，DEC-001～004 保留开放 P0-DESIGN。适用生产阻断按门槛登记。[历史补录及缺失清单](../../historical/source-audit.md)

## 强制验收矩阵

| 编号 | 判定 | 实际证据 |
| --- | --- | --- |
| AC-01 | PASS | 本报告及 EV-000 完整起始 SHA |
| AC-02 | PASS | 基线阅读、四文件只追加检查 |
| AC-03 | PASS | 基线文件、Git、报告、公开 PR/Issue 审计 |
| AC-04 | PASS | TASK 与原始附件逐字匹配 |
| AC-05 | PASS | CP-000 远端核实 |
| AC-06 | PASS | PROJECT_STATUS |
| AC-07 | PASS | TASK_REGISTER |
| AC-08 | PASS | 任务、审批、合并、生产和测试状态规则 |
| AC-09 | PASS | task-template 字段检查 |
| AC-10 | PASS | PROGRESS 历史、分段工作和实际状态 |
| AC-11 | PASS | 检查点模板与定位方式 |
| AC-12 | PASS | 实际远端 Git SHA 与独立检出 |
| AC-13 | PASS | Codex 恢复流程、阻断和模板 |
| AC-14 | PASS | ChatGPT 恢复流程及输出模板 |
| AC-15 | PASS | AGENTS 新增且旧条款完整 |
| AC-16 | PASS | 原工作流增补并链接各入口 |
| AC-17 | PASS | 35 条历史记录及可验证关联 |
| AC-18 | PASS | 来源等级、附件校验及历史缺失清单 |
| AC-19 | PASS | ADR/ACR 状态逐项核对，正式决策路径差异为空 |
| AC-20 | PASS | DEC-001～004 源登记保持开放 |
| AC-21 | PASS | 生产阻断正式规则差异为空 |
| AC-22 | PASS | 证据分级、复验及存取规范 |
| AC-23 | PASS | G-02 临时校验索引、H-04 负例 |
| AC-24 | PASS | H-01 实际远端恢复 |
| AC-25 | PASS | H-02 WIP 和复验条件 |
| AC-26 | PASS | H-03 SHA-256 |
| AC-27 | PASS | H-04 缺失提示 |
| AC-28 | PASS | H-05 预期拒绝，脚本退出 2 |
| AC-29 | PASS | H-06 审批保持 PENDING |
| AC-30 | PASS | H-07 两次 GitHub HTTPS 取回 |
| AC-31 | PASS | H-08 真实 Git 操作的合成基线变化 |
| AC-32 | PASS | H-09 GOV-001 自身恢复 |
| AC-33 | PASS | 治理脚本链接、锚点、任务图和模板 |
| AC-34 | PASS | 允许路径、工作树及 Git 范围 |
| AC-35 | PASS | 文本及附件扫描和敏感资料排除 |
| AC-36 | PASS | 交付报告随 CP-FINAL 保存 |
| AC-37 | PASS | 独立任务分支持续实际推送，交付时复查 head |
| AC-38 | PASS | 实测 Draft PR #24 开放，目标 master-jdk17 |
| AC-39 | NOT_RUN | 真实新 Codex 会话待人工触发；新 ChatGPT 对话亦未实测 |
| AC-40 | PASS | ENG-002G-03 状态 PLANNED |

验收 PASS 39、FAIL 0、BLOCKED 0、NOT_RUN 1、N/A 0。历史 108 项测试的原 XML 本轮核读通过，业务测试、项目构建和硬件测试本轮未运行。合并后 CI 或关闭审批不属于当前已完成证据。[实际验证](EVIDENCE.md) · [演练明细](../../ENG-GOV-001-recovery-validation-report.md)

## 恢复及人工交接

新会话查询任务与目标远端，从[完整指令](TASK.md)、[进度](PROGRESS.md)、[检查点](CHECKPOINT.md)、[证据](EVIDENCE.md)和本报告恢复。一级治理资料随任务分支持久化。历史大日志及 XML 仍为临时证据，快照仅供本期访问，长期用校验索引与仓库复现入口。旧会话原始授权、批准签署及证据缺口按清单补齐。无本轮 GitHub 权限或网络阻断。

人工合并后另核查实际 PR 状态、目标 SHA、CI 及测试开关、全部治理入口和开放决策、生产门槛。ENG-002G-03 继续等待 GOV-001 人工审核合并、合并后核查、独立会话恢复或书面接受其待验证风险，并解决影响该任务的授权、设计和证据缺口。G-03 的具体范围和内容须由负责人另行授权。

## 合并后补充验收

PR #24 已人工合并至 `6434fb7ad74bb90331aadeff12e9decece877f2b`。后续 AC-39 综合核查为 PASS，原交付矩阵保留。任务保持 MERGED，关闭条件核查完成，待负责人批准 CLOSED。[后续核查与原件入口](../ENG-GOV-001A/closure-review.md)

## APR-GOV-001 正式关闭补记

负责人批准 CLOSED。原交付 39 PASS、1 NOT_RUN；后续 AC-39 综合 PASS。 历史证据保留 EVIDENCE_PARTIAL。来源、日期和批准基线见 [APR-GOV-001](../../approvals/APR-GOV-001.md)，验收依据见 [G03-00 核查](../ENG-002G-03/governance-closure-verification.md)。本记录随 ENG-002G-03 PR 合并进入正式目标树。
