作为垃圾车载称重系统项目负责人，依据正式基线 `cf720f442177f31d80a74473ea61a5bdec283b52`、已批准的 ID-REVIEW-V1 技术审批包、ID-01～10 限定技术决定及 GOV-REC-01 主动恢复规范：



一、正式批准启动 ENG-002G-09 事件身份与幂等契约基础组件的软件实施。



二、批准 Codex 在核对远端基线、原始授权及分支状态后，创建独立任务分支 `engineering/eng-002g-09-event-identity`，按 CP-000、CP-01、CP-02、CP-03、CP-FINAL 执行、提交、推送及远端回读。



三、批准生产代码范围：

- 新增 SourceEventId.java。
- 新增 SourceEventOriginal.java。
- 新增 SourceEventRelation.java。
- 新增 SourceEventComparator.java。
- 局部修改 TerminalJsonCodec.java。

批准新增对应的五个测试类，不修改已有六个历史测试类，不新增运行依赖，不修改根 POM、模块 POM、BOM 或全局 Jackson 配置。



四、批准在 CP-000 中：

1. 完整持久化 ENG-002G-09 技术设计批准及本次实施授权。
2. 最小化持久化 ENG-002G-08A CLOSED 批准、PR #35 合并后核查、CI #21 结果及正式基线。
3. 最小化补充 docs/engineering/session-recovery.md，落实 GOV-REC-01。
4. 建立 ENG-002G-09 五份任务文件、恢复提示词及交接记录。
5. 按仓库现有规则新增审批记录并更新 PROJECT_STATUS.md 和 TASK_REGISTER.md。

不修改 AGENTS.md、codex-workflow\.md、历史审批原件或历史归档证据。



五、批准执行实际 JDK17、Maven 3.9.12 隔离模块测试、原60次历史测试回归、ID-AC-01～19 验收、依赖树及 jdeps 核查。



批准使用独立隔离测试夹具验证模拟摘要碰撞，不允许引入正式摘要校验绕过机制，不将合成跨端验证解释为真实终端联调。



六、批准 Codex 完成 CP-FINAL 后创建以 master-jdk17 为目标的 Draft PR，提交 ChatGPT 工程主控独立审核。



本授权不批准 Ready for Review、自动合并、PR 合并或任务 CLOSED。



七、发生基线漂移、分支冲突、授权缺失、文件范围扩大、正式架构约束变化、测试证据不完整或其他影响工程可信性的异常时，停止受影响工作，保存可恢复证据并报告负责人。



八、DEC-001～018、48项 PENDING、HTTP-06、FINAL-R01～08、BLOCK-001～007、L3～L7 及所有历史 EVIDENCE_PARTIAL、BLOCKED、NOT_RUN 保持原状态。



九、不批准正式协议冻结、设备身份发行、认证授权、真实数据库幂等、T1/T2 权威事务、权威回执、设备释放或生产部署。



本授权仅适用于 ENG-002G-09 限定基础组件实施，不得自动扩大为其他工程任务、正式 DEC 批准或生产实施授权。
