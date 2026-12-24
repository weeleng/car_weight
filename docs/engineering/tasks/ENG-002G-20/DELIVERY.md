# ENG-002G-20 交付

固定 Base `686935643199dc9341b52904962051d9e8e4c495`，Tree `45d2256ee74b67e63a39d2b1e8b823a9b0201798`。任务分支 `engineering/eng-002g-20-track`，正式目标 `master-jdk17`。

受测 Commit `1c77f35bdfd80376e58e179889e72ae13d9c9a47`，Tree `7c6e20ba6ba4521a4888daab43ee8b341db054e3`。累计 53 条批准路径，44A／9M／0D／0R。固定 V0009 SHA-256 `2c0f83dcf6d005c3d62f67f2f1ebd55b46dd3830d069d831a03325f9b7e28897`，V0001～V0008 原字节保持不变。

- 新库迁移 9 条，V0008 升级 1 条，重复迁移均为 0。
- Maven 定向 7 项通过。后端打包与原生 JDK 17 隔离启动、前端类型检查与正式构建通过。
- 真实 HTTP 和 RabbitMQ 验证三种模拟定位、定向旧称重回归、解绑可重试、并发及回滚。Windows Edge 验证登录、轨迹、2,000 点上限、称重溯源和受限角色。
- 已完成 AC-01～23 的实施验证，AC-24 待 Draft 回读。10,000 点为合成查询夹具，未验证现场硬件或生产容量。Vite 报告大块提示。

[固定私有证据](https://github.com/weeleng/car_weight_evidence/tree/d008142ec5677fb30b5ed5d74008c8ab27d03d37/evidence/ENG-002G-20)。

## 远端交付

[Draft PR #52](https://github.com/weeleng/car_weight/pull/52) 指向 `master-jdk17`，状态 Draft。AC-01～24 的 Codex 实施验证均已完成，AC-24 按实际 PR 和证据回读判定 PASS。等候 ChatGPT 独立审核和负责人验收，状态 `REVIEW_PENDING`。
