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

## CP-01 V0013、Runner 与隔离迁移（PASS）

- V0013 `db/migration/sanitation/V0013__sanitation_spatial_location.sql` 已按固定设计提交原字节写入，SHA-256 `5f204003e914122b506a2d64bd66badd2f7c54f0b12848f4caec3efc8d191432`；菜单种子按附件 E 原字节写入，SHA-256 `a63136e03ef97ca7c105eb160743012ccf6ce0acff335875041795684c96b19b`。
- `Target` 新增 `spatiallab`，使用 `ENG002G25_*` 与 `eng002g25-isolated`，版本上限 13；`Runner` 新增 V0013 序列、结构核验、历史版本 13 支持及两表 `source_provider`、`request_id`、`request_sha256` ASCII 二进制校验，旧目标上限与守卫保持。
- 全新 MySQL 8.4.13 隔离库：显式 baseline 0、validate、migrate、validate、重复 migrate；最终 55 张环卫表、14 条历史（baseline 与 V0001～V0013），重复 migrate `applied=0`。
- V0012 非空升级隔离库：升级前 53 张环卫表、13 条历史、19 张非空合成事实表；升级后仅新增两表，原 53 表逐表行数、内容摘要与结构摘要全部一致，历史 0～12 保持不变，新增 V0013 历史；切换 `routelab` 回读时明确拒绝 V0013（退出码 2）。
- 两表完成 59 项真实负向 INSERT：FK、版本/请求唯一、identity、text、position、MAP_PICK 限制及撤销限制均命中目标约束名与 MySQL 错误码，失败后零残留；两表均完成正向登记、撤销及合法 MAP_PICK 插入。运行用户 `lab_web_run` 仅具备新表 SELECT/INSERT，实际 UPDATE/DELETE 被数据库拒绝且行数不变。
- 隔离菜单：在独立验证库按既有批准顺序注入 G14～G24 历史菜单以建立固定父 `341000`，再执行附件 E；三行精确匹配、父 `341000` 存在、无自动角色授权。
- 首次失败与复验：首次 `spatiallab` migrate 在 catalog-after-migrate 被拒绝，原因是 MySQL 将 `NOT (longitude=0 AND latitude=0)` 规范化为等价 `longitude<>0 OR latitude<>0`；仅在两个 G25 position CHECK 增加精确等价规范化后，同一隔离库 validate 与幂等 migrate 通过。约束/菜单临时脚本的 Python 参数、bit 输出与语法问题均保留失败日志并依次复验，未修改业务验收口径或 V0013。
- CP-01 未触发 STOP-02、STOP-03 或 STOP-11，直接进入 CP-02。
