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

- 固定受测 S：`552342f563adf1d71a22e4a6d1f2a9327e65b07f` / Tree `6c0a118f19e235cad04885c01663b6c8a9d0f7e4`（父 `6e0a328b5b5ffeb2aaf8cd15e4bee3dad1ae8c9b`）；相对 Base 恰好 44 条白名单路径，业务与测试内容已冻结。
- 交付 D1：`ff802026334eec30bf2be4e517403b12ca75fe5a` / Tree `3828f5fda46e4cdb2f1c66426fb364324c2fefb3`；仅修改四份交付文档，未改业务、测试、迁移、POM 或前端源码。
- 原最终交付 D2：`c97fce0f0b7db61f3c05a6767a5c5a63afa38ec0` / Tree `07714f2b7e104344a65ec39a0941e422d2723540`；业务内容继续等于原固定受测 S。
- 私有证据：`weeleng/car_weight_evidence@da0450bdab587e8e7d5606281a37606f89a670da` / Tree `905978fa1b046748de4c8f922de020fefb4ac605`，Parent `8c3fbae3ae29c13a2915a376fa0f2e6040f1e067`；仅新增 `evidence/ENG-002G-26/` 四路径，已提交后独立回读。
- Draft PR：#58，`https://github.com/weeleng/car_weight/pull/58`；目标 `master-jdk17`，D1 时 `OPEN`、Draft、未合并、44 条变更路径；D2 推送后保持 Draft/未合并并将 Head 更新为 D2。

CP-00～CP-FINAL 未触发原批准 STOP-01～12。当前将争议点、失败与复验作为问题修复记录保留；历史限制、LIM-01～04 与 BLOCK-001～007 保持有效。

## G26-FIND-01 / G26-FIND-02 限定整改 — R1

- 起点：原最终交付 D2 `c97fce0f0b7db61f3c05a6767a5c5a63afa38ec0` / Tree `07714f2b7e104344a65ec39a0941e422d2723540`；原 S/D1/D2 与私有证据 `da0450bdab587e8e7d5606281a37606f89a670da` 完整保留。
- R1-S：`6c3c22b4a9858a5e1e60c4dd697eae4aca499bff` / Tree `55a6928f773249731ccdd2b4955720bc5c257e52`，父为原 D2 `c97fce0f0b7db61f3c05a6767a5c5a63afa38ec0`；固定整改后的 8 条源码/测试修改及六份任务文档。相对原 D2 不改迁移、菜单、POM、依赖锁、运行配置或白名单外路径。
- R1-D1：`17d5c2283b53ea15d6a66f4b3b175c4dabd2e192` / Tree `d465bb9161ef4b97685888bd488790c69d60fd72`；相对 R1-S 仅修改四份交付文档。
- R1-D2：本提交；相对 R1-D1 仅回填追加私有证据、ZIP/SHA 与最终恢复入口四份交付文档。
- 追加私有证据：`weeleng/car_weight_evidence@98add862c4313f7908db4d1b73b41e979248ce5e` / Tree `165b051760fcb0f7ce073a38b413e1a9d93afec1`，Parent 为原实施证据 `da0450bdab587e8e7d5606281a37606f89a670da`；仅新增 `evidence/ENG-002G-26/review-r1/` 四路径。ZIP `6,511,918` 字节、94 条目，SHA-256 `cc3ed4caeffeea0db761b7c6b54829fc3a4f795921e00953947da72f466959cc`；外层摘要见 `EVIDENCE.md` 与恢复入口。
- 整改结果：RV-01～05 的实际业务/迁移/事务/空间/浏览器断言均 PASS；RV-06 交付与私有归档在 R1-D1/R1-D2 完成。
- 首次失败均保留：RV-01 单元 V1 过期对照断言错误、UTC JDBC 夹具偏移、跨项目夹具继承旧成员、浏览器导航/测试控制端/未来时间/文本断言问题；合成浏览器还实际发现并修复 CGCS2000 默认视域遮挡同 CRS 图层；RV-04 验证脚本首次误用不存在列与二进制 dump UTF-8 解码问题。没有以降低验收标准替代复验。
- 停止条件：本轮未触发 STOP-01～12；历史 LIM-01～04、BLOCK-001～007 与未批准技术决定继续有效。最终状态保持 `REVIEW_PENDING`。
