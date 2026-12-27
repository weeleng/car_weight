# 环卫单库版本化迁移

V0001 创建终端与来源授权。V0002 创建原始事件与 Outbox。四表使用 InnoDB、可信租户与 RuoYi 审计字段。issuer 与 device_uid 保留 ASCII 大小写差异。全局事件身份包含这两列和两个精确 U64 列。

单库隔离验证与显式 baseline 入口见 [Migration Runner](../../../script/database/migration-runner/README.md)。生产数据库迁移须单独审批。

V0002 分别保存三个版本分量。两个版本字符串以 UTF-8 字节存储，保留精确比较。device_event_time 按 UTC DATETIME(3) 保存设备原件解析结果，解析不可用时为 NULL。server_observed_time 独立保存可信入口产生的 UTC 毫秒，create_time 继续用于数据库审计。FIX-04B 缺少正式原件时间解析证据，生产默认路径不能生成设备时间。保留原件与全局身份唯一键，原件与 Outbox 仍以同一次本地事务提交。

## ENG-002G-13

V0003 增加 INGEST Outbox 的领取与投递状态字段，创建称重主记录、明细及 BUSINESS Inbox 和 Outbox。在同一业务库保留域边界和全局唯一性。V0001、V0002 保持固定字节。G13 隔离模式在现有 Runner 中使用 weighing 目标。

## V0004 环卫档案与归属

V0004 新增项目及版本化授权、责任主体及来源单元、厂商无关 RFID 绑定、车辆及历史、设备及安装历史共九表，并扩展两张称重表的不可变快照。旧称重新增字段保持 NULL；V0001～V0003 按原字节和已执行校验和保留。

## ENG-002G-15 审核版本

V0005 增加追加式审核版本及对应明细。未审核以无版本表示。有效收运重量取最新接受版本，保留原始称重查询和原件。V0005 使用隔离 `review` 目标验证，已有 RuoYi 基线使用显式 baseline 0，已有 V0004 库保留历史校验和后升级。

V0006 adds the five collection planning and execution tables. Use the isolated
`collection` target for a fixed RuoYi catalog with baseline 0 or for a verified
V0005 catalog. The older targets remain capped at their existing versions.

V0007 adds the seven delivery and transport tables. Run it with the isolated
`delivery` target on a verified V0006 catalog or the fixed RuoYi catalog after
explicit baseline 0. Existing targets retain their existing version limits.

## ENG-002G-19 计费隔离迁移

`billing` 目标上限为 V0008，使用 `ENG002G19_*` 与 `eng002g19-isolated`，沿用回环、TLS、UUID、迁移用户及固定历史表保护。空隔离库先导入固定 RuoYi 基础结构，再显式 baseline 0、validate、migrate、validate 及重复 migrate。既有 V0007 隔离库保持原历史，执行 validate、migrate、validate 及重复 migrate。

## ENG-002G-20 定位隔离迁移

V0009 新增定位 Inbox、不可变历史点和车辆最新定位指针。`tracklab` 隔离目标支持从固定 RuoYi 结构显式 baseline 0 后迁移，以及从已验证的 V0008 升级。V0001～V0008 和既有目标版本上限保持原样。

## ENG-002G-22 运营异常中心

V0010 新增 `sanitation_operation_exception` 与追加式 `sanitation_operation_exception_log` 两表。`exceptionlab` 隔离目标使用 `ENG002G22_*` 与 `eng002g22-isolated`，版本上限为 V0010。空隔离库先导入固定 RuoYi 结构并显式 baseline 0，再执行 validate、migrate、validate 和重复 migrate；已验证 V0009 独立库保留原 9 条迁移历史及既有数据，仅应用 V0010。V0001～V0009 原字节及既有目标版本上限保持不变。

## ENG-002G-23 月度账单与线下结算

V0011 仅新增 `sanitation_billing_customer_grant`、`sanitation_billing_bill_settlement` 与追加式 `sanitation_billing_bill_settlement_log`，不修改旧账单表、不回填状态。`settlementlab` 隔离目标使用 `ENG002G23_*` 与 `eng002g23-isolated`，版本上限为 V0011。空隔离库先显式 baseline 0，再执行 validate、migrate、validate 和重复 migrate；既有 V0010 库保留原历史及非空事实，仅应用 V0011。V0001～V0010 原字节及全部既有目标版本上限保持不变。

## ENG-002G-24 固定线路、周期班次及计划批量生成

V0012 仅新增 `sanitation_collection_route`、`sanitation_collection_route_version`、`sanitation_collection_route_point`、`sanitation_collection_schedule`、`sanitation_collection_schedule_version` 与 `sanitation_collection_generation` 六表，不修改 V0001～V0011 或 G17 既有计划、任务、对象及日志表。`routelab` 隔离目标使用 `ENG002G24_*`、`eng002g24-isolated`，版本上限为 V0012。空隔离库先导入固定 RuoYi 结构并显式 baseline 0，再执行 validate、migrate、validate 和重复 migrate；既有 V0011 隔离库保留 11 条历史及保护事实，仅应用 V0012。V0001～V0011 原字节和全部既有目标版本上限保持不变。

## ENG-002G-25 空间位置档案

V0013 仅新增 `sanitation_producer_location_version` 与 `sanitation_service_point_location_version` 两张不可变位置版本表，不修改 V0001～V0012、主体/服务点主档或其他业务事实。`spatiallab` 隔离目标使用 `ENG002G25_*`、`eng002g25-isolated`，版本上限为 V0013。空隔离库先导入固定 RuoYi 结构并显式 baseline 0，再执行 validate、migrate、validate 和重复 migrate；既有 V0012 隔离库保留原 53 张环卫表、业务事实和 0～12 历史，仅应用 V0013。V0001～V0012 原字节及全部既有目标版本上限保持不变。

## ENG-002G-26 项目服务区域

V0014 仅新增 `sanitation_geofence` 与 `sanitation_geofence_version` 两张区域主档及不可变完整版本表，不修改 V0001～V0013、既有业务事实或原位置版本。`geofencelab` 隔离目标使用 `ENG002G26_*`、`eng002g26-isolated`，版本上限为 V0014。空隔离库先导入固定 RuoYi 结构并显式 baseline 0，再执行 validate、migrate、validate 和重复 migrate；既有 V0013 隔离库保留原 55 张环卫表、业务事实和 0～13 历史，仅应用 V0014。V0001～V0013 原字节及全部既有目标版本上限保持不变。
