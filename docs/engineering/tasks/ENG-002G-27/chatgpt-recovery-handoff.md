# ENG-002G-27 ChatGPT 恢复入口

接收方：ChatGPT 工程主控会话。

当前状态：`REVIEW_PENDING`。固定受测 S、D1、最终 D2 与私有实施证据均已形成并固定，等待 ChatGPT 工程主控限定独立审核；不得自行宣布关闭。

## 固定锚点

- 业务仓库 `weeleng/car_weight`；目标 `master-jdk17`；任务分支 `engineering/eng-002g-27-execution-spatial-review`。
- Base `79a9e79cd6da6e8c0c0ed283b99e99e764855b5d` / Tree `a33ba2a4aa2c55d2d96e152cc43c286247fe72da`。
- 固定设计 `weeleng/car_weight_evidence@5a7ad9be848b7450ae3a8af996d760df7d1bf60b` / Tree `ecdc14ea9a82048b2f3dea7302cd4271a8167142`。
- 生效授权 `weeleng/car_weight_evidence@cd435dbbf608aa6b2f55a10185a622a035ddbe81` / Tree `69706c99fdedb36e7ed965e8cd67a52cce6ac134`，父 `5a7ad9be848b7450ae3a8af996d760df7d1bf60b`。
- 固定受测 S `c578ddc6d5c41a86a19ef1a9204de12d419eba5f` / Tree `f8b7de60049c8882961f770d94f830ffeeda2358`。
- D1 `0b396abbf8cca7be84fd0b2a88a213f38906571d` / Tree `2d6766d149979562ac5b2ba4f582144ea8365d24`；最终 D2 为本任务文档提交。
- 私有实施证据 `weeleng/car_weight_evidence@8f4a3dcfe3b87f08bcd928fa1974030a96743ae5` / Tree `a63af171a3d4f39097f9555c06fd20d7f19e8135`，Parent `cd435dbbf608aa6b2f55a10185a622a035ddbe81`。
- Draft PR [#59](https://github.com/weeleng/car_weight/pull/59)，目标 `master-jdk17`，`OPEN`、Draft、未合并。
- 28 条批准路径（21A/7M）；保护 Base 路径 12,539 条；零 DDL、菜单、权限或依赖变化。
- 模型可观测字段：provider `deepseek`、alias `deepseek-flash`、effort `max`；精确上游 `1214` 后缀不可独立观测。

## 已验证结果

- 33 项 JUnit（25 模块单元 + 8 服务器 HTTP/安全/RR 并发）全部 PASS；真实 Spring 直调 19/19 PASS。
- 真实隔离 MySQL 8.4.13 的 128/129、5000/5001、EXPLAIN、锁等待、15 秒事务超时、MySQL 3024 与零业务副作用均 PASS。
- 默认/合成正式构建和真实 Edge 最终 39/39、38/38 PASS；两构建外域请求尝试、外部 JS/业务数据、page/console error 均 0；合成 WMTS 仅回环。
- AC-01～24 当前均 PASS；持续继承 LIM-01～04、BLOCK-001～007 与未批准技术决定。

## 最终复审恢复提示词

```text
请对 ENG-002G-27 车辆作业空间执行复核一期执行 ChatGPT 工程主控限定独立审核。固定 Base 79a9e79cd6da6e8c0c0ed283b99e99e764855b5d / Tree a33ba2a4aa2c55d2d96e152cc43c286247fe72da；固定设计 5a7ad9be848b7450ae3a8af996d760df7d1bf60b / Tree ecdc14ea9a82048b2f3dea7302cd4271a8167142；生效授权 cd435dbbf608aa6b2f55a10185a622a035ddbe81 / Tree 69706c99fdedb36e7ed965e8cd67a52cce6ac134；固定受测 c578ddc6d5c41a86a19ef1a9204de12d419eba5f / Tree f8b7de60049c8882961f770d94f830ffeeda2358；D1 0b396abbf8cca7be84fd0b2a88a213f38906571d / Tree 2d6766d149979562ac5b2ba4f582144ea8365d24；私有证据 8f4a3dcfe3b87f08bcd928fa1974030a96743ae5 / Tree a63af171a3d4f39097f9555c06fd20d7f19e8135；任务分支 engineering/eng-002g-27-execution-spatial-review；Draft PR #59。请回读 D2、28 条白名单与 12,539 条 Base 保护路径、真实隔离数据库/Spring/RR/权限证据、默认与回环合成构建及外域请求尝试 0 的最终 Edge 证据、私有四路径和 ZIP/SHA 成员；继承 G12～G26 已关闭成果，不自动合并或关闭，最终状态保持 REVIEW_PENDING。
```

最终 D2 只回填 D1/D2、私有证据 Commit/Tree、ZIP/SHA-256 与最终 PR Head；不得修改 S 后业务源码或测试。
