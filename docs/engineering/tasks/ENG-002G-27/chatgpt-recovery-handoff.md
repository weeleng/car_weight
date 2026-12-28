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

## G27-FIND-01 限定整改恢复入口

当前状态：`REVIEW_PENDING`。原 D2 保持不变；R1-S、R1-D1、追加私有证据与最终 R1-D2 均已固定，等待 ChatGPT 限定独立复审。

- 整改授权：`weeleng/car_weight_evidence@d4020c3056f36fb0d332c70e20463d17057b8007` / Tree `46bdba7fc7fd34f3fbd57a8cb2a0147516dacf95`，父 `8f4a3dcfe3b87f08bcd928fa1974030a96743ae5`；授权文件 SHA-256 `aa5498f720104ae41cb319d42bab6a41c0bad02df992bbce6a5ebd3fe92285c2`。
- 整改起点：原 D2 `7ea5f5690bfacde164037f5c959fe70da911d77f` / Tree `0b2eb7385fcb993d5d1e949c768fd824998feb41`。
- 固定整改受测 R1-S：`349b551c9be5a6f2fd5f16620356b55e76d8590e` / Tree `8bf3adbf19c227eeb86941ca1e6e6a32414bb57b`；相对 D2 仅 3 条允许源码/测试修改。
- R1-D1 `ca69c6ea2386ba5a2561a77b341b9603ec3f2710` / Tree `855bedd2a5fe18d018523065f62bdb1d705d4ea4`。
- 追加私有证据 `weeleng/car_weight_evidence@7d8219227c8d4a0d2f1f6f438bb68a9707e6d72c` / Tree `e3d5fdcc07e754a42bc52c7182bee003886db578`，Parent `d4020c3056f36fb0d332c70e20463d17057b8007`；ZIP `3,430,156` 字节、69 条目、SHA-256 `d9e3c964968eec59d15a196660e02b49cfa38980ac70d238f2a3c9219e4e7b15`。R1-D2 为本提交，推送后更新原 PR #59 Head。
- RV-01：FIND-01A 组件整改与两构建各 57/57 Edge PASS；RV-02～06 真实隔离测试 15 项 PASS；RV-07 构建、静态检查、网络边界与 57 表保护通过。
- 原 S/D1/D2、原私有证据、原 ZIP、历史失败与全部限制继续保留；累计业务范围仍为 28 路径、21A/7M，D2 其他保护路径与 Base 12,539 条保护路径不变。

### R1 限定复审恢复提示词

```text
请对 ENG-002G-27 G27-FIND-01 集中限定整改执行 ChatGPT 工程主控独立复审。整改授权 weeleng/car_weight_evidence@d4020c3056f36fb0d332c70e20463d17057b8007 / Tree 46bdba7fc7fd34f3fbd57a8cb2a0147516dacf95；原 D2 7ea5f5690bfacde164037f5c959fe70da911d77f / Tree 0b2eb7385fcb993d5d1e949c768fd824998feb41；R1-S 349b551c9be5a6f2fd5f16620356b55e76d8590e / Tree 8bf3adbf19c227eeb86941ca1e6e6a32414bb57b；R1-D1 ca69c6ea2386ba5a2561a77b341b9603ec3f2710 / Tree 855bedd2a5fe18d018523065f62bdb1d705d4ea4；追加私有证据 7d8219227c8d4a0d2f1f6f438bb68a9707e6d72c / Tree e3d5fdcc07e754a42bc52c7182bee003886db578；任务分支 engineering/eng-002g-27-execution-spatial-review；Draft PR #59。请回读 R1-D2、新增私有四路径、ZIP/SHA、3M 增量与累计 28 路径、RV-01～07 真实服务器/数据库/Edge 证据、15 项服务器测试、两构建 57/57、外域请求 0、真实可观测权限/迟到响应/完整 scope 与只读 57 表保护；保留原 S/D1/D2、原证据与历史失败，不重复 G12～G26，不自动合并或关闭，最终保持 REVIEW_PENDING。
```

