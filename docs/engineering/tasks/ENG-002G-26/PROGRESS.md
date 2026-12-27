# ENG-002G-26 实施进度

## CP-00 — 完成

- 已实际读取固定设计、附件 A～E、`SHA256SUMS`、正式生效授权及长期规则。设计目录七个文件摘要与 `SHA256SUMS` 一致；`SHA256SUMS` 自身为 `4fb1dfad27204f13877c40ebe6aaff9b16397d4711cb2874402a0cf4b99f32b1`；生效授权 SHA-256 为 `34baf28a33e734c5b37c3c5edf172fc027536cffdad94c610d9942b0a46eef11`。
- 业务远端 `master-jdk17` 为 `952171c492a6c79ec5e2ed4b84bb2e57adfa2fe8`，Tree 为 `ca2368f2966837e893e63a1c68ae3b2439fc0e42`；已创建唯一任务分支 `engineering/eng-002g-26-geofence`。
- 确定性核查 44 条白名单：35 条新增路径在 Base 不存在，9 条修改路径均为 mode `100644` 且 Base Blob 与附件 C 一致；Base 共 12,511 条路径，其中 12,502 条保护路径已生成确定性清单。
- 实际会话日志显示 provider `deepseek`、alias `deepseek-flash`、effort `max`；上游精确 `1214` 版本后缀不可独立观测，保留限制。
- 运行条件：OpenJDK 17.0.21.1 与 OpenJDK 21 均可用于构建，Maven 3.8.7，Node 24.24.0，npm 11.21.3；Docker 仅发现已停止的 G25 隔离容器，未启动或修改其他任务服务。
- 工作区无未提交基线改动；CP-00 无 STOP。

## 后续

CP-01：V0014、Runner/Target、菜单种子与 fresh/upgrade 隔离迁移。
