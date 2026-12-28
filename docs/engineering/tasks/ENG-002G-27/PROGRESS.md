# ENG-002G-27 实施进度

## CP-00 — 完成

- 实际读取固定设计 Commit/Tree、六份设计文件、生效授权与长期规则；五份设计文件 SHA256SUMS 与逐文件 SHA-256 一致，授权文件 SHA-256/Git Blob 与正式指令一致。
- 业务远端 `origin/master-jdk17` 为 `79a9e79cd6da6e8c0c0ed283b99e99e764855b5d` / Tree `a33ba2a4aa2c55d2d96e152cc43c286247fe72da`；创建任务分支前远端与本地均不存在批准任务分支，工作区无用户未提交文件。
- 私有证据远端 `origin/main` 为生效授权提交 `cd435dbbf608aa6b2f55a10185a622a035ddbe81` / Tree `69706c99fdedb36e7ed965e8cd67a52cce6ac134`；原实施证据 `da0450…`、G27 设计与授权均未覆盖。
- 实际会话记录显示 provider `deepseek`、model alias `deepseek-flash`、effort `max`；精确上游 `1214` 后缀仍不可独立观测。
- 程序化核对附件 C：28 路径，21A/7M；全部 A 在 Base 不存在，7 条 M 的 mode/blob 与固定设计一致；Base 树 12,546 条、保护路径 12,539 条，保护清单已确定性生成。
- 已核查现有 JDK 17/21、Maven 3.8.7、Node 24.24.0、npm 11.21.3、Edge 125.0.2535.67、MySQL 8.4/Redis/RabbitMQ 镜像及 `~/.config/car_weight/application-local.yaml` 0600 权限；凭据未读取到输出或写入仓库。
- 依赖核查确认 GIS biz 已依赖 device-api、operation-api、base-api；operation biz 已依赖 base-api、device-api、event-api 并使用现有 SecurityFrameworkService；无需 POM/依赖调整。
- 创建唯一任务分支 `engineering/eng-002g-27-execution-spatial-review` 并保存本初始检查点。

## CP-01～CP-FINAL

CP-01、CP-02、CP-03、CP-FINAL 尚未完成；后续按附件 A～D 连续实施并回填实际结果、失败、复验及固定锚点。

状态：`IMPLEMENTATION_IN_PROGRESS`（最终完成后改为 `REVIEW_PENDING`）。
