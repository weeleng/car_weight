# CP-00 交付状态

已建立授权、白名单、设计与验收入口。正式实现、测试、迁移及私有证据交付 NOT_RUN。最终受测提交与 Draft PR 待实际生成。生产迁移、部署、协议冻结、L2 ACK、设备 Release 及生产阻断继续按原边界处理。

## CP-FINAL 实际交付入口

正式目标 master-jdk17 的固定 Base 为 `affef811731ee0e626af59cd7ff25a20db01aa60`。任务分支 engineering/eng-002g-12-reliable-ingest。固定受测版本 CP-02 `90be2ec3e3bd472ba432f469fc4c383850cbabbd`。最后归档提交仅整理文档。实际 Draft PR、最终 HEAD、Tree 及 CI 以最终交付查询为准。

本地 JDK17 定向 18 项通过，原四组件回归 109 项通过。历史三库 JDK21/Maven 3.9.12 的 45 项脚本检查和 12 项 JUnit 均通过。证据见 [EVIDENCE](EVIDENCE.md)，逐项结果见 [ACCEPTANCE](ACCEPTANCE.md)。生产部署、迁移、正式协议冻结、正式 L2 ACK、控制板 Release、合并和工程关闭各自保留审批边界。
