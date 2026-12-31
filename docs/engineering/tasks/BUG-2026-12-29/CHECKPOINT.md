# BUG-2026-12-29 检查点

## 1. 固定工程锚点

- 目标分支：`master-jdk17`。
- 固定 Base：`62f60763594028d00a63acb9fc8cd8ba9ced2d1f` / Tree `b63da8e79a73789471851d0180c84787b91560e3`。
- 任务分支：`engineering/bugfix-2026-12-29`。
- 原固定受测 S：`f6e278c4870ea7bb75e61e399761b4ea0dd5045d` / Tree `b61eda438814fb8bbfa5ad4d4b4788680bf9e185`。
- 原最终交付 D、本轮整改起点：`7ab467a72940f9b96350d6346e7a6eb3c743b491` / Tree `7a989b4d9b667bee875e2bb20e054d71730b0632`。
- 固定整改受测 R1-S：`aaf8e78f487f55ac5203c236435bf4af404773dd` / Tree `44080c0ca628450e7cad1e5b57dc62940d7c57c8`。
- 最终整改交付 R1-D：本提交；实际 Commit/Tree 由远端回读及最终报告记录。
- Draft PR：[PR #60](https://github.com/weeleng/car_weight/pull/60)，目标 `master-jdk17`，保持 OPEN、Draft、未合并。

## 2. 授权、模型与范围

- 固定需求原件：`weeleng/car_weight_evidence@9742f76f4d47f2e45dc18e310a98a11863ff3aa8` / `bug_report/车载称重功能修改需求-2026-12-29.xlsx`，SHA-256 `c051cf01140668d82ce475417dbbf54a3e7b752596cacdbb07731bd0b794d224`。
- 负责人已批准 `BUG-FIND-01A～01E` 限定整改及 `BUG-RV-01～06` 补验。
- 本次实际可观测模型字段按负责人已核验结果记录：provider `deepseek`、alias `deepseek-flash`、reasoning effort `max`；上游精确 `1214` 后缀不可独立观测的限制继续保留。
- 相对原 D 的最大允许差异为 29 条路径（24M / 5A / 0D）：23 条源码/测试路径（20M / 3A）和 6 条任务文档路径（4M / 2A）。
- 本轮未新增或修改数据库表、字段、索引、DDL、迁移、Runner、菜单、权限、POM、依赖、锁文件或共享前端公共权限组件。

## 3. 连续实施状态

- `CP-R1-00`：完成。已核查 Base、原 S、原 D、任务分支、Draft PR、需求原件、模型可观测字段、工作区及精确白名单；未重跑 G12～G27 已关闭矩阵。
- `CP-R1-01`：完成。`FIND-01A` 租户行锁与车牌事务唯一性、`FIND-01B` 设备历史车牌、`FIND-01C` 称重历史车辆搜索、`FIND-01D` 远程选择请求失效、`FIND-01E` 项目成员搜索授权均已整改。
- `CP-R1-02`：完成。`BUG-RV-01～05` 已在独立 MySQL 8.4.13、Redis、RabbitMQ 与真实 Spring/HTTP 环境中补验；并发竞争使用独立事务和数据库锁等待观测。
- `CP-R1-03`：完成。`BUG-RV-06` 受影响 Java 单测、真实集成测试、后端打包、前端类型/格式/静态检查、构建及真实 Edge 浏览器补验均通过。
- `CP-R1-FINAL`：完成。已固定 R1-S，验证后仅修改六份批准文档形成 R1-D；未触碰原 `TASK.md`、`MODIFICATION-RECORD.md`、`EVIDENCE.md`。

## 4. 结果与清理

- R1-S 验证结果：29 项定向 Java/JUnit 测试（0 failure / 0 error / 0 skip）；18 项真实数据库/HTTP 观测；66 项 Edge 浏览器断言（0 fail、0 page error）；Server package、TypeScript、ESLint、Prettier、Stylelint 与本地构建退出码均为 0。
- 首次沙箱内 Java 测试因 Mockito/Byte Buddy 无法附加 JDK 测试代理而失败，失败日志已保留；同一命令在非沙箱隔离测试环境复验通过，未改动 R1-S。
- Edge 驱动调试中的首次候选计数时序失败、RFID 受控请求选择器误匹配失败及修正后复验均已保留或记录；最终 66 项断言全部 PASS。
- 本次任务临时后端（端口 `48280`）与预览服务（端口 `48080`）已停止；隔离容器 `bugr1-mysql-80d12c7a`、`bugr1-redis-80d12c7a`、`bugr1-rabbit-80d12c7a` 已停止并保留数据卷。
- 私有证据仓库本轮未写入、未提交；追加归档候选路径为 `evidence/BUG-2026-12-29/find-01/`，需负责人明确授权后再归档。
- 当前状态：`REVIEW_PENDING`。等待 ChatGPT / 工程主控进行限定独立复审；未自动合并、未关闭任务、未执行生产迁移或部署。

## 5. 恢复入口

- 整改实现：[REMEDIATION-RECORD.md](REMEDIATION-RECORD.md)。
- 补验证据：[REMEDIATION-EVIDENCE.md](REMEDIATION-EVIDENCE.md)。
- 交付状态：[DELIVERY.md](DELIVERY.md)。
- ChatGPT 固定入口：[chatgpt-recovery-handoff.md](chatgpt-recovery-handoff.md)。
