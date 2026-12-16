# ENG-002G-13 BACKEND 授权交接补件

来源：本会话负责人批准及前述附件的人工整理转录。原始消息ID、精确时间 UNKNOWN；字节级一致性 NOT_VERIFIED。本文件不是新增批准，不扩大授权。若与原批准冲突，保持 STOP-02。

## 负责人正式发布原文

作为垃圾车载称重系统项目负责人，正式发布并批准上述第11节《ENG-002G-13 后端限定实施批准》完整正文及附件A～G。批准业务仓库84条路径、证据仓库15条路径、CP-00～CP-04、38项验收及18项停止条件。授权ChatGPT完成实施授权交接并发布与批准范围一致的Codex限定实施指令。CP-05、PR合并、任务关闭及生产部署仍不授权。

## 第11节批准正文

作为垃圾车载称重系统项目负责人，依据 W01～W07 已确认规划、已确认的全部7项分段实施方向及 ChatGPT 工程主控最终实施审批材料，正式批准 ENG-002G-13 后端阶段限定实施。

### 一、固定基线
业务仓库：weeleng/car_weight。
正式目标：master-jdk17。
固定 Base：fc7ef1ba8c43c657d6bee22184cd6600e70cc99a。
固定 Git Tree：16f1298eb118940ae4a24db8d4331af8b063c2a2。
任务分支：engineering/eng-002g-13-weighing。
证据仓库：weeleng/car_weight_evidence。
证据目标：main。
固定证据仓库初始HEAD：25175e6d01838fcdb34877b9555d0a11fc9bce0b。
固定工程规则提交：ebf8938985b9db119ce992b08b6603b423533480。

### 二、批准范围
仅批准 CP-00～CP-04。
批准本轮附件A～G所列完整业务仓库白名单、数据库迁移正文、技术实施契约、38项验收矩阵、18项停止条件、证据仓库白名单及检查点交付要求。
业务仓库限定84条路径，71新增、13修改。
证据仓库限定15条新增路径。
允许在限定范围内创建任务分支、实施代码、执行隔离测试、提交检查点、推送任务分支、归档限定证据及创建Draft PR。

### 三、技术要求
保持单MySQL数据库及逻辑域边界。
复用现有RuoYi、可靠INGEST、Flyway及RabbitMQ基础设施。
MOBA仅作为第三方厂家接入验证实例，不作为平台通用数据标准。
必须实现厂商无关称重模型、原始数据保护、可靠Relay、BUSINESS Inbox及必要Business Outbox。
Business Outbox本阶段仅完成可靠持久化。
不得虚构设备时间、单桶重量、有效计量状态及责任主体归属。
必须验证功能权限、租户隔离及项目数据范围。

### 四、验收要求
必须执行真实JDK17、隔离MySQL8.4及RabbitMQ测试。
必须实际验证迁移、并发幂等、可靠事务、重投恢复及必要历史回归。
固定样本必须从证据仓库读取并重新计算原始字节摘要。
不允许使用跳过测试的构建结果替代验收。
触发任一停止条件立即暂停受影响实施并提交证据。

### 五、交付边界
CP-04完成后停止实施，创建或保持Draft PR，提交固定受测提交及完整证据，等待ChatGPT独立审核。
CP-05完整Vue3管理端另行批准。
不批准Codex自行合并PR、关闭任务或扩大实施范围。

### 六、禁止范围
不批准生产部署、生产数据库迁移、正式设备接入、正式协议冻结、正式VWCP L2 ACK、控制板Release、计费、调度及独立Gateway部署架构变更。
不解除任何历史BLOCK、未验证项或待批准技术决定。
不修改历史迁移及已关闭任务固定证据。
本次批准仅适用于ENG-002G-13后端限定实施。

## 附件A 精确白名单

