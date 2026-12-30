# BUG-2026-12-29 交付

## 1. 固定锚点

- 目标分支：`master-jdk17`。
- 固定 Base：`62f60763594028d00a63acb9fc8cd8ba9ced2d1f` / Tree `b63da8e79a73789471851d0180c84787b91560e3`。
- 任务分支：`engineering/bugfix-2026-12-29`。
- 原固定受测 S：`f6e278c4870ea7bb75e61e399761b4ea0dd5045d` / Tree `b61eda438814fb8bbfa5ad4d4b4788680bf9e185`。
- 原最终交付 D、本轮整改起点：`7ab467a72940f9b96350d6346e7a6eb3c743b491` / Tree `7a989b4d9b667bee875e2bb20e054d71730b0632`。
- 固定整改受测 R1-S：`aaf8e78f487f55ac5203c236435bf4af404773dd` / Tree `44080c0ca628450e7cad1e5b57dc62940d7c57c8`。
- 最终整改交付 R1-D：本提交；不在固定受测文档中自引用自身 Commit，实际 Commit/Tree 由远端回读和最终报告提供。
- Draft PR：[PR #60](https://github.com/weeleng/car_weight/pull/60)，目标 `master-jdk17`，保持 OPEN、Draft、未合并。

## 2. 精确范围

- 相对原 D：29 条批准路径（24M / 5A / 0D），由 23 条源码/测试路径（20M / 3A）及 6 条任务文档路径（4M / 2A）组成；完整清单见 [REMEDIATION-RECORD.md](REMEDIATION-RECORD.md)。
- 相对 Base 的累计差异：89 条路径（62M / 27A / 0D）；其中原 D 的 84 条继承变更未被改写，本轮增加 5 条白名单路径并修改 24 条原 D 路径。
- 原 D Tree 共 12,589 条路径；除获批修改的 20 条源码/测试和 4 条文档路径外，其余 12,565 条路径的 mode 与 blob 保持不变。
- 本轮 5 条新增路径在原 D 中均不存在；无删除、无重命名、无白名单位置在 D 之外的变化。
- 未新增 DDL、表、字段、索引、迁移、Runner 修改、菜单、权限、POM、依赖、锁文件、模块或服务。

## 3. 整改与补验结论

| 项目 | 结果 | 核心结论 |
| --- | --- | --- |
| `BUG-FIND-01A` | 完成 | 新增系统级租户行锁公开契约；车辆 create/update/assign 统一在 MANDATORY 同一写事务内按“租户→项目→车辆”加锁并复查授权和当前归属；有效车牌按租户唯一、裁剪比较、排除自身。 |
| `BUG-FIND-01B` | 完成 | 设备车牌仅从当前/历史安装对应的同项目车辆历史解析；时间边界唯一匹配才返回，歧义、间隙、跨项目、跨租户返回 null；库存设备无 NPE。 |
| `BUG-FIND-01C` | 完成 | 新增 `/sanitation/vehicle/history-search`，按授权项目历史匹配与稳定车辆去重，数据库内 `LIMIT 10`；称重页改用历史搜索后仍以稳定 `vehicleId` 查询原称重事实。 |
| `BUG-FIND-01D` | 完成 | `RemoteEntitySelect` 增加 `scopeKey` 与请求代次；项目/主体变化、清空/重置、弹窗生命周期、组件销毁、有效搜索词变化均废止在途请求与旧选项；迟到成功/失败/finally 不覆盖新状态。 |
| `BUG-FIND-01E` | 完成 | 成员候选搜索要求 `grant` 权限和真实项目管理员；服务层再次 `requireProject(projectId, true)`；保持当前租户、启用用户、跨部门、最少 2 字符和最多 10 条；未选项目禁止搜索。 |
| `BUG-RV-01` | PASS | 独立事务并发覆盖同项目创建、跨项目创建、双车辆变更、创建与变更竞争；数据库锁等待、单胜者、零残留与回滚全部通过。 |
| `BUG-RV-02` | PASS | 当前安装、已结束历史安装、车辆调拨及换牌、项目 A 权限隔离、跨租户隔离、无匹配/歧义为 null、库存设备无 NPE 均通过。 |
| `BUG-RV-03` | PASS | 当前车辆搜索语义保持；已调拨车辆可搜授权历史车牌；重复版本去重、10 条上限、单字符/跨租户拒绝及称重快照不变均通过。 |
| `BUG-RV-04` | PASS | 真实 Edge 66 项断言通过；覆盖项目切换、新旧响应两种到达顺序、有效词变化清旧选项、主体联动、清空/重置、弹窗关闭重开、名称回显、ID 保存和页面错误 0。 |
| `BUG-RV-05` | PASS | 真实 HTTP 正反矩阵覆盖 grant+管理员、grant 非管理员、仅 query、同租户未授权、跨租户、缺失/零/非法 projectId、跨部门启用用户、停用用户和缺登录。 |
| `BUG-RV-06` | PASS | 受影响 Java/JUnit、隔离集成、Server 打包、TypeScript、ESLint、Prettier、Stylelint、本地构建与 Edge 补验全部通过。 |

## 4. 实际验证与证据

- Java/JUnit：29 tests，0 failure，0 error，0 skip（`ProjectAccessApiImplTest` 4、`DeviceServiceImplTest` 8、`VehicleServiceImplTest` 9、`SanitationBugfix20261229IntegrationTest` 8）。
- 隔离集成：18 项真实数据库/HTTP 观测；并发竞争均观测到 `sanitation_project` 与 `system_tenant` 各 1 次锁等待，结果均为一次成功/一次 400、有效车牌行数 1；回滚残留 0。
- Edge：`browser-rv04.json` 为 66 PASS / 0 FAIL，`pageErrors=[]`，4 张最终截图已保留。
- 构建与检查：`server-package`、`ts-check`、`eslint`、`prettier`、`stylelint`、`build-local` 退出码均为 0。
- 最终 R1-S 验证脚本可观测墙钟合计 `98.012` 秒（9 个步骤）；Token 与费用不可观测，记录为 `UNKNOWN`，未估算或虚构。
- 原 20 项 Java 测试、9 组 HTTP 冒烟及 108 项 Edge 断言作为已关闭成果直接继承，本轮未重复完整历史矩阵。
- 命令、退出码、JUnit XML、锁等待观测、浏览器断言、证据路径/大小/SHA-256 与失败复验记录见 [REMEDIATION-EVIDENCE.md](REMEDIATION-EVIDENCE.md)。

## 5. 失败、修正与复验

1. 沙箱内首次运行 Java 单测时，Mockito/Byte Buddy 无法附加 JDK 测试代理，测试在断言前报错；保留失败日志后，在非沙箱隔离测试进程以同一 R1-S 和同一命令复验，29 项 Java/JUnit 全部通过。
2. Edge 驱动曾出现候选下拉未渲染即计数、受控 RFID 请求因文本子串误匹配到 `R1主体A2` 而超时，以及 `RemoteEntitySelect` 未即时清除旧词选项的问题；已分别修正测试时序/精确选择器和组件选项清空逻辑，重新固定 R1-S 后复验 66 项全部通过。
3. 以上失败均保留真实日志或错误记录；未以 Mockito、模拟响应或静态推断替代要求中的真实隔离数据库、HTTP 与 Edge 验证。

## 6. 环境、私有证据与限制

- 隔离环境：MySQL `8.4.13` 容器 `bugr1-mysql-80d12c7a`（端口 `32893`，server UUID `1f570946-03f7-11f2-a36b-668d0798e9ba`，库 `sanitation_lab`）、Redis `32894`、RabbitMQ `32895`；仅在本隔离环境执行夹具与破坏性验证。
- 验证结束后临时后端（`48280`）与预览服务（`48080`）已停止；三项隔离容器已停止，MySQL 数据卷 `bugr1-mysql-80d12c7a-data` 及日志、失败记录保留。
- 未操作共享开发库或生产数据库；未接入真实客户、设备、商业地图或外部统计服务；凭据未进入 Git、日志、构建产物或证据。
- 私有证据仓库本轮未写入或提交。追加归档候选路径为 `evidence/BUG-2026-12-29/find-01/` 下 `acceptance.md`、`environment.json`、`validation-evidence.zip`、`SHA256SUMS`；等待负责人明确授权后再归档。
- 本轮未触发 `STOP-R1～R7`。全部历史限制、LIM-01～04、BLOCK-001～007 及未批准 ADR/DEC 保持原状态。

## 7. 审核状态与 CI

- 当前状态：`REVIEW_PENDING`。等待 ChatGPT / 工程主控依据固定需求、R1-S/R1-D 差异及补验证据进行限定独立复审。
- Draft PR #60 保持 OPEN、Draft、未合并；R1-D 推送后的实际 Head、CI rollup 与合并状态以远端独立回读及最终报告为准，本文件不预填未经读取的 CI 结论。
- 不自动合并、不关闭任务、不执行生产迁移或生产部署；不启动 G28 或其他新功能任务。
