# ENG-002G-10A 限定工程验收及 PR #39 合并批准

作为垃圾车载称重系统项目负责人，依据已批准的 ENG-002G-10A 限定实施授权、CP-FINAL 工程交付及 ChatGPT 工程主控独立审核结论，作出如下批准。

## 一、限定工程验收

批准 ENG-002G-10A 工程关闭与合并后核查持久化任务的限定治理成果验收。

接受 CP-000、CP-01、CP-02、CP-03、CP-FINAL 五个检查点，以及 GOV-AC-01～16 的限定验收结果。

其中 GOV-AC-16 的原提交前 NOT_RUN 快照继续保留，接受 Codex 追加提交后 PASS 记录及 ChatGPT 主控独立核查结果，不得追溯修改原矩阵。

接受22项归档证据 SHA-256 经主控独立复算全部匹配的结果。

本次验收仅适用于治理文档、审批原文转录、工程台账、合并后核查、证据保护及恢复交接成果。

## 二、PR #39 合并批准

批准将 weeleng/car_weight 的 PR #39 以 Merge Commit 方式合并至 master-jdk17。

预期 Base：

473dce02342b2304f702852e3acefac96d516fa4

预期 Head：

ae324aae9df2ed2dd3a6582c5261e097c2b67181

预期 Head Git Tree：

6d8d5c9f8095fc6707f5705dcf2ef5b75d437120

预期任务提交数：5。

预期变更路径数：38，其中新增36项、修改2项。

执行前必须重新实际核对 GitHub Base、Head、Tree、PR 状态、可合并条件、文件白名单、适用仓库规则及强制检查。

发生漂移、合并冲突、路径越界、授权冲突或无法确认的强制条件时立即暂停。

允许为本次合并将 Draft PR 转为 Ready for Review。

仅批准 Merge Commit，不批准 Squash、Rebase、自动合并、强制推送或绕过仓库必需检查。

## 三、证据处理

接受 ENG-002G-10A 22项摘要独立核查结果。

原归档95次测试与补充95次测试继续分别保留。

补充95次测试、72项摘要及历史 Tree 本地恢复继续保持 Codex REPORTED。

原 AUTH-B12 NOT_RUN、历史 EVIDENCE_PARTIAL、BLOCKED、NOT_RUN 和授权来源缺口全部保持。

合并后 CI 须按实际执行范围登记，不得将跳测打包解释为 JUnit 测试通过。

## 四、合并后独立核查

PR #39 合并后，由 ChatGPT 工程主控独立核查：

- Merge SHA、双父提交及 Git Tree；
- 5个任务提交及38条变更路径；
- 正式目标 HEAD；
- CI 实际运行结果及覆盖范围；
- ENG-002G-10 CLOSED 记录是否进入正式目标；
- ENG-002G-10A 是否保持 REVIEW_PENDING；
- 原始验收矩阵和历史保护；
- 正式技术决定及生产阻断。

本次批准不自动关闭 ENG-002G-10A。

## 五、授权限制

本次仅批准限定治理成果验收和 PR #39 合并。

不批准新的软件功能开发、正式技术契约修改、认证生产装配、真实设备部署或下一阶段技术任务。

正式 DEC、ADR、ACR、AUTH-D、HTTP-06/07、FINAL-R01～08、BLOCK-001～007 及历史证据状态全部保持不变。

继续执行 GOV-REC-01，重要工程输出必须明确面向 ChatGPT 或 Codex 的操作对象。
