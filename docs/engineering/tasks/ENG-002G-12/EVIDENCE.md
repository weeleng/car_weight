# CP-00 只读预检

git ls-remote、git rev-parse、gh api 与 git ls-tree 复核通过。目标与批准 Base/Tree 一致，实施分支和同 head PR 不存在，初始工作区干净。git grep 无任务占用匹配（退出 1）。72 条逐文件检查全部符合 A/M 状态，无重复。正式规则 Blob 与批准锚点一致。

证据仓库 weeleng/car_weight_evidence 为 Private，main 为 ebf8938985b9db119ce992b08b6603b423533480，API push=true，已读取该固定提交两份规则。完整树查询未见本任务归档前缀。未写入证据仓库。Docker 客户端及本地 Unix endpoint 可见，MySQL 隔离验收 NOT_RUN。
