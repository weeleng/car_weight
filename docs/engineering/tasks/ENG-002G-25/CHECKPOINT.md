# ENG-002G-25 检查点

## CP-00 固定基线、授权及直接依赖（PASS）

核查日期：2026-12-27（Asia/Shanghai）。

| 项目 | 实际结果 |
| --- | --- |
| 当前实际模型 | 当前会话 `session_meta.model_provider=deepseek`，最新 `turn_context.model=deepseek-flash`、`effort=max`；上游精确 `V4.1-Flash-1214` 后缀不可本机独立观测，未触发 STOP-01。 |
| 业务基线 | 远端 `master-jdk17` = `1c48ac2b82edc9661dcec541a21ceaea6f94b59e`，Tree `9f52a07a0b96e811cb725ca65b936cfd32ddd4e0`；工作区在此前干净。 |
| 任务分支 | 由固定 Base 创建 `engineering/eng-002g-25-spatial-map`；远端分支和旧 PR 均不存在。 |
| 生效授权 | `car_weight_evidence@b446eb499292407e4848bff9377cc2661330bbf9` / Tree `a894e922c759e09bf4e540f7f2b92541aa759a30`；授权文件 SHA-256 `8b70dd0558f0431204d8a1899c3722403439a9974f7cecd09c2eaacf0575b9fb`。 |
| 固定设计 | `car_weight_evidence@4d0e3ea653973e22bd5b9885cde0fe8097e06ea2` / Tree `ac596a153dafba4497d4df5c7d8ac2d1dc873932`；六内容文件摘要全部匹配 `SHA256SUMS`，其自身 SHA-256 为 `08d7ea335e98371e845eff69ec6bf1291cead91bd4e7371388f82b243daba411`。 |
| 精确白名单 | 附件 C 业务 40 条（29A / 11M）、私有证据 6A；29 条 A 在 Base 均不存在，11 条 M 的 path/mode/Base Blob 全部匹配。 |
| 迁移/菜单 | 附件 A V0013 SHA-256 `5f204003e914122b506a2d64bd66badd2f7c54f0b12848f4caec3efc8d191432`；附件 E 菜单 `a63136e03ef97ca7c105eb160743012ccf6ce0acff335875041795684c96b19b`。 |
| 工具链 | OpenJDK `17.0.21.1`、Maven `3.8.7`、Node `v24.24.0`、pnpm `10.33.2`；本地有 `mysql:8.4`、`redis:7.4-alpine`、RabbitMQ 镜像。 |
| 前端依赖 | npm registry 实查 `ol@10.6.1`，许可证 BSD-2-Clause，integrity `sha512-xp174YOwPeLj7c7/8TCIEHQ4d41tgTDDhdv6SqNdySsql5/MaFJEJkjlsYcvOPt7xA6vrum/QG4UdJ0iCGT1cg==`；直接依赖 `pbf@4.0.1`、`rbush`、`earcut`、`geotiff`、`@types/rbush`。尚未写入锁文件。 |
| 隔离边界 | 共享开发库与生产库未写入；SPATIAL 验证将使用独立 MySQL 8.4、`spatiallab`/`ENG002G25_*`/`eng002g25-isolated` 与受控合成数据。 |

CP-00 未触发 STOP-01～13，直接进入 CP-01。
