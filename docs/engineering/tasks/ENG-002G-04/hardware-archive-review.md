# 硬件资产长期恢复核查

固定恢复锚点 `43eb2e8f41ef9f9ae633b648ac1cc84d8acdf13c`。此提交可从独立任务 ref 恢复。归档包含 15 类、251 条索引、216 个不同路径、219 个固定提交/路径对、13 组缺失或待导入记录。检查全部源提交为当前任务链可达祖先，逐条校验 Git blob 和 SHA-256。

- [归档入口](../../../archive/hardware-project/README.md) · [固定来源索引](../../../archive/hardware-project/source-files.tsv) · [版本差异](../../../archive/hardware-project/DECISION_REGISTER.md) · [待导入原件](../../../archive/hardware-project/OPEN_ISSUES.md)
- 读取原件用 `git cat-file blob <snapshot_sha>:<source_path>`，按 TSV 对照 blob、SHA-256 和源版本。归档目录及十组既有证据目录分别执行 `sha256sum -c SHA256SUMS`，8 项归档和 86 项原证据全部匹配。
- 供应商设计文件、板卡与机械原件、原始需求/SRS 与缺失测试证据仍须独立取得。治理批准、候选有限接受与生产技术批准分别保留。G-02 的历史 108 项仍 REPORTED/EVIDENCE_PARTIAL，125 次定向执行含重复，CP-01/02 的 34/83 项是特定宿主范围。
- 独立项目启动需负责人授权、原件版本及许可、外部设备输出契约、样机和测试条件、未决技术事项与既有 BLOCK 验收边界。实物及真实链路继续待验。

原史归档与测试原件本次未修改。