## G27-FIND-01 RV-05 剩余证据限定补验入口

当前状态：`REVIEW_PENDING`。原 R1-D2、原 S/D1/D2、原私有证据与历史失败保持不变。本次仅补齐 RV-05 原生成线路站点具体身份、顺序及同一真实升版场景的前后对照。

- 固定补验授权：`weeleng/car_weight_evidence@55fa250d13f92e734222dbf6062d3c123c0146e4` / Tree `e80a2eb5c9cbe9c65586a603e5a47c40de8e95d7`，Parent `7d8219227c8d4a0d2f1f6f438bb68a9707e6d72c`；`evidence/ENG-002G-27/find-01/rv05-supplement/authorization.md` SHA-256 `d7c89a3ec21372a24cb19dc4ad3ba62da68a233cb795ba86aba777ba5a6c1d75`。
- 起点 R1-D2：`7dccb90bbbd282c77b8ec4bc4326e131ebfca758` / Tree `a252b8e731a38af1e91823296a6751ff2d13ec9e`。
- 固定受测 RV05-S：`882a3f7cef8e3203b86935aa76afa53e74c75f78` / Tree `9d5fee9ae8e0a7413fceb068de84d07952aa22a3`，父为 R1-D2；仅修改 `SanitationExecutionReviewIntegrationTest.java`。
- RV05-D1 为本轮四份文档必要追加；追加私有证据与最终 RV05-D2 待归档后回填。
- 唯一方法真实运行：`1 PASS / 0 failure / 0 error / 0 skip`；前后 G27 `origin` 完整相等，原线路 V1 两点顺序保持，当前模板 V2 与任务当前点 V2 独立变化，夹具清零且临时写权限撤销。

### RV-05 剩余证据限定复审恢复提示词

```text
请对 ENG-002G-27 G27-FIND-01 的 RV-05 剩余证据限定补验执行 ChatGPT 工程主控独立复审。固定补验授权 weeleng/car_weight_evidence@55fa250d13f92e734222dbf6062d3c123c0146e4 / Tree e80a2eb5c9cbe9c65586a603e5a47c40de8e95d7；R1-D2 7dccb90bbbd282c77b8ec4bc4326e131ebfca758 / Tree a252b8e731a38af1e91823296a6751ff2d13ec9e；RV05-S 882a3f7cef8e3203b86935aa76afa53e74c75f78 / Tree 9d5fee9ae8e0a7413fceb068de84d07952aa22a3；任务分支 engineering/eng-002g-27-execution-spatial-review；Draft PR #59。仅核查唯一测试方法 taskOriginStaysFixedWhileTemplatesAndCurrentTaskPointsAdvance 的真实 G24/G27 前后对照、站点具体身份/数组顺序、原生成来源不变、当前任务调整分离、夹具恢复、RV05-D1/D2、追加私有四路径与 ZIP/SHA；继承 RV-01～04、06～07 及 G12～G26 已通过成果，不重跑历史验收，不自动合并或关闭，最终保持 REVIEW_PENDING。
```

## RV-05 剩余证据最终归档入口 — RV05-D2

当前状态：`REVIEW_PENDING`。固定补验授权、RV05-S、RV05-D1、追加私有证据与 RV05-D2 均已形成；仅等待 ChatGPT 对本次新增测试与证据的限定独立复审。

