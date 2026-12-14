# CP-00

固定 Base affef811731ee0e626af59cd7ff25a20db01aa60，Tree fdc526f0f39cacad0bf529544811e667ec3e9225。任务分支 engineering/eng-002g-12-reliable-ingest。初始检查点从 Git 提交历史按 CP-00 读取。下一阶段 CP-01，先核查隔离环境及迁移安全条件。

## CP-01 进行中，STOP-09

最近已保存并核实的检查点仍为 CP-00 a7297bc89c364b5d59491dfbc99fac80ef050407。CP-01 的架构调整、迁移及终端认证草稿保留在任务分支工作区。场景 A 首次实际迁移失败，CP-01 尚未形成检查点提交。CP-02 和 CP-FINAL 尚未开始。

### STOP-09 限定恢复核查后的暂停

最近正式检查点仍为 CP-00 a7297bc89c364b5d59491dfbc99fac80ef050407。已核对专项审核 ZIP 和恢复前工作区内容。最新授权与本次核查追加在授权、进度和证据记录。CP-01 在 FIX-04 的设备事件时间来源处触发 STOP-03，等待核实已批准契约。原 A 现场保留，A2 尚未创建，B 仍为空库。

## CP-01 隔离迁移复验

CP-01 的复验证据见 EVIDENCE.md。A 首次失败作为永久历史保留，A2 空库复验及 B 已有结构迁移通过。FIX-04A 的字段、内部原件时间投影和测试用契约已落实，FIX-04B 缺少正式原件解析证据。后续继续可信授权、原件及 Outbox 的真实事务和最终验收。

## CP-02

上一个已核实远端检查点 CP-01 f829bd4fef4aea527f22c5a1be124ebc2c898e35，Tree 77e046544262acd9757f3c88a24878e0219e472f。CP-02 验证使用独立业务事务夹具，不修改 A、A2、B。通过真实 Spring/MyBatis 及 MySQL 执行原件、Outbox、并发、租户与故障验证。FIX-04B 仍缺正式协议证据。详见 EVIDENCE.md。

## CP-FINAL

CP-02 固定受测提交 `90be2ec3e3bd472ba432f469fc4c383850cbabbd`，Tree `1ccb4a1e0e2eb697d99e32a3de2c88723144851a`，父提交为 CP-01 `f829bd4fef4aea527f22c5a1be124ebc2c898e35`。该固定提交已远端核实并复测。最终文档提交与固定受测提交的差异只涉及验收、项目台账、证据入口和恢复交接。以实际 Draft PR 确认交付状态。
