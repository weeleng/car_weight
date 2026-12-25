# ENG-002G-23 检查点

## CP-00 固定基线及直接依赖检查（PASS）

核查日期：2026-12-25（Asia/Shanghai）。

| 项目 | 实际结果 |
| --- | --- |
| 当前会话实际模型 | `session_meta.model_provider=deepseek`；G23 `turn_context` 与调用记录为 `deepseek-flash`、`effort=max`。上游精确 `V4.1-Flash-1214` 后缀不可本机独立观测，按批准方式保留限制，未触发 STOP-08。 |
| 业务远端基线 | `origin/master-jdk17` = `5c82673c3ad8bf2229a2042bdac1958ce83763ac`，Tree `77cd54465586a289f634a1acb8dec5e03d0b52b0`；任务分支从固定 Base 创建。 |
| 设计归档 | Commit `26e2bc19620b605c98bc67febf92298f2138f878`，Tree `b1422ee5dc34ae3fb9442a63ce3f146a7f9a95a2`；设计目录七份材料摘要全部匹配。 |
| 固定摘要 | `SHA256SUMS` `9a04df0f...`；V0011 DDL `6c89f0f2...`；附件 C `9aec59a3...`，完整原值固定于私有证据 `environment.json`。 |
| 白名单 | 业务 39 条（33A / 6M），私有证据 6A；固定 Base 上 33A 均不存在，6M 的 Base Blob 全部匹配。 |
| 保护路径 | 固定 Base 白名单外 12,404 条路径生成 path/mode/base_blob 清单，固定受测与最终交付均无变化。 |
| 菜单/依赖 | 候选菜单 `341220～341227` 无冲突；父菜单 `341000`、G19 菜单 `341173` 存在。POM 仅声明项目内现有 `yudao-module-system`；复用现有 Spring、MyBatis-Plus、Flyway、项目锁及 Vue3 组件。 |
| 隔离环境 | 使用专用 `settlementlab`、`eng002g23-isolated`、`ENG002G23_*`、MySQL 8.4.13、独立 Redis 7.4 与 RabbitMQ；共享开发库和生产库未连接或写入。 |

CP-00 未触发 STOP-01～12，直接进入 CP-01。

## CP-01 数据库及核心业务（PASS）

- `V0011__sanitation_billing_customer_settlement.sql` 与附件 A 字节一致，SHA-256 `6c89f0f25deb90b233bd3a810476a9e5bc5e67d87b9cd23d446761679bc88d35`；菜单种子与附件 E 字节一致。V0001～V0010 原字节未变。
- `Target`/`Runner` 仅新增 `settlementlab`（`ENG002G23_*`、`eng002g23-isolated`、上限 11），旧目标上限及结构/历史校验保持。
- 隔离 MySQL 8.4.13 全新库完成 baseline 0 → 11 条 SQL 迁移 → validate → 重复 migrate `applied=0`；V0010 非空库的 44 张原表内容摘要和原 11 行历史保持不变，仅新增 V0011 三表与一条迁移；旧 `exceptionlab` 拒绝 V0011。
- V0011 生成列、4/5/5 个 CHECK、组合外键、唯一约束及非法状态共 17 项真实负向检查符合预期。
- 已实现三张新表 DO/Mapper/SQL、客户责任主体专用 grant、确认账单只读查询、独立收款/开票状态、追加日志、项目锁、锁后重授权、幂等、版本 CAS、READ_COMMITTED 写事务与 REPEATABLE_READ readOnly 查询事务。未修改 G19 账单/规则/依据/命令或 G21 口径。

CP-01 首次问题与复验：

1. 升级核对脚本首次把 V0010 历史误当作 10 行且表数预期为 42；实际历史含 baseline 0 共 11 行、V0010 库为 44 表。修正核对脚本后，旧 44 表、11 行历史及仅应用 V0011 均通过；业务迁移本身无需修复。
2. 保护夹具脚本首次输出二进制 `payload_sha256` 导致文本解码失败，随后又将 `SHA2` 结果二次 HEX；改为直接读取 HEX 后的存储摘要与原始 `SHA2` 比较后通过，原件始终未改写。
3. 领域规则单测首次把分页 offset 期望写成 100000（实际正确值为 99999）；修正断言后 4/4 PASS。首次失败输出保留在 Codex 会话记录，未重新制造日志。