```text
A sanitation-modules/sanitation-event/sanitation-event-biz/src/main/java/cn/iocoder/yudao/module/sanitation/event/controller/ingress/MobaTestIngressController.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/main/java/cn/iocoder/yudao/module/sanitation/event/service/ingress/MobaTestIngressService.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/main/java/cn/iocoder/yudao/module/sanitation/event/service/ingress/MobaEnvelopeParser.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/main/java/cn/iocoder/yudao/module/sanitation/event/config/MobaTestIngressProperties.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/main/java/cn/iocoder/yudao/module/sanitation/event/config/MobaTestIngressConfiguration.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/main/java/cn/iocoder/yudao/module/sanitation/event/api/ingest/IngestEventApiImpl.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/main/java/cn/iocoder/yudao/module/sanitation/event/service/relay/IngestOutboxRelay.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/main/java/cn/iocoder/yudao/module/sanitation/event/service/relay/IngestOutboxPublisher.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/main/java/cn/iocoder/yudao/module/sanitation/event/job/IngestOutboxRelayJob.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/main/java/cn/iocoder/yudao/module/sanitation/event/config/IngestRabbitMQConfiguration.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/main/java/cn/iocoder/yudao/module/sanitation/event/config/IngestRelayProperties.java
A sanitation-modules/sanitation-event/sanitation-event-api/src/main/java/cn/iocoder/yudao/module/sanitation/event/api/ingest/IngestEventApi.java
A sanitation-modules/sanitation-event/sanitation-event-api/src/main/java/cn/iocoder/yudao/module/sanitation/event/api/ingest/dto/IngestEventDTO.java
A sanitation-modules/sanitation-event/sanitation-event-api/src/main/java/cn/iocoder/yudao/module/sanitation/event/api/message/OriginalIngestedMessage.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/model/weighing/StandardWeighingEvent.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/model/weighing/WeightMeasurement.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/model/weighing/BinMeasurement.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/model/weighing/WeighingMode.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/model/weighing/MeasurementStatus.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/adapter/weighing/MobaWeighingAdapter.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/service/weighing/WeighingProjectionService.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/service/weighing/WeighingPersistenceService.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/mq/OriginalIngestedConsumer.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/dal/dataobject/weighing/WeighingRecordDO.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/dal/dataobject/weighing/WeighingDetailDO.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/dal/dataobject/message/BusinessInboxDO.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/dal/dataobject/message/BusinessOutboxDO.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/dal/mysql/weighing/WeighingRecordMapper.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/dal/mysql/weighing/WeighingDetailMapper.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/dal/mysql/message/BusinessInboxMapper.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/dal/mysql/message/BusinessOutboxMapper.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/controller/admin/weighing/WeighingController.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/controller/admin/weighing/vo/WeighingPageReqVO.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/controller/admin/weighing/vo/WeighingRespVO.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/controller/admin/weighing/vo/WeighingDetailRespVO.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/controller/admin/weighing/vo/WeighingSummaryRespVO.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/controller/admin/weighing/vo/WeighingOriginalRespVO.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/service/weighing/WeighingQueryService.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/main/java/cn/iocoder/yudao/module/sanitation/operation/service/security/WeighingProjectAccessService.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/test/java/cn/iocoder/yudao/module/sanitation/event/service/ingress/MobaEnvelopeParserTest.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/test/java/cn/iocoder/yudao/module/sanitation/event/service/ingress/MobaTestIngressServiceTest.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/test/java/cn/iocoder/yudao/module/sanitation/event/service/relay/IngestOutboxRelayTest.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/test/java/cn/iocoder/yudao/module/sanitation/event/service/relay/IngestOutboxPublisherTest.java
A sanitation-modules/sanitation-event/sanitation-event-biz/src/test/java/cn/iocoder/yudao/module/sanitation/event/api/ingest/IngestEventApiTest.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/test/java/cn/iocoder/yudao/module/sanitation/operation/adapter/weighing/MobaWeighingAdapterTest.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/test/java/cn/iocoder/yudao/module/sanitation/operation/model/weighing/StandardWeighingEventTest.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/test/java/cn/iocoder/yudao/module/sanitation/operation/service/weighing/WeighingPersistenceServiceTest.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/test/java/cn/iocoder/yudao/module/sanitation/operation/service/weighing/WeighingQueryServiceTest.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/test/java/cn/iocoder/yudao/module/sanitation/operation/mq/OriginalIngestedConsumerTest.java
A sanitation-modules/sanitation-operation/sanitation-operation-biz/src/test/java/cn/iocoder/yudao/module/sanitation/operation/service/security/WeighingProjectAccessServiceTest.java
M sanitation-modules/sanitation-event/sanitation-event-biz/src/main/java/cn/iocoder/yudao/module/sanitation/event/dal/mysql/ingest/IngestEventMapper.java
M sanitation-modules/sanitation-event/sanitation-event-biz/src/main/java/cn/iocoder/yudao/module/sanitation/event/dal/mysql/ingest/IngestOutboxMapper.java
M sanitation-modules/sanitation-event/sanitation-event-biz/src/main/java/cn/iocoder/yudao/module/sanitation/event/dal/dataobject/ingest/IngestOutboxDO.java
M yudao-server/pom.xml
M sanitation-modules/sanitation-event/sanitation-event-biz/pom.xml
M sanitation-modules/sanitation-operation/sanitation-operation-biz/pom.xml
M db/migration/sanitation/README.md
M docs/engineering/PROJECT_STATUS.md
M docs/engineering/TASK_REGISTER.md
M script/database/migration-runner/src/main/java/cn/iocoder/sanitation/tools/Runner.java
M script/database/migration-runner/src/main/java/cn/iocoder/sanitation/tools/Target.java
M script/database/migration-runner/README.md
M script/database/validation/README.md
A db/migration/sanitation/V0003__sanitation_weighing.sql
A yudao-server/src/main/resources/application-sanitation-test.yaml
A yudao-server/src/test/resources/application-eng002g13-test.yaml
A script/database/validation/run_eng002g13_lab.py
A script/database/validation/eng002g13-compose.yaml
A script/database/validation/src/test/java/cn/iocoder/sanitation/tools/WeighingMigrationTest.java
A script/database/validation/eng002g13-security-fixtures.sql
A yudao-server/src/test/java/cn/iocoder/yudao/server/SanitationWeighingIntegrationTest.java
A yudao-server/src/test/java/cn/iocoder/yudao/server/SanitationRelayIntegrationTest.java
A yudao-server/src/test/java/cn/iocoder/yudao/server/SanitationWeighingSecurityTest.java
A docs/engineering/tasks/ENG-002G-13/TASK.md
A docs/engineering/tasks/ENG-002G-13/owner-approvals.md
A docs/engineering/tasks/ENG-002G-13/technical-design.md
A docs/engineering/tasks/ENG-002G-13/implementation-whitelist.md
A docs/engineering/tasks/ENG-002G-13/ACCEPTANCE.md
A docs/engineering/tasks/ENG-002G-13/CHECKPOINT.md
A docs/engineering/tasks/ENG-002G-13/EVIDENCE.md
A docs/engineering/tasks/ENG-002G-13/chatgpt-recovery-handoff.md
A docs/engineering/tasks/ENG-002G-13/SHA256SUMS
A docs/engineering/tasks/ENG-002G-13/PROGRESS.md
A docs/engineering/tasks/ENG-002G-13/DELIVERY.md
```
## 附件B V0003 SQL（结构等价转录，非原文逐字复制）
```sql
ALTER TABLE sanitation_ingest_outbox
 ADD COLUMN attempt_count int NOT NULL DEFAULT 0,
 ADD COLUMN next_retry_at datetime(3) DEFAULT NULL,
 ADD COLUMN claim_token varbinary(64) DEFAULT NULL,
 ADD COLUMN claim_until datetime(3) DEFAULT NULL,
 ADD COLUMN published_at datetime(3) DEFAULT NULL,
 ADD COLUMN last_error_code varchar(64) DEFAULT NULL,
 ADD KEY ix_outbox_pending (tenant_id,status,next_retry_at,id),
 ADD KEY ix_outbox_claim (tenant_id,status,claim_until,id);
CREATE TABLE sanitation_weighing_record (
id bigint NOT NULL AUTO_INCREMENT,
source_event_id bigint NOT NULL, project_id bigint NOT NULL, vehicle_id bigint NOT NULL, occurred_at datetime(3) DEFAULT NULL, source_record_at datetime(3) DEFAULT NULL, received_at datetime(3) NOT NULL, time_quality varchar(32) NOT NULL, gross_weight decimal(12,3) DEFAULT NULL, tare_weight decimal(12,3) DEFAULT NULL, net_weight decimal(12,3) DEFAULT NULL, weighing_mode varchar(32) NOT NULL, measurement_status varchar(32) NOT NULL, longitude decimal(10,7) DEFAULT NULL, latitude decimal(10,7) DEFAULT NULL, coordinate_system varchar(32) DEFAULT NULL, source_status varchar(64) DEFAULT NULL, source_error_code varchar(64) DEFAULT NULL, projection_version varchar(64) NOT NULL,
tenant_id bigint NOT NULL DEFAULT '0' COMMENT '租户编号',
creator varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
updater varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
deleted bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
PRIMARY KEY (id),
UNIQUE KEY uk_source_event (source_event_id), KEY ix_vehicle_time (tenant_id,vehicle_id,occurred_at), KEY ix_project_time (tenant_id,project_id,occurred_at), KEY ix_received_time (tenant_id,received_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='称重作业主记录';
CREATE TABLE sanitation_weighing_detail (
id bigint NOT NULL AUTO_INCREMENT,
weighing_id bigint NOT NULL, detail_no int NOT NULL, bin_position varchar(32) DEFAULT NULL, identification_type varchar(32) DEFAULT NULL, identification_value varbinary(128) DEFAULT NULL, identification_status varchar(32) NOT NULL, producer_id bigint DEFAULT NULL, service_point_id bigint DEFAULT NULL, attribution_status varchar(32) NOT NULL, gross_weight decimal(12,3) DEFAULT NULL, tare_weight decimal(12,3) DEFAULT NULL, net_weight decimal(12,3) DEFAULT NULL,
tenant_id bigint NOT NULL DEFAULT '0' COMMENT '租户编号',
creator varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
updater varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
deleted bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
PRIMARY KEY (id),
UNIQUE KEY uk_weighing_detail (weighing_id,detail_no), KEY ix_producer (tenant_id,producer_id), KEY ix_identification (tenant_id,identification_value)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='单桶称重明细';
CREATE TABLE sanitation_business_inbox (
id bigint NOT NULL AUTO_INCREMENT,
source_event_id bigint NOT NULL, consumer_code varbinary(64) NOT NULL, message_type varbinary(64) NOT NULL, processing_status varchar(32) NOT NULL, processed_at datetime(3) DEFAULT NULL, failure_code varchar(64) DEFAULT NULL,
tenant_id bigint NOT NULL DEFAULT '0' COMMENT '租户编号',
creator varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
updater varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
deleted bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
PRIMARY KEY (id),
UNIQUE KEY uk_consumer_event (consumer_code,source_event_id,message_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='业务消费幂等记录';
CREATE TABLE sanitation_business_outbox (
id bigint NOT NULL AUTO_INCREMENT,
aggregate_id bigint NOT NULL, message_type varbinary(64) NOT NULL, message_payload longblob NOT NULL, status varchar(32) NOT NULL,
tenant_id bigint NOT NULL DEFAULT '0' COMMENT '租户编号',
creator varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '创建者',
create_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
updater varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci DEFAULT '' COMMENT '更新者',
update_time datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
deleted bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
PRIMARY KEY (id),
UNIQUE KEY uk_aggregate_message (aggregate_id,message_type), KEY ix_status (tenant_id,status,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='业务可靠事件记录';
```
不修改V0001/V0002；无跨域外键；不以tenant_id/deleted放宽唯一性；禁止自动repair/clean及生产迁移。部分DDL失败保留证据暂停。
## 附件C 技术契约（整理转录）
隔离Server HTTP默认关闭，复用Terminal Token/SourceGrant/INGEST。MOBA单事件，受控ScaleId映射，完整原件含前缀和换行；整数克精确转换，DECIMAL kg；不猜测RFID字节序、时区、状态、单桶重量或责任主体。固定epoch仅隔离，不冒充正式L2 ACK。Relay原子领取、网络发布与事务分离，持久消息及可靠队列、Confirm和不可路由检查、claim_token条件更新、过期恢复、失败留痕不删除。初始建议扫描5秒、批量100、Confirm10秒、租约60秒、最大10次，避免批量租约耗尽。消费者校验租户、通过Event公开API读可信原件及摘要，投影后Inbox、主记录、必要明细、Business Outbox及Inbox完成同事务，提交后ACK。确定性解析失败持久拒绝，暂时故障不得误判。WEIGHING_RECORDED仅持久化。GET /sanitation/weighing/page、/get、/summary、/original，复用RuoYi，功能权限、租户、项目三层检查，隔离配置默认拒绝，SQL阶段限制项目，原件独立权限。预期2条、60kg及0kg、上报合计60kg、确认有效0条，不计费。
## 附件D 验收矩阵（全部NOT_RUN）
- BE-AC-01 固定基线及样本摘要一致；证据：输入清单
- BE-AC-02 V0001、V0002字节不变；证据：SHA-256
- BE-AC-03 V0003隔离迁移成功；证据：MySQL迁移记录
- BE-AC-04 RuoYi公共字段符合规范；证据：Schema查询
- BE-AC-05 全局事件唯一键保持；证据：唯一约束测试
- BE-AC-06 样本A完整原件保存；证据：字节比对
- BE-AC-07 样本B完整前缀保存；证据：字节比对
- BE-AC-08 Token及SourceGrant验证；证据：集成测试
- BE-AC-09 未授权设备拒绝；证据：负向测试
- BE-AC-10 隔离接入默认关闭；证据：启动及路由测试
- BE-AC-11 多事件报文明确拒绝；证据：负向测试
- BE-AC-12 两个样本重量转换正确；证据：精确数值断言
- BE-AC-13 RFID信息正确保留；证据：投影断言
- BE-AC-14 无RFID记录正常保留；证据：投影断言
- BE-AC-15 未知时区不伪造UTC；证据：时间字段断言
- BE-AC-16 未知厂商状态不认定有效计量；证据：状态断言
- BE-AC-17 单桶称重模型通过；证据：人工测试向量
- BE-AC-18 双桶独立称重模型通过；证据：人工测试向量
- BE-AC-19 双桶合计不虚构单桶重量；证据：人工测试向量
- BE-AC-20 重复上传不重复持久化；证据：MySQL集成测试
- BE-AC-21 同身份不同原件拒绝；证据：冲突测试
- BE-AC-22 Relay并发领取安全；证据：并发测试
- BE-AC-23 Relay领取过期恢复；证据：故障注入
- BE-AC-24 Confirm丢失恢复；证据：故障注入
- BE-AC-25 不可路由消息正确处理；证据：RabbitMQ测试
- BE-AC-26 旧领取者更新被拒绝；证据：并发测试
- BE-AC-27 重复消费不重复生成称重；证据：重投测试
- BE-AC-28 并发消费幂等；证据：并发测试
- BE-AC-29 BUSINESS事务失败整体回滚；证据：MySQL故障注入
- BE-AC-30 提交后重投一致性；证据：故障恢复测试
- BE-AC-31 永久解析失败持久化；证据：拒绝记录
- BE-AC-32 租户缺失或不一致拒绝；证据：安全测试
- BE-AC-33 查询租户及项目隔离；证据：安全集成测试
- BE-AC-34 原件追溯及独立权限；证据：权限测试
- BE-AC-35 统计不重复累计主明细；证据：SQL及API断言
- BE-AC-36 不生成自动计费结果；证据：业务范围核查
- BE-AC-37 JDK17实际测试通过；证据：JUnit XML及日志
- BE-AC-38 ENG-002G-12必要回归通过；证据：历史回归证据
## 附件E 停止条件
- STOP-01 正式基线漂移
- STOP-02 固定规则或负责人授权缺失、冲突
- STOP-03 需要白名单外文件变更
- STOP-04 固定样本摘要不一致
- STOP-05 隔离MySQL或RabbitMQ不可用
- STOP-06 历史迁移文件发生变化
- STOP-07 绕过认证或来源授权
- STOP-08 原件完整性或事件身份被破坏
- STOP-09 原件与INGEST Outbox原子性失败
- STOP-10 BUSINESS事务原子性失败
- STOP-11 重复消费产生重复业务
- STOP-12 固定测试epoch进入生产配置
- STOP-13 跨租户或项目越权
- STOP-14 JDK17实际测试失败
- STOP-15 引入未批准依赖或模块
- STOP-16 扩展至计费、调度或正式协议冻结
- STOP-17 固定证据不可恢复
- STOP-18 未经批准进入CP-05
## 附件F 证据白名单
```text
A evidence/ENG-002G-13/backend/input-manifest.json
A evidence/ENG-002G-13/backend/migration-report.md
A evidence/ENG-002G-13/backend/schema-verification.json
A evidence/ENG-002G-13/backend/sample-verification.json
A evidence/ENG-002G-13/backend/ingest-verification.json
A evidence/ENG-002G-13/backend/relay-verification.json
A evidence/ENG-002G-13/backend/business-transaction-verification.json
A evidence/ENG-002G-13/backend/security-verification.json
A evidence/ENG-002G-13/backend/query-verification.json
A evidence/ENG-002G-13/backend/regression-report.md
A evidence/ENG-002G-13/backend/environment-verification.json
A evidence/ENG-002G-13/backend/test-results.tar.gz
A evidence/ENG-002G-13/backend/execution-logs.tar.gz
A evidence/ENG-002G-13/backend/archive-manifest.json
A evidence/ENG-002G-13/backend/SHA256SUMS
```
包内完整成员路径、长度、SHA256；禁止凭据、生产数据、无关文件。SHA256SUMS不含自身；业务交付文档引用证据提交，避免循环。
## 附件G 检查点
CP-00 授权归档、环境、固定输入、白名单（01、02）；CP-01 统一模型及MOBA接入（06～19）；CP-02 迁移及业务事务（03～05、20、21、29、31）；CP-03 Relay及RabbitMQ消费（22～28、30、32）；CP-04 查询、权限、统计及回归（33～38）。依赖未就绪的验收可延后，不得提前PASS。固定受测提交、实际结果、证据提交、完整范围及恢复交接。ENG-002G-13 IN_PROGRESS / BACKEND REVIEW_PENDING / FRONTEND NOT_AUTHORIZED。保持Draft PR，不关闭。
## 固定样本
证据固定提交25175e6d01838fcdb34877b9555d0a11fc9bce0b，third_data/moba/。
A 称重+识别数据.txt，747字节，Blob a3fb02358df187fccffc03b0a1da86f36d9b8c52，SHA256 cc195cd9753b944bfe3e3d2350eba8dc60904e5a68a29241c5fbc8fbdeb7b5d7，EventId11284，MOBA-000001，67/7/60kg，RFID D05B421400004000。
B 单称重数据.txt，516字节，Blob 512d73d673b6978ac6804e00da2e6116be46be40，SHA256 4cba112440095068ee182c970213f7f7fb6b7aad8c617a1c85013faacb05a725，EventId663，MOBA-000002，4/4/0kg，无RFID，保留B88C;及LF。两者issuer MOBA-TEST、epoch0仅隔离。CP-00重算原始字节，不一致STOP-04。
## 前置规划来源（摘要，不是原始批准全文）
W01统一主明细；W02受控设备映射及单事件；W03可靠INGEST/Relay/MQ/Inbox/Outbox；W04查询统计不计费调度；W05单任务检查点；W06隔离Server HTTP不改变长期独立Gateway，不启用完整IoT；W07完整Vue3另行实施。
分段方向：单任务分段；后端CP00～04；Business Outbox仅持久化；CP05另批；84路径存在性接受；固定名称归档包；集中审批不递归治理。
负责人确认原文：作为垃圾车载称重系统项目负责人，正式确认上述ENG-002G-13分段实施方向确认正文全部7项内容。授权ChatGPT完成最终完整实施批准材料。W01～W07保持有效。本次不授权Codex实施，不修改仓库，不批准生产部署。
## 交接限制
本文件包含正式批准正文、精确路径、SQL结构等价转录及附件C～G文字整理，非原会话完整逐字导出。W01～W05原始负责人全文未取得。不得声称原始全文已验证。Codex须依据已收到的正式实施指令及原始授权核对；若要求逐字完整材料仍缺失，保持STOP-02。只读同步诊断已由Codex报告通过，CP-00尚未开始。不得自动解除停止条件。

