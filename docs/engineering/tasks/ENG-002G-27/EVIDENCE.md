# ENG-002G-27 证据索引

## 固定依据

- Base / Tree：`79a9e79cd6da6e8c0c0ed283b99e99e764855b5d` / `a33ba2a4aa2c55d2d96e152cc43c286247fe72da`。
- 固定设计 Commit / Tree：`5a7ad9be848b7450ae3a8af996d760df7d1bf60b` / `ecdc14ea9a82048b2f3dea7302cd4271a8167142`。
- 生效授权 Commit / Tree / Parent：`cd435dbbf608aa6b2f55a10185a622a035ddbe81` / `69706c99fdedb36e7ed965e8cd67a52cce6ac134` / `5a7ad9be848b7450ae3a8af996d760df7d1bf60b`。
- 授权文件 SHA-256 / Blob：`46c9ea75ede4f16f22b221a3aa095261789293be6c329aeba2b0837757faef9b` / `0b0c1418b80d230e816f74e2fe4bb0c683939ee5`。
- 固定设计文件 SHA-256： Approval `d4be6b01…`；A `cb55591c…`；B `aff23fd3…`；C `99c222c9…`；D `d2a19f30…`；SHA256SUMS `bcc15c4d…`。
- 长期规则：`f0ef06380dcbffc7fa97958f10c734c1350ed495`。

## CP-00 实际结果

- 白名单：28 路径（21A/7M），A 全部不存在，M 的 mode/blob 全部匹配。
- Base 树 12,546 条；保护路径 12,539 条；`base-tree.tsv` SHA-256 `c6ce79a2339f558a8ef33b2bb1460c5ca4d2e5bc81f0cee15d485e051c5671a3`；`protected-base.tsv` SHA-256 `8d336579fd4cf6db2dee343e9be3d4d1d088e70fa98195e37e2518099ff095ca`。
- 实际模型：provider `deepseek`、alias `deepseek-flash`、effort `max`。
- CP-00 STOP：未触发。AC-01/02 的完整运行证据将在 CP-01 隔离库校验后归档。

## 运行证据

CP-01～CP-FINAL 的 JUnit、真实隔离数据库/API、权限、事务快照、EXPLAIN、浏览器、构建及私有 ZIP 证据将在完成后集中归档。
