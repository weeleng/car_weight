# <TASK-ID> 检查点 <CP-ID>

| 字段 | 值或证据 |
| --- | --- |
| Task ID / Task Status | 唯一编号 / [任务状态](../TASK_REGISTER.md) |
| Repository / Target Branch / Task Branch | owner/name / 目标 / 原任务分支 |
| Base SHA / Last Verified SHA | 任务基线 / 最近实际核实版本 |
| Previous Checkpoint SHA / Checkpoint ID | 前一个提交 / CP 编号 |
| Updated At / Authorization Reference | 时区和时间 / TASK.md 中原文和变更记录 |
| Completed Subtasks / Incomplete Subtasks | 分别列出，链接 PROGRESS.md |
| Working Tree State / Staged Changes | 实际检查结果与本批文件 |
| Untracked Files / User-Owned Changes | 列出需保留、未持久化和归属待核实内容 |
| Validation State / Evidence References | 通过、失败、跳过、未执行、待验证及 EVIDENCE.md |
| Environment Requirements | 工具、依赖、隔离和实际可用性要求 |
| Open Decisions / Blockers | 审批状态、受影响操作及解除权限 |
| Next Action / Required Revalidation | 第一个可执行步骤、所需复验和停止点 |
| Remote Persistence State | 提交时 PUSH_PENDING。推送后核实对应远端 ref 及文件可读性 |

当前文件提交由 `git log -1 --format=%H -- <CHECKPOINT.md>` 定位。使用前一检查点 SHA 或后续交付元数据关联，避免在同一提交里嵌入该提交自身 SHA。

阶段包括 LOCAL_ONLY、PUSH_PENDING、REMOTE_CONFIRMED、PUSH_FAILED。EVIDENCE_PARTIAL 可与任一阶段并存。以实际远端状态和错误为准，推送失败时保留本地 WIP 并登记哪些工作尚不可远程恢复。
