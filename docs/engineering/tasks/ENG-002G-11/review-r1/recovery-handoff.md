# GOV-REC-01 恢复入口

从 PR #41 当前任务分支读回 R1-CP-00 后恢复 R1-CP-01。基线、范围、停机规则见原 R1 指令和授权文件。保持 REVIEW_PENDING 和 Draft。CP-01 固定受测提交，CP-02 验证及交付，CP-FINAL 后等待独立审核。所有历史 OBS、原始 REPORTED、NOT_RUN 和原始证据继续保留。


## R1-CP-01 固定提交后恢复

通过 PR #41 和原任务分支读取本检查点完整 SHA、父提交及 Tree。CP-02 必须从该 SHA 创建干净 detached 工作区，逐项对照受测源码 manifest，记录实际 JDK、Maven、settings、命令、XML 和构件。未经重新固定提交不可修改测试输入。正式证据仅交付私有证据仓库的专用分支，完成后按原检查点流程交接。

### 编译预检

Microsoft JDK 17.0.21.1 / Maven 3.9.12。以下命令退出 0，未运行 JUnit。

```bash
JAVA_HOME=/workspace/work/g07/jdk /workspace/work/g0302/apache-maven-3.9.12/bin/mvn -s /workspace/work/eng-002g-11-evidence.7H5yyG/settings.xml -Dmaven.repo.local=/workspace/work/g07/m2 -B -ntp -Dmaven.test.skip=false -DskipTests=true -pl sanitation-modules/sanitation-ingress-core -am clean test-compile
```

```text
[INFO] Reactor Summary for yudao 2026.10-SNAPSHOT:
[INFO]
[INFO] yudao .............................................. SUCCESS [  0.523 s]
[INFO] sanitation-modules ................................. SUCCESS [  0.171 s]
[INFO] sanitation-common .................................. SUCCESS [  2.702 s]
[INFO] sanitation-http-codec .............................. SUCCESS [  1.879 s]
[INFO] sanitation-auth-core ............................... SUCCESS [  1.487 s]
[INFO] sanitation-ingress-core ............................ SUCCESS [  2.175 s]
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  9.953 s
[INFO] Finished at: 2026-12-11T10:10:56+08:00
[INFO] ------------------------------------------------------------------------
```

## R1-CP-02 后恢复 CP-FINAL

独立读取 PR #41 当前任务 HEAD 查得本检查点 Commit、Parent 及 Tree。Parent 为固定 CP-01 `0403ba87015c2204640285bdedab2f515dc19931`。按 CP-02 场景矩阵及证据索引从证据库读取包，先验压缩包摘要、再解压校验内部清单、最后以原 XML 校验实际次数。证据仓库固定 Commit `18c74d9934e32e58d80b35dc82283473eb4ced90`。主控独立核查前暂停，保持 REVIEW_PENDING 和 Draft。CP-FINAL 必须保护固定受测源码，核查历史证据、白名单、构件及未执行范围。

[正式包](https://github.com/weeleng/car_weight_evidence/blob/18c74d9934e32e58d80b35dc82283473eb4ced90/eng-002g-11-r1-evidence.tar.gz) · [摘要](https://github.com/weeleng/car_weight_evidence/blob/18c74d9934e32e58d80b35dc82283473eb4ced90/eng-002g-11-r1-evidence.tar.gz.sha256)

## R1-CP-FINAL

限定治理归档为 REVIEW_PENDING，等待主控第二轮独立审核。父提交 792850534fc8a061b9ce668272d929f39549824d。最终提交从 PR #41 和远端任务分支实际读取。固定受测 CP-01 为 0403ba87015c2204640285bdedab2f515dc19931。私有证据固定提交 18c74d9934e32e58d80b35dc82283473eb4ced90。

293 次执行、67 份 XML、121 条内部摘要。保留 T02 首次失败及历史 REPORTED、NOT_RUN、授权来源限制。本阶段不重跑 Maven、不重打包。PR 保持 Open / Draft / Unmerged。

[独立审核](independent-review.md) · [复核建议](acceptance-revalidation.md) · [恢复入口](recovery-handoff.md)

## GOV-CLOSE-011 关闭后交接

第二轮独立审核完成并由负责人接受限定验收。PR #41 经批准以 Merge Commit 合并，正式基线为 9cce7f4b5cde32425614faa7908ffc964a8a2fc6。负责人随后接受 POST_MERGE_VERIFIED_WITH_LIMITATIONS 并批准 ENG-002G-11 及 R1 限定成果 CLOSED。此前 REVIEW_PENDING、Draft、NOT_RUN 与证据限制作为历史快照保留。

CI Run 48720182972、Job 149764405702 为 JDK 21 / Maven 3.9.12 跳测构建成功。CI JUnit 与 JDK 17 为 NOT_RUN。本轮为治理文档归档，未重跑软件测试。

当前治理工作沿 governance/gov-close-011 从实际 Git 检查点恢复。ChatGPT 负责独立审核和审批准备，Codex 落实已批准的治理范围，项目负责人保留批准权。基线、授权或证据冲突时暂停。交付 Draft 后等待审核。生产准入、技术冻结及 BLOCK-001～007 继续受原约束。

[治理进展](../closure/governance-closeout.md) · [批准](../closure/owner-approvals.md) · [合并后证据](../closure/post-merge-verification.md)
