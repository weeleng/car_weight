# ENG-002G-04 证据

[合并及 CI 核查](post-merge-verification.md) · [SHA-256 清单](evidence/SHA256SUMS)。通过 git status、ls-remote、fetch、gh pr list 和台账检查恢复起点。上传授权用 cmp 逐字节核实。由 git diff 检查允许路径及受保护目录，执行 git diff --check 和暂存检查，Python 核对 Markdown 引用，扫描新增内容的常见凭据模式。GitHub 回读命令为 gh api repos/weeleng/car_weight/contents/<path>?ref=<sha>，按固定版本比对内容或 blob。

## 2026-12-04 研发边界核对

- C-01～06 的工具链、时间、重量、持久化、事务及模块约束继续适用，未发现要求本项目自行选型或开发固件的强制条款。C-04 指定事件身份的硬件 UID 等字段，仍需在供应商接入验收中证明符合经批准的身份语义。
- 40 份 ADR 保持 Proposed，ACR-001 待导入。DEC-001～004 继续 PENDING。正式登记 DEC-004 提到硬件设计阶段与 NOR/磨损等候选分析，属于需由主控确认责任归属的用语。提请主控确认以供应商能力与符合性证据落实该条目；保留原登记、模型和实机验收。DEC-002 的硬件能力及 DEC-003 的实机交接仍需供应商配合提供证据。
- BLOCK-002 的固件、端到端验证及相关设备证据仍适用；本项目定义外部验收，供应商交付设备和符合性证据。BLOCK-001～007、既有 BLOCKED/NOT_RUN 与历史 EVIDENCE_PARTIAL 保持。
- 复核起点、远端和工作区；`git diff --exit-code 5196f59 HEAD -- docs/architecture` 退出 0。仅任务文档范围，运行 `git diff --check`、暂存及锚点检查。未执行测试或 CP-01。