## STOP-02 正式补充批准

负责人本轮实际批准正文转交：

> 作为垃圾车载称重系统项目负责人，正式批准上述第6节《ENG-002G-13 BACKEND STOP-02 最终补充批准》完整正文及其引用的第2～4节全部内容。确认固定SHA-256授权补件具有独立实施授权效力，批准两组MOBA隔离绑定及7个管理端测试账号配置。保留历史来源限制。授权Codex重新核查STOP-02，通过后从CP-00恢复限定实施。其他原批准范围及禁止事项保持不变。

固定补件 ENG-002G-13-BACKEND-AUTHORIZATION.md 为 27589 字节，SHA-256 d457b6da94797a640f4d03d77accd3721386b6b401bd07ea4a91c79afc6cfd0e。负责人接受其中批准正文、W01～W07 规划转录、附件 A～G、结构等价 SQL 及技术契约整理作为独立实施依据。W01～W05 原始消息全文不再是本阶段前置条件。ORIGINAL_MESSAGE_ID = UNKNOWN，ORIGINAL_MESSAGE_TIME = UNKNOWN，BYTE_LEVEL_CONSISTENCY = NOT_VERIFIED。

### 两组获批隔离绑定

| 样本 | ScaleId | Terminal ID | Terminal UID | SourceGrant ID | issuer | deviceUid | tenant_id | project_id | vehicle_id | credential_version | grant_version | epoch | eventSeq |
| --- | --- | ---: | --- | ---: | --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| A | LB3-966 1234 | 13001 | MOBA-TEST-T01 | 13101 | MOBA-TEST | MOBA-000001 | 1301 | 13201 | 13301 | 1 | 1 | 0 | 11284 |
| B | LB3-966 001 | 13002 | MOBA-TEST-T02 | 13102 | MOBA-TEST | MOBA-000002 | 1301 | 13202 | 13302 | 1 | 1 | 0 | 663 |

