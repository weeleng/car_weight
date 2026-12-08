# 证据审核及回归

CP-01～05 原始清单实际复算 15/13/9/34/23，共 94/94。两个路径各从两份清单交叉引用，合计 92 个不同路径；逐一比对各阶段固定树与 CP-05 对应 Git Blob 一致。CP-04 的首次启动磁盘不足与 SQL 初始化错误、CP-05 的配置、列歧义及 AMQP 首次错误均保留。零历史 FAIL 为工程验收统计，首轮错误仍见各阶段日志。

复用现有脚本重跑 CP-01/02/03 的 8+10+7 个方法，以及 CP-04 的 1 个静态 Schema 方法，共 26 个方法全部通过，四次退出码 0。前两套校验 OpenAPI 3.1 语法与引用、结构、示例与负例；CP-03 检查 U64、并发候选和 JSON Schema；CP-04 检查状态及拒绝虚假提交标记。状态及错误码另做文档交叉比对。CP-05 真实故障、MySQL、RabbitMQ、正式 Spring、终端与生产链本阶段 NOT_RUN，沿用历史证据，不重拉镜像。

[环境](evidence/cp-final/environment.txt) · [回归](evidence/cp-final/regression-validation.log) · [CP-04 Schema](evidence/cp-final/contract-validation.log) · [历史 SHA-256](evidence/cp-final/historical-sha256-verification.txt) · [重复引用](evidence/cp-final/historical-inventory.txt) · [命令](evidence/cp-final/execution.md)
