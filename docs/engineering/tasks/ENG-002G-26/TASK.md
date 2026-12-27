# ENG-002G-26 任务授权

任务：ENG-002G-26 项目服务区域、电子围栏及空间核验一期。

正式业务仓库：`weeleng/car_weight`；目标分支：`master-jdk17`；任务分支：`engineering/eng-002g-26-geofence`。

固定 Base：`952171c492a6c79ec5e2ed4b84bb2e57adfa2fe8` / Tree `ca2368f2966837e893e63a1c68ae3b2439fc0e42`。

固定设计：`weeleng/car_weight_evidence@b65cffb9efa45e9c98438fd485a18ba5c0152b0b` / Tree `cb3cff66a2e483491d88671f9f8bda3fca6993bb`，目录 `design/ENG-002G-26/`；`SHA256SUMS` 自身 SHA-256 `4fb1dfad27204f13877c40ebe6aaff9b16397d4711cb2874402a0cf4b99f32b1`。

生效授权：`weeleng/car_weight_evidence@8c3fbae3ae29c13a2915a376fa0f2e6040f1e067` / Tree `fcbb48b1840e6c08937754ef3ec36b8d3a093845`，授权文件 `evidence/ENG-002G-26/implementation-authorization.md`，SHA-256 `34baf28a33e734c5b37c3c5edf172fc027536cffdad94c610d9942b0a46eef11`。

长期工程规则：`f0ef06380dcbffc7fa97958f10c734c1350ed495` 的 `recovery/PROJECT_RULES.md` 与 `recovery/RECOVERY_INDEX.md`。

实施范围仅为固定附件 A～E 的 44 条业务路径（35A/9M）、V0014、两张区域版本表、11 个接口、3 项权限、AC-01～26 与 STOP-01～12。所有 Base 未列路径保持保护；候选迁移、故障注入与真实数据库验证仅在独立 MySQL 8.4 隔离环境执行。

实际模型可观测字段：provider `deepseek`、model alias `deepseek-flash`、reasoning effort `max`；指定模型为 `DeepSeek-V4.1-Flash-1214 Max`，精确上游后缀不可独立观测的限制保留。

最终状态保持 `REVIEW_PENDING`。不得合并 PR、关闭任务、生产迁移/部署、解除历史限制或实现真实商业地图、跨 CRS 转换、自动围栏事件。