以上全部为虚构隔离数据。终端分别生成独立随机 Token，仅通过隔离环境注入原文，数据库保存 SHA-256。Terminal 及 SourceGrant 初始启用，在隔离测试期间有效。禁用、过期及变更用独立事务或可恢复夹具。请求正文不提供可信租户、项目或车辆。SubsidiaryId 不用于租户归属。受控映射仅确定隔离来源，可信业务归属依赖 Terminal 及 SourceGrant。固定 epoch 仅用于隔离。

### 七个获批管理端测试账号

| user_id | username | tenant_id | allowed_projects | query | original |
| ---: | --- | ---: | --- | --- | --- |
| 13401 | eng13_all | 1301 | 13201、13202 | ALLOW | ALLOW |
| 13402 | eng13_project_a | 1301 | 13201 | ALLOW | ALLOW |
| 13403 | eng13_project_b | 1301 | 13202 | ALLOW | ALLOW |
| 13404 | eng13_query_only | 1301 | 13201、13202 | ALLOW | DENY |
| 13405 | eng13_no_permission | 1301 | 13201、13202 | DENY | DENY |
| 13406 | eng13_other_tenant | 1302 | 13203 | ALLOW | ALLOW |
| 13407 | eng13_no_project | 1301 | 无配置 | ALLOW | ALLOW |

