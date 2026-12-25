# ENG-002G-22 最终交付

当前状态：`REVIEW_PENDING`。本交付等待 ChatGPT 工程主控独立审核，项目负责人保留验收、合并与关闭决定；不转为正式 PR，不合并、不关闭任务、不执行生产迁移或部署。

## 固定工程锚点

| 项目 | 固定值 |
| --- | --- |
| 业务仓库 | `https://github.com/weeleng/car_weight` |
| 正式目标分支 | `master-jdk17` |
| 任务分支 | `engineering/eng-002g-22-exception` |
| 固定 Base | `8127be05baa5651cda584f64fae85cc79de19e20`（Tree `b6af0c479aa70abb0537072a27430469d81731ff`） |
| 固定设计归档 | `731aea5b5f210bb49c8600a549dee177272a797c`（Tree `f474ccc1a9a7277023680d248965b74f61a05d4c`） |
| 固定受测 Commit | `bb4d7f2b356135a281702bd2c09c873ed8f57ac1` |
| 固定受测 Tree | `41d31ff64eed56d7de466aa3eb9e4ca33eda9083` |
| Draft PR | [#54](https://github.com/weeleng/car_weight/pull/54)，目标 `master-jdk17` |
| 私有证据 Commit / Tree | `ee95eb146edba5fe4b859dc9023620b780940868` / `a335d25afdc33ea361add874241269173ba40d84` |
| 恢复入口 | [chatgpt-recovery-handoff.md](chatgpt-recovery-handoff.md) |

固定受测后只修改四份允许文档：`CHECKPOINT.md`、`DELIVERY.md`、`EVIDENCE.md`、`chatgpt-recovery-handoff.md`。所有业务代码、测试代码、迁移、菜单 seed 和构建配置与固定受测提交保持一致。

## 实施结果

- 在现有 `sanitation-event-biz` 内实现运营异常事件、状态机、请求幂等、并发版本控制、项目锁后重授权、活动事件防重及追加式处理历史；通过公开 `OperationExceptionSourceApi` 读取 operation 领域事实，不跨模块访问内部 DO/Mapper/Biz。
- 按现有 G15/G17/G18 口径只读发现称重、任务、任务对象和交付异常候选；没有新增重量阈值、自动扫描、规则引擎或工单调度。
- 固定 V0010 新增 `sanitation_operation_exception` 与 `sanitation_operation_exception_log` 两表；V0001～V0009 原字节保持不变，`exceptionlab` 及既有目标版本上限和校验均已验证。
- 提供六个固定 HTTP 接口及异常待办、异常事件管理两个真实 Vue3 页面；保留平台登录、权限、菜单、Element Plus、弹窗与分页组件，不引入模拟接口或静态假数据。
- 异常事件与原业务事实独立；关闭或误报处理不修改称重、任务、交付、账单、INGEST 或其他历史事实。

## 验收与停止条件

| 条件 | 结果 | 摘要 |
| --- | --- | --- |
| AC-01 | PASS | Base/Tree、固定归档与摘要、34 条白名单（29A/5M）、12,376 条保护路径及 V0001～V0009 原字节核查通过。 |
| AC-02 | PASS | 隔离 MySQL 8.4.13 空库与 V0009 升级均经 Runner；空库 10 条迁移、重复 migrate 0；旧目标仍拒绝越上限。 |
| AC-03 | PASS | JDK 17.0.21.1 / Maven 3.8.7 定向 reactor 44 模块 BUILD SUCCESS；TS 检查、Vite 构建、真实 JDK17 启动、菜单/认证/HTTP 均通过。 |
| AC-04 | PASS | 称重最新审核版本、NEEDS_EVIDENCE、未审核质量 flags、接受未解决、EXCLUDED、正常覆盖旧异常及上海收件日边界全部通过。 |
| AC-05 | PASS | 任务状态/数据库截止时间/计划截止边界及任务对象状态、active、结果、父子项目和本地自然日全部通过。 |
| AC-06 | PASS | 交付仅取最新有效接收修订，无法计算/待对账与精确严格超阈值分离；等于阈值、负差、零/未知差/分母和旧修订边界均通过。 |
| AC-07 | PASS | 强制项目/来源/左闭右开范围、31 天上限、分页上限、稳定排序、连续摘要与全部非法输入拒绝通过。 |
| AC-08 | PASS | 人工与来源候选登记、服务器快照回读、摘要变化/来源消失/错误来源拒绝及主日志零副作用通过。 |
| AC-09 | PASS | 同源并发创建仅一条活动事件；数据库唯一约束真实拒绝重复活动行；合法后续独立事件保留历史。 |
| AC-10 | PASS | 创建与转换同 requestId 同内容幂等，不同内容/动作/操作者冲突；故障回滚后同请求可安全重试。 |
| AC-11 | PASS | 全部合法状态路径、NOTE/RESUME、终态、非法跃迁、同版本并发仅一成功及每步版本+1/日志一条通过。 |
| AC-12 | PASS | 真实项目行锁等待期间分别撤项目、撤处理权限、撤来源权限，锁后均拒绝且无副作用，恢复后重试成功。 |
| AC-13 | PASS | 真实隔离触发器令日志插入失败时，创建主行及状态更新均完整回滚；解除故障同请求复验成功。 |
| AC-14 | PASS | 真实账号验证同租户跨项目、跨租户、跨来源 ID 猜测与人工隔离；403 无数据且创建/转换无写入。 |
| AC-15 | PASS | 异常模块与来源双向、WEIGHING/DELIVERY 组合、创建/处置/关闭分离、撤权后请求拒绝均通过。 |
| AC-16 | PASS | 真实 Spring CGLIB 领域代理与真实安全服务验证 14 个用例；外层 RR 只读/RC 写事务、MANDATORY 及项目/来源授权全部通过。 |
| AC-17 | PASS | 车辆调拨后历史事件快照/归属/日志不变，旧新项目双向隔离；来源恢复或事件关闭均不自动修正原业务。 |
| AC-18 | PASS | 42 张既有表均为非空合成事实，G22 操作前后完整行数与内容摘要一致；INGEST 87 字节原件及 SHA-256 前后一致并匹配原件摘要。 |
| AC-19 | PASS | Windows Edge 真实登录、两菜单、候选筛选、已有事件入口、登记/状态/历史、人工登记/筛选、10,000 条分页、403 与截图证据通过。 |
| AC-20 | PASS | 12,000 来源记录（三类）与 1,000 事件；真实分页耗时称重 142ms、任务 22ms、交付 35ms、事件 20ms，EXPLAIN 与实际有界项目扫描如实记录，不外推生产容量。 |
| AC-21 | PASS | 仅 G22 白名单变化；称重审核、收运任务、交付记录原查询正向冒烟，INGEST/Outbox/Inbox 与原业务事实保持不变；无费用/定位写入。 |
| AC-22 | PASS | 固定受测、四文档限定差异、六条证据、ZIP/members/SHA256SUMS、Draft PR #54、REVIEW_PENDING 与模型/Token/耗时记录均可回读；费用 UNKNOWN。 |

| STOP | 状态 | 记录 |
| --- | --- | --- |
| STOP-01 | 未触发 | 远端 Base/Tree、归档、分支与固定受测一致。 |
| STOP-02 | 未触发 | 仅使用 `eng002g22-isolated` MySQL 8.4、专用 UUID、TLS、UTC 与独立 Redis/Rabbit；未触共享库/生产。 |
| STOP-03 | 未触发 | 原计量、任务、交付口径及历史事实未被改写。 |
| STOP-04 | 未触发 | 白名单与既有依赖足够，无新增基础设施或技术决定缺口。 |
| STOP-05 | 未触发 | V0010 与附件 A 字节一致，Runner 结构/历史上限通过，保护事实完好。 |
| STOP-06 | 未触发 | 未发现实际越权、活动事件重复、幂等错误、状态/事务不完整。 |
| STOP-07 | 未触发 | 构建、启动、隔离环境及必要证据均实际取得。 |
| STOP-08 | 未触发 | 会话实际 provider=`deepseek`、model=`deepseek-flash`、effort=`max`；上游精确版本后缀不可独立观测，已如实记录。 |
| STOP-09 | 出现失败并已复验关闭 | 首次失败来自隔离配置与测试驱动；保留全过程，逐项排除/修正后集成 6/6、权限 4/4、一致性 7/7、单元 10/10 与浏览器全通过，未以 mock 或降低口径通过。 |
| STOP-10 | 未触发 | 固定受测后仅四份允许文档变化；证据成员与摘要可核验，无凭据或生产边界问题。 |
| STOP-11 | 未触发 | 未超出一期业务与状态范围，无外部支付、开票、通知或生产接入。 |
| STOP-12 | 未触发 | 必要证据、独立 Spring/浏览器验证与隔离能力均可取得。 |

## 模型、计量与限制

- 负责人指定：`DeepSeek-V4.1-Flash-1214`，Provider `deepseek`，Model `deepseek-flash`，Reasoning effort `max`。
- CP-00 实际会话可观测值为 `session_meta.model_provider=deepseek`、`turn_context.model=deepseek-flash`、`turn_context.effort=max`；后续 G22 token 记录模型均为 `deepseek-flash`。供应商上游 `V4.1-Flash-1214` 精确后缀无法在本机独立观测，按批准方式记录限制，未触发 STOP-08，未记录任何凭据。
- 实际耗时、可观测 Token 与费用：见 [EVIDENCE.md](EVIDENCE.md)。运行环境未提供账单金额，费用固定记为 `UNKNOWN`。
- 继承 G12～G21 全部有效限制、BLOCK-001～007、未批准正式技术决定、原始计量/审核/归属保护和生产约束；本任务不包含 G23、生产迁移、生产部署、银行/支付/自动开票或历史阻断解除。

最终状态：`REVIEW_PENDING`。
