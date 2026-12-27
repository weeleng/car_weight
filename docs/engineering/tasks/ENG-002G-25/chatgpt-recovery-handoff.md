# ENG-002G-25 ChatGPT 工程主控恢复入口

接收方：ChatGPT 工程主控会话。

当前状态：`REVIEW_PENDING`。固定受测、D1、私有证据与 Draft PR 已形成；D2 仅以四份文档回填实际证据锚点。Codex 不自行合并、关闭任务、执行生产迁移/部署或解除 BLOCK。

## 固定锚点

- 业务仓库：`https://github.com/weeleng/car_weight`
- 目标分支：`master-jdk17`
- 任务分支：`engineering/eng-002g-25-spatial-map`
- 固定 Base / Tree：`1c48ac2b82edc9661dcec541a21ceaea6f94b59e` / `9f52a07a0b96e811cb725ca65b936cfd32ddd4e0`
- 生效授权 / Tree：`b446eb499292407e4848bff9377cc2661330bbf9` / `a894e922c759e09bf4e540f7f2b92541aa759a30`
- 固定设计 / Tree：`4d0e3ea653973e22bd5b9885cde0fe8097e06ea2` / `ac596a153dafba4497d4df5c7d8ac2d1dc873932`
- 固定受测 / Tree：`a439e15fb4a43837a46205c8aa7d43140611d4ef` / `8c1002c3dee110aae214ef6b9311bd4daab0a3a1`
- 归档时交付 D1：本提交；相对固定受测仅四份交付文档变化。
- 最终交付 D2：本提交；仅四份交付文档回填实际证据与 PR 锚点，业务 Blob 保持固定受测。
- 私有证据：`weeleng/car_weight_evidence@09df812ac96f6091a3836642caf2ac5f26afe531` / Tree `e10fb4dcf3027ef9c3850eab165fcfe3f8e0d19d`，Parent `b446eb499292407e4848bff9377cc2661330bbf9`；仅六条新增路径，`SHA256SUMS` 自身 `c9a6e65409820ee7751bdcb3f8bb21d7aefbfcecd0c81f65d1f8349e25a4568e`；ZIP `1,493,960` 字节、`159` 成员、SHA-256 `f987a0c94006a34df6344100e9a37578e40e1a023c7ce4ce124164fb2c174029`。
- Draft PR：[#57](https://github.com/weeleng/car_weight/pull/57)，目标 `master-jdk17`，归档时 D1 Head `6fca90b2569d79cc3f2a51011d317fe8fe2deff2`，`OPEN`、Draft、未合并；D2 仅四份文档回填。
- 隔离清理：本轮预览、后端、Redis、RabbitMQ 与两个 MySQL 8.4 容器已停止，隔离卷、日志、失败现场与证据保留；其他任务服务未触碰。
- 实际模型字段：provider `deepseek`、model alias `deepseek-flash`、effort `max`；上游精确 1214 后缀不可独立观测。证据快照墙钟 `7,229.704` 秒，Token total `387,621,677`（input `387,002,798`、cached `385,499,520`、output `618,879`、reasoning `292,225`），费用 `UNKNOWN`。

## 限定复审重点

1. 核对固定 Base/Tree、生效授权与原固定设计七文件，业务白名单 40 条（29A/11M）、12,471 条保护路径及 V0001～V0012 原字节。
2. 核对 V0013/菜单原字节、`spatiallab`、空库/V0012 升级/重复迁移、旧目标拒绝、59 项负向约束与历史事实保护。
3. 核对空间档案不可变版本、严格 JSON、大整数 ID、幂等/CAS、项目锁后重授权、父子对象、事务回滚及真实 Spring 直接入口。
4. 核对 G20 KITCHEN 车辆、原 G20 语义、G24/G17/G16/G21/G18/G22 复用、真实 Mapper SQL/EXPLAIN 与 53 旧表保护。
5. 核对官方 Vue3 页面、合成 WMTS、坐标隔离、坏 capabilities 降级、真实 Edge 29/29、只读/无空间权限及项目切换清屏。
6. 核对私有证据六路径、Commit/Tree、ZIP 成员摘要、Draft PR 目标/Head/状态及最终 `REVIEW_PENDING`；LIM-01～04 与 BLOCK-001～007 保持有效。

## 可直接恢复的提示词

```text
请对 ENG-002G-25 厨余垃圾专题地图、服务对象空间档案及项目运营空间视图执行 ChatGPT 工程主控限定独立复审。固定 Base 1c48ac2b82edc9661dcec541a21ceaea6f94b59e，生效授权 b446eb499292407e4848bff9377cc2661330bbf9，固定设计 4d0e3ea653973e22bd5b9885cde0fe8097e06ea2，固定受测 a439e15fb4a43837a46205c8aa7d43140611d4ef，私有证据 09df812ac96f6091a3836642caf2ac5f26afe531，任务分支 engineering/eng-002g-25-spatial-map，Draft PR #57。仅核对本任务、四份交付文档差异、私有证据、Draft PR 及限定隔离证据，不重复审核 G12～G24 已关闭成果。继承全部历史限制、未批准决定、LIM-01～04 与 BLOCK-001～007，当前状态 REVIEW_PENDING。
```

## 历史与边界继承

继承 G12～G24 已关闭成果、历史失败与限制、未批准技术决定、BLOCK-001～007、原称重/审核/任务/交付/计量/计费/异常事实及生产约束。本任务不包含合并、关闭、生产迁移/部署、真实商业底图、真实跨 CRS 校核、真实客户/设备数据或 G23 后续范围。