功能权限为 sanitation:weighing:query、sanitation:weighing:original。账号均为普通隔离账号，无超级管理员或跨租户权限。项目授权按 tenant_id 与 user_id 默认拒绝。密码、Token、有效期与隔离资源名按安全测试需要生成，秘密不归档。

### 实施指令附带的预期及拒绝验收

eng13_all 预期 2 条、上报净重 60kg；eng13_project_a 预期 1 条、60kg；eng13_project_b 预期 1 条、0kg；eng13_query_only 预期 2 条、60kg 且原件拒绝；eng13_no_permission 查询和原件均拒绝；eng13_other_tenant 不得访问 1301 且自身查询为空；eng13_no_project 空结果或明确拒绝。

实际验收须覆盖 A/B 相互冒用设备、无效 Token、禁用或过期来源授权、未配置 ScaleId、伪造租户或业务归属、跨项目详情和原件、查询权限与原件权限分离、无功能权限、跨租户、无项目、未登录、MQ 消息租户缺失或不一致。拒绝结果不泄露业务内容。沿用 BE-AC-08、09、32、33、34。

固定基线、84/15 路径、CP-00～04、BE-AC-01～38 与 STOP-01～18 保持。隔离配置及夹具仅放在现有白名单，默认关闭且不用于生产。CP-05、合并、工程关闭、生产启用、迁移、正式设备接入及协议冻结未获批准。

