# 实测证据

持续保存于本机 `/home/jimmy/workspace/eng002g16-validation`。现有固定私有归档保持原状。CP-FINAL 完成后按附件 D 六条路径归档。

- backend.command、backend.log、backend.exit、JUnit XML。Maven 3.9.12、JDK21，Java 编译级别 17。两项查询单测、两项真实 HTTP 测试通过。
- fixture-menu.log。已获准 G15 隔离 MySQL，标识 `eng002g15-isolated`、V0005 成功。与内网日常开发库分开。Redis 使用该隔离实例单独 DB 14，RabbitMQ 为该隔离环境既有服务。
- sql-http-compare.json 和 explain-latest-vehicle.txt。独立 SQL 收集 45 条称重记录及全部相关审核版本，在对照程序中选择最新。18 条接受记录，主有效重量 1000000110.998 kg，已归属 12.347 kg；数据及历史表校验前后相同。EXPLAIN 在该 45 条有效窗口样本中使用审核唯一索引连接，服务端 SQL 聚合约 3.13 ms。规模未知，无生产性能结论。
- filters-comparison.json 及 latest-comparison.json。项目及来源筛选、分页、真实 UTC 毫秒边界、观察时间口径对照。通过 G15 真实审核 API 对 G16 专用合成记录依次提交确认、修正、排除、待证、再确认。统计与各版本一致。历史垃圾类别以称重快照为准。
- frontend-types.command、frontend-types.exit、frontend-build.command、frontend-build.log。Node.js 24.24.0、pnpm 10.33.2，冻结锁文件。Vite 构建提示部分现有产物 chunk 较大，退出 0。
- browser-final.exit、browser-verification.json、overview.png。Playwright Chromium，真实登录、动态路由、日期筛选、三个页面、两种台账明细及既有审核 API。证据不包含登录凭据或会话数据。
- SHA256SUMS 为本机精选证据摘要。固定材料、原始临时记录及 Git 提交边界以最终交付为准。
