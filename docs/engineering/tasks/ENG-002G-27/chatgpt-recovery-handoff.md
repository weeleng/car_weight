# ENG-002G-27 ChatGPT 恢复入口

接收方：ChatGPT 工程主控会话。

当前状态：`IMPLEMENTATION_IN_PROGRESS`，CP-00 完成，已进入集中实施。

## 固定锚点

- 业务仓库：`weeleng/car_weight`；目标 `master-jdk17`；唯一任务分支 `engineering/eng-002g-27-execution-spatial-review`。
- Base：`79a9e79cd6da6e8c0c0ed283b99e99e764855b5d` / Tree `a33ba2a4aa2c55d2d96e152cc43c286247fe72da`。
- 固定设计：`weeleng/car_weight_evidence@5a7ad9be848b7450ae3a8af996d760df7d1bf60b` / Tree `ecdc14ea9a82048b2f3dea7302cd4271a8167142`。
- 生效授权：`weeleng/car_weight_evidence@cd435dbbf608aa6b2f55a10185a622a035ddbe81` / Tree `69706c99fdedb36e7ed965e8cd67a52cce6ac134`，父提交 `5a7ad9be848b7450ae3a8af996d760df7d1bf60b`。
- 长期规则：`weeleng/car_weight_evidence@f0ef06380dcbffc7fa97958f10c734c1350ed495`。
- 白名单 28 路径（21A/7M）；保护 Base 路径 12,539 条；零 DDL、零菜单/权限、零依赖变化。
- 模型：provider `deepseek`、alias `deepseek-flash`、effort `max`；1214 后缀不可独立观测。

## 下一步

从 CP-01 连续推进公开历史/任务只读契约、连续性算法、真实隔离验证、Vue3 页面、浏览器与构建，最终固定 S、D1、私有证据和 D2，进入 `REVIEW_PENDING`。不得重复 G12～G26 已关闭成果，不得合并、关闭或生产部署。
