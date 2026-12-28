# ENG-002G-27 交付记录

任务：车辆作业空间执行复核一期（历史轨迹连续核验与围栏进出候选区间）。

| 固定锚点 | Commit | Tree |
| --- | --- | --- |
| Base | `79a9e79cd6da6e8c0c0ed283b99e99e764855b5d` | `a33ba2a4aa2c55d2d96e152cc43c286247fe72da` |
| 固定设计 | `5a7ad9be848b7450ae3a8af996d760df7d1bf60b` | `ecdc14ea9a82048b2f3dea7302cd4271a8167142` |
| 生效授权 | `cd435dbbf608aa6b2f55a10185a622a035ddbe81` | `69706c99fdedb36e7ed965e8cd67a52cce6ac134` |
| 固定受测 S | `c578ddc6d5c41a86a19ef1a9204de12d419eba5f` | `f8b7de60049c8882961f770d94f830ffeeda2358` |
| 交付 D1 | `0b396abbf8cca7be84fd0b2a88a213f38906571d` | `2d6766d149979562ac5b2ba4f582144ea8365d24` |
| 最终交付 D2 | 本提交 | 提交后由 Git 回读 |
| 私有实施证据 | `8f4a3dcfe3b87f08bcd928fa1974030a96743ae5` | `a63af171a3d4f39097f9555c06fd20d7f19e8135` |

Draft PR：[#59](https://github.com/weeleng/car_weight/pull/59)，目标 `master-jdk17`，D2 推送后保持 `OPEN`、Draft、未合并；实际 Head 为 D2。未新建其他分支或 PR。

## 实现范围

- 28 条批准业务路径（6 条新增任务文档、15 条新增业务源码/测试、7 条既有 Base 修改）；Base 保护路径 12,539 条。零新增表、字段、索引、DDL、迁移、菜单、权限、模块、服务、POM 或依赖。
- 新增严格只读执行复核入口与确定性连续性算法；历史归属、版本、任务当前快照及固定生成来源均在真实授权与同一 RR 事务中读取。
- 新增 Vue3 执行复核页面和双 CRS 图层展示，复用现有 `SpatialMap` 与地图配置；原 G26 核验和 G25 原地图保持最小冒烟通过。

## 验证摘要

- 25 项模块单元测试 + 8 项真实服务器 HTTP/安全/RR 并发测试，共 33 项全部 PASS，0 failure/error/skip；真实 Spring 代理直调 19/19 PASS。
- 隔离 MySQL 8.4.13 的 128/129 历史与版本、5000/5001 轨迹与拒绝、四 EXPLAIN、真实锁等待、15.097 秒事务超时及 MySQL 3024 均 PASS。
- 默认/合成 Vite 正式构建 PASS；真实 Edge 默认 39/39、合成 38/38 PASS；外域请求尝试 0，外部 JS/业务数据 0，页面/控制台错误 0；合成 56 次 WMTS 请求仅到 `127.0.0.1:48080`。
- AC-01～24 均为 PASS；未发现未解决 FAIL 或未解除 STOP。AC-23 私有证据已由远端独立回读；D2 推送后回读 PR Head/目标/状态以确认 AC-24。

固定受测 S 后未修改业务源码、测试、迁移、POM、依赖锁、地图配置或前端构建输入；D1 与 D2 都只更新四份本任务交付文档。私有实施证据 Parent 为 `cd435dbbf608aa6b2f55a10185a622a035ddbe81`，仅新增四路径并经独立克隆回读。`validation-evidence.zip` 为 `3,945,401` 字节、96 条目（95 内容成员 + `members.json`），SHA-256 `1c3ca58e7ef41ec29a7996c970fa0bba78dcbe1e11ce6bc618b25417430c9336`；`SHA256SUMS` 自身 `d3cce1f0241e5ca3bd280f170a327975f46c0afe2dd8e3ac66718fc752224414`。

当前状态：`REVIEW_PENDING`。不自动合并 PR、不关闭任务、不解除 BLOCK-001～007 或 LIM-01～04。
