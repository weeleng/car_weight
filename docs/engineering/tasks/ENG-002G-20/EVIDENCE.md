# ENG-002G-20 证据索引

[固定设计与批准附件](https://github.com/weeleng/car_weight_evidence/tree/3731df372e23501595f41b8003822878464d3cc3/design/ENG-002G-20)。

[六份私有实施证据](https://github.com/weeleng/car_weight_evidence/tree/d008142ec5677fb30b5ed5d74008c8ab27d03d37/evidence/ENG-002G-20)。证据 Commit `d008142ec5677fb30b5ed5d74008c8ab27d03d37`，Parent `3731df372e23501595f41b8003822878464d3cc3`，Tree `08dada0cf735b447e8f76c43a71d43fab2749d0a`。

- `SHA256SUMS` 的 SHA-256 为 `c4eb889a92ddf3b3c0fd0ff0c0a8523e7b18dc430ed1c262f559d78f5b56db14`，覆盖其余五份文件。
- `validation-evidence.zip` 的 SHA-256 为 `8fae5b226507870ef9a921a3728adcc971f3cad6c401c2745efee2326d4962e1`，275382 字节。ZIP 共 82 个成员，`members.json` 对其余成员逐项记录路径、长度和 SHA-256。
- `implementation-manifest.tsv` 为固定受测树的 53 条逐路径校验，`protected-files.tsv` 为其余 12302 个固定基线路径的 Blob 和 mode 比较。

原失败、定向复验、真实测试与合成数据说明见归档验收及 ZIP。正式测试只使用模拟设备来源。

## 远端完成证据

[Draft PR #52](https://github.com/weeleng/car_weight/pull/52) 已创建，目标、任务分支及 Draft 已回读。AC-24 实际交付通过。归档中的 AC-24 仍保留 PR 创建前的审核快照。
