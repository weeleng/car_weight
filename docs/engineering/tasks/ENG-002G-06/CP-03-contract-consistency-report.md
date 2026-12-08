# CP-03 候选契约静态核查

候选复用 CP-01 结构与合成原件，新增单条/批条目分型、批次索引与条件提交字段，原件未替换。JSON 示例由目录标记为合成且未冻结。检查 OpenAPI 3.1 与外部引用、Draft 2020-12 元结构、9 个合法样例、U64 语义边界、摘要重算、批关联、4 个反例及 12 个响应码。这些仅是静态和离线语义；实际权限、负载、HTTPS、T1、签发、设备及线上迁移均 NOT_RUN。

实际命令为 `PYTHONPATH=/workspace/work/g0501/tools PYTHONDONTWRITEBYTECODE=1 python3 docs/engineering/tasks/ENG-002G-06/evidence/validate_candidate.py`，退出 0。[原始输出](evidence/static-check.txt) · [工具](evidence/tools.txt) · [候选契约](contracts/openapi-candidate.yaml) · [差异](CP-03-contract-discrepancy-resolution.md)
