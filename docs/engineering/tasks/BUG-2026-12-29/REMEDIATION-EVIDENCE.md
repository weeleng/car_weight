# BUG-2026-12-29 REMEDIATION-EVIDENCE

## 1. 受测输入、环境与模型

- 固定 Base：`62f60763594028d00a63acb9fc8cd8ba9ced2d1f` / Tree `b63da8e79a73789471851d0180c84787b91560e3`。
- 本轮起点原 D：`7ab467a72940f9b96350d6346e7a6eb3c743b491` / Tree `7a989b4d9b667bee875e2bb20e054d71730b0632`。
- 最终验证均绑定固定整改受测 R1-S：`aaf8e78f487f55ac5203c236435bf4af404773dd` / Tree `44080c0ca628450e7cad1e5b57dc62940d7c57c8`。
- 项目工具链：OpenJDK `17.0.21.1`、Maven `3.8.7`、Linux Node `v24.24.0`、pnpm `10.33.2`、Vite `8.1.4`、Windows Node `v24.15.0` + Microsoft Edge headless。
- 实际可观测模型字段按负责人核验记录：provider `deepseek`、alias `deepseek-flash`、reasoning effort `max`；精确上游 `1214` 后缀不可独立观测，未仅凭本地配置推断。
- 真实隔离环境：MySQL `8.4.13` 容器 `bugr1-mysql-80d12c7a`，端口 `32893`，server UUID `1f570946-03f7-11f2-a36b-668d0798e9ba`，库 `sanitation_lab`，数据卷 `bugr1-mysql-80d12c7a-data`；Redis 容器端口 `32894`；RabbitMQ 容器端口 `32895`。
- Runner 已完成 `baseline → validate → migrate V0001～V0014 → validate → migrate` 幂等验证；未修改 Runner、迁移或共享开发库。
- 合成夹具仅位于隔离库：租户 `3101/3102`，项目 `31101/31102/31103/31211`，用户 `31001～31005` 及候选用户 `31020～31032`，车辆 `31501～31503`，设备 `31701～31705`，称重记录 `31901`。

## 2. 最终 R1-S 实际命令与退出码

`/tmp/bugfix-2026-12-29-r1/out/final/verification-run.json` 记录以下 9 步全部退出码 0；可见墙钟合计 `98.012` 秒。

| 步骤 | 实际命令（工作目录见清单） | 退出码 | 耗时(s) | 结果 |
| --- | --- | ---: | ---: | --- |
| Java 单测 | `mvn -o -q -pl sanitation-modules/sanitation-base/sanitation-base-biz,sanitation-modules/sanitation-device/sanitation-device-biz -am -Dtest=ProjectAccessApiImplTest,VehicleServiceImplTest,DeviceServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` | 0 | 5.557 | 21 tests / 0 fail / 0 error / 0 skip |
| 隔离集成 | `python3 /tmp/bugfix-2026-12-29-r1/run_integration.py`，内部执行 `mvn -o -q -pl yudao-server -am -Dtest=SanitationBugfix20261229IntegrationTest -Dsurefire.failIfNoSpecifiedTests=false test` | 0 | 19.490 | 8 tests / 0 fail / 0 error / 0 skip；18 条真实观测 |
| Server 打包 | `mvn -o -q -pl yudao-server -am -DskipTests package` | 0 | 3.472 | 后端 Reactor 打包通过 |
| 类型检查 | `pnpm ts:check` | 0 | 3.256 | Vue/TypeScript 通过 |
| ESLint | `pnpm exec eslint <本轮 7 个变更前端文件>` | 0 | 1.000 | 0 error |
| Prettier | `pnpm exec prettier --check <同一组 7 文件>` | 0 | 0.672 | 全部匹配 |
| Stylelint | `pnpm exec stylelint <本轮 5 个变更 Vue 文件>` | 0 | 0.710 | 0 error |
| 本地构建 | `VITE_BASE_URL=http://127.0.0.1:48080 pnpm build:local` | 0 | 6.263 | 正式构建通过 |
| Edge 补验 | `python3 /tmp/bugfix-2026-12-29-r1/run_browser.py` | 0 | 57.592 | 66 PASS / 0 FAIL / 0 page error |

## 3. JUnit 与真实隔离数据库/HTTP 证据

| 测试类 | tests | failures | errors | skipped | XML 大小 | XML SHA-256 |
| --- | ---: | ---: | ---: | ---: | ---: | --- |
| `ProjectAccessApiImplTest` | 4 | 0 | 0 | 0 | 65,707 | `8aa940af4a320ea9a2473bc8ad00b282f611478fc7a7e7ca6ba3fb951d9ccfdc` |
| `DeviceServiceImplTest` | 8 | 0 | 0 | 0 | 46,836 | `05c9f39d2f9b2cb654252e3565569ab49d320818689bcd983b44a4d7515f03a3` |
| `VehicleServiceImplTest` | 9 | 0 | 0 | 0 | 47,021 | `7e899cd105ddbc772de06c202d3b8795848309ba12967df065c596439151622e` |
| `SanitationBugfix20261229IntegrationTest` | 8 | 0 | 0 | 0 | 299,355 | `506d49735b22799c5644f393dd67fa808e0b511b92ea42b30cdbcb6e1e387195` |

