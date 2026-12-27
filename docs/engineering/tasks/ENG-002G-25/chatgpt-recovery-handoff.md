# ENG-002G-25 ChatGPT 工程主控恢复入口

接收方：ChatGPT 工程主控会话。

当前状态：`REVIEW_PENDING`。G25-FIND-01 的 RV-01、RV-02、RV-04、RV-05 及 RV-03 限定续行均已实际完成，当前固定受测、续行交付 D1、续行私有证据与最终交付 D2 已形成；D2 仅以四份文档回填实际证据与 Draft PR 锚点。Codex 不自行合并、关闭任务、执行生产迁移/部署或解除 BLOCK。

## 固定锚点

- 业务仓库：`https://github.com/weeleng/car_weight`
- 目标分支：`master-jdk17`
- 任务分支：`engineering/eng-002g-25-spatial-map`
- 固定 Base / Tree：`1c48ac2b82edc9661dcec541a21ceaea6f94b59e` / `9f52a07a0b96e811cb725ca65b936cfd32ddd4e0`
- 原实施生效授权 / Tree：`b446eb499292407e4848bff9377cc2661330bbf9` / `a894e922c759e09bf4e540f7f2b92541aa759a30`
- G25-FIND-01 生效授权 / Tree：`7834d0d1f7dfb2b6ea240b0ee671bbad4bcb5215` / `14bc5aab0460a7135b29762f946c478212f69ef1`
- STOP-02 路径扩展授权 / Tree：`10ad6b1b2301f07ce9a0ad75b51f6626a3e60611` / `6e808bf0fd2c68791881f49dd89ce899d990a160`
- 固定设计 / Tree：`4d0e3ea653973e22bd5b9885cde0fe8097e06ea2` / `ac596a153dafba4497d4df5c7d8ac2d1dc873932`
- 原固定受测 / 原 D2（保留）：`a439e15fb4a43837a46205c8aa7d43140611d4ef` / `8c1002c3dee110aae214ef6b9311bd4daab0a3a1`；`3e284649bc1bd36c072a6a1e3338f00024e4d8f0` / `f07349150f1f81c74c88b6074b4749ecfb8a7d46`
- G25-FIND-01 起点：`720d572418c6727088be354d69f54fd035d8c367` / Tree `549454317fa6900ab8963512197c9b10ad8262cf`
- 当前固定受测 / Tree：`cc3da91894e497cf132b23a0c76b10da7aad42be` / `e5dcd339afd211e9db5f56f9d49ca9093c37fb1a`
- 续行交付 D1：`d1e2ee484e25c962aaa7874e8a1bcb8ee39f002a` / Tree `40cd8c6889ca30082f09e98dd752435e5d67f2af`；相对当前固定受测仅四份交付文档变化。
- 续行最终交付 D2：本提交；仅四份交付文档回填续行私有证据、摘要与 Draft PR 锚点，业务 Tree 保持固定受测 `e5dcd339afd211e9db5f56f9d49ca9093c37fb1a`。
- 原实施私有证据：`car_weight_evidence@09df812ac96f6091a3836642caf2ac5f26afe531` / Tree `e10fb4dcf3027ef9c3850eab165fcfe3f8e0d19d`。
- 原 FIND-01 私有证据：`car_weight_evidence@c0570e978c4fa4e676aef682297aedc1b251ccfc` / Tree `c5b18dc4de90ba75cb1388e708312440d38e1036`；保留 RV-03 原始 53 次外域 FAIL 与 RV-01/02/04/05 PASS。
- 续行私有证据：`car_weight_evidence@c36872679c2561fa4b2870b6a813beaf54b6a0c8` / Tree `90821879377fd3a09cfd6b688ed6d589b5638b39`，Parent `10ad6b1b2301f07ce9a0ad75b51f6626a3e60611`；仅新增 `evidence/ENG-002G-25/review-find-01/rv03-continuation/` 下 `acceptance.md`、`environment.json`、`validation-evidence.zip`、`SHA256SUMS` 四路径；`SHA256SUMS` 自身 `4db810632dc6905732db1845caa7f6c73c2bc92184c212c6dff17285c6c08b94`；ZIP `1,082,165` 字节、`68` 成员、SHA-256 `c080dabb9f707e605ddd044208ffdae781892ac78b768a3acde2aa975f19e385`；`members.json` SHA-256 `6fd46c9ce7b455345dfe7a7384324d988a95661dd85dc6e49b028fb551c226f2`。
- Draft PR：[#57](https://github.com/weeleng/car_weight/pull/57)，目标 `master-jdk17`，归档时 D1 Head `d1e2ee484e25c962aaa7874e8a1bcb8ee39f002a`，`OPEN`、Draft、未合并、变更路径 42 条；D2 仅回填四份交付文档。
- 当前累计白名单：42 条（29A/13M）；Base 保护路径 12,469 条。
- 续行模型与计量：可观测 provider `deepseek`、alias `deepseek-flash`、effort `max`；`2026-12-27T14:28:31.269Z` 至 `2026-12-27T14:46:59.673349Z` 墙钟 `1,108.404` 秒；Token input `96,591,170` / cached_input `96,478,592` / cache_write `0` / output `147,052` / reasoning `76,823` / total `96,738,222`；费用 `UNKNOWN`。
- 隔离清理：本轮续行 fresh MySQL `eng25-fresh-1610b3b9`、Redis `eng25-redis-88be1db5`、RabbitMQ `eng25-rabbit-30416cdf`、后端 PID `708107`、预览/WMTS PID `708242` 均已停止；端口关闭，隔离卷、日志、失败现场与历史证据保留。

## 本次复审重点

1. 核对当前固定受测 `cc3da91894e497cf132b23a0c76b10da7aad42be` 相对 `720d5724...` 仅两条获批路径变化，且 Base 累计白名单 42 条（29A/13M）、保护路径 12,469 条、V0001～V0013 原字节保持。
2. 核对 RV-03 原真实 FAIL（默认构建 53 次外域请求尝试）仍保留在原 FIND-01 证据中；续行默认与合成两种构建真实 Edge 各 30/30 PASS，外域请求尝试/外部 JS/外域业务数据/上下文请求/页面内 fetch/XHR 调用均为 0。
3. 核对两个整改文件：`tongji/index.ts` 默认关闭百度统计且不因 `VITE_APP_BAIDU_CODE` 启用；`svgIcon/index.ts` 注册 10 个集合中 41 个必要图标定义与 3 个图标别名映射及许可元数据，并在应用挂载前禁用 Iconify 远程 API/fetch；未知图标无远程回退。
4. 核对本地图标、登录/首页/G25/项目切换/退出操作，默认构建不自动启用地图，合成 WMTS 仅回环，构建体积变化为 `+27,310` 字节。
5. 核对 RV-01/02/04/05、AC-03/08/09/18/19/23/24 的原 FIND-01 PASS 证据直接继承，未重复全量 Maven/JUnit、迁移、并发或控制点矩阵。
6. 核对续行私有证据四路径、Commit/Tree、ZIP 成员摘要、Draft PR 状态与最终 `REVIEW_PENDING`；LIM-01～04、BLOCK-001～007 及全部历史限制继续有效。

## 可直接恢复的提示词

```text
请对 ENG-002G-25 厨余垃圾专题地图、服务对象空间档案及项目运营空间视图执行 ChatGPT 工程主控限定独立复审。固定 Base 1c48ac2b82edc9661dcec541a21ceaea6f94b59e，G25-FIND-01 授权 7834d0d1f7dfb2b6ea240b0ee671bbad4bcb5215，STOP-02 路径扩展授权 10ad6b1b2301f07ce9a0ad75b51f6626a3e60611，固定设计 4d0e3ea653973e22bd5b9885cde0fe8097e06ea2，当前固定受测 cc3da91894e497cf132b23a0c76b10da7aad42be，原 FIND-01 证据 c0570e978c4fa4e676aef682297aedc1b251ccfc，续行证据 c36872679c2561fa4b2870b6a813beaf54b6a0c8，续行交付 D1 d1e2ee484e25c962aaa7874e8a1bcb8ee39f002a，任务分支 engineering/eng-002g-25-spatial-map，Draft PR #57。请优先核对 RV-03 续行证据与两项公共前端修改，继承已通过的 RV-01/02/04/05 及全部历史限制，不重复审核 G12～G24，当前状态 REVIEW_PENDING。
```

## 历史与边界继承

继承 G12～G24 已关闭成果、全部历史失败与限制、未批准技术决定、BLOCK-001～007、原称重/审核/任务/交付/计量/计费/异常事实及生产约束。本任务不包含合并、关闭、生产迁移/部署、真实商业底图、真实跨站统计服务、真实跨 CRS 校核、真实客户/设备数据或 G23 后续范围。
