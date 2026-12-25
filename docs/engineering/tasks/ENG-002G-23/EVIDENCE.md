# ENG-002G-23 证据说明

本任务只使用固定设计附件、当前任务与直接依赖；未重复执行 G12～G22 全量审核或未受影响历史测试。

## 证据入口与结构

私有证据固定于 `car_weight_evidence` Commit `ba4ec537184307fdb060e1afa2f5ac6154864e76`，Tree `1384bfeb8fe920289d4d6b1a44c33b04bc83bd6c`，仅新增 `evidence/ENG-002G-23/` 六条路径：`acceptance.md`、`environment.json`、`implementation-manifest.tsv`、`protected-files.tsv`、`validation-evidence.zip`、`SHA256SUMS`。`SHA256SUMS` SHA-256 为 `a9ec9a74ebfd822552bf4d396bc57d24d82833f99e4a026d25e407dcfde6f2df`；ZIP 为 831,474 字节、SHA-256 `601ea74af965e878e000893f49ce984e9085eb8b8d457c014af14d6c827b12df`，含 98 个内容成员与 `members.json` 共 99 项。

`validation-evidence.zip` 包含：

- `results/`：全新/升级迁移、17 项负向约束、保护前后摘要、实际 Mapper SQL 与 EXPLAIN、1,000 条规模耗时、额外边界/在途快照、G19/G21 冒烟、真实 Spring 领域权限、浏览器汇总。
- `logs/`：最终 Maven/Vue/Runner 构建、JUnit 失败与通过、浏览器失败与通过、Runner 迁移日志。
- `scripts/` 与 `java/`：无凭据的隔离初始化、迁移、接口、保护、并发、浏览器及领域验证脚本。
- `screenshots/`：7 张真实 Edge 截图；`exports/g19-export.xlsx`：原 G19 代表性导出。
- `members.json`：逐项记录成员路径、原始字节长度与 SHA-256；外层 `SHA256SUMS` 覆盖其余五个外层文件。

## 关键实测

### 迁移与结构

- 全新 MySQL 8.4.13：history 含 baseline 0 与 V0001～V0011 共 12 行；47 张 sanitation 表；三新表 CHECK 4/5/5；重复 migrate 输出 `applied=0 target=null`。
- V0010 升级：升级前 44 表均有快照；仅新增 V0011 三表，原 44 表行数与完整内容摘要一致，原 11 行历史不变；`exceptionlab` 仍以退出码 2 拒绝 V0011。
- 负向约束：生成 `active_marker=1`、关闭后为 NULL；非法版本、区间、组合外键、删除标记、重复活动授权、重复账单、非法动作、零金额、非连续版本与重复请求均被 MySQL 拒绝。

### 权限、并发与事务

- JUnit 文件：`SanitationBillingCustomerIntegrationTest` 3/3、`SanitationBillingCustomerSecurityTest` 3/3、`SanitationBillingSettlementConcurrencyTest` 4/4，对应 surefire XML 原样归档。
- 真实 Spring 直接调用 15/15 PASS：四个 Bean 均为 AOP 代理；读取事务为 `REPEATABLE_READ/readOnly`，写入为 `READ_COMMITTED`，rollbackFor 为 Exception；`lockProject` 为 MANDATORY。直接调用缺 grant、缺客户/运侧权限、跨项目、非管理员等场景均在 Service 层返回 403/404。
- 真实项目行锁：数据库 `performance_schema.data_locks` 观测到等待；等待期间撤项目成员或动作菜单后均 403，状态/版本/日志零变化；恢复后同请求成功。
- 真实日志故障：隔离触发器让首写及更新后的日志失败，均返回非零业务结果且状态/日志回滚；解除后同请求成功。
- 幂等/并发：同请求并发生成一条日志并返回同一版本；同版本不同请求仅一成功；不同账单独立；不同 actor/内容/动作均 409。
- 在途一致性：持独占元数据锁启动客户查询，待其建立快照并等待后完成撤权；在途请求仍返回撤权前 5 行，新请求返回 403。

### 原业务事实保护

- 隔离库准备 44 张原业务表非空合成事实（包括称重、审核、收运、交付、G19 计费、定位、运营异常、INGEST/Outbox/Inbox），查询/标记/纠错/授权后重算行数与确定性 dump 摘要。
- 43 表摘要完全一致；`sanitation_project_user` 仅因 AC-17 显式权限夹具撤权/恢复留下审计更新时间，已单列并确认权限恢复有效。
- `sanitation_ingest_event.raw_payload` 为 87 字节，计算 SHA-256 与原 `payload_sha256` 均为 `e4adb10c7874c1ddf98cdedd7cbe104024834a3a0890c8fc6908307a890a0872`，前后一致。
- V0001～V0010 SHA-256 全部保持；固定受测代码未修改称重、审核、任务、交付、G19 账单/规则/依据或原始日志。

