# ENG-002G-27 任务授权

任务：车辆作业空间执行复核一期（历史轨迹连续核验与围栏进出候选区间）。

业务仓库：`weeleng/car_weight`；正式目标分支：`master-jdk17`；唯一任务分支：`engineering/eng-002g-27-execution-spatial-review`。

固定 Base：`79a9e79cd6da6e8c0c0ed283b99e99e764855b5d` / Tree `a33ba2a4aa2c55d2d96e152cc43c286247fe72da`。

固定设计：`weeleng/car_weight_evidence@5a7ad9be848b7450ae3a8af996d760df7d1bf60b` / Tree `ecdc14ea9a82048b2f3dea7302cd4271a8167142`，目录 `design/ENG-002G-27/`；六份文件及 `SHA256SUMS` 已按固定提交实际回读。`SHA256SUMS` 自身 SHA-256 `bcc15c4d2e4142e47f6e6e161daa5a61f3f5c40019007768973862794c4d0115`。

正式生效授权：`weeleng/car_weight_evidence@cd435dbbf608aa6b2f55a10185a622a035ddbe81` / Tree `69706c99fdedb36e7ed965e8cd67a52cce6ac134`，父提交 `5a7ad9be848b7450ae3a8af996d760df7d1bf60b`；授权文件 `evidence/ENG-002G-27/implementation-authorization.md`，SHA-256 `46c9ea75ede4f16f22b221a3aa095261789293be6c329aeba2b0837757faef9b`，Git Blob `0b0c1418b80d230e816f74e2fe4bb0c683939ee5`。

固定长期规则：`weeleng/car_weight_evidence@f0ef06380dcbffc7fa97958f10c734c1350ed495` 的 `recovery/PROJECT_RULES.md` 与 `recovery/RECOVERY_INDEX.md`；继续执行 GOV-REC-01/02、REC-OPT-01～08、EFF-01～08 及实际风险验证规则。

实施白名单严格为 28 条业务路径（21A/7M），所有 mode 为 `100644`；固定 Base 树 12,546 条，受保护 Base 路径 12,539 条。零新增表、字段、索引、DDL、候选迁移、菜单、权限、Maven 模块或依赖；禁止修改 Runner、Target、V0001～V0014、POM、锁文件和共享配置。

实际模型可观测字段：provider `deepseek`、alias `deepseek-flash`、reasoning effort `max`，指定模型为 `DeepSeek-V4.1-Flash-1214 Max`；上游精确 `1214` 后缀不可独立观测的限制保留。

功能仅限人工触发、同步只读执行复核，输出 `ENTER_CANDIDATE` / `EXIT_CANDIDATE` 名义候选区间；不产生正式事件、精确穿越时刻、实际到场/停留、违规、任务推进或业务事实写入。采用附件 A～D 的 AC-01～24 与 STOP-01～12。

最终状态保持 `REVIEW_PENDING`；不得合并 PR、关闭任务、解除历史限制或执行生产操作。
