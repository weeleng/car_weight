# 负责人七项限定专项详细设计批准

批准编号索引沿用 HTTP-01、02、04、05、08、11、12，以本任务固定记录和负责人原文联合定位。APR-GOV-006 是前序启动授权，现有 APR-GOV 仅为治理记录；本次不分配新 APR 号或全局状态。

2026-12-08 Asia/Shanghai，项目负责人当前会话签署，审查基线 `65a1c47d17b674f6655b095dd1b5cbbf76ccb182`。批准适用于原文所列结构，不构成实施授权。材料归档经主控核查及治理 PR 合并进入正式目标；未来开工仍须负责人单独授权。改变生效约束需 ACR，扩大每项范围须另行审批。

## 负责人批准原文

作为项目负责人，依据正式基线 65a1c47d17b674f6655b095dd1b5cbbf76ccb182 及 PR #31 归档审批材料，我作出以下限定结构性技术决定：

HTTP-01 设备协议与 HTTP 契约分离：批准上文限定范围（独立协议边界、原件保留、转换追溯）

HTTP-02 API 路径及版本结构：批准上文限定范围（路径主版本、显式消息版本、独立设备版本）

HTTP-04 基础数据线格式：批准上文限定范围（UTF-8 JSON、U64 字符串、整数克、带偏移时间等限定表示规则）

HTTP-05 原件编码及摘要：批准上文限定范围（Base64、解码后 SHA-256；不批准8192字节上限）

HTTP-08 响应结构与错误分层：批准上文限定范围（HTTP 与业务结果分离；不批准权威状态语义）

HTTP-11 版本兼容及演进原则：批准上文限定范围（显式版本、破坏性变更升级、禁止隐式降级）

HTTP-12 分层验收标准：批准上文限定范围（静态、编解码、HTTP、认证、事务、设备及生产分别验收）

上述批准严格遵守各项排除范围。DEC-001、DEC-017 及其他完整正式 DEC 不自动转为 APPROVED；HTTP-03、06、07、09、10、身份发行、认证授权、权威状态、可靠事务、权威回执和设备释放继续待联合审批。不得冻结正式协议、实施正式代码或解除 BLOCK。请准备最小审批持久化及首批正式软件开发授权材料。

## HTTP-01

APPROVED_LIMITED（本记录局部用语）。

> HTTP-01 设备协议与 HTTP 契约分离：批准上文限定范围（独立协议边界、原件保留、转换追溯）

批准：

- 设备通信与平台 HTTP 契约分离。
- Android/PDA 统一平台 HTTP 结构。
- 原始字节保留及转换追溯。
- 原件与解析投影分离。
- 平台基础结构不绑定供应商设备字节布局。

不批准：

- VWCP 正式字节布局。
- 设备消息类型定版。
- 设备身份发行。
- 权威保全、签发及释放语义。

