# ENG-002G-24 固定收运线路、周期班次及计划批量生成

## 正式授权

项目负责人已正式批准 G24 限定集中实施。此前固定设计中的 `DESIGN_READY / IMPLEMENTATION_NOT_AUTHORIZED` 为授权前历史状态；生效授权以私有证据仓库追加的 `OWNER-IMPLEMENTATION-AUTHORIZATION.md` 为准。授权允许从 CP-00 连续推进至 CP-FINAL，最终保持 `REVIEW_PENDING`，不自行合并 PR、关闭任务、执行生产迁移/部署或解除历史阻断。

## 固定工程锚点

| 项目 | 固定值 |
| --- | --- |
| 业务仓库 | `https://github.com/weeleng/car_weight` |
| 目标分支 | `master-jdk17` |
| 任务分支 | `engineering/eng-002g-24-route-schedule` |
| 固定 Base / Tree | `a94244b56b8fa53a4f11392ce3376eeb73f9e56d` / `fecc5a0e2cd6a9fa179108e4a1b0809863852a51` |
| 生效授权提交 / Tree | `1642c7a971746124dd076206e82467960a8a1fc7` / `6e542dec232edcf9d94ff2934b239178ed35f0f9` |
| 生效授权文件 SHA-256 | `f749ba118b49d1be39d011ee0b6b096973f188e08484d18b0fb7efc20053a321` |
| 原固定设计提交 / Tree | `ee50210ff3f8ffaf16775b571065802773031540` / `f34af5b0fbe49393151121ba45ac2666b1b2a8c2` |
| 固定设计 SHA256SUMS 自身 SHA-256 | `08d0d6e87aa8ae4466712501c24420fcee8543c516341e52018f0dd02a7ec5f8` |
| 固定 V0012 DDL SHA-256 | `ab9cd7b6bc251fb7dc8e8dfb8d2522d87e9ae17c89c99cb7d181f4e8fbb430a3` |
| 固定菜单种子 SHA-256 | `f54a75f28df8cb5344cb4fe94c8e2dfdf146f5abab14b2a78cd0fe9c5d4da649` |
| 固定长期规则 | `f0ef06380dcbffc7fa97958f10c734c1350ed495`：`recovery/PROJECT_RULES.md`、`recovery/RECOVERY_INDEX.md` 及生效追加规则 |

必须读取的原固定设计材料为 `DESIGN-AND-IMPLEMENTATION-APPROVAL.md`、`ATTACHMENT-A-V0012.sql`、`ATTACHMENT-B-business-api.md`、`ATTACHMENT-C-paths.tsv`、`ATTACHMENT-D-acceptance-stop.md`、`ATTACHMENT-E-menu.sql` 和 `SHA256SUMS`，均从上述固定设计提交读取并校验。

## 实施范围

仅实施 G24 已批准设计：固定线路不可变版本、周期班次不可变版本、按日人工预览、按选中班次一次生成一份草稿计划及对应 G17 任务、稳定班次日期防重复、全部成功或全部回滚，以及原业务来源和操作历史追溯。

固定新增六张表：`sanitation_collection_route`、`sanitation_collection_route_version`、`sanitation_collection_route_point`、`sanitation_collection_schedule`、`sanitation_collection_schedule_version`、`sanitation_collection_generation`。V0012 与附件 A 原字节一致；菜单种子与附件 E 原字节一致。

复用现有 `sanitation-operation-biz`、G17 收运计划/任务/对象/日志、项目锁、车辆锁、`CollectionCommandSupport`、现有事务管理、Spring 安全、MyBatis-Plus、Flyway、RuoYi-Vue-Pro、Vue3、Element Plus 和现有请求组件。不新增业务表以外基础设施、依赖、数据源、缓存或定时任务；不修改 V0001～V0011、G17 历史表、G19/G21 事实或生产配置。

不实施自动调度/定时生成、自动发布、GIS 路径优化、车辆终端控制、新增计量/计费/统计口径、G23 后续功能或生产操作。

## 精确白名单与验收

- 业务路径 43 条（39A / 4M），私有实施证据 6 条（6A），唯一依据为 `ATTACHMENT-C-paths.tsv`。
- 4 条修改路径的 Base Blob 已逐项核对；39 条新增路径在 Base 均不存在。
- 验收条件为附件 D 的 AC-01～25，停止条件为 STOP-01～13。
- 保留全部首次实际失败、脚本/夹具问题、修复与复验；不得以未执行条件标注 PASS。
- 继承 G12～G23 已关闭成果、历史失败、历史限制、未批准技术决定及 BLOCK-001～007，不重复历史全量审核或未受影响测试。

## 模型与隔离环境

批准模型为 `DeepSeek-V4.1-Flash-1214 Max`（provider `deepseek`、model alias `deepseek-flash`、reasoning effort `max`）。实际会话的可观测字段及上游精确版本后缀不可独立观测的限制按 CP-00/CP-FINAL 记录。

候选 V0012、权限夹具、合成数据、并发、故障注入和浏览器验证仅使用专用隔离环境（`routelab`、`ENG002G24_*`、`eng002g24-isolated`、独立 MySQL 8.4.13、独立 Redis/RabbitMQ 资源）。共享开发库与生产库未写入；凭据不进入 Git、日志、证据或交付文档。

## 交付规则

完成必要验证后固定实际受测 Commit/Tree；受测后仅允许修改 `CHECKPOINT.md`、`DELIVERY.md`、`EVIDENCE.md`、`chatgpt-recovery-handoff.md` 四份交付文档。任务分支推送后创建以 `master-jdk17` 为目标的 Draft PR；私有证据仅新增固定六条 `evidence/ENG-002G-24/` 路径。最终状态保持 `REVIEW_PENDING`。