- 固定补验授权：`weeleng/car_weight_evidence@55fa250d13f92e734222dbf6062d3c123c0146e4` / Tree `e80a2eb5c9cbe9c65586a603e5a47c40de8e95d7`，Parent `7d8219227c8d4a0d2f1f6f438bb68a9707e6d72c`；授权文件 SHA-256 `d7c89a3ec21372a24cb19dc4ad3ba62da68a233cb795ba86aba777ba5a6c1d75`。
- R1-D2 起点：`7dccb90bbbd282c77b8ec4bc4326e131ebfca758` / Tree `a252b8e731a38af1e91823296a6751ff2d13ec9e`。
- 固定受测 RV05-S：`882a3f7cef8e3203b86935aa76afa53e74c75f78` / Tree `9d5fee9ae8e0a7413fceb068de84d07952aa22a3`。
- RV05-D1：`2cf009be426b7c71dbc075da5f2865d7b0375c68` / Tree `9b939d1d585c899c02f1f4699086e0d617870e16`。
- 追加私有证据：`weeleng/car_weight_evidence@295254fc41059555dd6b2a783f3f6ad401d01178` / Tree `318a6a6c5988c14be79a2c86569cbaaa69cbb710`，Parent `55fa250d13f92e734222dbf6062d3c123c0146e4`；仅新增 `acceptance.md`、`environment.json`、`validation-evidence.zip`、`SHA256SUMS` 四路径。
- ZIP `906,378` 字节、22 条目（21 内容成员 + `members.json`），SHA-256 `b51b869a1d2b0d9e7776a6119152e94b8c88690786cdc73101b22a395f5fe6c1`；`members.json` SHA-256 `5e63728163279612d6a32030e334e445bd515a0b090673a367b9f450488b21ae`；`SHA256SUMS` 自身 SHA-256 `bdf4bfc83e92e0529ddb4a625aafbeda53c18101ae20739e375786274fc92169`。
- 唯一目标测试 `1 PASS / 0 failure / 0 error / 0 skip`；原线路 V1、模板 V2、当前任务 V2 三个序列及前后 `task.origin` 完整相等均有机器可读实际证据；夹具十表清零、临时权限撤销。RV05-D2 为本提交，只追加四份批准文档；相对 R1-D2 为 5M/0A/0D，累计仍 28 路径、21A/7M。
- Draft PR [#59](https://github.com/weeleng/car_weight/pull/59) 保持 `OPEN`、Draft、未合并、最终 Head 为 RV05-D2；CI 为 `NO_CHECKS_REPORTED`。全部历史限制、LIM-01～04、BLOCK-001～007 与未批准 ADR/DEC 继续有效。
- 临时后端 PID `988064`、Redis `eng27-redis-cda8f7da`、RabbitMQ `eng27-rabbit-1962cf31` 已停止且端口无监听；隔离 MySQL `eng27-fresh-607f16ec`、数据卷和验证证据保留。

### RV-05 剩余证据最终取证提示词

```text
请对 ENG-002G-27 G27-FIND-01 RV-05 剩余证据限定补验执行 ChatGPT 工程主控独立复审。固定补验授权 weeleng/car_weight_evidence@55fa250d13f92e734222dbf6062d3c123c0146e4 / Tree e80a2eb5c9cbe9c65586a603e5a47c40de8e95d7；R1-D2 7dccb90bbbd282c77b8ec4bc4326e131ebfca758 / Tree a252b8e731a38af1e91823296a6751ff2d13ec9e；RV05-S 882a3f7cef8e3203b86935aa76afa53e74c75f78 / Tree 9d5fee9ae8e0a7413fceb068de84d07952aa22a3；RV05-D1 2cf009be426b7c71dbc075da5f2865d7b0375c68 / Tree 9b939d1d585c899c02f1f4699086e0d617870e16；追加私有证据 295254fc41059555dd6b2a783f3f6ad401d01178 / Tree 318a6a6c5988c14be79a2c86569cbaaa69cbb710；任务分支 engineering/eng-002g-27-execution-spatial-review；Draft PR #59。请仅核查 RV05-S 单测试方法 taskOriginStaysFixedWhileTemplatesAndCurrentTaskPointsAdvance 的真实 G24/G27 对照、V1/V2/任务当前点三个具体序列、前后 origin 深度相等、夹具与权限恢复、4A 私有证据和 ZIP 21 内容成员/摘要、5M 增量与 28 路径/保护路径；保留历史 PARTIAL/失败，不重跑 RV-01～04、06～07 或 G12～G26，不自动合并或关闭，保持 REVIEW_PENDING。
```
