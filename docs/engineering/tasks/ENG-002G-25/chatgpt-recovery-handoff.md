# ENG-002G-25 ChatGPT 工程主控恢复入口

接收方：ChatGPT 工程主控会话。

当前状态：`REVIEW_PENDING`。固定受测与 D1 已形成；私有证据和 Draft PR 归档后，仅以 D2 四份文档回填实际锚点。Codex 不自行合并、关闭任务、执行生产迁移/部署或解除 BLOCK。

## 固定锚点

- 业务仓库：`https://github.com/weeleng/car_weight`
- 目标分支：`master-jdk17`
- 任务分支：`engineering/eng-002g-25-spatial-map`
- 固定 Base / Tree：`1c48ac2b82edc9661dcec541a21ceaea6f94b59e` / `9f52a07a0b96e811cb725ca65b936cfd32ddd4e0`
- 生效授权 / Tree：`b446eb499292407e4848bff9377cc2661330bbf9` / `a894e922c759e09bf4e540f7f2b92541aa759a30`
- 固定设计 / Tree：`4d0e3ea653973e22bd5b9885cde0fe8097e06ea2` / `ac596a153dafba4497d4df5c7d8ac2d1dc873932`
- 固定受测 / Tree：`a439e15fb4a43837a46205c8aa7d43140611d4ef` / `8c1002c3dee110aae214ef6b9311bd4daab0a3a1`
- 归档时交付 D1：本提交；相对固定受测仅四份交付文档变化。
- 最终交付 D2：D1 推送、私有证据归档后，仅四份交付文档回填实际证据与 Draft PR 锚点；业务 Blob 不变。
- 私有证据：`weeleng/car_weight_evidence` 的 `evidence/ENG-002G-25/` 六条新增路径；实际 Commit/Tree 与摘要见私有证据及 D2。

## 限定复审重点

1. 核对固定 Base/Tree、生效授权与原固定设计七文件，业务白名单 40 条（29A/11M）、12,471 条保护路径及 V0001～V0012 原字节。
2. 核对 V0013/菜单原字节、`spatiallab`、空库/V0012 升级/重复迁移、旧目标拒绝、59 项负向约束与历史事实保护。
3. 核对空间档案不可变版本、严格 JSON、大整数 ID、幂等/CAS、项目锁后重授权、父子对象、事务回滚及真实 Spring 直接入口。
4. 核对 G20 KITCHEN 车辆、原 G20 语义、G24/G17/G16/G21/G18/G22 复用、真实 Mapper SQL/EXPLAIN 与 53 旧表保护。
5. 核对官方 Vue3 页面、合成 WMTS、坐标隔离、坏 capabilities 降级、真实 Edge 29/29、只读/无空间权限及项目切换清屏。
6. 核对私有证据六路径、Commit/Tree、ZIP 成员摘要、Draft PR 目标/Head/状态及最终 `REVIEW_PENDING`；LIM-01～04 与 BLOCK-001～007 保持有效。

## 可直接恢复的提示词

```text
请对 ENG-002G-25 厨余垃圾专题地图、服务对象空间档案及项目运营空间视图执行 ChatGPT 工程主控限定独立复审。固定 Base 1c48ac2b82edc9661dcec541a21ceaea6f94b59e，生效授权 b446eb499292407e4848bff9377cc2661330bbf9，固定设计 4d0e3ea653973e22bd5b9885cde0fe8097e06ea2，固定受测 a439e15fb4a43837a46205c8aa7d43140611d4ef，任务分支 engineering/eng-002g-25-spatial-map。仅核对本任务、四份交付文档差异、私有证据、Draft PR 及限定隔离证据，不重复审核 G12～G24 已关闭成果。继承全部历史限制、未批准决定、LIM-01～04 与 BLOCK-001～007，当前状态 REVIEW_PENDING。
```

## 历史与边界继承

继承 G12～G24 已关闭成果、历史失败与限制、未批准技术决定、BLOCK-001～007、原称重/审核/任务/交付/计量/计费/异常事实及生产约束。本任务不包含合并、关闭、生产迁移/部署、真实商业底图、真实跨 CRS 校核、真实客户/设备数据或 G23 后续范围。