## CP-02 业务接口与 Vue3 页面（PASS）

- 固定六个接口及三个 Controller 已实现：客户 scopes、月度账单列表、账单明细；客户授权历史/授权/撤销；运侧批量状态、日志、状态转换。所有 ID 与版本响应字符串化，金额/重量为精确十进制字符串，未知请求字段拒绝。
- 完成 `my-bills.vue`、`customer-grant.vue`、`SettlementPanel.vue`，并在 `ledger.vue` 原 G19 台账上仅增加状态批查及结算入口；原 G19 查询、金额、明细、依据与 Excel 导出保持。
- `pnpm ts:check` 与 `pnpm build:local` 均退出 0（3618 modules transformed）；菜单权限由后端服务再次强制校验，前端按钮不替代授权。

## CP-03 集中测试及实际联调（PASS）

- JUnit：`BillingSettlementRulesTest` 4/4、`SanitationBillingCustomerIntegrationTest` 3/3、`SanitationBillingCustomerSecurityTest` 3/3、`SanitationBillingSettlementConcurrencyTest` 4/4，共 14/14 PASS。
- 独立真实 Spring ApplicationContext 直接调用实际 CGLIB 领域 Service，15/15 权限用例 PASS；四个领域/访问 Bean 均为 AOP 代理，读写事务配置、`READ_COMMITTED`、`REPEATABLE_READ/readOnly` 与 `ProjectAccessApi.lockProject` 的 `MANDATORY` 已核查。
- 真实 HTTP 补验：14 项分页/越界/混合批量边界、原单付款后迟到补充仍为独立未支付状态、撤权后新请求 403、撤权前在途 REPEATABLE_READ 快照正常收尾。
- 真实项目行锁等待期间分别撤销项目成员资格与 `receipt` 动作菜单，锁后重授权均 403 且状态/版本/日志不变，恢复后原请求成功；数据库触发器使首写和已有状态更新的日志插入失败，均完整回滚，解除后同请求安全成功。
- 1,000 条确认账单规模集实测：客户页 1/页 20 中位 20.163/19.782 ms，详情 13.481 ms，100 条 batch 14.591 ms，G19 台账页 19.266 ms。实际 Mapper SQL 与 EXPLAIN 已保存；客户账单主表在 1,000 行同项目集上优化器选择约 1,024 行扫描并过滤到约 50 行，状态 batch 使用主键 range 100 行，未发现跨项目应用层全量加载。不得外推生产容量或 SLA。
- 原 G19 台账、明细、代表性 Excel 导出及 G21 原确认应收冒烟均通过，原确认应收保持 `203.52`。
- 44 张原业务表均有非空合成事实；G23 查询/状态操作前后 43 张表完整内容摘要不变，唯一差异为显式权限夹具 `sanitation_project_user` 的审计时间/恢复记录。INGEST 原件 87 字节，SHA-256 `e4adb10c7874c1ddf98cdedd7cbe104024834a3a0890c8fc6908307a890a0872` 前后一致且匹配原 `payload_sha256`。
- Microsoft Edge 125.0.2535.67 真实登录、客户授权/账单/明细/撤权清屏、运侧收款→开票→纠错与 3 条日志、受限账号仅显示开票动作均通过，共 7 张截图及实际请求/响应记录。

CP-03 首次失败、修复与复验：

