# BUG-2026-12-29 REMEDIATION-RECORD

## 1. 依据、锚点与范围

- 固定需求：`weeleng/car_weight_evidence@9742f76f4d47f2e45dc18e310a98a11863ff3aa8` / `bug_report/车载称重功能修改需求-2026-12-29.xlsx`，SHA-256 `c051cf01140668d82ce475417dbbf54a3e7b752596cacdbb07731bd0b794d224`。
- 固定 Base：`62f60763594028d00a63acb9fc8cd8ba9ced2d1f` / Tree `b63da8e79a73789471851d0180c84787b91560e3`。
- 本轮起点原 D：`7ab467a72940f9b96350d6346e7a6eb3c743b491` / Tree `7a989b4d9b667bee875e2bb20e054d71730b0632`。
- 固定整改受测 R1-S：`aaf8e78f487f55ac5203c236435bf4af404773dd` / Tree `44080c0ca628450e7cad1e5b57dc62940d7c57c8`。
- 任务分支：`engineering/bugfix-2026-12-29`；Draft PR：[PR #60](https://github.com/weeleng/car_weight/pull/60)。
- 原始 `TASK.md`、`MODIFICATION-RECORD.md`、`EVIDENCE.md`、原 S/D 与原证据均未覆盖或改写。

## 2. BUG-FIND 整改事实

| 编号 | 实际整改 | 关键约束与验证 |
| --- | --- | --- |
| `BUG-FIND-01A` | 新增 `TenantRowLockApi` / `TenantRowLockApiImpl`，并提供 `ProjectAccessApi.lockCurrentTenant()` 默认 fail-closed 契约；车辆 create/update/assign 在同一 Spring 事务内按“可信身份与预授权→当前租户行锁→既有项目锁顺序→车辆锁→重新核查授权及当前归属→有效车牌检查→正式写入”执行。 | 租户只取自真实登录与 `TenantContextHolder`，API 不接受调用方传入租户；拒绝 `TenantIgnore`、错误租户、缺失登录、只读/错误隔离/无事务及停用用户。系统模块只对 `system_tenant` 主键行 `FOR UPDATE`，返回 void；`ProjectAccessApi.lockCurrentTenant()` 与系统实现均使用 MANDATORY 传播。车牌检查维持同租户、当前 `valid_to IS NULL`、`UPPER(TRIM(...))`、排除当前车辆；历史已结束车牌不作为当前重复，不清理历史重复。 |
| `BUG-FIND-01B` | 重构 `DeviceServiceImpl` 的设备车牌批量映射：当前安装仅在车辆当前有效归属与安装项目、租户及授权项目完全一致时返回当前车牌；已结束安装按安装 `validFrom` 解析同项目车辆历史，唯一匹配 `validFrom <= 目标时刻 < validTo` 时返回，否则 null。 | 不再按 `tenantId+vehicleId` 跨项目回填车牌；历史安装保留原项目车牌 `R1-HIST-A` 而不泄漏调拨后项目 B 的 `R1-HIST-B`；间隙、歧义、跨项目、跨租户返回 null；库存设备保持无 NPE；使用分页集合批量查询，不新增逐设备查询。 |
| `BUG-FIND-01C` | 在既有 `VehicleController` / `VehicleService` / `VehicleHistoryMapper` 新增 `GET /sanitation/vehicle/history-search`；复用 `VehicleSearchRespVO`，SQL 使用 `ROW_NUMBER() OVER (PARTITION BY vehicle_id ORDER BY valid_from DESC, id DESC)` 去重并在数据库内 `LIMIT 10`。 | 权限 `sanitation:weighing:query`；仅在当前登录可访问项目内匹配历史车牌；指定未授权项目返回 403；保留至少 2 个有效字符和 128 字符上限；全部参数使用绑定。返回稳定 `id`、匹配历史车牌、授权项目及项目名，`vehicleCode/wasteType/status` 返回 null，不读取车辆当前未授权状态。原 `/vehicle/search` 当前档案语义不变；称重页调用历史搜索，但选中后仍按稳定 `vehicleId` 查询原称重记录及历史快照。 |
| `BUG-FIND-01D` | `RemoteEntitySelect` 增加显式 `scopeKey`、请求序号和统一 `invalidateQuery()`；remote 成功、异常及 finally 仅在请求序号与 scope 均匹配时更新。 | `scopeKey` 变化、外部清空、禁用、组件卸载均立即废止在途请求并清选项/loading；有效搜索词变化立即清空旧选项。服务点、RFID、称重、项目成员表单接入项目/主体/生命周期 scope，项目或责任主体变化时清空下游选择；保留两字符门槛、10 条上限、ID 保存、名称回显及 `__selectedLabel` 修复。迟到响应不得改动新上下文选项、loading 或选中状态。 |
| `BUG-FIND-01E` | `GET /sanitation/project-user/user-search` 改为必填 `projectId` 与 `keyword`，控制器只允许 `sanitation:project-user:grant`；服务层先校验正整数，再独立执行 `requireProject(projectId, true)`，随后调用既有 `AdminUserApi.searchEnabledUsers`。 | 仅 `query` 权限、非目标项目管理员、同租户未授权项目、跨租户项目均拒绝；缺失/零/非法 `projectId` 返回 400，缺登录返回 401。保留当前租户启用用户、跨部门搜索、至少 2 字符和最多 10 条，响应仅含 `id/username/nickname`。前端未选项目禁用用户搜索，项目变化立即清空用户 ID、名称与旧响应；不改 grant/revoke 保存、版本和管理员保护规则。 |

## 3. 精确路径与累计差异

相对原 D 的最大允许与实际差异为 **29 条路径：24M / 5A / 0D**。`R1-S` 包含前 23 条源码/测试路径（20M / 3A）；`R1-D` 相对 `R1-S` 仅追加六份任务文档（4M / 2A）。

### 3.1 源码、测试与新增文件（23 条：20M / 3A）

```text
A yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/api/tenant/TenantRowLockApi.java
A yudao-module-system/src/main/java/cn/iocoder/yudao/module/system/api/tenant/TenantRowLockApiImpl.java
M sanitation-modules/sanitation-base/sanitation-base-api/src/main/java/cn/iocoder/yudao/module/sanitation/base/api/ProjectAccessApi.java
M sanitation-modules/sanitation-base/sanitation-base-biz/src/main/java/cn/iocoder/yudao/module/sanitation/base/api/ProjectAccessApiImpl.java
M sanitation-modules/sanitation-base/sanitation-base-biz/src/main/java/cn/iocoder/yudao/module/sanitation/base/controller/admin/projectuser/ProjectUserController.java
M sanitation-modules/sanitation-base/sanitation-base-biz/src/main/java/cn/iocoder/yudao/module/sanitation/base/service/projectuser/ProjectUserService.java
M sanitation-modules/sanitation-base/sanitation-base-biz/src/main/java/cn/iocoder/yudao/module/sanitation/base/service/projectuser/ProjectUserServiceImpl.java
M sanitation-modules/sanitation-base/sanitation-base-biz/src/test/java/cn/iocoder/yudao/module/sanitation/base/api/ProjectAccessApiImplTest.java
M sanitation-modules/sanitation-device/sanitation-device-biz/src/main/java/cn/iocoder/yudao/module/sanitation/device/controller/admin/vehicle/VehicleController.java
M sanitation-modules/sanitation-device/sanitation-device-biz/src/main/java/cn/iocoder/yudao/module/sanitation/device/dal/mysql/vehiclehistory/VehicleHistoryMapper.java
M sanitation-modules/sanitation-device/sanitation-device-biz/src/main/java/cn/iocoder/yudao/module/sanitation/device/service/device/DeviceServiceImpl.java
M sanitation-modules/sanitation-device/sanitation-device-biz/src/main/java/cn/iocoder/yudao/module/sanitation/device/service/vehicle/VehicleService.java
M sanitation-modules/sanitation-device/sanitation-device-biz/src/main/java/cn/iocoder/yudao/module/sanitation/device/service/vehicle/VehicleServiceImpl.java
M sanitation-modules/sanitation-device/sanitation-device-biz/src/test/java/cn/iocoder/yudao/module/sanitation/device/service/device/DeviceServiceImplTest.java
M sanitation-modules/sanitation-device/sanitation-device-biz/src/test/java/cn/iocoder/yudao/module/sanitation/device/service/vehicle/VehicleServiceImplTest.java
A yudao-server/src/test/java/cn/iocoder/yudao/server/SanitationBugfix20261229IntegrationTest.java
M yudao-ui/yudao-ui-admin-vue3/src/api/sanitation/project-user/index.ts
M yudao-ui/yudao-ui-admin-vue3/src/api/sanitation/vehicle/index.ts
M yudao-ui/yudao-ui-admin-vue3/src/components/RemoteEntitySelect/index.vue
M yudao-ui/yudao-ui-admin-vue3/src/views/sanitation/project-user/ArchiveForm.vue
M yudao-ui/yudao-ui-admin-vue3/src/views/sanitation/rfid/ArchiveForm.vue
M yudao-ui/yudao-ui-admin-vue3/src/views/sanitation/service-point/ArchiveForm.vue
M yudao-ui/yudao-ui-admin-vue3/src/views/sanitation/weighing/index.vue
```

### 3.2 任务文档（6 条：4M / 2A）

```text
M docs/engineering/tasks/BUG-2026-12-29/CHECKPOINT.md
M docs/engineering/tasks/BUG-2026-12-29/PROGRESS.md
M docs/engineering/tasks/BUG-2026-12-29/DELIVERY.md
M docs/engineering/tasks/BUG-2026-12-29/chatgpt-recovery-handoff.md
A docs/engineering/tasks/BUG-2026-12-29/REMEDIATION-RECORD.md
A docs/engineering/tasks/BUG-2026-12-29/REMEDIATION-EVIDENCE.md
```

### 3.3 保护与累计核查

- 原 D Tree 共 12,589 条路径。除上述 20 条源码/测试 M 与 4 条文档 M 外，其余 12,565 条 D 路径的 mode 与 Blob 保持不变。
- 5 条新增路径均不存在于原 D；无删除、无重命名，白名单外无工作区或提交变化。
- 相对 Base 累计差异为 89 条路径（62M / 27A / 0D）：原 D 的 84 条继承差异保持原内容，本轮新增 5 条白名单路径并修改 24 条原 D 路径。
- 未修改原 `TASK.md`、`MODIFICATION-RECORD.md`、`EVIDENCE.md`；未触碰任何历史任务成果、Runner、迁移、POM、依赖或锁文件。

## 4. 首次失败、修正与复验

1. 沙箱内首次运行最终 Java 单测时，Mockito/Byte Buddy 因沙箱禁止 JDK 测试代理附加而在断言前报错；保留真实失败日志后，在非沙箱隔离测试进程以同一 R1-S 与同一 Maven 命令复验，21 项单元测试及 8 项集成测试全部通过，无需修改代码或受测提交。
2. Edge 驱动在早期调试中曾在候选选项尚未渲染时立即计数得到 0；调整为等待选项可见后复验，该问题属于驱动时序，未放宽产品断言。
3. RFID 受控请求补验曾因子串选择器把 `R1主体A` 误匹配为 `R1主体A2`，导致旧请求 predicate 不匹配并超时；保留失败日志/截图后将选项匹配改为严格全文匹配。
4. `RemoteEntitySelect` 审查发现有效搜索词变化时旧选项直到新响应返回才替换；在公共组件中改为发起新有效查询时立即清空旧选项，并在 R1-S 中固定后重跑真实 Edge，最终 66 项断言全部通过。
5. 最终 R1-S 上未发现产品实现失败；29 项 Java/JUnit、18 项真实数据库/HTTP 观测、后端打包、前端静态检查/构建及 66 项 Edge 断言均为实际 PASS。

## 5. 未执行项与保持边界

- 未重跑 G12～G27 已关闭成果，也未重复原 BUG 任务的 20 项 Java、9 组 HTTP 与 108 项 Edge 完整历史矩阵；仅对其直接受影响部分定向补验。
- 未修改共享开发库或生产数据库；并发、重复、跨租户、设备历史及调拨夹具只存在于独立 MySQL 8.4.13 隔离库。
- 未新增数据库结构迁移、菜单、权限、POM、依赖、模块、服务、真实地图、统计上报或外部数据通道。
- 未执行生产部署、真实设备/客户接入、自动合并、工程关闭；G28 暂缓。
- 私有证据本轮未提交；追加归档候选路径为 `evidence/BUG-2026-12-29/find-01/` 下四文件，等待负责人另行批准。
- 全部历史限制、LIM-01～04、BLOCK-001～007 与未批准技术决定继续保持有效。
