# CP-04 源身份兼容性

| 字段 | CP-01/02/03 与 C-04 | 历史 DEC-002 | CP-04 处置 |
|---|---|---|---|
| issuer、deviceUid | CP-01 与 CP-03 字典使用 ASCII 字符串、逐字节比较；CP-02 内部对象为 eventIdentity 字符串引用；C-04 保留硬件 UID 依赖 | 16 B 发行域、16 B BoardID 候选 | 无损可信映射由供应商给出，未证实前隔离 |
| epoch = 0 | HTTP 表示合法；C-04 未规定取值 | 非零 Epoch | 字段表示可解码，历史发行策略不接纳；正式选择 PENDING |
| eventSeq = 0 或 2^64−1 | HTTP 表示及语义范围允许 | 均保留 | 保留值属于发行轮廓；未知轮廓隔离，禁止自动重编号 |
| eventSeq = 2^64 | 20 位结构可过，CP-01/03 语义拒绝 | 超过 U64 | 拒绝，禁止截断 |
| 2^53 附近、前导零 | 十进制规范字符串无损，前导零及 JSON 数字拒绝 | 二进制 U64 | 回读按精确整数，SQLite TEXT 与 MySQL 实证分别记录 |
| 原件与摘要 | Base64 解码后 SHA-256，原字节不可改；CP-02 绑定上下文只提供摘要 | 封印另有候选 | 摘要和签名都不代替 T1 |

差异确认为历史候选发行范围与现有 HTTP 表示的差异，未发现 C-04 已批准该保留值的事实。推荐划分传输解析和经审批的供应商发行轮廓，或采用独立新版本显式约束。历史原件保持。[历史 DEC-002](../ENG-002G-03/DEC-002-candidate-identity-and-security.md) · [C-04](../../../architecture/standards/iot-ack-and-durability.md) · [CP-03](CP-03-source-event-identity.md)
