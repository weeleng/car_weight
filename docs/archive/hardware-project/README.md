# 硬件项目历史资料归档

**历史归档，独立硬件项目待立项。本期软件项目通信范围为终端到平台的 HTTP 应用层。** 此目录保存历史资产索引及交接材料，正式设计及需求仍以原始来源和后续独立批准为准。

| 入口 | 内容 |
| --- | --- |
| [硬件项目交接](HARDWARE_PROJECT_HANDOFF.md) | 背景、历史候选、未验收项及恢复顺序 |
| [资产来源索引](SOURCE_INDEX.md) | 分类、来源等级、确认依据、依赖及可恢复定位 |
| [逐文件索引](source-files.tsv) | 固定提交、文件路径、Git blob、SHA-256、源版本日期 |
| [历史决定及冲突](DECISION_REGISTER.md) | 设计版本与差异，既有审批状态 |
| [待导入与待决](OPEN_ISSUES.md) | 仓库外资料清单及需要核实的证据 |
| [软件接口边界](SOFTWARE_INTERFACE_BOUNDARY.md) | 设备黑盒及 HTTP 责任 |
| [归档校验](SHA256SUMS) | 归档文件字节校验 |

在本目录运行 `sha256sum -c SHA256SUMS`。从仓库读取历史原件用 `git cat-file blob <snapshot_sha>:<source_path>`，按索引对照 `git rev-parse <snapshot_sha>:<source_path>` 和 `sha256sum`。同一文件可以因跨类索引出现多次，或因不同确认时点列多个版本。适用授权见[任务记录](../../engineering/tasks/ENG-002G-04/TASK.md)。
