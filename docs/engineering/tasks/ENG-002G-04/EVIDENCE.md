# ENG-002G-04 证据

[合并及 CI 核查](post-merge-verification.md) · [SHA-256 清单](evidence/SHA256SUMS)。通过 git status、ls-remote、fetch、gh pr list 和台账检查恢复起点。上传授权用 cmp 逐字节核实。由 git diff 检查允许路径及受保护目录，执行 git diff --check 和暂存检查，Python 核对 Markdown 引用，扫描新增内容的常见凭据模式。GitHub 回读命令为 gh api repos/weeleng/car_weight/contents/<path>?ref=<sha>，按固定版本比对内容或 blob。

## 2026-12-04 研发边界核对

- C-01～06 的工具链、时间、重量、持久化、事务及模块约束继续适用，未发现要求本项目自行选型或开发固件的强制条款。C-04 指定事件身份的硬件 UID 等字段，仍需在供应商接入验收中证明符合经批准的身份语义。
- 40 份 ADR 保持 Proposed，ACR-001 待导入。DEC-001～004 继续 PENDING。正式登记 DEC-004 提到硬件设计阶段与 NOR/磨损等候选分析，属于需由主控确认责任归属的用语。提请主控确认以供应商能力与符合性证据落实该条目；保留原登记、模型和实机验收。DEC-002 的硬件能力及 DEC-003 的实机交接仍需供应商配合提供证据。
- BLOCK-002 的固件、端到端验证及相关设备证据仍适用；本项目定义外部验收，供应商交付设备和符合性证据。BLOCK-001～007、既有 BLOCKED/NOT_RUN 与历史 EVIDENCE_PARTIAL 保持。
- 复核起点、远端和工作区；`git diff --exit-code 5196f59 HEAD -- docs/architecture` 退出 0。仅任务文档范围，运行 `git diff --check`、暂存及锚点检查。未执行测试或 CP-01。

## CP-01 执行证据

[实际命令、环境及结果](CP-01-validation-report.md) · [原件校验索引](evidence/cp-01/SHA256SUMS)。开工核对 ls-remote、git log、git status，目标和恢复关系一致。范围、git diff --check、文档路径/锚点、凭据模式和证据哈希检查均执行。旧证据及正式登记无差异。

原始 Maven 输出和可重放补丁含行尾空白。常规暂存空白检查对这两份证据报出行尾空格；排除两份原件后检查通过，全范围以 `git -c core.whitespace=-blank-at-eol diff --cached --check` 检查其余空白规则通过。原件字节保持不变。

## CP-02 执行证据

[实际验证](CP-02-validation-report.md)及[证据索引](evidence/cp-02/SHA256SUMS)。开工 git status、ls-remote 与双父链记录核对通过。旧 V1～V5 及 CP-01 校验结果另存。检查范围、文档链接及锚点、凭据模式与受保护目录差异。原始 Maven 日志含行尾空格，常规空白检查排除该文件，再以 core.whitespace=-blank-at-eol 检查完整暂存范围，原字节保留。

## 范围纠偏核查

[报告 A、B](http-scope-impact-and-replan.md)记录实际远端、工作区与 CP-03 状态。运行 `git diff --name-only 38aced1..b7442eb`，仅发现已交付的五份黑盒治理文档；运行 `git diff --exit-code 5196f59..HEAD -- docs/architecture` 确认正式登记及约束无差异。新提交前检查路径、链接、锚点与 git diff --check。本轮未执行测试或新契约实现。

## 范围治理收尾证据

实际基线与远端查询见[交付报告](scope-closure-report.md)。Git status、ls-remote、log、merge-base、rev-list、gh pr list、diff 与 diff --check 均核查通过；历史原始 Maven 日志/补丁保留字节，分支空白检查对 evidence 原始输出使用现存行尾例外。Git grep 生产引用检索退出 1（无匹配）。[归档来源](hardware-archive-review.md)复算 8+86 项；Python 核对 251 条记录和 219 个固定对象、相对链接/锚点、15 项验收及暂存路径。凭据模式检查无命中。GitHub 固定提交回读用 gh api repos/weeleng/car_weight/contents/<path>?ref=<sha> 与本地字节逐项比对。生产构建、测试及部署 NOT_RUN。

## 治理取消批准及送审核查

以实际 GitHub 目标和任务 ref、已审核起点、工作区和原同头 PR 空列表为准。APR-GOV-004 编号先核实未占用，批准原文同步至 TASK.md。8 项归档、86 项既有证据 SHA-256 校验均通过。批准追加相对已审核 HEAD 无归档、架构、测试代码或证据差异。以 PR API 核对 [Draft PR #28](https://github.com/weeleng/car_weight/pull/28) 的状态、head/base、范围、空自动合并设置；固定提交回读追加文档。CI 以实际 head 检查记录为准，未重跑历史、实机或生产测试。
