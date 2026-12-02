# ENG-GOV-001 工程治理审计

## 盘点口径

审计开发远端 `master-jdk17` 的 `920295206cd143cf56f55d1241119410ec606271`。实际用 `git ls-files '*AGENTS.md' 'docs/**' '.github/workflows/*' 'script/**'`、`git log --oneline --all -- docs/architecture docs/engineering`、`git log --first-parent`、`git ls-remote --heads origin` 和 `git show <base>:<path>` 盘点并读取基线。原有未跟踪 `docs/engineering/repository-baseline.md` 属工作区保留资料，正式基线中无该路径。任务分支的最初环境和 PR/CI 查证见[启动证据](tasks/ENG-GOV-001/EVIDENCE.md)。

| 审计项 | 基线已具备及来源 | 缺口与治理处理 |
| --- | --- | --- |
| 架构与工具链 | RuoYi 模块化单体，独立 Gateway，C-01～06，JDK 21 和 Java release 区分。[架构](../architecture/README.md) · [技术](../architecture/standards/technology-baseline.md) | 项目恢复入口引用既有规则 |
| 决策和风险 | ADR/ACR 索引与核对，开放 DEC，生产门槛和实施差距。[ADR](../architecture/adr/README.md) · [ACR](../architecture/acr/README.md) · [门槛](../architecture/reviews/production-gate-approval-matrix.md) | 原文与批准证据缺口按现有索引登记 |
| 编号与阶段关系 | 仓库专项报告、PR #1～23、提交和既有实施入口。[实施入口](../architecture/reviews/implementation-entry-gates.md) | 项目级任务台账和归并方式缺失 |
| 分支与人工审批 | AGENTS 与工作流要求独立任务分支、Draft PR 和人工合并。[AGENTS](../../AGENTS.md) · [工作流](codex-workflow.md) | 增加 CP、远端核实、合并后核查和关闭条件 |
| 授权范围、任务原文 | 任务报告包含参考基线与范围，当前已开放附件可做原文证据。[G-02](ENG-002G-vwcp-validation-report.md) | 历史无统一原文归档。新任务按原文与变更记录保存 |
| 进度、检查点、恢复 | Git 提交及最终报告可回溯阶段 | 基线无统一任务目录、状态定义、远程复核和跨会话流程 |
| 行为证据与复现 | 验证矩阵和各专题脚本、可复现指令。[验证矩阵](validation-matrix.md) · [F 交接](ENG-002F-key-event-handoff-validation-report.md) | 大量原始结果在临时目录，缺少分级、可访问性及校验记录 |
| CI 和合并后核查 | `.github/workflows/maven.yml` 默认构建跳过测试；PR、Git、CI 网页可关联 | CI 成功、实际专项通过、技术审批、生产准入分别记录 |
| 历史完整性 | 当前上下文和可读附件、23 个第一父链合并、仓库文档 | 部分原指令、批准签署和原始证据仍待恢复。避免重做已交付任务 |

AGENTS 为唯一跟踪的适用规则文件。基线中未发现等价的正式任务持久化目录或项目级任务台账。架构 README、六项标准、ADR/ACR 索引、全局一致性审核、开放决策登记和生产门槛保留各自职责。Validation Matrix 的初始 ENG-001A 历史状态与后续报告并存，适用时间不同。网关整改有候选验证和后续合并证据，生产开放状态仍引用正式阻断登记。G-02 当时 API 返回 Forbidden，与后来人工合并 PR #23 相容。

历史来源核查覆盖 GitHub PR、PR 评论或时间线可读范围、公开 Issue 入口、Git 历史、仓库专项报告与当前附件和临时日志。可用原始任务范围限于本轮有访问权的材料。旧 ChatGPT 完整历程、无出处的历史口头批准及历史原始日志的长期留存尚无可核实证据。具体缺项、差异和来源等级在历史补录阶段登记。

对 G-03 的主要影响为保持 G-02 候选和实际生产契约的边界。下一任务需要任务授权、可读取的 G-02 结论/负例、审批证据及治理恢复门槛。项目入口、台账、任务文件、恢复规范复用已有工程工作流和验证矩阵。
