作为垃圾车载称重系统项目负责人，依据正式基线 `cf720f442177f31d80a74473ea61a5bdec283b52`、ENG-002G-09 源码级设计复核、历史契约一致性核查及 ID-REVIEW-V1 最终限定技术审批包：



一、批准 ENG-002G-09 的 ID-01～10 限定技术设计：

1. ID-01：批准 issuer、deviceUid、epoch、eventSeq 四元组逻辑身份，新增独立 SourceEventId。
2. ID-02：批准 ASCII 1～64字节、字母数字及 . \_ : - 字符、大小写敏感、无隐式规范化的标识表示规则。
3. ID-03：批准复用 Unsigned64，支持完整 U64 规范十进制字符串表示，不批准实际设备发行范围。
4. ID-04：批准全局逻辑身份，不包含租户、项目、车辆、终端、时间、请求编号或协议版本，不批准真实数据库全局登记。
5. ID-05：批准不可变身份、OriginalBytes、Sha256Digest 绑定及构造时摘要校验。
6. ID-06：批准无状态三关系比较器，关系限定为 SAME_EVENT_SAME_ORIGINAL、SAME_ID_DIFFERENT_ORIGINAL、DIFFERENT_EVENT_ID。
7. ID-07：批准最终字节比较、原件冲突识别及无效原件拒绝。不得使用摘要相等替代字节相等，不得提供正式摘要校验绕过机制。
8. ID-08：批准源事件核心与解析投影、终端附录分离，保留现有 EventMetadata、OriginalEventParts 等基础类型行为。
9. ID-09：批准 TerminalJsonCodec 局部扩展，支持严格四字段身份 JSON，不批准完整事件信封、HTTP 路由、批量请求或响应契约。
10. ID-10：批准现有 common 与 http-codec 双模块隔离设计、无新增运行依赖、POM/BOM 不变、JDK17 实际测试、历史60次回归及 ID-AC-01～19 验收要求。

二、批准候选生产代码范围为新增 SourceEventId、SourceEventOriginal、SourceEventRelation、SourceEventComparator 四个类，局部修改 TerminalJsonCodec，不扩大其他生产代码范围。



三、批准 ID-AC-11 使用独立隔离测试夹具提供模拟摘要碰撞证据，同时保留正式对象摘要校验及生产比较器字节级比较，不将合成模型解释为真实 SHA-256 碰撞或真实设备验证。



四、批准 GOV-REC-01 主动上下文恢复规范。允许在后续正式实施授权的 ENG-002G-09 CP-000 中最小化补充 docs/engineering/session-recovery.md，并持续维护任务的新会话提示词及恢复交接文件。不修改 AGENTS.md 或 codex-workflow\.md，除非另行批准。



五、确认 ENG-002G-08A 已获 CLOSED 批准。允许在后续正式实施授权的 CP-000 中最小化持久化08A关闭、PR #35 合并后核查、CI #21结果及正式基线更新，不再单独建立治理子任务。



六、本次批准仅为 ENG-002G-09 限定基础组件技术设计批准。允许 ChatGPT 工程主控准备正式 Codex 实施授权及完整开工指令，但尚不授权创建实施分支、提交代码、创建PR或启动正式软件实施。



七、DEC-001～018、48项 PENDING、HTTP-06、FINAL-R01～08、BLOCK-001～007、L3～L7、历史 EVIDENCE_PARTIAL、BLOCKED、NOT_RUN 全部保持。



八、不批准正式协议冻结、设备身份发行、认证授权、真实数据库幂等、T1/T2 权威事务、权威回执、设备释放或生产部署。发生基线漂移、范围冲突或需要改变正式架构约束时，停止受影响工作并提交负责人另行审批。



本批准不得被 ChatGPT 或 Codex 自动扩大为正式 DEC 批准或软件实施授权。
