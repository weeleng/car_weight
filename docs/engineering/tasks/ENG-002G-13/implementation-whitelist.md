# 精确实施白名单

## 业务仓库（84 路径）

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

## 私有证据仓库（15 路径）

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


## FRONTEND 最终批准白名单

固定官方导入清单为 [official-import-manifest.tsv](https://github.com/weeleng/car_weight_evidence/blob/28999cebab3d6224f6ba41ec61981c14eaf7604d/evidence/ENG-002G-13/frontend/official-import-manifest.tsv)，包含 927 个原样路径和 5 个批准调整路径及各自实际 Blob、mode。六个保护路径详见 [protected-files.tsv](https://github.com/weeleng/car_weight_evidence/blob/28999cebab3d6224f6ba41ec61981c14eaf7604d/evidence/ENG-002G-13/frontend/protected-files.tsv)。加上下列有限业务路径，合计 954 条，943A／11M／0D／0R。固定受测实际 942A／5M，交付文档补齐后实际 942A／11M。可选 Server 配置未使用。

```text
A yudao-ui/yudao-ui-admin-vue3/src/api/sanitation/weighing/index.ts
A yudao-ui/yudao-ui-admin-vue3/src/views/sanitation/weighing/index.vue
A yudao-ui/yudao-ui-admin-vue3/src/views/sanitation/weighing/WeighingDetail.vue
A yudao-ui/yudao-ui-admin-vue3/src/views/sanitation/weighing/WeighingOriginal.vue
A script/database/validation/eng002g13-web-compose.yaml
A script/database/validation/run_eng002g13_web_lab.py
A script/database/validation/eng002g13-web-fixtures.sql
A script/database/validation/verify_eng002g13_web.py
A script/database/validation/ENG002G13-WEB.md
A yudao-server/src/main/resources/application-sanitation-web-test.yaml
A docs/engineering/tasks/ENG-002G-13/frontend-design.md
M docs/engineering/PROJECT_STATUS.md
M docs/engineering/TASK_REGISTER.md
M docs/engineering/tasks/ENG-002G-13/TASK.md
M docs/engineering/tasks/ENG-002G-13/PROGRESS.md
M docs/engineering/tasks/ENG-002G-13/CHECKPOINT.md
M docs/engineering/tasks/ENG-002G-13/ACCEPTANCE.md
M docs/engineering/tasks/ENG-002G-13/DELIVERY.md
M docs/engineering/tasks/ENG-002G-13/EVIDENCE.md
M docs/engineering/tasks/ENG-002G-13/owner-approvals.md
M docs/engineering/tasks/ENG-002G-13/implementation-whitelist.md
M docs/engineering/tasks/ENG-002G-13/chatgpt-recovery-handoff.md
```
