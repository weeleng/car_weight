# CANDIDATE / REVIEW_PENDING / NOT_FROZEN

API 路径 v1；JSON schemaVersion 显式 1.0 或 1.1，设备 eventVersion 独立。未知 schemaVersion 返回 422 UNSUPPORTED_VERSION，无隐式降级。未知字段、重复 JSON 键、缺失必填拒绝。新增可选字段经显式 minor 发布和兼容样例，两代并存；新增必填、删字段、变类型及客户端不能忽略的枚举扩展需新 major。重放保留原始字节、源身份和设备版本；无历史映射则隔离。HTTP 解析 U64 为 0～2^64−1，业务接纳另查供应商获批发行轮廓；缺轮廓时不得自动接纳这些边界值。请求 UTF-8 JSON 上限 262144 B、批次 1～50 条、解码原件 1～8192 B，两类上限同时适用。

[兼容矩阵](compatibility-matrix.md) · [候选 OpenAPI](openapi-candidate.yaml)
