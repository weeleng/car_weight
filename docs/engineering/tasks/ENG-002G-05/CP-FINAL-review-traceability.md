# 主控审查发现追踪

以下项目均开放。补证接受限本阶段授权范围。

| 项 | 固定历史来源 | 终审登记 |
|---|---|---|
| CP01-R01 | PENDING；终端到设备授权候选，未证明来源真实性；CP-03 核查源身份稳定性；供应商提供签发及真实性证据。[原文](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/docs/engineering/tasks/ENG-002G-05/CP-02-review-traceability.md) | 外部 UID/来源与设备证明缺 |
| CP01-R02 | BLOCKED；上下文和认证无权证明 T1；CP-04 真实事务及回执证据。[原文](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/docs/engineering/tasks/ENG-002G-05/CP-02-review-traceability.md) | 真实隔离 T1 已有，正式权威签发待验 |
| CP01-R03 | NOT_RUN；授权两个终端及保持同一源身份的模拟；CP-03 并发及跨请求去重，生产数据库另验。[原文](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/docs/engineering/tasks/ENG-002G-05/CP-02-review-traceability.md) | 实际 MySQL 并发实证，跨服务链仍待 |
| CP01-R04 | 候选设计与模拟 PASS；真实鉴权仍 NOT_RUN；后续正式认证、部署与租户实证。[原文](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/docs/engineering/tasks/ENG-002G-05/CP-02-review-traceability.md) | HTTP HMAC 只属实验，正式 Bearer 未验 |
| CP01-R05 | OPEN；候选上下文逐条关联及整批授权原则；CP-04/05 验证完整提交响应一一对应。[原文](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/docs/engineering/tasks/ENG-002G-05/CP-02-review-traceability.md) | 逐条批次完整链未执行 |
| CP01-R06 | PENDING；来源、投影及终端附录独立；供应商原件样例及可信投影比对。[原文](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/docs/engineering/tasks/ENG-002G-05/CP-02-review-traceability.md) | 可信原件与投影映射待供应商 |
| CP02-R01 | 六类时态反例，真实多表绑定链待验。[原文](https://github.com/weeleng/car_weight/blob/210a36c5e53f702703a681fa7f16127df1765f1e/docs/engineering/tasks/ENG-002G-05/CP-03-review-traceability.md) | 时态规则只阶段模拟，数据库完整授权链待验 |
| CP02-R02 | 上下文绑定要求，真实互认、签名、受众、有效期及防重放 NOT_RUN。[原文](https://github.com/weeleng/car_weight/blob/210a36c5e53f702703a681fa7f16127df1765f1e/docs/engineering/tasks/ENG-002G-05/CP-03-review-traceability.md) | 上下文 HMAC 局部，服务互认、防重放未验 |
| CP02-R03 | 真实令牌签发、校验和撤销传播 NOT_RUN。[原文](https://github.com/weeleng/car_weight/blob/210a36c5e53f702703a681fa7f16127df1765f1e/docs/engineering/tasks/ENG-002G-05/CP-03-review-traceability.md) | 令牌生命周期与撤销传播未实测 |
| CP02-R04 | 批量预检及实际线程单条/批次竞争为模型验证，真实并发授权和无部分副作用待 CP-04。[原文](https://github.com/weeleng/car_weight/blob/210a36c5e53f702703a681fa7f16127df1765f1e/docs/engineering/tasks/ENG-002G-05/CP-03-review-traceability.md) | 批次授权与持久副作用组合未验 |
| CP03-R01 | U64 差异，历史发行保留值与 HTTP 表示不同，正式选择 PENDING。[原文](https://github.com/weeleng/car_weight/blob/840538d583fd507de74d801610f9fe674191cc7f/docs/engineering/tasks/ENG-002G-05/CP-04-review-traceability.md) | HTTP 表示与历史发行保留值差异继续审批 |
| CP03-R02 | MySQL 独立多连接及多进程实证；正式 Gateway/INGEST 多实例仍未执行。[原文](https://github.com/weeleng/car_weight/blob/840538d583fd507de74d801610f9fe674191cc7f/docs/engineering/tasks/ENG-002G-05/CP-04-review-traceability.md) | 隔离 MySQL 实证已取得，正式 Spring 待验 |
| CP03-R03 | 合成授权锁行，真实服务间传播和授权栅栏仍开放。[原文](https://github.com/weeleng/car_weight/blob/840538d583fd507de74d801610f9fe674191cc7f/docs/engineering/tasks/ENG-002G-05/CP-04-review-traceability.md) | 同库合成栅栏已测，真实传播待验 |
| CP03-R04 | SQLite 部分结果和响应丢失，正式批量及契约待验。[原文](https://github.com/weeleng/car_weight/blob/840538d583fd507de74d801610f9fe674191cc7f/docs/engineering/tasks/ENG-002G-05/CP-04-review-traceability.md) | 批次模型证据，集成未验 |
| CP04-R01 | 真实隔离 MySQL COMMIT 确认补证，见补证表。[原文](https://github.com/weeleng/car_weight/blob/34992eb0d7f6fdf9b5314c8f6b98dc1f8499e0e3/docs/engineering/tasks/ENG-002G-05/CP-05-review-traceability.md) | 真实代理确认拦截补证，TLS 与任意中断缺 |
| CP04-R02 | 真实独立 Broker 恢复和 Confirm 丢失；组合故障仍待。[原文](https://github.com/weeleng/car_weight/blob/34992eb0d7f6fdf9b5314c8f6b98dc1f8499e0e3/docs/engineering/tasks/ENG-002G-05/CP-05-review-traceability.md) | 真实独立 Broker 原卷及确认故障证据，组合链缺 |
| CP04-R03 | HTTP→MySQL 和 RabbitMQ 分别实测，完整组合链 NOT_RUN。[原文](https://github.com/weeleng/car_weight/blob/34992eb0d7f6fdf9b5314c8f6b98dc1f8499e0e3/docs/engineering/tasks/ENG-002G-05/CP-05-review-traceability.md) | HTTP/MySQL 和 RabbitMQ 分开，缺组合 |
| CP04-R04 | 20 轮持锁提交、20 次撤销后入口拒绝；真实授权传播待。[原文](https://github.com/weeleng/car_weight/blob/34992eb0d7f6fdf9b5314c8f6b98dc1f8499e0e3/docs/engineering/tasks/ENG-002G-05/CP-05-review-traceability.md) | 合成版本锁与旧授权入口拒绝实证，正式权限缺 |
| CP04-R05 | MySQL 1213 与 1205 实证；正式平台重试待。[原文](https://github.com/weeleng/car_weight/blob/34992eb0d7f6fdf9b5314c8f6b98dc1f8499e0e3/docs/engineering/tasks/ENG-002G-05/CP-05-review-traceability.md) | 1213 与 1205 实测，部署重试待验 |
| CP04-R06 | HTTP U64 最大值实测，历史发行保留值、发行域及供应商 UID 映射 PENDING。[原文](https://github.com/weeleng/car_weight/blob/34992eb0d7f6fdf9b5314c8f6b98dc1f8499e0e3/docs/engineering/tasks/ENG-002G-05/CP-05-review-traceability.md) | 发行策略、发行域、UID 待外部和批准 |
| CP05-R01 | [本次授权第 0 节](TASK.md) | MySQL 仅已知未转发与真实 OK 丢失，TLS、正式驱动和其它路径 NOT_RUN |
| CP05-R02 | [本次授权第 0 节](TASK.md) | 单 Broker 原卷已测，MySQL Relay 和 BUSINESS T2 未组合 |
| CP05-R03 | [本次授权第 0 节](TASK.md) | HTTP 探针为实验 payload/HMAC，正式接口及 Spring 未验 |
