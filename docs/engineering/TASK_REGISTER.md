# 工程任务台账

本台账汇总经审查的任务定位和阶段事实。未合并任务以原分支的实际 Git 与检查点为准。其他任务无需持续修改同一全局文件。汇总更新走独立分支与人工审核。恢复前查询目标和任务远端。

| 状态 | 含义 |
| --- | --- |
| PLANNED | 已规划，尚未授权实施 |
| AUTHORIZED | 已明确授权 |
| IN_PROGRESS | 实施中 |
| VALIDATING | 验证中 |
| PAUSED | 中断，具备恢复入口 |
| BLOCKED | 受具体阻断，记录影响和解除证据 |
| REVIEW_PENDING | 已交付，等待人工审核 |
| MERGED | 已有 GitHub 或 Git 合并证据 |
| CLOSED | 已满足合并后核查和规定关闭条件 |
| CANCELLED | 经授权取消 |
| UNKNOWN | 历史状态尚未核实 |

CHECKPOINTED 属检查点事件。实施阶段、PR 状态、技术批准、生产准入与测试结论分别记录。Codex 可根据证据更新进度，批准和合并属于人工。测试缺口必须保留，PR 合并不自动进入 CLOSED。

## 治理与待授权任务

| Task ID | Parent Task | Title | Dependencies | Status | Base SHA | Task Branch | Checkpoint | Delivery SHA | PR | Approval | Evidence | Blockers | Next Task | Source |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| ENG-GOV-001 | — | 工程任务持久化与历史补录 | ENG-002G-02 | 见任务分支 | `920295206cd143cf56f55d1241119410ec606271` | `engineering/eng-gov-001-persistence` | [当前](tasks/ENG-GOV-001/CHECKPOINT.md) | 查任务分支 | 查交付记录 | 人工评审 | [证据](tasks/ENG-GOV-001/EVIDENCE.md) | 查当前检查点 | ENG-002G-03 | [完整指令](tasks/ENG-GOV-001/TASK.md) |
| ENG-002G-03 | — | 下一阶段任务，正式题名待授权 | ENG-GOV-001、ENG-002G-02 | PLANNED | — | — | — | — | — | 未授权 | [项目状态](PROJECT_STATUS.md) | 治理合并/复核、会话验证和证据门槛 | — | [任务第 21 节](tasks/ENG-GOV-001/TASK.md#21-合并后核查及后续任务门槛) |

历史记录将在历史来源核查阶段补录。
