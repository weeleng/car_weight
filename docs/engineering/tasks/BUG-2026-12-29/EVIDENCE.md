# BUG-2026-12-29 验证证据

## 1. 被测版本与环境

- 固定 Base：`62f60763594028d00a63acb9fc8cd8ba9ced2d1f` / Tree `b63da8e79a73789471851d0180c84787b91560e3`。
- 固定受测 S：`f6e278c4870ea7bb75e61e399761b4ea0dd5045d` / Tree `b61eda438814fb8bbfa5ad4d4b4788680bf9e185`。
- 任务分支：`engineering/bugfix-2026-12-29`；Draft PR [#60](https://github.com/weeleng/car_weight/pull/60)。
- 工具链：OpenJDK `17.0.21.1`、Maven `3.8.7`、Node `v24.24.0`、pnpm `10.33.2`、Vite `8.1.4`、Microsoft Edge headless。
- 真实 HTTP/浏览器验证连接已批准的开发库 `lvgang_car_weight@192.168.1.200:13306`；仅执行登录、查询和页面读取，未执行候选迁移或破坏性夹具写入。
- 本任务未另行限定模型；不依据本地配置声称模型字段。

## 2. 定向 Java 测试

实际命令（退出码 0）：

```bash
mvn -o -q -pl yudao-module-system,sanitation-modules/sanitation-base/sanitation-base-biz,sanitation-modules/sanitation-device/sanitation-device-biz -am \
  -Dtest=SearchKeywordUtilsTest,TenantServiceImplTest#testSearchTenants_enabledOnlyTwoLettersAndLimitTen,AdminUserServiceImplTest#testSearchEnabledUsers_usernameOrNicknameAndLimitTen,SanitationLookupRulesTest,ProjectAccessApiImplTest,ArchiveLookupServiceTest,VehicleServiceImplTest,DeviceServiceImplTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

JUnit 汇总：**20 tests，0 failures，0 errors，0 skipped**。

| 测试类 | 数量 | 覆盖重点 |
| --- | ---: | --- |
| `SearchKeywordUtilsTest` | 2 | 通用/租户关键词校验、数字限制、10 条上限 |
| `TenantServiceImplTest#testSearchTenants_enabledOnlyTwoLettersAndLimitTen` | 1 | 启用租户、两字母、库内最多 10 条 |
| `AdminUserServiceImplTest#testSearchEnabledUsers_usernameOrNicknameAndLimitTen` | 1 | 账号/昵称搜索、启用过滤、10 条上限 |
| `SanitationLookupRulesTest` | 1 | 档案关键词边界 |
| `ProjectAccessApiImplTest` | 2 | 项目名称仅返回授权项目、空集合不查询 |
| `ArchiveLookupServiceTest` | 3 | 责任主体/来源单元搜索、项目范围、名称映射 |
| `VehicleServiceImplTest` | 6 | 新增/修改/变更归属车牌重复、排除自身、项目名、搜索映射与单字符校验 |
| `DeviceServiceImplTest` | 4 | 设备编码重复、`(issuer, deviceUid)` 重复、项目/车牌映射、空安装库存设备 |

## 3. 构建与静态检查

| 命令 | 退出码 | 结果 |
| --- | ---: | --- |
| `mvn -o -q -pl yudao-server -am -DskipTests package` | 0 | 后端 Reactor 编译与可执行包构建通过 |
| `pnpm ts:check` | 0 | TypeScript/Vue 类型检查通过 |
| `pnpm exec eslint <24 个变更/新增前端文件>` | 0 | 无 ESLint 错误 |
| `pnpm exec prettier --check <24 个变更/新增前端文件>` | 0 | 全部符合格式 |
| `VITE_BASE_URL=http://127.0.0.1:48080 pnpm build:local` | 0 | 连接本地预览代理的验证构建通过 |
| `pnpm build:local` | 0 | 默认本地配置正式构建通过 |

## 4. 真实 HTTP 冒烟

- 临时后端：`127.0.0.1:48180`，使用未入库的 `application-local.yaml` 连接开发环境；验证结束后已停止。
- 执行脚本：`/tmp/bugfix-2026-12-29/http_smoke.py`；凭证只通过受控进程环境注入，未写入仓库、日志或本证据。
- 结果文件：`/tmp/bugfix-2026-12-29/out/http-smoke-final.json`；退出码 0，**9 组 PASS**。
- 覆盖结果：
  - 租户 `A`、`12` 均返回业务码 400；`芋道` 返回启用租户 1 条。
  - 项目单字符请求返回 400；`演示` 返回项目 1001、1002 共 2 条。
  - 用户搜索 `演示` 返回 7 条；项目成员分页返回项目编号、项目名称及成员姓名。
  - 责任主体、来源单元均按授权项目返回名称；车辆 `苏A` 返回 3 条并带项目名称。
  - 设备分页返回项目名称和车牌号且保留 ID；RFID 分页返回项目/责任主体/来源单元名称及全部 ID。
  - 称重分页返回项目名称快照、车牌快照、`KITCHEN` 等原值，浏览器层验证中文化显示。

## 5. 真实 Edge 浏览器

- 临时静态预览与 `/admin-api` 代理：`127.0.0.1:48080`；验证结束后已停止。
- 执行脚本：`/tmp/bugfix-2026-12-29/browser_smoke.cjs`（Windows Node + Playwright，Microsoft Edge headless）。
- 结果文件：`/tmp/bugfix-2026-12-29/out/browser-smoke.json`；退出码 0，**108 项断言 PASS，pageErrors=0**。
- 覆盖：登录页标题/被移除内容/全屏亮色背景；租户两字符远程搜索；项目成员授权弹窗；责任主体、来源单元、RFID、车辆、设备弹窗远程选择；七个页面筛选与列变化；车辆修改和变更归属项目名回显；称重四字段联动搜索及“餐厨垃圾”显示。
- 截图：`home`、`project-user`、`producer`、`service-point`、`rfid`、`vehicle`、`device`、`weighing` 共 8 张，位于 `/tmp/bugfix-2026-12-29/out/`；另保留登录页最终截图 `probe-tenant-search.png`。

## 6. 环境清理与数据保护

- 已停止本轮启动的后端与预览服务；未停止其他任务已有服务。
- 未修改共享开发库 schema、迁移历史、菜单权限、演示业务数据或生产配置；登录会正常产生鉴权记录。
- 仓库与证据中不包含数据库口令、访问令牌、API Key 或其他敏感凭据。
- 本任务没有 STOP 编号或数据库迁移验收矩阵。
