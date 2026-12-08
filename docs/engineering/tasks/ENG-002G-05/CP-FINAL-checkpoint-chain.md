# 全阶段检查点

起始正式目标：`93e9b988a9c566c9ac76aa07a8e73cd9b19e1283`。各行起点与父提交相同。

| 阶段 | 起点及父 SHA | 交付 | 路径 | 历史验收 | 方法 | 证据 | 审核及剩余依赖 |
|---|---|---|---:|---|---:|---|---|
| CP-00 | `93e9b988a9c566c9ac76aa07a8e73cd9b19e1283` | [`d5934f1ac6a1d042f58bcb6229e29b97631d3475`](https://github.com/weeleng/car_weight/commit/d5934f1ac6a1d042f58bcb6229e29b97631d3475) | 10 | 初始化 6 PASS，独立计数 | 0 | [固定原件](https://github.com/weeleng/car_weight/blob/d5934f1ac6a1d042f58bcb6229e29b97631d3475/docs/engineering/tasks/ENG-002G-05/EVIDENCE.md) | 经下一阶段开工授权接受；HTTP 设计待后续 |
| CP-01 | `d5934f1ac6a1d042f58bcb6229e29b97631d3475` | [`d3a76a36c2d2e495758db6380a45ad6c51cfe604`](https://github.com/weeleng/car_weight/commit/d3a76a36c2d2e495758db6380a45ad6c51cfe604) | 34 | 候选 18 PASS | 8 | [固定原件](https://github.com/weeleng/car_weight/blob/d3a76a36c2d2e495758db6380a45ad6c51cfe604/docs/engineering/tasks/ENG-002G-05/evidence/cp-01/SHA256SUMS) | 经下一阶段开工授权接受；真实 API/T1 待验 |
| CP-02 | `d3a76a36c2d2e495758db6380a45ad6c51cfe604` | [`1cd84cc1257e029c0fbbafd60af284f5a70c4a34`](https://github.com/weeleng/car_weight/commit/1cd84cc1257e029c0fbbafd60af284f5a70c4a34) | 36 | 候选 24 PASS | 10 | [固定原件](https://github.com/weeleng/car_weight/blob/1cd84cc1257e029c0fbbafd60af284f5a70c4a34/docs/engineering/tasks/ENG-002G-05/evidence/cp-02/SHA256SUMS) | 经下一阶段开工授权接受；真实认证待验 |
| CP-03 | `1cd84cc1257e029c0fbbafd60af284f5a70c4a34` | [`210a36c5e53f702703a681fa7f16127df1765f1e`](https://github.com/weeleng/car_weight/commit/210a36c5e53f702703a681fa7f16127df1765f1e) | 33 | 候选 30 PASS | 7 | [固定原件](https://github.com/weeleng/car_weight/blob/210a36c5e53f702703a681fa7f16127df1765f1e/docs/engineering/tasks/ENG-002G-05/evidence/cp-03/SHA256SUMS) | 经下一阶段开工授权接受；数据库集成后来分层补证 |
| CP-04 | `210a36c5e53f702703a681fa7f16127df1765f1e` | [`840538d583fd507de74d801610f9fe674191cc7f`](https://github.com/weeleng/car_weight/commit/840538d583fd507de74d801610f9fe674191cc7f) | 51 | 38 PASS / 2 NOT_RUN | 17 | [固定原件](https://github.com/weeleng/car_weight/blob/840538d583fd507de74d801610f9fe674191cc7f/docs/engineering/tasks/ENG-002G-05/evidence/cp-04/SHA256SUMS) | 经下一阶段开工授权接受；原状态保留 |
| CP-05 | `840538d583fd507de74d801610f9fe674191cc7f` | [`34992eb0d7f6fdf9b5314c8f6b98dc1f8499e0e3`](https://github.com/weeleng/car_weight/commit/34992eb0d7f6fdf9b5314c8f6b98dc1f8499e0e3) | 36 | 23 PASS / 25 NOT_RUN | 4 | [固定原件](https://github.com/weeleng/car_weight/blob/34992eb0d7f6fdf9b5314c8f6b98dc1f8499e0e3/docs/engineering/tasks/ENG-002G-05/evidence/cp-05/SHA256SUMS) | 经下一阶段开工授权接受；接受受限实证，全集成待验 |

CP-FINAL 的内容提交直接继承 CP-05。远端提交与 PR 回读记录见交接文件。

CP-01～05 合计 160 条历史验收，133 PASS / 0 FAIL / 0 BLOCKED / 27 NOT_RUN。46 个历史方法执行记录（8/10/7/17/4）独立于轮次，CP-05 另两个脚本退出 0。CP-00 的 6 项另计。首次失败日志保持。