## CP-05B 隔离数据库初始化顺序补充批准

用户转交的实施指令明确记录，项目负责人已正式批准《ENG-002G-13 CP-05B 隔离数据库初始化顺序修正及条件式恢复批准》。授权在新独立隔离实例上先导入固定 RuoYi 基础 SQL，再通过现有 Runner 显式 baseline 0、校验及执行 V0001～V0003。原失败实例保留原样。DB-RC-01～12 全部通过后可连续实施 CP-05B～E。原业务白名单及其他停止条件继续有效，扩展证据归档须精确授权。原始平台消息 ID、精确时间为 UNKNOWN，字节一致性为 NOT_VERIFIED。


## ENG-002G-13 FRONTEND CP-05E 限定证据归档及最终交付批准

来源为项目负责人在本轮用户补件中提供的批准完整正文。补件记录负责人通过“批准第八节”正式批准材料 A，并接受材料 B、C。精确时间、消息 ID 及 GitHub 固定授权链接未提供。以下保留正式批准正文。

作为垃圾车载称重系统项目负责人：

### 一、接受归档前审核

接受 ChatGPT 工程主控归档前独立审核结论：

PRE_ARCHIVE_REVIEWED_WITH_LIMITATIONS。

接受固定运行证据包实际 SHA-256、83个成员、82条内部摘要、81条内部 Manifest 记录、RC 及 DB-RC 专项摘要和历史失败包核查结果。

