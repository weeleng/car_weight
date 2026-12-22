# CP-00

本地远端固定对象及批准 Blob 匹配。任务分支与 PR 查重为空。既有 G15 成功隔离库只读核对报告标识、UUID 和通过的 V0005 历史。父菜单 341000 已存在，菜单 ID 341130～341139 未占用。隔离测试使用该库。共享开发库不用于迁移及隔离验证。

本阶段计划新增 CollectionStatisticsController、StatisticsQuery、CollectionStatisticsService、CollectionStatisticsMapper 及 StatisticsSql，按需要新增 Java 验证、指定 HTTP 集成测试、三个统计页面及复用的统计视图组件、前端统计 API、G16 专用菜单与指定任务文件。最终逐路径核查封闭新增目录，不覆盖任何固定路径。

## CP-01 统计查询

完成真实项目范围、最新审核 CTE、分配守恒、精确重量、历史时间、质量及趋势查询。Java 编译通过，两个查询单测和两个真实 HTTP 集成测试通过。既有 G15 V0005 隔离库只用于本任务隔离验收。已校验菜单区间及父菜单，仅在隔离库应用 G16 权限夹具，日常开发库未执行迁移。

## CP-02 管理端及 STOP-02

三个统计页面、查询、分页、趋势、数据质量、明细和原审核入口已实现。真实 Chromium 三页验证、类型检查及 Vite 构建均通过。隔离 SQL 对照、正反版本路径、毫秒边界及性能样本见 EVIDENCE。

STOP-02 仅阻塞 Excel。固定设计要求复用 ExcelUtils，但实际 sanitation-operation-biz 编译及 Surefire 类路径无 yudao-spring-boot-starter-excel、Fesod 或 POI。Server 运行聚合通过 Infra/System 使用该既有 starter，不向统计模块提供编译依赖。最小补充范围为在 `sanitation-modules/sanitation-operation/sanitation-operation-biz/pom.xml` 增加对现有 BOM 管理的 `cn.iocoder.boot:yudao-spring-boot-starter-excel` 的依赖。随后在已批准新增目录补齐 Excel 路径、权限和验证。现有文件本次无修改。须由负责人授权后继续受影响部分。CP-FINAL 与 Draft PR 尚未完成。

## CP-FINAL Excel 实际整改

本次仅新增获准 BOM 管理的已有 Excel starter 依赖。固定受测 `6a2cfe1d4360a2882ddcae71f5bfb6d30ec03b5a`，Tree `3894edae1b376ef64db05e70cd32839ec1643614`。实际累计 21A／1M。

真实企业和车辆的汇总、明细分别生成 Excel；与同条件查询独立逐行对照。无查询、无导出、跨项目、跨租户和匿名被拒绝；无项目默认范围导出为空。10000 行完整下载，10001 行在写响应前拒绝。BigDecimal 重量及超 JS 安全整数的号码经工作簿原始单元格验证为精确文本。故障轮次保留。

AC-25 与 AC-26 实测通过。后者包括真实重叠的独立审核与下载，工作簿只显示完整的旧版本重量或新版本重量。STOP-02 解除。私有证据已固定并回读。AC-30 仍待业务远端和 Draft PR 实际回读。


## CP-FINAL Draft 交付

Draft PR [#48](https://github.com/weeleng/car_weight/pull/48) 已实际创建回读，目标为 master-jdk17，AC-30 通过。当前 `REVIEW_PENDING`，等待工程主控独立审核。
