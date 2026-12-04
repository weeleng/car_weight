# 归档验收记录

2026-12-04 Asia/Shanghai，实际起点 `db706c93bbe1555fa8872cadda3cc2da1277b883`，目标 `5196f594336c70b00c62c6ea40574593acf07f48`。执行前远端 ref 与本地一致、工作区和暂存区干净，同头 PR 无；主控已审 CP-02 是起点祖先。检查 CP-02 后续路径均为治理文档，未见 CP-03 新代码、验证产物或工作区修改。归档后仍为 PAUSED。

| 验收项 | 判定及证据 |
| --- | --- |
| 资产覆盖 | 15 类、251 条索引，其中 219 个固定版本/路径对、216 条不同路径，分类含 CAN/PCB/供应商资料缺口。 |
| 原件与摘要 | 逐项标明源类型和确认边界；引用的 Git 文件原址保留。可访问附件仅有工程指令，SRS、CAD、PCB 与供应商资料未取得。 |
| 可恢复性 | 逐条验证固定 SHA 为可达祖先，Git blob 与内容 SHA-256 均匹配；日期列为 Git 作者日期。 |
| 历史证据保护 | Git 范围检查无原史文件修改、移动或删除；原 10 组证据清单共 86 项哈希复算匹配。 |
| 归档文件哈希 | 在本目录执行 `sha256sum -c SHA256SUMS`，校验清单本身之外的归档文件。 |
| 审批与状态 | 历史候选、Proposed ADR、正式约束、治理批准和宿主/实机结论单列。 |
| 版本冲突 | MCU/ADC/供电/量程/IO/接口差异均留档，不推定最终配置。 |
| 缺失清单 | 13 组待导入；来源、日期、外部版本与哈希待取证。 |
| 研发边界 | 独立项目交付设备与通信协议，本期软件通信为终端 HTTP。 |
| 敏感信息检查 | 新增内容常见凭据模式扫描无命中；索引以固定对象及路径追溯。 |
| 研发及登记保护 | 变更仅归档与 ENG-002G-04 治理追加；正式技术登记、代码和生产配置均无新差异。 |

执行 `git status --short --branch`、`git ls-remote origin`（目标及任务 ref）、`git log`、`gh pr list --state all --head engineering/eng-002g-04-dec-001 --json number`、`git diff --name-only 38aced1..HEAD`、`git diff --exit-code 5196f59..HEAD -- docs/architecture`、`git diff --check` 及暂存检查，退出 0。采用 Python 逐记录调用 `git merge-base --is-ancestor`、`git rev-parse <snapshot>:<path>` 和 `git cat-file blob <snapshot>:<path>` 后复算 SHA-256，并核对相对链接与实际变更路径。

查找原件使用 `git ls-files`、`git log --all --name-only --format=` 的本地 Git 历史和 `find /workspace/attachments /workspace/library-files /workspace/shared/downloads -type f`。SRS 字面匹配只见无关的服务配置及 ASR 代码；未连接外部旧会话或供应商库。原证据清单包括 ENG-002G-03 evidence 根与 v1～v5、ENG-002G-03A evidence、ENG-002G-04 evidence 根与 cp-01、cp-02。仅归档核验，本轮测试 NOT_RUN。
