# ENG-002G-21 证据索引

[固定设计与批准附件](https://github.com/weeleng/car_weight_evidence/tree/d9bb060fa8eac0637deb722fac061f5e4078f2c8/design/ENG-002G-21)。

固定受测 Commit `a72898a007f821416f1eaabb575da956beb88631`，Tree `5bbfd1c7cfc3c522e4775f18bd662b4407dd8a12`。私有实施证据限定为 `evidence/ENG-002G-21/` 六条路径：`acceptance.md`、`environment.json`、`implementation-manifest.tsv`、`protected-files.tsv`、`validation-evidence.zip`、`SHA256SUMS`；六条均已提交并推送至[固定证据目录](https://github.com/weeleng/car_weight_evidence/tree/1911ca8aee2490f0a400e6584098fa988b5c75e7/evidence/ENG-002G-21)。

| 证据项 | 固定实际值 |
| --- | --- |
| 证据 Commit | `1911ca8aee2490f0a400e6584098fa988b5c75e7` |
| 证据 Tree | `a14ff2f3bf1f1afcb1a44c10d615a563f2b4fa33` |
| 外层 `SHA256SUMS` 文件 SHA-256 | `135c51c8008b00542d4773d735f064b64c2b2e5022c5e3d11d78f0627f538031`（其中 5 项 `sha256sum -c` 全部 OK） |
| `validation-evidence.zip` | 672,479 字节，SHA-256 `a4ef06d85fd14bbb3898d667617f59d0908de84c7071cd74463119c5dcf97839` |
| ZIP 成员 | 44 个（43 个内容成员 + `members.json`）；`members.json` 对 43 个成员的长度与 SHA-256 逐项校验通过，无缺失或多余内容成员 |
| `implementation-manifest.tsv` | 28 条批准业务路径（26A/2M） |
| `protected-files.tsv` | 12,353 条保护路径 |
| 归档快照 | 固定受测 `a72898a007f821416f1eaabb575da956beb88631` / Tree `5bbfd1c7cfc3c522e4775f18bd662b4407dd8a12`；证据归档时交付 head `0bde166337e8b5c0c044016680bdd2c4ac451e35` / Tree `b31d18d4f64ba787b99b0fef5b65687cc7e672a8`；固定受测后仅四份文档变化 |
| CI | `ci_run_at_archive=false`，归档时点未运行；后续以远端实际回读为准 |

`acceptance.md` 记录 AC-01～22（全部 PASS）、STOP-01～10 执行结果（STOP-01～08、STOP-10 未触发；STOP-09 真实失败后复验关闭）、实际命令/退出码、模型与用量、首次失败及真实复验；`environment.json` 记录基线、工具链、模型配置、隔离环境、Token 快照（累计 139,603,473，费用 `UNKNOWN`）与范围限制。原失败、定向复验、真实测试与合成数据说明见验收记录及 ZIP；正式测试只使用隔离合成夹具，不包含凭据、API Key 或未脱敏生产日志。最终状态 `REVIEW_PENDING`。
