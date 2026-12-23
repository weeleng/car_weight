# ENG-002G-18 实施证据

固定批准材料见 TASK.md。运行验证使用独立 MySQL 8.4.13、回环 Redis 独立 DB、RabbitMQ 独立 vhost，运行日志本地持久目录 `/home/jimmy/workspace/eng002g18-validation`。编译、前端及额外验收记录待按批准范围集中归档。验证使用合成数据及隔离账号。

## 固定私有归档

Commit `93a9f5ff99fbc8014b6af2b4076d27cd358aa56d`，Parent `06c389f599110ea84b085e3b09e800cdbc396da0`，Tree `6eb64dad1cf8181a7ab22623f12e32c911786354`。远端 main 已回读。

证据提交仅新增 `acceptance.md`、`environment.json`、`implementation-manifest.tsv`、`protected-files.tsv`、`validation-evidence.zip` 和 `SHA256SUMS`。外层清单覆盖前五份文件，清单 SHA-256 为 `354262d121ce2764a2df4efc4e9005c16d9ad90db7b83e1b78f1410eef387c42`。

验证 ZIP 为 360,757 字节，SHA-256 为 `fa266ad0f447a87cbc57cc804c391cb50eb0be2a4b1eabde61bcde23cf79a63f`，共 69 个成员。包内 manifest 记录其他成员的路径、长度和 SHA-256，覆盖数据库身份及迁移、JUnit、HTTP、浏览器、Excel、前端构建、故障和复验证据。私有验收文件固定于 PR 创建前，最终 AC-24 及 [Draft PR #50](https://github.com/weeleng/car_weight/pull/50) 在业务交付文件中记录，保留创建 PR 前的私有验收快照。

[固定私有证据](https://github.com/weeleng/car_weight_evidence/tree/93a9f5ff99fbc8014b6af2b4076d27cd358aa56d/evidence/ENG-002G-18)

## G18-FIND-01

追加证据提交 `1561859d9aa120a8e45bbcf00983642e5b4f7d22`，Parent `8ef39cd22a5737c6fe61fd0ffd3345af0be8acff`，Tree `ec215a27ee6e592e6ecbd9bdbf818a8dcde1222c`。新增三份整改记录及验证材料。清单 SHA-256 为 `9d9a5d9c044960f12a850fbe5da651edef908a22aefd4ed96059f519ac7eecf7`。

[固定整改证据](https://github.com/weeleng/car_weight_evidence/tree/1561859d9aa120a8e45bbcf00983642e5b4f7d22/evidence/ENG-002G-18/finding-01)
