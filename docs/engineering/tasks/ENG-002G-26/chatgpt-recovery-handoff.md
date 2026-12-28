# ENG-002G-26 ChatGPT 恢复入口

接收方：ChatGPT 工程主控会话。

当前状态：`REVIEW_PENDING`（原固定交付保持；G26-FIND-01 / G26-FIND-02 的 R1 整改源码、验证、追加私有证据与最终交付均已固定，等待 ChatGPT 限定独立复审）。

## 固定锚点

- 业务仓库 `weeleng/car_weight`，目标 `master-jdk17`，任务分支 `engineering/eng-002g-26-geofence`。
- Base `952171c492a6c79ec5e2ed4b84bb2e57adfa2fe8` / Tree `ca2368f2966837e893e63a1c68ae3b2439fc0e42`。
- 固定设计 `weeleng/car_weight_evidence@b65cffb9efa45e9c98438fd485a18ba5c0152b0b` / Tree `cb3cff66a2e483491d88671f9f8bda3fca6993bb`。
- 生效授权 `weeleng/car_weight_evidence@8c3fbae3ae29c13a2915a376fa0f2e6040f1e067` / Tree `fcbb48b1840e6c08937754ef3ec36b8d3a093845`。
- 白名单 44 条（35A/9M），Base 保护路径 12,502 条。
- 固定受测 S `552342f563adf1d71a22e4a6d1f2a9327e65b07f` / Tree `6c0a118f19e235cad04885c01663b6c8a9d0f7e4`。
- 原交付 D1 `ff802026334eec30bf2be4e517403b12ca75fe5a` / Tree `3828f5fda46e4cdb2f1c66426fb364324c2fefb3`；原交付 D2 `c97fce0f0b7db61f3c05a6767a5c5a63afa38ec0` / Tree `07714f2b7e104344a65ec39a0941e422d2723540`。
- 私有实施证据 `da0450bdab587e8e7d5606281a37606f89a670da` / Tree `905978fa1b046748de4c8f922de020fefb4ac605`；Draft PR [#58](https://github.com/weeleng/car_weight/pull/58)。

## 已验证结果

- V0014/菜单原字节与迁移 fresh/V0013 升级验证 PASS。
- 25 项模块单元测试、6 项服务器测试 PASS；真实 HTTP、Spring 直调 15 项、项目锁等待降权/恢复授权、事务回滚与 MySQL 1142 边界 PASS。
- 默认/合成 WMTS Vue3 正式构建 PASS；真实 Edge 两构建各 15/15 PASS，外域请求尝试 0，合成 WMTS 仅向 `localhost:48081` 请求。
- 修复并复验的行为：`GeofenceVerify.vue` 区域切换后未等历史加载即沿用 v1 的竞态；修复为立即绑定列表 latest version 并丢弃迟到异步响应。

## 恢复提示词

```text
请对 ENG-002G-26 项目服务区域、电子围栏及空间核验一期执行 ChatGPT 工程主控限定独立审核。固定 Base 952171c492a6c79ec5e2ed4b84bb2e57adfa2fe8 / Tree ca2368f2966837e893e63a1c68ae3b2439fc0e42；固定设计 b65cffb9efa45e9c98438fd485a18ba5c0152b0b / Tree cb3cff66a2e483491d88671f9f8bda3fca6993bb；生效授权 8c3fbae3ae29c13a2915a376fa0f2e6040f1e067 / Tree fcbb48b1840e6c08937754ef3ec36b8d3a093845；固定受测 552342f563adf1d71a22e4a6d1f2a9327e65b07f / Tree 6c0a118f19e235cad04885c01663b6c8a9d0f7e4；D1 ff802026334eec30bf2be4e517403b12ca75fe5a / Tree 3828f5fda46e4cdb2f1c66426fb364324c2fefb3；私有证据 da0450bdab587e8e7d5606281a37606f89a670da / Tree 905978fa1b046748de4c8f922de020fefb4ac605；任务分支 engineering/eng-002g-26-geofence；Draft PR #58。请重点核对 44 条白名单、12,502 条保护路径、隔离迁移、权限/锁/事务、浏览器网络边界及首次失败复验；继承 G12～G25 已关闭成果，不重复历史审核，不自动合并或关闭任务，最终状态保持 REVIEW_PENDING。
```

全部历史限制、LIM-01～04、BLOCK-001～007 和未批准技术决定继续有效；不实施真实商业地图、未经批准跨 CRS 转换、自动围栏事件或生产操作。

## G26-FIND-01 / G26-FIND-02 限定整改恢复入口

- 整改起点为原 D2 `c97fce0f0b7db61f3c05a6767a5c5a63afa38ec0` / Tree `07714f2b7e104344a65ec39a0941e422d2723540`；原固定受测、原交付和原私有证据 `da0450bdab587e8e7d5606281a37606f89a670da` 不重写。
- R1-S 为 `6c3c22b4a9858a5e1e60c4dd697eae4aca499bff` / Tree `55a6928f773249731ccdd2b4955720bc5c257e52`；R1-D1 为 `17d5c2283b53ea15d6a66f4b3b175c4dabd2e192` / Tree `d465bb9161ef4b97685888bd488790c69d60fd72`；R1-D2 为本提交，仅回填四份交付文档。
- 追加私有证据为 `weeleng/car_weight_evidence@98add862c4313f7908db4d1b73b41e979248ce5e` / Tree `165b051760fcb0f7ce073a38b413e1a9d93afec1`，Parent `da0450bdab587e8e7d5606281a37606f89a670da`；ZIP `6,511,918` 字节、94 条目，SHA-256 `cc3ed4caeffeea0db761b7c6b54829fc3a4f795921e00953947da72f466959cc`。
- RV-01～05 的实际后端、迁移、事务、空间与 Edge 浏览器结果均 PASS；RV-04 实际触发 MySQL 45000 后主档/历史版本 SHA-256 不变；默认/合成浏览器外域请求尝试均为 0。
- 继续继承 44 条业务白名单、12,502 条 Base 保护路径、LIM-01～04、BLOCK-001～007 和未批准技术决定；不得合并 PR、关闭任务、生产迁移/部署或启用真实地图/客户数据。

### 本轮限定复审恢复提示词

```text
请对 ENG-002G-26 G26-FIND-01 / G26-FIND-02 限定整改执行 ChatGPT 工程主控独立复审。原 Base 952171c492a6c79ec5e2ed4b84bb2e57adfa2fe8 / Tree ca2368f2966837e893e63a1c68ae3b2439fc0e42；原 D2 c97fce0f0b7db61f3c05a6767a5c5a63afa38ec0；R1-S 6c3c22b4a9858a5e1e60c4dd697eae4aca499bff / Tree 55a6928f773249731ccdd2b4955720bc5c257e52；R1-D1 17d5c2283b53ea15d6a66f4b3b175c4dabd2e192 / Tree d465bb9161ef4b97685888bd488790c69d60fd72；追加私有证据 98add862c4313f7908db4d1b73b41e979248ce5e / Tree 165b051760fcb0f7ce073a38b413e1a9d93afec1；任务分支 engineering/eng-002g-26-geofence；Draft PR #58。请核对 RV-01～06、相对原 D2 的 8 条既有白名单修改、44 条累计业务路径与 12,502 条 Base 保护路径、默认/合成浏览器外域请求尝试为 0、迁移拒绝及 45000 事务回滚证据；保留原 S/D1/D2 与原私有证据，不重复 G12～G25 历史审核，不自动合并或关闭，最终状态保持 REVIEW_PENDING。
```
