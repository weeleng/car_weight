# CANDIDATE / REVIEW_PENDING / NOT_FROZEN 响应及错误

| HTTP | 业务或错误码 | 重试/查询 | 此前提交可能性 |
|---|---|---|---|
| 200 | COMMITTED、DUPLICATE_COMMITTED、查询或批逐项结果 | 成功核对原身份及记录；非终态查证 | 逐项判断，成功项真实 T1 |
| 202 | ACCEPTED/PENDING | 按原身份查，可受控重试 | 响应尚无权威确认 |
| 400/413/415/422 | INVALID_REQUEST/PAYLOAD_TOO_LARGE/UNSUPPORTED_MEDIA_TYPE/INVALID_EVENT 或 UNSUPPORTED_VERSION | 修正且保留原件；拒绝事项不盲重试 | 此次预检拒绝无写入，旧尝试独立 |
| 401/403 | UNAUTHENTICATED/FORBIDDEN | 核查当前凭据与范围 | 旧尝试未知；不得查询越权范围 |
| 404 | NOT_FOUND | 无可披露结果；对未知谨慎重试 | 可能存在不可见或在途记录 |
| 409 或 200 批项 | CONFLICT | 隔离与审计，禁止覆写 | 既有记录与本次原件不同 |
| 429/503 | RATE_LIMITED/TEMPORARILY_UNAVAILABLE 或 RESULT_UNKNOWN | 按授权退避；未知查权威存储 | 可能已提交 |
| 超时/断线，或 200 批项 | UNKNOWN | 保留并按原身份及原件查询/重试 | 可能已提交；零行不是通用回滚证明 |

接收、Gateway 接收、INGEST 受理、真实 T1、可查证结果、权威回执签发、终端收件、控制板持久收讫、控制板释放逐层分离。内部 PROCESSING 映射 PENDING，内部 REJECTED/UNAVAILABLE 映射安全 HTTP 错误。仅真实可查证 T1 可作为独立签发服务输入；HTTP 响应本身不构成签发或设备释放授权。批次预检拒绝不进入写入，逐事件 T1 允许部分结果。批结果应完整返回原输入索引及相同身份，跨请求约束由实现校验。