### 规模 SQL、浏览器与直接影响

- 1,000 条确认账单（项目 `23204`、主体 `23305`、账期 `2026-12`）真实 HTTP：页 1 中位 20.163 ms，页 20 为 19.782 ms，详情 13.481 ms，100 项批量 14.591 ms，G19 台账页 19.266 ms。
- 实际捕获 SQL（无手工简化）及 `EXPLAIN FORMAT=JSON` 固定在 `results/actual-sql-plans.json`。客户列表/COUNT/汇总在 1,000 行同项目集上主表 `type=ALL`、约扫描 1,024 行、过滤后约 50 行，候选 `uk_scope`/`ix_producer` 可见；batch 使用主键 `range` 100 行；关联 run/settlement 为 ref/eq_ref，未出现跨项目应用层全量加载。
- Edge 125 真实浏览器完成客户授权、查询、明细、撤权清屏，运侧收款→开票→纠错及 3 条日志，受限账号仅显示开票动作；7 张截图及脱敏请求/响应/网络记录固定。
- G19 台账 8 条、原计费 `198.52`、调整 `5.00`、应收 `203.52`；原 Excel 4,085 字节且包含原表头与账单值；G21 BILLING 冒烟返回 `198.52/5.00/203.52`，类型确认计数 2/1/3。

## 首次失败、修复与复验

| 类别 | 首次实际结果 | 处理与最终结果 |
| --- | --- | --- |
| 规则单测 | 分页 offset 断言错误（期望 100000，实际 99999） | 修正断言；4/4 PASS。首次工具输出未被后续日志覆盖，已在会话记录保留，不伪造独立文件。 |
| 升级夹具脚本 | 误判 V0010 表数/历史行数 | 按数据库实际 44 表、11 行（含 baseline）核对；升级验证通过。 |
| 保护夹具脚本 | 二进制 SHA 解码失败、二次 HEX | 改为 HEX 读取并比较；原件摘要前后一致。 |
| 隔离登录夹具 | 密码超框架 16 位、用户名映射不一致 | 修正合成夹具；真实登录与 JUnit 通过。 |
| 业务实现 | `CustomerBillSql` 产生 `ANDEXISTS`，客户接口 500 | 修复 Java 文本块拼接；重新构建/启动后集成 3/3。 |
| 并发测试 | 缺 `data_locks` 只读权限；测试撤权时序早于锁等待 | 补只读观测权限并修正测试时序；并发 4/4。 |
| 前端实现 | Axios 业务 403 被拒绝为 `'error'`，旧实现未完整清屏/刷新 scopes | 修正四份前端文件的业务错误清理与重试；TS/Vite 构建及 Edge 全流程通过。 |
| 浏览器驱动 | 预览端口、嵌套弹窗 Escape、多响应等待/上下文资源问题 | 同源 48080、日期输入与响应等待方式修正；attempt-06 PASS。 |
| 领域验证 | 首轮与预览争用 48080 | 释放预览并强制临时端口；15/15 PASS。 |
| 证据打包 | `members.json` 是否存在断言写反 | 修正为必须存在且 98 内容成员 + 清单共 99 项；外层 `SHA256SUMS` 与 ZIP 全部校验通过。 |

所有日志仅含隔离合成数据，不含密码、认证 Token、API Key 或数据库凭据。原始 Spring 调试日志不作为公开证据。

## 模型、耗时与 Token

证据打包快照 `2026-12-25T08:42:32Z`（Asia/Shanghai `2026-12-25T16:42:32Z`）；从 G23 指令进入 `2026-12-25T06:58:00Z` 起真实墙钟耗时 6272.679 秒（104.545 分钟，不代表模型有效推理时间）。实际会话可观测 provider `deepseek`、model alias `deepseek-flash`、reasoning effort `max`；上游精确 `DeepSeek-V4.1-Flash-1214` 后缀无法本机独立观测。截至快照的 Token 增量：input `212,563,454`、cached_input `211,383,168`、cache_write_input `0`、output `337,059`、reasoning_output `150,743`、total `212,900,513`；cached_input 与 reasoning_output 按提供方字段单列，未重复累计至 total。费用为 `UNKNOWN`（无法取得实际账单金额，未估算）。

最终独立审核入口已固定于 [chatgpt-recovery-handoff.md](chatgpt-recovery-handoff.md)。当前状态保持 `REVIEW_PENDING`。