接受 FE-AC-01～23 的归档前独立审核结果：9项 PASS、14项 PASS_WITH_LIMITATIONS。

接受 FE-LIM-01～07 审核限制。

FE-AC-24 保持 BLOCKED，直至正式交付条件实际满足。

### 二、固定基线

业务仓库：weeleng/car_weight

正式目标：master-jdk17

Base：
f2f9d12a3cf72e294198136a87d1e42aa6bcaf96

Tree：
e83428b7be9536593d2d3c7f34004e5f77c1eb2d

任务分支：
engineering/eng-002g-13-frontend

固定受测提交：
ffcbd6d865d1b54751992b483f0aaae6f49dc727

Tree：
70a4c5101f59becca3e5b25010e8e5988a9069e0

私有证据仓库：weeleng/car_weight_evidence

目标：main

预期 HEAD：
ada3638dae9ac1ef9fbabcbd24c186a680f68f0c

Tree：
ace23bf4e371d5e9c7c0fb62b7d1204e84a054ca

### 三、接受已有证据归档

接受固定证据提交 ada3638dae9ac1ef9fbabcbd24c186a680f68f0c 实际新增的三份材料：

evidence/ENG-002G-13/frontend/runtime-evidence.zip

evidence/ENG-002G-13/frontend/archive-manifest.json

