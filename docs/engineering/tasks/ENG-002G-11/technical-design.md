## 0. 新会话恢复提示词

恢复 weeleng/car_weight 的 ENG-002G-11。Base fcafe5c318fad4b8142e2f815ea7514a06072b2a，分支 engineering/eng-002g-11-ingress-core；实际远端与[检查点](CHECKPOINT.md)优先。负责人审批，Codex 实施存证，ChatGPT 主控独立审核。

## 限定编排

输入拥有所有数组副本，不公开凭据；同一输入的评估和关闭通过 monitor 串行，可信组合方须避免重入。在调用认证器时创建短生命周期凭据并关闭。调用者负责其原数组。Java 堆无全副本可靠擦除保证。前置限额独立配置，以 long 累加；解码后再校验原件限额，限额不等于正式协议值或网络级限流。

认证、版本、事件原件解码及摘要、精确授权、完整事件与来源作用域校验、字节级关系及最终 Clock 复核依序短路。复用 Authenticator/Authorizer、TerminalJsonCodec、SourceEventOriginal 与 SourceEventComparator。参考由可信隔离调用者提供，空参考无数据库语义。成功结果只携带隔离关系；拒绝及不可用只携带内部分类型，无原件、凭据或可复用的可信上下文。

来源匹配仅对应合成绑定。终端确认与来源真实性、事务提交、权威 ACK 和设备释放各自独立。输出前范围及时效复核覆盖模块内窗口，生产撤销和分布式竞态未验证。无生产装配。
