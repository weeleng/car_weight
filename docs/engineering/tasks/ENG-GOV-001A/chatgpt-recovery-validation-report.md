# GOV-001A-E 新 ChatGPT 对话恢复复核

项目负责人随[第二阶段授权](authorization-phase-2.md)提供其实际创建的新对话[原始报告](evidence/ENG-GOV-001A-ChatGPT-Recovery-Acceptance-2026-12-02.md)，18,477 字节，SHA-256 `0622194153e93d64fde6685ec78827933fec54bbff6dc9913770bc506219f847`。来源依据为负责人说明与其提供的报告；本次核验报告的仓库引用及结论，未另开 ChatGPT 对话。原始矩阵保留 17 PASS、1 BLOCKED、0 FAIL、0 NOT_RUN。追加授权载有主控 ChatGPT 审核意见 PASS；历史完整审核正文未收到。

固定 GitHub 目标提交 `6434fb7ad74bb90331aadeff12e9decece877f2b` 的 22 个已列 blob、任务提交 `42d8cc5177f8d0e4c31739de6bc5bef91c349ddd` 的 9 个已列 blob 均用实际远端拉取的 Git 对象 `git rev-parse SHA:path` 比对一致。另读了目标提交中的工作流，原报告该行未列 blob 校验值。使用 GitHub Contents API 读取交接 SHA 的五份任务文件，并与本地 Git 对象逐份 `cmp`，5/5 一致。两树范围及早期台账时点辨识正确。

| 原项 | 原判定 | 本阶段交叉核对 |
| --- | --- | --- |
| 1 | PASS | 项目状态与原 TASK 的治理目标和业务背景相符。 |
| 2 | PASS | 架构与 C-01 工具链吻合；C-01 的旧 CI 描述应按被测 SHA 工作流及日志区分。 |
| 3 | PASS | 实际远端目标为固定合并 SHA，恢复启动时无后续推进。 |
| 4 | PASS | PR #23、G-02 报告、任务归档和 EV-G01 支持 108 项历史候选验证；此处原 XML 未重读。 |
| 5 | PASS | 正式目标五份原任务文件支持 A～I、9 项演练及 39 PASS/1 NOT_RUN。 |
| 6 | PASS | PR #24 GitHub 合并值及 Git 双亲一致，负责人 weeleng 为合并者。 |
| 7 | PASS | Run、Job、固定工作流及重新取回的日志正文一致，见下。 |
| 8 | BLOCKED | 当时 CP-D 证据缺失登记真实存在。Codex 报告现已补交，历史指令独立导出和旧审核原文仍缺。 |
| 9 | PASS | 正式树与任务树区分正确，交接时 PAUSED。 |
| 10 | PASS | 任务 HEAD 和检查点名称一致，实际远端确认优先于提交前状态。 |
| 11 | PASS | 第一阶段 A/C/D 完成、B 缺件登记，E～H 当时未执行。 |
| 12 | PASS | ADR 索引报告 40 Proposed、无可核验历史批准原文。 |
| 13 | PASS | ACR-001 核对记录存在，批准正文待导入。 |
| 14 | PASS | DEC-001～004 均开放 P0-DESIGN。 |
| 15 | PASS | BLOCK-001 为既有开放阻断，002～007 为分范围开放候选门槛。 |
| 16 | PASS | 原临时证据不可恢复，摘要、校验索引和脚本可用。 |
| 17 | PASS | G-03 为 PLANNED，缺单独授权及适用前置条件。 |
| 18 | PASS | CP-D 交接定位和下一动作吻合，现由负责人追加授权解除暂停。 |

逐项复核未发现有证据表明未核实内容被冒充为实际读取结果。仓库对象可确认路径和引用值，报告读取行为的来源为原报告及负责人说明。第 8 项保留原判定，后续处置见 [Codex 证据](ac39-codex-recovery-report.md)。

## CI Job 143195150799 独立复核

2026-12-02（Asia/Shanghai），`gh api` 的 Run、Job 和 Artifact 元数据查询成功。Run 46803367776 为 master-jdk17 的 push，attempt 1，完成且成功，head `6434fb7ad74bb90331aadeff12e9decece877f2b`。唯一 Job 成功、9 Steps，Artifact 数为 0。CLI 日志方式返回空正文，日志 API 重定向一度返回 Forbidden。GitHub 连接器 `github_fetch_workflow_job_logs` 对同一 Job 实际返回原始日志正文，独立核对后保存如下脱敏摘要。

- 2026-12-02T03:33:12Z · Apache Maven 3.9.12；Java 21.0.13.1，Eclipse Adoptium。
- 实际构建命令 `mvn -B -ntp -C package --file pom.xml -Dmaven.test.skip=true`。
- 2026-12-02T03:33:49Z · `BUILD SUCCESS`。
- 按固定字符串 `Tests are skipped.` 计 34 条日志。这是日志行数，测试用例执行数不由它推导。
- 覆盖范围为默认 Reactor 跳测 package；单元、集成、独立 IoT Reactor、Gateway 启动、硬件和生产验证没有由此取得通过结论。

保留上述必要摘要、固定提交及 Job 入口。GitHub 原日志保留期未知。[Run](https://github.com/weeleng/car_weight/actions/runs/46803367776) · [Job](https://github.com/weeleng/car_weight/actions/runs/46803367776/job/143195150799)
