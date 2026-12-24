# ENG-002G-21 检查点

## CP-00 实施准备（PASS）

核查日期：2026-12-24（Asia/Shanghai）。任务分支 `engineering/eng-002g-21-analysis` 已从固定 Base 创建。

| 项目 | 实际结果 |
| --- | --- |
| 业务远端目标 | `origin/master-jdk17` = `49718e6d54d84f81063923cfb7afef22b028f948` |
| 固定 Base Tree | `bebdb532fdaa1a20f0111f59bbf21b23b4953d3d`（实际一致） |
| 任务远端分支 | 启动时 `refs/heads/engineering/eng-002g-21-analysis` 不存在 |
| 固定设计归档 | Commit `d9bb060fa8eac0637deb722fac061f5e4078f2c8`；Tree `5083a1de0a7bc654efebfb94151b0a005417f5b1`（实际一致） |
| 固定材料摘要 | `SHA256SUMS` 四项全部 OK |
| 白名单 | 34 条：业务 28（26A / 2M）、私有证据 6（6A）；两个 M 路径的 Base Blob 和 mode 均一致，26 个 A 路径在 Base 不存在 |
| 菜单 | 候选 ID `341200/341201/341202` 在 Base 全部 SQL/seed 无命中；父菜单 `341000` 已由 G14 seed 定义 |
| 权限 | 既有权限拼写核实：`sanitation:weighing:query`、`sanitation:statistics:export`、`sanitation:collection:query`、`sanitation:delivery:query`、`sanitation:weighing-review:query`、`sanitation:delivery:export`、`sanitation:billing:query`、`sanitation:billing:export`；`sanitation:analysis:query/export` 尚未存在 |
| 模块与依赖 | `sanitation-analysis-biz` 已在 Reactor，尚未被 `yudao-server` 装配；计划仅增加 operation-api、billing-api、base-api 与现有 RuoYi web/security/tenant/excel/test 依赖，无新数据源/循环/DDL |
| 既有业务入口 | 称重 `/sanitation-archives/weighing`；任务 `/sanitation-archives/collection-task`；交付 `/sanitation-archives/delivery-ledger`；账单 `/sanitation-archives/billing-ledger`。既有页面未读取本页项目/月份参数，前端将明确提示跳转后重新筛选 |
| 保护迁移 | V0001～V0009 原 SHA-256 已记录；本轮不修改任何历史迁移 |
| 模型运行配置 | 运行时记录：`model=deepseek-flash`、`model_provider=deepseek`、`reasoning_effort=max`；配置目录声明 `DeepSeek-Flash` 且支持 `max`。本次正式指令指定的 V4.1-Flash-1214 对应 Codex 的 `deepseek-flash` 别名；本记录不含凭据。 |
| 工具链 | 运行时 JDK 17.0.21.1；编译环境同时可用 JDK 21；Maven 3.8.7；Node v24.24.0；pnpm 10.33.2 |
| 隔离环境 | 本机可用独立 `mysql:8.4`、`redis:7.4-alpine`、`rabbitmq` 镜像；CP-03 仅在隔离容器/测试库写入，不写共享开发库或生产库 |

CP-00 未触发 STOP-01～10。固定设计 §6/§7 文本中的模型名称为 DeepSeek-V4-Pro，而本次负责人正式集中实施指令明确指定 DeepSeek-V4.1-Flash-1214 Max；按最新正式授权执行并结合本地实际生效的 `deepseek-flash` + `max` 配置记录，不记录任何密钥。

下一步：进入 CP-01，按附件 A 实现领域只读聚合 API、统计窗口与权限预检。
