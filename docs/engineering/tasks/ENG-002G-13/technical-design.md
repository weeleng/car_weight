# 后端限定技术设计

隔离Server HTTP默认关闭，复用Terminal Token/SourceGrant/INGEST。MOBA单事件，受控ScaleId映射，完整原件含前缀和换行；整数克精确转换，DECIMAL kg；不猜测RFID字节序、时区、状态、单桶重量或责任主体。固定epoch仅隔离，不冒充正式L2 ACK。Relay原子领取、网络发布与事务分离，持久消息及可靠队列、Confirm和不可路由检查、claim_token条件更新、过期恢复、失败留痕不删除。初始建议扫描5秒、批量100、Confirm10秒、租约60秒、最大10次，避免批量租约耗尽。消费者校验租户、通过Event公开API读可信原件及摘要，投影后Inbox、主记录、必要明细、Business Outbox及Inbox完成同事务，提交后ACK。确定性解析失败持久拒绝，暂时故障不得误判。WEIGHING_RECORDED仅持久化。GET /sanitation/weighing/page、/get、/summary、/original，复用RuoYi，功能权限、租户、项目三层检查，隔离配置默认拒绝，SQL阶段限制项目，原件独立权限。预期2条、60kg及0kg、上报合计60kg、确认有效0条，不计费。

数据库结构见 [附件 B](owner-approvals.md#附件b-v0003-sql结构等价转录非原文逐字复制)。隔离设备和管理端授权采用负责人补充批准配置。
