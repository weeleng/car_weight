# ENG-002G-23 最终交付说明

当前状态：`REVIEW_PENDING`，等待 ChatGPT 工程主控限定独立复审。

## 固定锚点

| 项目 | 固定值 |
| --- | --- |
| 业务仓库 | `https://github.com/weeleng/car_weight` |
| 目标分支 | `master-jdk17` |
| 任务分支 | `engineering/eng-002g-23-bill-settlement` |
| 固定 Base / Tree | `5c82673c3ad8bf2229a2042bdac1958ce83763ac` / `77cd54465586a289f634a1acb8dec5e03d0b52b0` |
| 固定设计 / Tree | `26e2bc19620b605c98bc67febf92298f2138f878` / `b1422ee5dc34ae3fb9442a63ce3f146a7f9a95a2` |
| 固定受测 / Tree | `f26b88eef25628b0441d2882ad1f4830ea965c18` / `46a107dd06d8c954cb9b8b0a2e8421d4075af5e5` |
| 归档时交付 D1 | `7a5be72603618dd8e73f1e5cfe021f01b687133b` / Tree `e776876c6d3bf69ad565a7c6648dc9f4215e7c49` |
| 最终交付 D2 | 本提交；相对固定受测累计仅四份交付文档变化，代码 Tree 与固定受测一致 |
| 私有证据 | `ba4ec537184307fdb060e1afa2f5ac6154864e76` / Tree `1384bfeb8fe920289d4d6b1a44c33b04bc83bd6c`，`evidence/ENG-002G-23/` 六条新增路径 |
| Draft PR | [#55](https://github.com/weeleng/car_weight/pull/55)，目标 `master-jdk17`，归档时 D1 Head，`OPEN` / Draft / 未合并，39 条变更 |

## 实现范围

1. 客户责任主体专用账单授权：复用 RuoYi 用户、角色与权限，支持同账号多主体、同主体多账号、显式代次/有效区间、撤销历史及请求幂等；不把 grant 写成项目成员。
2. 产废单位月度账单：只读展示已确认普通、补充及签名调整账单，提供精确金额/计费重量、签名合计、独立收款/开票状态及最小化明细；不暴露规则原始快照或内部来源。
3. 运侧收款与开票：仅允许确认正金额账单标记线下收费或网银全额收款及外部实际开票；支付/开票独立；纠错需独立权限与必填原因，保留追加式前后快照日志。
4. 固定数据库与接口：V0011 三表；六个约定路径的后端接口；两个新 Vue3 页面及原台账的限定扩展；无新数据源、缓存、任务、外部服务或生产迁移。

## AC-01～24 结果

| AC | 结果 | 实际验证摘要 |
| --- | --- | --- |
| AC-01 | PASS | 固定 Base/Tree、设计七份摘要、39 条白名单、12,404 条保护路径、V0001～V0010 原字节、POM/依赖与旧台账均核查；无白名单外变更。 |
| AC-02 | PASS | MySQL 8.4.13 全新库 baseline0→11 迁移→validate→重复0；V0010 升级保留 44 表/11 行历史、仅应用 V0011；17 项负向约束通过；旧目标拒绝越界。 |
| AC-03 | PASS | JDK 17.0.21.1 / Maven 3.8.7 定向 44 模块构建成功；JDK17 后端真实启动；Vue TS 检查与 Vite 构建成功；菜单与真实登录通过。 |
| AC-04 | PASS | 管理员真实授权、同账号多主体及同主体多账号有效、客户无项目成员仍按 grant 读取；显式时间/版本历史正确。 |
| AC-05 | PASS | 非管理员、缺权限、跨项目、跨租户目标、错误主体、禁用账号授予、同租户合法撤销及历史保护均实测；拒绝无写入。 |
| AC-06 | PASS | 授权/撤销/再授权历史、同请求重放、异内容/actor 冲突、旧撤销不关闭新代、撤销后列表 403、撤权前真实在途 REPEATABLE_READ 快照正常收尾均通过。 |
| AC-07 | PASS | scopes、列表、COUNT、合计、详情、行均按租户/项目/主体/grant 约束；跨主体、跨项目、跨租户、无 grant、撤权均拒绝；客户不能访问原 G19 接口；真实 Spring 直接调用 Service 同样拒绝。 |
| AC-08 | PASS | 仅显示 CONFIRMED；普通/补充/正负调整精确独立；DRAFT/VOID 不显示且猜 ID 404；主体快照、账期、重量/金额和最小化字段正确。 |
| AC-09 | PASS | 分页 1..100、页码与最大上限、COUNT/汇总一致、稳定排序、100 项批量上限、重复/空/跨域混合批量整体拒绝且无数据，14 项边界实测通过。 |
| AC-10 | PASS | 确认正额无状态读取为逻辑 v0/0/0 且不插入；非确认/非正额不适用并拒绝标记；原单付款后迟到补充仍独立 v0 未支付，不自动抵扣。 |
| AC-11 | PASS | 收款、开票、纠错权限分离；项目非管理员、跨项目、跨租户、客户直接写、仅纠错、仅动作无 query 均 403 无副作用；真实 Service 直接调用也拒绝。 |
| AC-12 | PASS | 线下收费/网银转账精确标记；金额只取确认 bill；拒绝客户端金额/状态、未来日期与错误字段；日志 actor/date/method/amount/before/after 一致。 |
| AC-13 | PASS | 未支付可标记外部开票；支付/开票双向独立；空参考合法、未来/非法日期与错字段拒绝；原 bill/run/line 不变。 |
| AC-14 | PASS | RESET_PAID/RESET_INVOICED 均需 correct 与原动作权限，清对应元数据且不改另一状态；原日志保留；无退款、红冲或删除接口。 |
| AC-15 | PASS | 同请求并发仅一次写入；同内容同 actor 重放原历史结果；状态改变后仍返回原 after；异内容/动作/actor/目标 409；撤权后重放拒绝。 |
| AC-16 | PASS | 不同 request 同版本并发仅一成功，另一 409，仅一条日志；不同账单独立；首写唯一且无孤儿；版本递增。 |
| AC-17 | PASS | 数据库可观测项目行锁等待期间撤项目成员与 `receipt` 菜单权限，锁后均 403、状态/版本/日志不变，恢复后同请求成功；真实 Spring 代理与事务隔离已核查。 |
| AC-18 | PASS | MySQL 触发器令首写及已有状态更新后的日志插入失败，事务完整回滚且无版本差/孤儿；解除后同请求成功；授权写失败与锁后权限场景无部分区间。 |
| AC-19 | PASS | 44 张原业务表均为非空合成事实；查询/标记/纠错/授权前后 43 表完整内容摘要一致，唯一差异为显式权限夹具审计记录；INGEST 87 字节原件及 SHA-256 前后一致并匹配原字段。 |
| AC-20 | PASS | Edge 125.0.2535.67 完成客户授权/账单/明细/撤权清屏、运侧台账/收款/开票/纠错/日志、受限账号动作门控；7 张截图、实际请求与网络 403 记录通过。 |
| AC-21 | PASS | 1,000 条确认账单真实 API 分页/COUNT/汇总/100 项 batch/约 1,000 条 G19 页通过；实际 Mapper SQL 与 EXPLAIN 固定。主表小规模扫描客观记录，未跨项目全量加载；不代表生产容量或 SLA。 |
| AC-22 | PASS | G19 台账、明细、原 Excel 导出及 G21 原确认应收 `203.52` 真实冒烟一致；G19/G21 源码和原口径未修改，未重跑未受影响历史全量验收。 |
| AC-23 | PASS | 模型实际为 provider `deepseek` / `deepseek-flash` / effort `max`，上游精确 1214 后缀限制如实记录；墙钟、Token 与费用 UNKNOWN 固定。 |
| AC-24 | PASS | 固定受测 `f26b…`、D1 `7a5be…` 与最终 D2 本提交累计仅四文档差异；私有证据 `ba4ec…` 六路径、ZIP 99 成员、`SHA256SUMS`、Draft PR #55 目标/Head/状态与实际 39 路径均已回读固定。 |

## STOP-01～12

全部停止条件均未形成未关闭阻断。STOP-09 下记录并复验关闭了真实 SQL 拼接和前端业务错误清理两项实现缺陷，以及若干隔离夹具/驱动问题；STOP-03/04/05/06 性质缺陷未发现，未修改验收口径。其余 STOP 均为“未触发”，详见私有证据 `acceptance.md`。

## 构建、运行和验证

- 数据库：隔离 MySQL 8.4.13；Flyway 11.20.3；`settlementlab` 迁移、升级、负向约束与重复迁移验证通过。
- 后端：JDK `17.0.21.1`、Maven `3.8.7`；`mvn -o -pl yudao-server -am -DskipTests package` BUILD SUCCESS，真实 JDK17 应用运行并完成 HTTP/锁/故障注入验证。
- 前端：Node `v24.24.0`、pnpm `10.33.2`；`pnpm ts:check` 和 `pnpm build:local` 成功。
- 浏览器：Windows Microsoft Edge `125.0.2535.67`，真实登录与同源回环联调。
- 自动测试：JUnit 14/14、真实 Spring 直接领域调用 15/15、补充边界/并发/保护检查均 PASS。

## 限制

- 所有性能数据来自 1,000 条合成隔离数据，不作为生产容量或性能 SLA。
- 上游模型精确版本后缀无法本机独立观测；实际会话 provider/model/effort 已核实。
- 本地无供应商实际账单金额，费用为 `UNKNOWN`，未估算。
- 继承 G12～G22 历史限制、未批准技术决定与 BLOCK-001～007；不包含生产迁移、部署、在线支付、银行/发票 API、自动核销或 G24。

## 模型、耗时与 Token

证据打包快照 `2026-12-25T08:42:32Z`（Asia/Shanghai `2026-12-25T16:42:32Z`）；从 G23 指令进入 `2026-12-25T06:58:00Z` 起真实墙钟耗时 6272.679 秒（104.545 分钟，不代表模型有效推理时间）。实际会话可观测 provider `deepseek`、model alias `deepseek-flash`、reasoning effort `max`；上游精确 `DeepSeek-V4.1-Flash-1214` 后缀无法本机独立观测。截至快照的 Token 增量：input `212,563,454`、cached_input `211,383,168`、cache_write_input `0`、output `337,059`、reasoning_output `150,743`、total `212,900,513`；cached_input 与 reasoning_output 按提供方字段单列，未重复累计至 total。费用为 `UNKNOWN`（无法取得实际账单金额，未估算）。

本交付保持 `REVIEW_PENDING`，不得自行合并、关闭任务或解除生产阻断。

## 私有证据摘要

- 链接：`https://github.com/weeleng/car_weight_evidence/tree/ba4ec537184307fdb060e1afa2f5ac6154864e76/evidence/ENG-002G-23`
- `SHA256SUMS` SHA-256：`a9ec9a74ebfd822552bf4d396bc57d24d82833f99e4a026d25e407dcfde6f2df`
- `validation-evidence.zip`：831,474 字节，SHA-256 `601ea74af965e878e000893f49ce984e9085eb8b8d457c014af14d6c827b12df`，99 成员（98 内容成员 + `members.json`）。