真实集成观测摘要（`out/final/integration-observations.json`）：

- `rv01-tenant-lock-guards`：无事务/只读拒绝，错误隔离抛 `IllegalStateException`，`TenantIgnore`、错误租户、缺登录均返回 403。
- `rv01-same-connection-and-rollback`：锁、业务写入前后 `CONNECTION_ID()` 相同；外部事务 `FOR UPDATE NOWAIT` 被阻止；强制回滚后车辆与历史残留均为 0。
- `rv01-same-project-create-race`、`rv01-cross-project-create-race`、`rv01-assign-assign-race`、`rv01-create-assign-race`：均由 `performance_schema.data_lock_waits` 实际观测到 `sanitation_project` 锁等待 1 次、`system_tenant` 行锁等待 1 次；每场竞争结果为一次成功（code 0）、一次冲突（code 400），有效车牌行数 1。
- `rv01-tenant-isolation-and-self-check`：租户 A/B 可各自保存同一车牌，各 1 行；当前车辆自身更新通过。
- `rv02-device-plate-scope`：当前安装 `R1-CURRENT-A`，已结束历史安装 `R1-HIST-A`，调拨后 `R1-HIST-B` 未泄漏；间隙和歧义为 null；库存设备无 NPE；跨租户为 0 行。
- `rv03-history-search-and-snapshot`：调拨车辆可从授权历史项目检索，重复历史版本去重后 1 条，最多返回 10 条；称重记录 `31901` 及原车牌/项目快照前后相同。
- `rv05-member-search-permissions`：grant+项目管理员 PASS；grant 非管理员 403；仅 query 403；同租户未授权 403；跨租户 403；缺失/零/非法 projectId 400；缺登录 401；结果包含跨部门启用用户且排除停用用户。

## 4. 真实 Edge 浏览器证据

- 脚本：`/tmp/bugfix-2026-12-29-r1/browser_rv04.cjs`，SHA-256 `1f89c7dbe2356382b4b5775f1654fdb71134c822c8890fde7cbaf67e5db1c18f`。
- 最终结果：`/tmp/bugfix-2026-12-29-r1/out/final/browser-rv04.json`，**66 PASS / 0 FAIL**，`pageErrors=[]`，共记录 426 个浏览器请求事件。
- 覆盖项目切换、A/B 请求同时在途且旧响应先到、新响应先到后旧响应迟到、有效搜索词变化立即清旧选项、责任主体联动、清空/重置、弹窗关闭重开、名称回显、ID 保存、原有两字符/10 条限制、称重历史搜索及稳定 `vehicleId` 细分。
- 最终截图：`r1-home.png`、`r1-project-user-search.png`、`r1-rfid-selection.png`、`r1-weighing-history.png`，位于 `/tmp/bugfix-2026-12-29-r1/out/browser/`。

## 5. 原始证据清单（路径、字节数、SHA-256）

