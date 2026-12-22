# 实测证据

持续保存于本机 `/home/jimmy/workspace/eng002g16-validation`。现有固定私有归档保持原状。CP-FINAL 完成后按附件 D 六条路径归档。

- backend.command、backend.log、backend.exit、JUnit XML。Maven 3.9.12、JDK21，Java 编译级别 17。两项查询单测、两项真实 HTTP 测试通过。
- fixture-menu.log。已获准 G15 隔离 MySQL，标识 `eng002g15-isolated`、V0005 成功。与内网日常开发库分开。Redis 使用该隔离实例单独 DB 14，RabbitMQ 为该隔离环境既有服务。
- sql-http-compare.json 和 explain-latest-vehicle.txt。独立 SQL 收集 45 条称重记录及全部相关审核版本，在对照程序中选择最新。18 条接受记录，主有效重量 1000000110.998 kg，已归属 12.347 kg；数据及历史表校验前后相同。EXPLAIN 在该 45 条有效窗口样本中使用审核唯一索引连接，服务端 SQL 聚合约 3.13 ms。规模未知，无生产性能结论。
- filters-comparison.json 及 latest-comparison.json。项目及来源筛选、分页、真实 UTC 毫秒边界、观察时间口径对照。通过 G15 真实审核 API 对 G16 专用合成记录依次提交确认、修正、排除、待证、再确认。统计与各版本一致。历史垃圾类别以称重快照为准。
- frontend-types.command、frontend-types.exit、frontend-build.command、frontend-build.log。Node.js 24.24.0、pnpm 10.33.2，冻结锁文件。Vite 构建提示部分现有产物 chunk 较大，退出 0。
- browser-final.exit、browser-verification.json、overview.png。Playwright Chromium，真实登录、动态路由、日期筛选、三个页面、两种台账明细及既有审核 API。证据不包含登录凭据或会话数据。
- SHA256SUMS 为本机精选证据摘要。固定材料、原始临时记录及 Git 提交边界以最终交付为准。

## CP-02 追加非导出验证

- rfid-history-comparison.json。通过旧 G14 接口对任务专用 RFID 从项目 13201 调拨至 13202，实际历史版本 1 与 2 首尾相接。统计明细在调拨前后完全一致，9.123 kg 仍归属原主体和来源单元。
- read-during-review.json。两个真实独立 HTTP 会话同时审核与查询，捕获请求重叠。审核前有效记录 0、重量缺失，提交后有效记录 1、重量为确切零值，各响应内部一致。
- explain-runtime-provider.log。对当前 Mapper 生成并参数化的实际概览、企业和车辆统计执行 EXPLAIN ANALYZE。在 45 条受控窗口的样本中，根节点结束时间约为 3.30、0.28、0.94 ms。该量级只记录隔离样本，不据此推断生产 SLA。

## CP-FINAL 正式私有实施证据

提交 `b066033d2f45a04c21599b3d4b489887be2d9414`，Parent `a647d9db6c52ed6925683c7bea94d71b8d849a46`，Tree `4ec4a5e6df89b6014fd0f05913e00d6c64845032`，实际 6A。目录 `evidence/ENG-002G-16/`。外层 SHA256SUMS 文件自身 SHA-256 `8e4ef4a0f7d8974cf68b41a6656cdee28a764cfb745e86131fa625f6e26b72d7`，覆盖其余五项。

validation-evidence.zip 长度 241740 字节，SHA-256 `8365d292ddf8e870360f4310813479dfddb8c069c7013c6f6df5d30e742b1931`，包含 75 个证据成员及 1 份成员摘要清单。包含实体 Excel、JUnit、隔离 HTTP、受控 SQL、浏览器及构建、POM 差异、不可变 STOP-02 前快照。私有服务器原始调试日志与认证配置未进入包。对归档文件、ZIP 及内嵌 XLSX 执行完整读取、摘要与凭据扫描。

限定回归最终执行 5 项通过。原四项在同一轮通过，新增导出 JUnit 因 JDK 流式 ZIP 测试读取器的行为首轮失败，改用中央目录读取的 ZipFile 后单项通过。此失败及首轮下载头、媒体类型断言记录保留。Python ZIP 独立读取及 Chromium 实际下载均通过。
