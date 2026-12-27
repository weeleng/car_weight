# ENG-002G-26 检查点

## CP-00 — 已完成

实施依据：ENG-002G-26 正式生效授权 `car_weight_evidence@8c3fbae3ae29c13a2915a376fa0f2e6040f1e067` / Tree `fcbb48b1840e6c08937754ef3ec36b8d3a093845`；固定设计 `car_weight_evidence@b65cffb9efa45e9c98438fd485a18ba5c0152b0b` / Tree `cb3cff66a2e483491d88671f9f8bda3fca6993bb`。

业务 Base：`952171c492a6c79ec5e2ed4b84bb2e57adfa2fe8` / Tree `ca2368f2966837e893e63a1c68ae3b2439fc0e42`。任务分支：`engineering/eng-002g-26-geofence`，创建时 HEAD 等于固定 Base。

模型核查：实际会话日志的 `session_meta` 记录 `model_provider=deepseek`，当前 `turn_context` 记录 `model=deepseek-flash`、`effort=max`；精确上游 `1214` 后缀不可独立观测。

白名单确定性结果：44 条（35A/9M）；9M mode/Blob 全部匹配，35A 在 Base 均不存在；Base 树 12,511 条，保护 Base 路径 12,502 条。完整清单保存在本轮临时核查 JSON/TSV，并在 CP-FINAL 脱敏归档。

CP-00 未触发 STOP-01～12。业务源码尚未改动。

## CP-01 — 已完成

- V0014 与附件 A 原字节一致，G26 菜单种子与附件 E 原字节一致；Runner 增加 `geofencelab` 与 V0014 校验，旧目标版本上限保持。
- Fresh MySQL 8.4.13（`eng26-fresh-3aaa184d`）通过 baseline 0、validate、migrate、validate、重复 migrate；57 张环卫表，0～14 共 15 条迁移历史。
- 非空 V0013 隔离库（升级前 `eng26-upgrade-7a287c95`，切换 `geofencelab` 后 `eng26-upgrade-37850da7`）从 55 表升至 57 表，既有 55 表结构/数据/摘要及前 14 条历史保持不变，仅新增两表；升级前合成夹具首次因 `source_provider` 不合法被 `ck_splv_position` 拒绝且事务零残留，修正夹具后复验通过。
- 四类 Runner 负向样本及两旧目标上限均真实拒绝，退出码 2；菜单种子冲突预检、执行及精确回读通过，零自动角色授权。

CP-01 未触发 STOP。
