# ENG-002G-26 交付记录

任务：项目服务区域、电子围栏及空间核验一期。业务 Base `952171c492a6c79ec5e2ed4b84bb2e57adfa2fe8` / Tree `ca2368f2966837e893e63a1c68ae3b2439fc0e42`。

固定设计 `b65cffb9efa45e9c98438fd485a18ba5c0152b0b` / Tree `cb3cff66a2e483491d88671f9f8bda3fca6993bb`；生效授权 `8c3fbae3ae29c13a2915a376fa0f2e6040f1e067` / Tree `fcbb48b1840e6c08937754ef3ec36b8d3a093845`。

| 交付锚点 | Commit | Tree |
| --- | --- | --- |
| 固定受测 S | `552342f563adf1d71a22e4a6d1f2a9327e65b07f` | `6c0a118f19e235cad04885c01663b6c8a9d0f7e4` |
| 交付 D1 | 本提交（仅四份交付文档） | 待最终回读 |
| 最终 D2 / Draft PR / 私有证据 | 由 D2 与最终交付输出固定 | — |

## 实现范围

- V0014 两表、精确原始字节；菜单 341250～341253 原字节；`geofencelab` Runner/Target 及隔离验证。
- 44 条业务路径（35A/9M）；未列表 Base 保护路径按固定清单核查。
- 区域主档/不可变完整版本、严格 DTO/JSON/几何/UTC/幂等摘要/版本 CAS、项目锁和锁后重新授权、只读查询与核验。
- G20/G25 公开只读投影与 Vue3 区域管理/修订/历史/核验页面；`SpatialMap.vue` 可选同 CRS 区域/点图层。

## 验证摘要

25 项模块单元测试、6 项服务器集成/权限/并发测试全部 PASS；后台真实 HTTP/数据库、Spring 直调 15 项、迁移/升级/负向 Runner、事务故障、MySQL 1142 不可变边界通过；Prettier/TypeScript 与默认/合成构建通过；真实 Edge 两构建各 15/15 PASS，零未批准外域请求尝试。

D1 后才归档私有证据并创建 Draft PR；最终 D2 只更新四份交付文档以回填实际证据、PR 和 D1 锚点，不使用自引用未来 SHA。当前状态等待工程主控独立审核，最终保持 `REVIEW_PENDING`。

全部历史限制、LIM-01～04、BLOCK-001～007、真实商业地图/客户设备/跨 CRS 转换和生产边界继续有效。
