# CP-02 独立验证报告

被测起点 `d3a76a36c2d2e495758db6380a45ad6c51cfe604`。使用 CP-01 已安装的隔离依赖目录，对当前 CP-02 文件执行独立测试。具体命令、环境及原始运行日志见下；SHA 清单钉住被测字节。首次执行退出 0，10 PASS、0 FAIL、0 ERROR、0 SKIPPED。子用例未独立统计。13/13 清单项目匹配。[命令及退出码](evidence/cp-02/execution.txt) · [原始日志](evidence/cp-02/validation.log) · [工具版本](evidence/cp-02/tool-versions.txt) · [SHA-256](evidence/cp-02/SHA256SUMS)

| 层级 | 结果与范围 |
|---|---|
| OpenAPI/JSON Schema | PASS；OpenAPI 3.1、外部引用、元 Schema、5 个合成示例及可信上下文 |
| 候选规则 | PASS；有效/无效终端与关系、历史许可、不同租户、查询、整批拒绝、最小披露及日志字段 |
| 模拟状态 | PASS；轮换、撤销、半开窗口、失效缓存、不可用和版本变化。状态是合成输入，授权竞态仅按顺序变更模拟 |
| 实际密码学操作 | NOT_RUN；无真实令牌签名、凭据校验或证书互认 |
| 实际 HTTP | NOT_RUN；没有启动 HTTP 服务 |
| 实际框架集成 | NOT_RUN；未运行 RuoYi、Spring、Redis 或框架授权链 |
| 实际数据库及分布式 | NOT_RUN；未验证真实并发、撤销传播、提交栅栏、T1 或高可用 |
| 真实终端和设备 | NOT_RUN；仅合成 PAD、上位机与源事件 |

工作区治理检查使用 `git diff --check`、`git diff --cached --check`、`git diff --cached --name-status`、相对链接检查、追加式检查和常见凭据模式检查。远端回读以 GitHub Contents API 返回内容与 Git Blob 比较；回读证据再执行 `sha256sum -c SHA256SUMS`。
