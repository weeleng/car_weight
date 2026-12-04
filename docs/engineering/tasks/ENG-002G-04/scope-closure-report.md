# ENG-002G-04 研发范围调整治理收尾报告

## A. 总体
完成治理收尾材料，任务保持 **PAUSED**，待主控独立审核和负责人裁定。治理验收范围仅为归档、约束、变更与审批准备。

## B. 实际基线
2026-12-04 Asia/Shanghai。master-jdk17 为 `5196f594336c70b00c62c6ea40574593acf07f48`；任务分支 engineering/eng-002g-04-dec-001 起始远端/本地为 `43eb2e8f41ef9f9ae633b648ac1cc84d8acdf13c`，起始 ahead 7 / behind 0、工作区和暂存干净、同头 PR 空。范围纠偏 `db706c93bbe1555fa8872cadda3cc2da1277b883` 与 CP-02 `38aced1a3e06bcfe0e6138eb2ebab0d07d239902` 均为祖先。

## C. 最新边界
本期软件业务保持，通信研发限于 PAD/车载上位机到平台的 HTTP 契约及软件验证。外部硬件设备及其通信和数据产生机制由独立项目交付。[接口边界](../../../archive/hardware-project/SOFTWARE_INTERFACE_BOUNDARY.md)

## D. 检查点处置
[处置矩阵](checkpoint-disposition-matrix.md)保留 CP-000～02，CP-03～06 与原技术 CP-FINAL 均未执行。

## E. 硬件归档
[恢复核查](hardware-archive-review.md)确认 15 类、251 条索引、216 路径、219 固定版本/路径对、13 组待导入及 8 项归档校验。

## F. 历史证据保护
86 项既有证据哈希复算通过。既有授权、证据、生产源码及正式登记未改；本轮未重跑测试。

## G. 约束及候选 ACR
[影响矩阵](formal-constraint-impact-matrix.md)明确设备身份、Epoch/Seq、原件、真实 T1、权威回执及释放约束仍适用。改变正式语义须另案审批。

## H. 合并准备
[合并范围及风险](merge-readiness-report.md)和[全路径分类](merge-scope-paths.tsv)已准备。两项独立测试未见被生产构建或部署引用，静态核查；实际构建及部署 NOT_RUN。本轮未创建 PR。

## I. HTTP 专项
[ENG-002G-05 暂定建议](http-project-proposal.md)，台账编号未见占用，未建立新任务。

## J. 15 项工程验收

| 编号 | 判定 | 实际依据 |
| --- | --- | --- |
| AC-SC-01 | PASS | [基线及祖先](#b-实际基线)。 |
| AC-SC-02 | PASS | [软件与硬件边界](#c-最新边界)。 |
| AC-SC-03 | PASS | [原史与授权](#f-历史证据保护)。 |
| AC-SC-04 | PASS | [检查点矩阵](checkpoint-disposition-matrix.md)。 |
| AC-SC-05 | PASS | [现有枚举及结束建议](closure-approval-brief.md)，当前 PAUSED。 |
| AC-SC-06 | PASS | [硬件索引恢复](hardware-archive-review.md)。 |
| AC-SC-07 | PASS | 8 项归档、86 项旧证据哈希匹配。 |
| AC-SC-08 | PASS | [13 组待导入](../../../archive/hardware-project/OPEN_ISSUES.md)。 |
| AC-SC-09 | PASS | [正式影响](formal-constraint-impact-matrix.md)。 |
| AC-SC-10 | PASS | [ACR 候选议题](formal-constraint-impact-matrix.md#acr-候选议题)。 |
| AC-SC-11 | PASS | [完整差异及生产引用检查](merge-readiness-report.md)。 |
| AC-SC-12 | PASS | [HTTP 检查点建议](http-project-proposal.md)。 |
| AC-SC-13 | PASS | 仅本任务新增和追加文档，受保护目录无差异。 |
| AC-SC-14 | PASS | [PAUSED 与恢复入口](CHECKPOINT.md#范围调整治理收尾)。 |
| AC-SC-15 | PASS | 按实际远端 ref 和固定提交回读核实；见[检查点](CHECKPOINT.md#范围调整治理收尾)。 |

## K. 变更与提交
本次仅 ENG-002G-04 任务文档：新增七份报告及全分支路径分类，追加五份任务记录和议题台账。自身完整 SHA 以实际远端 ref 和 Git 对象为准，避免自引用。

## L. 未解决事项
历史 EVIDENCE_PARTIAL 保留，真实 T1、签发权限隔离及可信硬件防回滚继续 BLOCKED。实物、生产链路和其他原 NOT_RUN 项保持。DEC-001～004 仍 PENDING，正式 ADR/ACR/BLOCK 登记无变更。

## M. 负责人待批准
[结束方式与人工交接](closure-approval-brief.md)涉及结束状态/理由、治理 PR 与核查方式、独立硬件项目以及 HTTP 专项授权。正式约束如需例外先走 ACR。

## N. 恢复
从[检查点](CHECKPOINT.md#范围调整治理收尾)恢复，核对任务远端和最新授权。本次完成后等待主控独立审核。
