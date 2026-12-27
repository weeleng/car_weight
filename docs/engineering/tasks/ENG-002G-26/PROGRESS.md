# ENG-002G-26 实施进度

## CP-00 — 完成

- 已实际读取固定设计、附件 A～E、`SHA256SUMS`、正式生效授权及长期规则。设计目录七个文件摘要与 `SHA256SUMS` 一致；`SHA256SUMS` 自身为 `4fb1dfad27204f13877c40ebe6aaff9b16397d4711cb2874402a0cf4b99f32b1`；生效授权 SHA-256 为 `34baf28a33e734c5b37c3c5edf172fc027536cffdad94c610d9942b0a46eef11`。
- 业务远端 `master-jdk17` 为 `952171c492a6c79ec5e2ed4b84bb2e57adfa2fe8`，Tree 为 `ca2368f2966837e893e63a1c68ae3b2439fc0e42`；已创建唯一任务分支 `engineering/eng-002g-26-geofence`。
- 确定性核查 44 条白名单：35 条新增路径在 Base 不存在，9 条修改路径均为 mode `100644` 且 Base Blob 与附件 C 一致；Base 共 12,511 条路径，其中 12,502 条保护路径已生成确定性清单。
- 实际会话日志显示 provider `deepseek`、alias `deepseek-flash`、effort `max`；上游精确 `1214` 版本后缀不可独立观测，保留限制。
- 运行条件：OpenJDK 17.0.21.1 与 OpenJDK 21 均可用于构建，Maven 3.8.7，Node 24.24.0，npm 11.21.3；Docker 仅发现已停止的 G25 隔离容器，未启动或修改其他任务服务。
- 工作区无未提交基线改动；CP-00 无 STOP。

## 后续

## CP-01 — 完成

- V0014 与附件 A 逐字节一致（SHA-256 `15ba23cff79317cae0b56897f24352ce0a2cc9ba3dd079e86cc67b81e4ab2768`）；G26 菜单种子与附件 E 逐字节一致（SHA-256 `cbec023bab91b7afa00b8b2e405a0672b1a43fcdd2a6b56d1dada9e05dd39b72`）。
- `Target` 仅新增 `geofencelab`（`ENG002G26_`、`eng002g26-isolated`、上限 14）；`Runner` 增加 V0014 定序、两表结构、外键与 ASCII 二进制列校验，旧目标上限未改。
- Fresh 隔离 MySQL 8.4.13：固定 RuoYi 后显式 baseline 0，validate/migrate/validate/重复 migrate 全部退出 0；得到 57 张环卫表与 0～14 共 15 条历史。
- 非空 V0013 隔离库：升级前 55 表、0～13 历史与合成业务行；升级后 57 表、0～14 历史，既有 55 表结构/行数/确定性内容摘要保持，仅新增两张空围栏表。
- 旧 `spatiallab`、`routelab` 均拒绝 V0014 历史；错误隔离标记、错误历史表、非回环 URL、缺少 V0014 四类负向样本均退出 2 且未提交 DDL。
- 首次升级夹具误用 V0013 不允许的 `source_provider=PROJECT_DOCUMENT`，真实触发 `ck_splv_position`（3819）；事务核实零残留，改为允许值 `OTHER` 后复验通过，首次失败保留。
- 菜单前置检查确认历史父菜单存在、G26 四个候选 ID/path/component/permission 均不存在；精确种子执行后四行内容与附件 E 一致，未自动授予任何角色。

## 后续

CP-02：区域档案、不可变版本、精确几何、幂等、项目锁与事务回滚。
