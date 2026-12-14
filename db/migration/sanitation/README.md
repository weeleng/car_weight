# 环卫单库版本化迁移

V0001 创建终端与来源授权。V0002 创建原始事件与 Outbox。四表使用 InnoDB、可信租户与 RuoYi 审计字段。issuer 与 device_uid 保留 ASCII 大小写差异。全局事件身份包含这两列和两个精确 U64 列。

单库隔离验证与显式 baseline 入口见 [Migration Runner](../../../script/database/migration-runner/README.md)。生产数据库迁移须单独审批。

V0002 分别保存三个版本分量。两个版本字符串以 UTF-8 字节存储，保留精确比较。device_event_time 按 UTC DATETIME(3) 保存设备原件解析结果，解析不可用时为 NULL。server_observed_time 独立保存可信入口产生的 UTC 毫秒，create_time 继续用于数据库审计。FIX-04B 缺少正式原件时间解析证据，生产默认路径不能生成设备时间。保留原件与全局身份唯一键，原件与 Outbox 仍以同一次本地事务提交。
