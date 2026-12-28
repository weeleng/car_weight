# ENG-002G-26 交付记录

任务：项目服务区域、电子围栏及空间核验一期。业务 Base `952171c492a6c79ec5e2ed4b84bb2e57adfa2fe8` / Tree `ca2368f2966837e893e63a1c68ae3b2439fc0e42`。

固定设计 `b65cffb9efa45e9c98438fd485a18ba5c0152b0b` / Tree `cb3cff66a2e483491d88671f9f8bda3fca6993bb`；生效授权 `8c3fbae3ae29c13a2915a376fa0f2e6040f1e067` / Tree `fcbb48b1840e6c08937754ef3ec36b8d3a093845`。

| 交付锚点 | Commit | Tree |
| --- | --- | --- |
| 固定受测 S | `552342f563adf1d71a22e4a6d1f2a9327e65b07f` | `6c0a118f19e235cad04885c01663b6c8a9d0f7e4` |
| 交付 D1 | `ff802026334eec30bf2be4e517403b12ca75fe5a` | `3828f5fda46e4cdb2f1c66426fb364324c2fefb3` |
| 原最终交付 D2 | `c97fce0f0b7db61f3c05a6767a5c5a63afa38ec0` | `07714f2b7e104344a65ec39a0941e422d2723540` |
| 私有实施证据 | `da0450bdab587e8e7d5606281a37606f89a670da` | `905978fa1b046748de4c8f922de020fefb4ac605` |
| Draft PR | [#58](https://github.com/weeleng/car_weight/pull/58)，目标 `master-jdk17`，`OPEN`、Draft、未合并 | — |

## 实现范围

- V0014 两表、精确原始字节；菜单 341250～341253 原字节；`geofencelab` Runner/Target 及隔离验证。
- 44 条业务路径（35A/9M）；未列表 Base 保护路径按固定清单核查。
- 区域主档/不可变完整版本、严格 DTO/JSON/几何/UTC/幂等摘要/版本 CAS、项目锁和锁后重新授权、只读查询与核验。
- G20/G25 公开只读投影与 Vue3 区域管理/修订/历史/核验页面；`SpatialMap.vue` 可选同 CRS 区域/点图层。

## 验证摘要

25 项模块单元测试、6 项服务器集成/权限/并发测试全部 PASS；后台真实 HTTP/数据库、Spring 直调 15 项、迁移/升级/负向 Runner、事务故障、MySQL 1142 不可变边界通过；Prettier/TypeScript 与默认/合成构建通过；真实 Edge 两构建各 15/15 PASS，零未批准外域请求尝试。

私有证据包已归档并独立回读：ZIP `1,644,959` 字节、85 条目（84 内容成员 + `members.json`），SHA-256 `eba4a5ad163b7cd1a56405e506dbf0b25f4a5fab3a20aafc36617eba05d0246d`；`SHA256SUMS` 自身 `4953e27fe475efff5e7f08bf0c21a219bb0ff3f351d8b9ad070be777670f6f1a`。当前状态为 `REVIEW_PENDING`，不自动合并或关闭任务。

全部历史限制、LIM-01～04、BLOCK-001～007、真实商业地图/客户设备/跨 CRS 转换和生产边界继续有效。

## G26-FIND-01 / G26-FIND-02 限定整改交付

本轮以原 D2 `c97fce0f0b7db61f3c05a6767a5c5a63afa38ec0` 为整改起点，保留原 S、D1、D2 与私有实施证据 `da0450bdab587e8e7d5606281a37606f89a670da`。

| 整改锚点 | Commit | Tree |
| --- | --- | --- |
| 固定整改受测 R1-S | `6c3c22b4a9858a5e1e60c4dd697eae4aca499bff` | `55a6928f773249731ccdd2b4955720bc5c257e52` |
| 整改交付 R1-D1 | `17d5c2283b53ea15d6a66f4b3b175c4dabd2e192` | `d465bb9161ef4b97685888bd488790c69d60fd72` |
| 最终整改交付 R1-D2 | 本提交；相对 R1-D1 仅回填四份交付文档 | 提交后由最终交付输出回读 |
| 追加私有证据 | `98add862c4313f7908db4d1b73b41e979248ce5e` | `165b051760fcb0f7ce073a38b413e1a9d93afec1` |
| Draft PR | [#58](https://github.com/weeleng/car_weight/pull/58)，目标 `master-jdk17`，保持 `OPEN`、Draft、未合并 | — |

整改范围保持原 44 条业务白名单（35A/9M）与 12,502 条 Base 保护路径；相对原 D2 只修改 8 条既有源码/测试路径，未改 V0001～V0014、菜单、POM、依赖锁或环境配置。实际修复最新定位双时间校验、G26 组合权限/异步上下文、CGCS2000 地图视域，并补充迁移拒绝、事务回滚和空间历史核验证据。

最终定向验证：模块 JUnit 27 项 PASS；服务器定向 5 项集成 + 1 项权限 PASS；默认 Edge 39/39、合成 Edge 40/40 PASS，外域请求尝试/外部 JS/外域业务数据均 0；RV-04 五类负向拒绝与真实触发器回滚 PASS。最终状态保持 `REVIEW_PENDING`。

追加私有证据 Parent `da0450bdab587e8e7d5606281a37606f89a670da`，仅新增 `evidence/ENG-002G-26/review-r1/` 四路径。ZIP `6,511,918` 字节、94 条目（93 内容成员 + `members.json`），SHA-256 `cc3ed4caeffeea0db761b7c6b54829fc3a4f795921e00953947da72f466959cc`；`SHA256SUMS` 自身 `6f3152131780572dc350ca5bd4658ed1b509d61942ed1fcd4c70286af956a5d6`。
