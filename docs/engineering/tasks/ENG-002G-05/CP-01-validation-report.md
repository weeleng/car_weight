# CP-01 独立验证

在仓库任务分支 CP-000 基线 `d5934f1ac6a1d042f58bcb6229e29b97631d3475` 上验证本 CP-01 工作树的候选材料。被测文件字节由 [SHA256SUMS](evidence/cp-01/SHA256SUMS) 固定。环境为 Linux、Python 离线测试进程。依赖安装和验证命令如下，验证时没有启动 HTTP 服务，也没有连接生产系统或设备。

```sh
python3 -m pip install --target /workspace/work/g0501/tools 'openapi-spec-validator==0.7.2' 'jsonschema==4.25.1' 'PyYAML==6.0.3'
cd docs/engineering/tasks/ENG-002G-05/evidence/cp-01
PYTHONPATH=/workspace/work/g0501/tools python3 validate.py > validation.log 2>&1
sha256sum -c SHA256SUMS
```

| 验证 | 内容 | 结果 |
|---|---|---|
| 结构和引用 | OpenAPI 3.1、操作、引用解析、Draft 2020-12 元 Schema、逐个响应示例 | PASS |
| 单条和版本 | PAD/上位机同源身份和原件，1.0/1.1，U64 与重量精度 | PASS |
| 业务形状 | 多桶父子、RFID 不确定、未知源时间 | PASS |
| 拒绝路径 | 非法/缺失/未知字段、版本和时间，重复 JSON 属性，超限，错误摘要，伪权威响应 | PASS |
| 并发边界 | 批内同身份同原件和异原件拒绝。跨请求或并发去重 | 批内 PASS；跨请求和并发 NOT_RUN |
| 权威提交 | 鉴权、租户隔离、实际 T1、Outbox、故障恢复、业务入账、终端/厂商接入 | NOT_RUN；正式阻断保持 |

共 8 个 unittest 测试方法，均 PASS，0 失败、0 错误、0 跳过。方法包含若干子用例，未单独计数。进程退出 0，清单 15/15 匹配。[运行日志](evidence/cp-01/validation.log) · [工具版本](evidence/cp-01/tool-versions.txt) · [退出记录](evidence/cp-01/exit-codes.txt) · [测试源](evidence/cp-01/validate.py) · [合成示例](contracts/cp-01/README.md)

CP-01 仅验证候选契约和离线语义检查。JUnit、Maven、硬件、正式集成及生产部署均 NOT_RUN，原因是本阶段只验证候选 HTTP 结构和合成向量。正式 EVIDENCE_PARTIAL 及历史证据保持原级。

提交前检查包括 `git status --short`、`git diff --cached --name-status`、`git diff --cached --check`、`git diff --check` 和独立 Python 白名单、追加式历史校验、相对链接及锚点、常见私钥和令牌格式检查。34 条变更路径均在授权内，75 个新增或修改行上的相对链接及锚点均有效，未发现常见凭据模式。外链未做通用爬取。固定回读使用 GitHub Contents API。
