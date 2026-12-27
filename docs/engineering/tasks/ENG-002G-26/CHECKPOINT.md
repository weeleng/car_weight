# ENG-002G-26 检查点

## CP-00 — 完成

实施依据：生效授权 `car_weight_evidence@8c3fbae3ae29c13a2915a376fa0f2e6040f1e067` / Tree `fcbb48b1840e6c08937754ef3ec36b8d3a093845`；固定设计 `b65cffb9efa45e9c98438fd485a18ba5c0152b0b` / Tree `cb3cff66a2e483491d88671f9f8bda3fca6993bb`。

Base `952171c492a6c79ec5e2ed4b84bb2e57adfa2fe8` / Tree `ca2368f2966837e893e63a1c68ae3b2439fc0e42`；任务分支 `engineering/eng-002g-26-geofence`。白名单 44 条（35A/9M），保护路径 12,502 条；模型实际日志为 provider `deepseek`、alias `deepseek-flash`、effort `max`，精确上游后缀不可观测。

## CP-01 — 完成

V0014、附件 E 菜单种子原字节匹配；`geofencelab` 及 Runner/Target 最小扩展完成。Fresh MySQL 8.4.13 迁移与 V0013 非空升级均通过；旧目标拒绝 V0014；Runner 负向四类输入退出 2。首次 V0013 夹具 `ck_splv_position` 失败保留，修正合法夹具后 PASS；菜单冲突预检与四行回读通过。

## CP-02/03 — 完成

区域/版本 Mapper、严格几何与规则、权限、项目锁/锁后重授权、幂等和事务；G20/G25 公开只读投影及空间核验。31 项定向 JUnit（25 单元 + 6 服务器）全部 PASS；真实隔离 HTTP/数据库、Spring 直调 15 项、项目锁等待降权/恢复授权、失败注入回滚和受限 DB 账号 1142 均 PASS。

## CP-04 — 完成

Vue3 区域管理/修订/历史/核验页面和可选同 CRS 地图图层。Prettier/TypeScript 检查通过；默认与合成 WMTS 两种正式构建通过；真实 Edge 两构建各 15/15 PASS，外域请求尝试 0，合成 WMTS 13 次请求仅到 `localhost:48081`。

## CP-FINAL — 固定与交付

本提交固定业务源码、测试、迁移、V0014、菜单和任务文档；受测后只允许更新 CHECKPOINT、EVIDENCE、DELIVERY、chatgpt-recovery-handoff 四份文档。实际 S/D1/D2、私有证据和 PR 锚点由 D1/D2 回填，不伪造未来提交。

CP-00～CP-FINAL 未触发 STOP-01～13。当前将争议点、失败与复验作为问题修复记录保留；历史限制、LIM-01～04 与 BLOCK-001～007 保持有效。