关联 C-01/04/06；ADR-012/013/027；DEC-001/002/003/004。仅结构、原件与投影分离及适配器 SPI；设备供应商接口、发行/保全/释放仍待。
[固定候选来源](https://github.com/weeleng/car_weight/blob/65a1c47d17b674f6655b095dd1b5cbbf76ccb182/docs/engineering/tasks/ENG-002G-06/CP-02-http-decision-review.md) · [原授权](TASK.md)

## HTTP-02

APPROVED_LIMITED（本记录局部用语）。

> HTTP-02 API 路径及版本结构：批准上文限定范围（路径主版本、显式消息版本、独立设备版本）

批准：

- URL 路径主版本。
- 显式消息版本。
- 独立设备事件版本。
- 禁止隐式版本降级。

不批准：

- 单条、批量、查询接口正式操作语义。
- 具体 schemaVersion 支持清单。
- 完整正式 API 路径清单。
- 生产发布兼容矩阵。

关联 C-01/06；ADR-008/013；DEC-001/017。仅版本结构和解析；实际路径及版本集合需 DEC-017 和终端兼容证据。
[固定候选来源](https://github.com/weeleng/car_weight/blob/65a1c47d17b674f6655b095dd1b5cbbf76ccb182/docs/engineering/tasks/ENG-002G-06/CP-02-http-decision-review.md) · [原授权](TASK.md)

## HTTP-04

APPROVED_LIMITED（本记录局部用语）。

> HTTP-04 基础数据线格式：批准上文限定范围（UTF-8 JSON、U64 字符串、整数克、带偏移时间等限定表示规则）

批准：

- UTF-8 JSON。
- U64 十进制字符串表示。
- 整数克重量表示。
- 带明确 UTC 偏移的时间表示。
- RFID 原始字节顺序的十六进制表示原则。
- 请求关联 ID 与事件身份分离。
- 未知值不得使用虚构默认值。

不批准：

- Epoch、Seq 合法发行范围。
- 设备 UID 正式身份语义。
- RFID 正式设备字节序及业务归属。
- 计量舍入、双桶分配及业务规则。
- 完整字段字典及业务必填条件。

关联 C-02/03/04；ADR-008/013；DEC-002/005/007/017。仅表示编解码；字段完整性、范围与业务规则须专项批准。
[固定候选来源](https://github.com/weeleng/car_weight/blob/65a1c47d17b674f6655b095dd1b5cbbf76ccb182/docs/engineering/tasks/ENG-002G-06/CP-02-http-decision-review.md) · [原授权](TASK.md)

## HTTP-05

APPROVED_LIMITED（本记录局部用语）。

> HTTP-05 原件编码及摘要：批准上文限定范围（Base64、解码后 SHA-256；不批准8192字节上限）

批准：

- 规范 Base64 编码。
- SHA-256 摘要算法。
- 摘要对象为解码后的原始字节。
- 原件、解析投影、附录分离。

不批准：

- 8192字节原件上限。
- 其他未经批准的业务长度限制。
- 原件来源真实性认定。
- 正式持久化、归档及冲突证据语义。

关联 C-04/05；ADR-012/013；DEC-002/006、IDEM/TX。仅纯 Base64 与摘要、原件分层；大小、持久化、真实性、归档及冲突仍待。
[固定候选来源](https://github.com/weeleng/car_weight/blob/65a1c47d17b674f6655b095dd1b5cbbf76ccb182/docs/engineering/tasks/ENG-002G-06/CP-02-http-decision-review.md) · [原授权](TASK.md)

## HTTP-08

APPROVED_LIMITED（本记录局部用语）。

> HTTP-08 响应结构与错误分层：批准上文限定范围（HTTP 与业务结果分离；不批准权威状态语义）

批准：

- HTTP 状态与事件处理结果分层。
- 不以统一 HTTP 200 掩盖错误。
- 不直接暴露内部数据库状态。
- HTTP 成功不等于权威提交。
- HTTP 成功不等于设备释放授权。
- 响应结构允许承载逐事件结果。

不批准：

- 权威状态枚举定版。
- COMMITTED、DUPLICATE_COMMITTED、UNKNOWN 等触发条件。
- 批量部分提交。
- 正式错误码及重试矩阵。
- 权威状态查询。

关联 C-04/05/06；ADR-008/012；DEC-003/006/017、TX。仅结构 DTO；禁止输出权威结果；批量、查询、错误与重试语义仍待。
[固定候选来源](https://github.com/weeleng/car_weight/blob/65a1c47d17b674f6655b095dd1b5cbbf76ccb182/docs/engineering/tasks/ENG-002G-06/CP-02-http-decision-review.md) · [原授权](TASK.md)

## HTTP-11

APPROVED_LIMITED（本记录局部用语）。

> HTTP-11 版本兼容及演进原则：批准上文限定范围（显式版本、破坏性变更升级、禁止隐式降级）

批准：

- 显式版本演进。
- 破坏性变更升级主版本。
- 枚举扩展须验证旧客户端行为。
- 禁止隐式降级及静默丢弃。
- 历史重放保留原始字节及版本。

不批准：

- 实际支持版本清单。
- 真实客户端兼容结果。
- 设备升级发布策略。

关联 C-02/04/06；ADR-008/013/027；DEC-001/017。仅制定版本政策和测试；实际版本、部署及设备升级须联合验收。
[固定候选来源](https://github.com/weeleng/car_weight/blob/65a1c47d17b674f6655b095dd1b5cbbf76ccb182/docs/engineering/tasks/ENG-002G-06/CP-02-http-decision-review.md) · [原授权](TASK.md)

## HTTP-12

APPROVED_LIMITED（本记录局部用语）。

> HTTP-12 分层验收标准：批准上文限定范围（静态、编解码、HTTP、认证、事务、设备及生产分别验收）

批准分层验收计划：

- L1 契约静态验证。
- L2 编解码验证。
- L3 真实 HTTP 接口。
- L4 身份与授权。
- L5 可靠事务。
- L6 真实终端及设备。
- L7 生产能力。

验收层级 L2 与设备协议 L2 ACK 无关。

本次批准验收方法，不批准任何未实际执行的验收结果。

关联 C-01～06；ADR-008/012/013/027/031；DEC-001/002/003/006/008/017。仅可按批准计划验收已授权工作；不得推定真实 HTTP、身份、事务、设备及生产通过。
[固定候选来源](https://github.com/weeleng/car_weight/blob/65a1c47d17b674f6655b095dd1b5cbbf76ccb182/docs/engineering/tasks/ENG-002G-06/CP-02-http-decision-review.md) · [原授权](TASK.md)

验证分级遵循原审批和 [实施授权准备](ENG-002G-07-implementation-authorization-package.md)。DEC-001/017 和其余待批决定、AUTH/IDEM/TX、八项差异、BLOCK 及历史证据状态维持。