evidence/ENG-002G-13/frontend/acceptance.md

补充接受 acceptance.md 路径。

保留实际归档历史，不追溯认定此前已获得扩展写入授权。

禁止覆盖上述三个固定文件。

### 四、批准剩余精确证据路径

仅允许新增以下10条路径：

evidence/ENG-002G-13/frontend/official-import-manifest.tsv

evidence/ENG-002G-13/frontend/protected-files.tsv

evidence/ENG-002G-13/frontend/environment.json

evidence/ENG-002G-13/frontend/frontend-build.log

evidence/ENG-002G-13/frontend/http-verification.json

evidence/ENG-002G-13/frontend/browser-verification.json

evidence/ENG-002G-13/frontend/browser-evidence.zip

evidence/ENG-002G-13/frontend/SHA256SUMS

evidence/ENG-002G-13/frontend/plan-e-validation/validation-package.zip

evidence/ENG-002G-13/frontend/plan-e-validation/SHA256SUMS

取消单独归档 conditional-resume.zip 及其摘要的候选安排。

复用现有运行包中的 RC、DB-RC 和历史失败证据。

### 五、批准长期规则更新

仅允许修改：

recovery/PROJECT_RULES.md

保留已有全部长期工程规则，追加或完善：

1. FE-PLAN-04～06。
2. 官方管理端根据实际启用模块及业务需求按需导入。
3. 固定官方版本、依赖锁及实际依赖闭包。
4. 保护历史文件，不为未启用行业建设兼容层。
5. 清除演示默认登录信息及硬编码凭据。
6. 安全构建环境变量和产物凭据检查。
7. 当前隔离验证场景下先导入固定 RuoYi 结构，再通过现有 Runner 显式 baseline 0。
8. 保留历史失败、实际测试结果及审核限制。

不得扩大为生产迁移授权。

不得修改 RECOVERY_INDEX.md 或其他历史证据文件。

### 六、批准证据提交

允许 Codex 在核查实际远端、文件属性、来源映射、完整摘要、敏感信息及精确路径后，向私有证据仓库 main 提交一次限定归档。

本次提交范围为10A／1M／0D／0R。

相对于原证据基线198d6c55734220157f51efde1c68b58e3f89b993，累计范围为13A／1M。

固定运行证据包 SHA-256：

6f95b2b2cec4f13d9027354e9a73923c27ba181e898b86494b7b07e480a23e1c

固定方案 E 历史验证包 SHA-256：

c89a8c69f22c66001fa8f9774fc573e45bc28eb402e84fda92f130a5ba9004cf

任一基线漂移、摘要不匹配、敏感信息异常或路径冲突立即停止。

提交后核查 Commit、Parent、Tree、实际路径、Blob 及摘要。

### 七、批准完成 CP-05E

允许 Codex 在原954条业务白名单范围内完成最终工程记录、任务台账、验收记录、交付记录、证据索引及 ChatGPT 恢复入口。

固定受测提交后的业务仓库变更仅限原批准工程文档，不修改受测软件源码、构建配置或验证脚本。

保留 Codex 原验收结果及 ChatGPT 独立审核限制。

不要求使用未使用的可选 Server 配置路径。

允许创建 Draft PR，正式目标为 master-jdk17。

在证据归档、最终恢复入口及 Draft PR 全部实际完成后，方可依据实际结果更新 FE-AC-24。

最终状态为 REVIEW_PENDING，等待 ChatGPT 最终独立审核。

### 八、授权边界

本次不新增工程任务。

不授权修改正式后端、数据库迁移工具、业务数据库结构或扩大业务功能。

不授权 PR 合并、工程关闭、生产迁移或生产部署。

本次归档前审核接受不替代最终工程验收批准。