1. 真实接口首次返回 500，根因是 `CustomerBillSql` Java 文本块把 `AND` 与 `EXISTS` 拼成 `ANDEXISTS`；修正 SQL 拼接并重新打包启动后，集成测试 3/3 通过。另补齐隔离运行账号缺失的项目锁最小 UPDATE 权限。
2. 隔离账号密码长度超出框架 4～16 位、测试用户名映射与夹具不一致，均属测试夹具问题；调整后复验通过，未降低业务输入或权限要求。
3. 并发首次失败源于 `performance_schema.data_locks` 只读观测权限不足，以及测试在等待锁前撤回成员导致 403 提前返回；补齐只读观测权限并按“请求先等待项目锁→等待期间撤权→释放”顺序修正后 4/4 通过。
4. 浏览器首次预览端口与构建的 `VITE_BASE_URL=48080` 不一致；改在同源 48080 运行。随后发现 Axios 拦截器把业务 403 拒绝为 `'error'`，前端仅按 HTTP 状态判断导致错误提示和 scopes 刷新不完整；按实际拦截器契约修复客户页、台账页、授权页与结算面板的失败清屏。日期输入关闭嵌套弹窗及多响应等待方式属驱动问题，修正后 Edge 全流程通过。
5. 独立 Spring 领域验证首次因 48080 与预览服务冲突失败；释放预览并强制临时端口后 15/15 通过。
6. 证据打包脚本首次把 `members.json` 应存在的断言写反；修正后 ZIP 含 98 个内容成员及 `members.json` 共 99 项，成员字节长度和 SHA-256 全部校验通过。

## CP-FINAL 固定受测与归档时交付 D1

- 固定实际受测 Commit：`f26b88eef25628b0441d2882ad1f4830ea965c18`；Tree：`46a107dd06d8c954cb9b8b0a2e8421d4075af5e5`。
- 归档时交付 D1：`7a5be72603618dd8e73f1e5cfe021f01b687133b`，Tree `e776876c6d3bf69ad565a7c6648dc9f4215e7c49`；相对固定受测仅修改四份交付文档。
- Draft PR [#55](https://github.com/weeleng/car_weight/pull/55)：目标 `master-jdk17`，归档时 Head `7a5be72603618dd8e73f1e5cfe021f01b687133b`，状态 `OPEN`、Draft、未合并，变更 39 条白名单路径。
- 私有证据 Commit `ba4ec537184307fdb060e1afa2f5ac6154864e76`，Tree `1384bfeb8fe920289d4d6b1a44c33b04bc83bd6c`，链接 `https://github.com/weeleng/car_weight_evidence/tree/ba4ec537184307fdb060e1afa2f5ac6154864e76/evidence/ENG-002G-23`；仅新增批准六路径。`SHA256SUMS` SHA-256 `a9ec9a74ebfd822552bf4d396bc57d24d82833f99e4a026d25e407dcfde6f2df`；ZIP SHA-256 `601ea74af965e878e000893f49ce984e9085eb8b8d457c014af14d6c827b12df`，831,474 字节，99 成员（98 个内容成员 + `members.json`）。
- 最终交付 D2 为本提交：固定受测后累计仅四份限定交付文档变化；业务、测试、V0011、POM、Vue 与固定受测代码 Tree 完全一致。
- 实际模型、耗时、Token 与费用记录：

证据打包快照 `2026-12-25T08:42:32Z`（Asia/Shanghai `2026-12-25T16:42:32Z`）；从 G23 指令进入 `2026-12-25T06:58:00Z` 起真实墙钟耗时 6272.679 秒（104.545 分钟，不代表模型有效推理时间）。实际会话可观测 provider `deepseek`、model alias `deepseek-flash`、reasoning effort `max`；上游精确 `DeepSeek-V4.1-Flash-1214` 后缀无法本机独立观测。截至快照的 Token 增量：input `212,563,454`、cached_input `211,383,168`、cache_write_input `0`、output `337,059`、reasoning_output `150,743`、total `212,900,513`；cached_input 与 reasoning_output 按提供方字段单列，未重复累计至 total。费用为 `UNKNOWN`（无法取得实际账单金额，未估算）。

最终状态：`REVIEW_PENDING`，不自行合并、关闭、验收批准或生产部署。
