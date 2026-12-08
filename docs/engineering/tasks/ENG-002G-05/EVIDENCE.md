# CP-000 实际核查

| 核查 | 实际结果 |
| --- | --- |
| git status --short --branch、git ls-remote、gh pr list、git grep 台账 | 工作区干净，目标与批准 SHA 一致；G05 编号、远端分支及同名 PR 缺失。台账搜索无匹配（grep 退出 1）。 |
| gh api repos/weeleng/car_weight/pulls/28、git show -s --format='%H %P %T'、git diff --exit-code HEAD^2 HEAD | PR merged=true，目标即 Merge Commit，同审核任务树，82 路径。 |
| gh api repos/weeleng/car_weight/actions/runs/47309434050 | 同 SHA，run 14 success。读取固定工作流含 -Dmaven.test.skip=true，历史合并后日志核查仅有跳测构建。 |
| git ls-tree -r --name-only、rg 入口类、核对 POM/迁移及现有报告 | [软件现状](system-inventory.md)。对原生客户端与正式环卫源码的搜索未发现对应入口，结论限当前固定仓库。 |
| git diff --check、暂存路径/链接/凭据模式 | 仅任务及必要治理索引，原批准、候选证据、代码和正式技术登记无新增差异。 |
| GitHub 固定回读 | 推送后用 git ls-remote 及 gh api repos/weeleng/car_weight/contents/<path>?ref=<sha>，逐项比对。 |

本轮未执行 Maven、JUnit、HTTP 功能、设备或生产测试（NOT_RUN）。正式结论和生产门槛保持既有状态。

## CP-01

起点为已通过审核的 `d5934f1ac6a1d042f58bcb6229e29b97631d3475`。候选契约与验证文件随 CP-01 提交。[验证报告](CP-01-validation-report.md) · [原始日志](evidence/cp-01/validation.log) · [SHA-256](evidence/cp-01/SHA256SUMS)。独立 Python 验证 8 次通过，清单 15/15。历史证据及正式登记由路径白名单和最终差异核查保护。新验证仅为合成样例与候选规则。

## CP-02

候选契约与独立验证以 CP-01 固定树为起点。授权前检查 CP-01 历史清单 15/15；CP-02 本地清单 13/13，10 项 Python unittest PASS。未执行真实 HTTP、真实密码学、平台集成、数据库、分布式和终端/设备验收。[范围和命令](CP-02-validation-report.md) · [原始证据](evidence/cp-02/validation.log) · [校验清单](evidence/cp-02/SHA256SUMS)

## CP-03

CP-01 与 CP-02 原件 15/15、13/13 匹配。CP-03 新证据为 7 项候选方法 PASS，含 7 组实际线程竞争。真实 MySQL、跨实例、认证及 T1/Outbox NOT_RUN。[报告](CP-03-validation-report.md) · [SHA-256](evidence/cp-03/SHA256SUMS)

## CP-04

开工及提交前复算 CP-01/02/03 清单 15/13/9 项。CP-04 为独立 MySQL 8.4.13、RabbitMQ 4.2.9、SQLite 3.53.1 与结构验证，最终 17 个测试方法通过；真实 COMMIT 确认丢失、Broker 完整故障恢复、平台集成及设备收讫均未实证。[执行报告](CP-04-validation-report.md) · [清单](evidence/cp-04/SHA256SUMS)

## CP-05

CP-01～04 开工及提交前复算 15/13/9/34，均匹配。CP-05 证据分层，终稿 4 个 unittest 方法通过，两个独立脚本退出 0，历史验收保持原级。[SHA-256](evidence/cp-05/SHA256SUMS) · [日志与证据范围](CP-05-validation-report.md)

## CP-FINAL

CP-05 受限工程交付由负责人接受，CP-FINAL 内容已归档。内容提交时 PAUSED，实际远端与 Draft 核实后追加交接。[最终交付](DELIVERY.md#cp-final-最终交付) · [证据](CP-FINAL-evidence-audit.md)

### CP-FINAL 远端交接

**REVIEW_PENDING**。36 项工程验收 PASS。[实际回读与 Draft PR](CP-FINAL-remote-delivery.md) · [独立恢复](chatgpt-recovery-handoff.md)。

## CP-FINAL-A

**REVIEW_PENDING**。FINAL-REVIEW-R01 已补充双会话模板及任务级预警，等待主控复核。起点和父提交为 `e017b546f852d096a7ad3cb9bbab2e74921a9d1e`，当前恢复取实际 PR #29 HEAD。[补充验收](CP-FINAL-A-acceptance.md) · [主控审核](CP-FINAL-A-controller-review.md) · [独立入口](chatgpt-recovery-handoff.md) · [证据](evidence/cp-final-a/execution.md)

## ENG-002G-05A 关闭追加记录

负责人批准 CLOSED 与 FINAL-REVIEW-R01 文档关闭。真实双会话恢复 NOT_RUN。关闭记录待治理 PR 合入。[关闭](closure-review.md) · [批准](../../approvals/APR-GOV-005.md) · [交接](../ENG-002G-05A/CHECKPOINT.md)
