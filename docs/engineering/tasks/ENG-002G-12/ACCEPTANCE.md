# AC-01～24

| 项目 | 条件 | CP-00 状态 |
|---|---|---|
| AC-01 | 固定 Base、分支、白名单、原始授权一致  预检通过，交付时再核 |
| AC-02 | C-05、ACR-002、相关 ADR 及局部 DEC 更新正确  NOT_RUN |
| AC-03 | 实际 JDK17 编译及非跳过单元测试  NOT_RUN |
| AC-04 | Spring 真实 Bean、Mapper、租户拦截及事务管理器装配  NOT_RUN |
| AC-05 | 空白 MySQL 8.4 单库迁移  NOT_RUN |
| AC-06 | 已有 RuoYi 结构隔离 baseline 及迁移  NOT_RUN |
| AC-07 | 错误目标、UUID、端口、历史表、重复迁移及失败停止  NOT_RUN |
| AC-08 | 合法凭据成功，错误、过期、停用及轮换后旧凭据拒绝  NOT_RUN |
| AC-09 | 伪造租户、项目、车辆、来源及歧义授权拒绝  NOT_RUN |
| AC-10 | 可信租户建立、恢复及异常线程复用隔离  NOT_RUN |
| AC-11 | 原件、身份、版本、授权及业务归属不可替换  NOT_RUN |
| AC-12 | 首次原始事件与 Outbox 原子提交  NOT_RUN |
| AC-13 | Outbox 插入失败，原件回滚  NOT_RUN |
| AC-14 | 外部事务拒绝，提交前无可靠成功  NOT_RUN |
| AC-15 | 同身份同原件重复上传  NOT_RUN |
| AC-16 | 同身份不同原件拒绝  NOT_RUN |
| AC-17 | 并发重复只产生一份原件及 Outbox  NOT_RUN |
| AC-18 | Android/PDA 模拟输入共享全局原始身份  NOT_RUN |
| AC-19 | 跨租户全局唯一冲突无数据泄露  NOT_RUN |
| AC-20 | U64 最大值、ASCII 大小写、字节及 UTC 精确往返  NOT_RUN |
| AC-21 | 撤销、轮换、授权版本变化及归属歧义处理  NOT_RUN |
| AC-22 | 数据库不可用、提交未知及 Outbox 缺失时不误报成功  NOT_RUN |
| AC-23 | common、codec、auth、ingress 历史测试及三库工具兼容性  NOT_RUN |
| AC-24 | 证据、检查点、恢复入口、Draft PR 及生产限制完整  NOT_RUN |
