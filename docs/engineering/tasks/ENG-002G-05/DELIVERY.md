# ENG-002G-05 / CP-000 交付

- **A 基线。** 2026-12-08 Asia/Shanghai，实际远端 master-jdk17 与独立起点均为 `93e9b988a9c566c9ac76aa07a8e73cd9b19e1283`。
- **B 治理。** [PR #28](https://github.com/weeleng/car_weight/pull/28) 已合并，双父为 `5196f594336c70b00c62c6ea40574593acf07f48` 与 `5c217b050a7d459cd6c526efbfc23147f0626add`。ENG-002G-04 已依 [APR-GOV-004](../../approvals/APR-GOV-004.md) CANCELLED / SCOPE_SUPERSEDED。硬件[历史归档入口](../../../archive/hardware-project/README.md)可读。[CI #14](https://github.com/weeleng/car_weight/actions/runs/47309434050) 默认 Reactor 跳测构建成功。项目状态和台账的当前指针追加最小修订，历史过程与批准原样。
- **C 边界。** PAD/上位机至平台 HTTP 应用层；设备作为黑盒数据来源。业务软件范围保持。
- **D/E。** [正式约束矩阵](constraint-matrix.md)与[现状/归属调查](system-inventory.md)。
- **F/G/H。** [外部依赖、检查点方案和风险](dependencies-and-plan.md)。

## I. 验收结果

| 项 | 结果 | 依据 |
| --- | --- | --- |
| CP0-01 基线、编号与授权 | PASS | 实际 refs、PR 查询、台账及完整授权。 |
| CP0-02 前置治理及边界 | PASS | PR #28 及合并对象，APR-GOV-004 与硬件归档，治理指针补记。 |
| CP0-03 正式约束与生产闸门 | PASS | 对应矩阵，正式路径无新增差异。 |
| CP0-04 现状及归属 | PASS | 固定树静态调查和两种归属候选。 |
| CP0-05 外部依赖和新计划 | PASS | 数据证据、模拟条件、候选检查点及审批门槛。 |
| CP0-06 范围、链接及持久化 | PASS | 暂存白名单、文档检查和固定提交回读。 |

- **J 交付方式。** 独立分支工程文档，以实际远端 SHA 定位。CP-000 暂停审阅，尚未启动 CP-01。
- **K 恢复。** 从 [CHECKPOINT](CHECKPOINT.md) 重新核实基线和批准后等待 CP-01 单独授权。未执行测试，DEC-001～004 PENDING，其余既有审批/阻断及证据状态保持。