| 原始证据路径 | 字节数 | SHA-256 |
| --- | ---: | --- |
| `/tmp/bugfix-2026-12-29-r1/out/final/verification-run.json` | 4,234 | `dcf94c24a099e2685ca45d2e06785704e3a257eaf8ba55343a3535609d59847b` |
| `/tmp/bugfix-2026-12-29-r1/out/final/integration-run.json` | 325 | `a9cc7ad8c4693e9b3fa1fcecaa97674cef9e3fbca1c966b2fd033b3c403cdebb` |
| `/tmp/bugfix-2026-12-29-r1/out/final/integration-observations.json` | 2,872 | `7444289e360586c9c358a73eebf9c3f1220d39ef009af410f648b9dd601e0d56` |
| `/tmp/bugfix-2026-12-29-r1/out/final/browser-rv04.json` | 8,357 | `fd4bddf05cb5a4fede96c520553a7ab151d49647a4b8149557e4d8af083ccd3a` |
| `/tmp/bugfix-2026-12-29-r1/logs/final/browser-rv04.log` | 10,160 | `20647640a2c71f9f4dba0302a698c62e4f003773295fcec9b6f5843daf6da23a` |
| `/tmp/bugfix-2026-12-29-r1/logs/final/build-local.log` | 27,992 | `7bd615c92129cbd6684b2b2f58a30be1ab2233a3945b70579e0d81f82512cbb9` |
| `/tmp/bugfix-2026-12-29-r1/logs/final/attempt-01-sandbox-java-unit.log` | 90,111 | `06298ef1c410b85753487c4f8ea47a7cb068588dbbf65cf926377d8d654b2dcd` |
| `/tmp/bugfix-2026-12-29-r1/logs/browser-rv04-attempt-02.log` | 2,959 | `c4c258aff7927964acd2d697a50c997968834f9181e7a3a904b3a39de73261be` |
| `/tmp/bugfix-2026-12-29-r1/out/browser/browser-rv04-failure-attempt-02.json` | 7,857 | `1fb146f51caf4ab9c8f40c6a575281ef3d0465c4e7074e3e9b76323d210ef46d` |
| `/tmp/bugfix-2026-12-29-r1/out/browser/r1-failure-attempt-02.png` | 72,851 | `00d3a2c4d991eecac1505077c7ee90c6f70e82a45003bab12c104e283d54d5cb` |
| `/tmp/bugfix-2026-12-29-r1/out/browser/r1-home.png` | 121,889 | `b07fe8ed61351caea34632bb2e63ff859ede24401088c615b17e36e91aac204d` |
| `/tmp/bugfix-2026-12-29-r1/out/browser/r1-project-user-search.png` | 67,154 | `d656e37c4f3aae1962a91fcebcc8f57d68bb1ca8f9ec6bc57962fb60ff74a0cb` |
| `/tmp/bugfix-2026-12-29-r1/out/browser/r1-rfid-selection.png` | 72,355 | `d5363d30b49512dd3f8f3d97bb8074fed322b773a7028f4fb8b3c6dbc63d5fcc` |
| `/tmp/bugfix-2026-12-29-r1/out/browser/r1-weighing-history.png` | 77,685 | `452f9103dd37784051458e501532c512c7080be7e9d640153d6124eee07138ed` |
| `/tmp/bugfix-2026-12-29-r1/run_integration.py` | 2,178 | `73e19da814dd665e41214bc6957d2db48537e94b8cca951d0fafa080467ba9f1` |
| `/tmp/bugfix-2026-12-29-r1/run_browser.py` | 2,001 | `60613e269fd427f272542a3472a42f2fa5439006c7a57d427ee7dd7938bfb01f` |
| `/tmp/bugfix-2026-12-29-r1/final_verify.py` | 3,894 | `d239cf96d0f2585525da2ebce1ceb6b3c463855e3e5b9158cdb0d28426239230` |
| `/tmp/bugfix-2026-12-29-r1/lab/state.json` | 1,468 | `26961398e8f75c2ff0e82a919c43e638161f7b76cdc6df8aa3daccb76b1ccf1c` |

4 份 JUnit XML 的路径与摘要见第 3 节；完整 JUnit 文件位于 `/tmp/bugfix-2026-12-29-r1/out/final/junit/`。证据文件未包含口令、Bearer 令牌、客户隐私或 `lab/private/secrets.json`。

## 6. 失败与复验记录

1. 沙箱内首次 Java 单测失败：`AttachNotSupportedException` / Byte Buddy 无法附加 JDK 代理，17 项设备测试在断言前报错；日志 `logs/final/attempt-01-sandbox-java-unit.log`（90,111 字节，SHA-256 `06298ef1c410b85753487c4f8ea47a7cb068588dbbf65cf926377d8d654b2dcd`）已保留。相同 R1-S 在非沙箱测试进程复验通过。
2. Edge 驱动首次候选计数为 0 的失败源于响应后立即计数，未等下拉渲染；改为等待首项可见，未修改验收条件。
3. RFID 受控请求失败的原始复验记录为 `browser-rv04-attempt-02.log` 与对应 JSON/截图，错误为 `timeout: old service-point request`；根因是测试选择器子串误匹配 `R1主体A2`，改为精确全文匹配后完成 62 项；随后补充有效词变化与两种迟到响应顺序，并在组件中即时清空旧选项，最终 66 项 PASS。
4. 最终受测 R1-S 上无未解决 FAIL 或 STOP。原 20 项 Java、9 组 HTTP、108 项 Edge 已通过成果按固定记录继承。

## 7. 白名单、保护路径与私有归档边界

- 相对原 D：实际 29 路径（24M / 5A / 0D）；`R1-S` 为 23 路径（20M / 3A / 0D），`R1-S→R1-D` 仅 6 路径（4M / 2A / 0D）。
- 原 D 的 12,565 条非本轮修改路径 mode/blob 保持不变；5 条 A 路径在 D 中不存在；白名单外变更 0。
- 相对 Base 累计 89 路径（62M / 27A / 0D）。
- 私有证据仓库本轮未写入；候选归档路径仅为 `evidence/BUG-2026-12-29/find-01/` 下 `acceptance.md`、`environment.json`、`validation-evidence.zip`、`SHA256SUMS`，需负责人后续授权后归档并独立回读。
- 临时后端 `48280`、预览 `48080` 已停止；容器 `bugr1-mysql-80d12c7a`、`bugr1-redis-80d12c7a`、`bugr1-rabbit-80d12c7a` 均已停止；MySQL 数据卷与日志保留，未操作共享开发库或生产数据库。
