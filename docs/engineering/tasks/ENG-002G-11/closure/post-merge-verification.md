# PR #41 合并后证据

## 历史独立审核及来源限制

ChatGPT 工程主控的历史结论为 POST_MERGE_VERIFIED_WITH_LIMITATIONS，经 AUTH-02 与 AUTH-05 接受。范围包括 PR 合并、对象与文件范围、CI 和历史保护。原 16 项统计为 13 PASS、1 PASS_WITH_LIMITATIONS、1 NOT_RUN、1 PENDING_AUTHORIZATION。原 POST-AC-16 为历史快照，原 PENDING_AUTHORIZATION 保留。

逐项正文为 SOURCE_NOT_FULLY_RECOVERED，完整性 PARTIAL，一致性 NOT_VERIFIED，原始消息元数据 UNKNOWN。ChatGPT 报告此前检索未恢复逐项正文。Codex 实际检索已提供附件、固定树、PR 正文、评论和评审，无完整记录。AUTH-05 批准按现有来源归档，解除 GC-01 原暂停。此处保持已接受汇总及范围，不提供推定逐项结果。

## POST_MERGE_REVALIDATION

执行主体均为 Codex，2026-12-11 14:36 起（Asia/Shanghai，执行环境 date -Iseconds）。固定对象为 Merge 9cce7f4b5cde32425614faa7908ffc964a8a2fc6、Tree 309ebc9a16439ad6d6766718e4dfc0593a6338cb。下表为新增事实，ChatGPT 本次独立审核 PENDING。

| 编号 | 核查、方法及证据 | 判定与限制 |
|---|---|---|
| PMR-01 | gh api repos/weeleng/car_weight/pulls/41 确认 MERGED 和固定 SHA，git ls-remote 确认正式目标指向同一 SHA。 | PASS |
| PMR-02 | git show -s 确认第一父 fcafe5c318fad4b8142e2f815ea7514a06072b2a、第二父 9f338e0c4300cdc485e8ed37f862f3735d3ea05b，Tree 与第二父一致。 | PASS |
| PMR-03 | git rev-list --count 检查原 Base 至任务最终 Head，10 个任务提交见下方。 | PASS |
| PMR-04 | 两次 git diff --name-status 比较原 Base 至任务最终 Head 和至 Merge。cmp 退出 0，同为 79 条，路径及类型一致。git diff --quiet 比较任务最终 Head 至 Merge，退出 0。 | PASS |
| PMR-05 | git diff --name-only e266735b 至 R1 最终 Head 共 33 条，范围见固定 R1 白名单记录。 | PASS |
| PMR-06 | Merge 与 R1 最终 Head 树一致。固定输入和归档证据沿用 R1 固定版本，见下方。 | PASS_WITH_LIMITATIONS，未重跑原测试或复算全部私有证据 |
| PMR-07 | gh api Actions Run 48720182972 与 Job 149764405702，均 completed / success，Merge SHA 匹配，九个可见步骤均成功。 | PASS |
| PMR-08 | 固定 .github/workflows/maven.yml 与负责人接受的 CI 事实吻合。Temurin JDK 21，Maven 3.9.12，mvn -B -ntp -C package --file pom.xml -Dmaven.test.skip=true。 | PASS，JUnit 与 JDK 17 环境测试 NOT_RUN |
| PMR-09 | AUTH-02 保留历史合并前详情接口 403。 | PASS_WITH_LIMITATIONS，本轮未复现历史接口响应 |
| PMR-10 | git show 检查固定 PROJECT_STATUS、TASK_REGISTER 和任务历史记录，仍包含 REVIEW_PENDING 和待审核快照。当前汇总在 GC-02 追加更新。 | PASS |
| PMR-11 | 实际阅读 AUTH-02、03、04、05，父任务限定关闭与当前治理权限分别核对。 | PASS_WITH_LIMITATIONS，历史 AUTH-01-B 与 POST-AC 正文未恢复 |
| PMR-12 | 新 ChatGPT 独立审核及本治理任务软件测试。 | NOT_RUN，独立审核等待 Draft PR 交付 |

CI 九步依次为 Set up job、Run actions/checkout@v7、Set up JDK 21、Install Maven 3.9.12、Verify build toolchain、Build with Maven、Post Set up JDK 21、Post Run actions/checkout@v7、Complete job。[Run](https://github.com/weeleng/car_weight/actions/runs/48720182972/job/149764405702)

### 固定历史证据

受测 CP-01 0403ba87015c2204640285bdedab2f515dc19931，Tree f5def599be9102c553a5e5fe04eb0f14f7499e5e。165 条输入、14 条 R1 摘要、121 条包内摘要、120 条 manifest、67 份 XML、293 次归档执行。60 项场景包括 58 JUNIT/PASS、1 STATIC/STATIC_PASS、1 ARTIFACT/ARTIFACT_PASS。保留 J08 构件、F08 动态时间与静态作用域、J02/J05 未测内部次数、J06/J07 类型/API、Android/PDA 合成夹具以及 L3、完整 L4、L5～L7 和真实设备缺口。保留原 23 PASS / 1 NOT_RUN、117 与 283 REPORTED、EVIDENCE_PARTIAL、T02 首次编译失败退出 1 及零 JUnit，根因无完整独立判定。OBS-11-01～26 与 RR-11-06～17 保持限定关联，历史 OBS-11-06～17 正文未恢复。历史授权修正及 PR #40 合并事实保留。

私有证据包 333402 字节，SHA-256 929db70f31754d6795be819ae192334e99ad8d20129cd353f1bf641be402b2d0。[固定私有包](https://github.com/weeleng/car_weight_evidence/blob/18c74d9934e32e58d80b35dc82283473eb4ced90/eng-002g-11-r1-evidence.tar.gz) · [R1 白名单](../review-r1/whitelist-verification.txt) · [R1 独立审核](../review-r1/independent-review.md)

### 原任务提交与一致变更清单

```text
c45c5b85b83000665fc7ac4b6abab7d9d1fedc8c fcafe5c318fad4b8142e2f815ea7514a06072b2a docs(ENG-002G-11): initialize CP-000 approved ingress scope
2a1792d9f8c9c2a625a4962c84d23c90b8242573 c45c5b85b83000665fc7ac4b6abab7d9d1fedc8c feat(ENG-002G-11): deliver CP-01
83b5ca9001f5f4b0c30b175caf3e498953c56ebd 2a1792d9f8c9c2a625a4962c84d23c90b8242573 feat(ENG-002G-11): deliver CP-02
7a12eddf9fb20a86de2ebbff3a54f8a5763a4a9d 83b5ca9001f5f4b0c30b175caf3e498953c56ebd feat(ENG-002G-11): deliver CP-03
3ce820332a586940ac16a3af65fea615eb74a703 7a12eddf9fb20a86de2ebbff3a54f8a5763a4a9d feat(ENG-002G-11): deliver CP-04
e266735b10e51dc8fffad1dd5f50d2f68ce4179c 3ce820332a586940ac16a3af65fea615eb74a703 feat(ENG-002G-11): deliver CP-FINAL
3ada1726d93cbb31a4fecbf30c0b888aa9e1ca85 e266735b10e51dc8fffad1dd5f50d2f68ce4179c docs(ENG-002G-11): record R1-CP-00 authorization and channel verification
0403ba87015c2204640285bdedab2f515dc19931 3ada1726d93cbb31a4fecbf30c0b888aa9e1ca85 test(ENG-002G-11): fix R1 ingress test snapshot
792850534fc8a061b9ce668272d929f39549824d 0403ba87015c2204640285bdedab2f515dc19931 docs(ENG-002G-11): record R1 CP-02 verification and evidence delivery
9f338e0c4300cdc485e8ed37f862f3735d3ea05b 792850534fc8a061b9ce668272d929f39549824d docs(ENG-002G-11): archive R1 final review evidence
M	docs/engineering/PROJECT_STATUS.md
M	docs/engineering/TASK_REGISTER.md
A	docs/engineering/approvals/APR-GOV-013.md
A	docs/engineering/tasks/ENG-002G-11/CHECKPOINT.md
A	docs/engineering/tasks/ENG-002G-11/DELIVERY.md
A	docs/engineering/tasks/ENG-002G-11/EVIDENCE.md
A	docs/engineering/tasks/ENG-002G-11/PROGRESS.md
A	docs/engineering/tasks/ENG-002G-11/SHA256SUMS
A	docs/engineering/tasks/ENG-002G-11/TASK.md
A	docs/engineering/tasks/ENG-002G-11/acceptance-matrix.md
A	docs/engineering/tasks/ENG-002G-11/authorization-design-owner.md
A	docs/engineering/tasks/ENG-002G-11/authorization-implementation-owner.md
A	docs/engineering/tasks/ENG-002G-11/authorization-implementation.md
A	docs/engineering/tasks/ENG-002G-11/authorization-planning-owner.md
A	docs/engineering/tasks/ENG-002G-11/chatgpt-recovery-handoff.md
A	docs/engineering/tasks/ENG-002G-11/dependency-boundary.md
A	docs/engineering/tasks/ENG-002G-11/evidence/authorization-provenance.md
A	docs/engineering/tasks/ENG-002G-11/evidence/baseline-verification.json
A	docs/engineering/tasks/ENG-002G-11/evidence/classfile-versions.txt
A	docs/engineering/tasks/ENG-002G-11/evidence/dependency-tree.txt
A	docs/engineering/tasks/ENG-002G-11/evidence/effective-pom.xml
A	docs/engineering/tasks/ENG-002G-11/evidence/history-protection.txt
A	docs/engineering/tasks/ENG-002G-11/evidence/jar-inventory.txt
A	docs/engineering/tasks/ENG-002G-11/evidence/jdeps.txt
A	docs/engineering/tasks/ENG-002G-11/evidence/jdk17-ingress-junit.xml
A	docs/engineering/tasks/ENG-002G-11/evidence/jdk17-ingress-test.log
A	docs/engineering/tasks/ENG-002G-11/evidence/jdk17-regression-junit.xml
A	docs/engineering/tasks/ENG-002G-11/evidence/jdk17-regression.log
A	docs/engineering/tasks/ENG-002G-11/evidence/jdk21-ingress-junit.xml
A	docs/engineering/tasks/ENG-002G-11/evidence/jdk21-ingress-test.log
A	docs/engineering/tasks/ENG-002G-11/evidence/jdk21-reactor-package.log
A	docs/engineering/tasks/ENG-002G-11/evidence/raw-junit-manifest.tsv
A	docs/engineering/tasks/ENG-002G-11/evidence/recovery-verification.txt
A	docs/engineering/tasks/ENG-002G-11/evidence/test-case-inventory.tsv
A	docs/engineering/tasks/ENG-002G-11/evidence/toolchain-jdk17.txt
A	docs/engineering/tasks/ENG-002G-11/evidence/toolchain-jdk21.txt
A	docs/engineering/tasks/ENG-002G-11/evidence/whitelist-verification.txt
A	docs/engineering/tasks/ENG-002G-11/review-r1/SHA256SUMS
A	docs/engineering/tasks/ENG-002G-11/review-r1/acceptance-revalidation.md
A	docs/engineering/tasks/ENG-002G-11/review-r1/artifact-evidence-index.md
A	docs/engineering/tasks/ENG-002G-11/review-r1/authorization-provenance-correction.md
A	docs/engineering/tasks/ENG-002G-11/review-r1/execution-summary.md
A	docs/engineering/tasks/ENG-002G-11/review-r1/history-protection.txt
A	docs/engineering/tasks/ENG-002G-11/review-r1/independent-review.md
A	docs/engineering/tasks/ENG-002G-11/review-r1/observation-disposition.tsv
A	docs/engineering/tasks/ENG-002G-11/review-r1/owner-authorization.md
A	docs/engineering/tasks/ENG-002G-11/review-r1/raw-evidence-manifest.tsv
A	docs/engineering/tasks/ENG-002G-11/review-r1/recovery-handoff.md
A	docs/engineering/tasks/ENG-002G-11/review-r1/scenario-evidence-matrix.tsv
A	docs/engineering/tasks/ENG-002G-11/review-r1/test-plan.md
A	docs/engineering/tasks/ENG-002G-11/review-r1/tested-source-manifest.tsv
A	docs/engineering/tasks/ENG-002G-11/review-r1/whitelist-verification.txt
A	docs/engineering/tasks/ENG-002G-11/technical-design.md
M	sanitation-modules/pom.xml
A	sanitation-modules/sanitation-ingress-core/pom.xml
A	sanitation-modules/sanitation-ingress-core/src/main/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressInput.java
A	sanitation-modules/sanitation-ingress-core/src/main/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressLimits.java
A	sanitation-modules/sanitation-ingress-core/src/main/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressOrchestrator.java
A	sanitation-modules/sanitation-ingress-core/src/main/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressRejected.java
A	sanitation-modules/sanitation-ingress-core/src/main/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressRejectionReason.java
A	sanitation-modules/sanitation-ingress-core/src/main/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressResult.java
A	sanitation-modules/sanitation-ingress-core/src/main/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressUnavailable.java
A	sanitation-modules/sanitation-ingress-core/src/main/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressVersionPolicy.java
A	sanitation-modules/sanitation-ingress-core/src/main/java/cn/iocoder/yudao/module/sanitation/ingress/core/IsolatedEvaluation.java
A	sanitation-modules/sanitation-ingress-core/src/main/java/cn/iocoder/yudao/module/sanitation/ingress/core/IsolatedRelation.java
A	sanitation-modules/sanitation-ingress-core/src/main/java/cn/iocoder/yudao/module/sanitation/ingress/core/SourceScopeVerification.java
A	sanitation-modules/sanitation-ingress-core/src/main/java/cn/iocoder/yudao/module/sanitation/ingress/core/SourceScopeVerifier.java
A	sanitation-modules/sanitation-ingress-core/src/test/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressAuthenticationTest.java
A	sanitation-modules/sanitation-ingress-core/src/test/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressAuthorizationTest.java
A	sanitation-modules/sanitation-ingress-core/src/test/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressBoundaryIsolationTest.java
A	sanitation-modules/sanitation-ingress-core/src/test/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressCrossTerminalTest.java
A	sanitation-modules/sanitation-ingress-core/src/test/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressEventRelationTest.java
A	sanitation-modules/sanitation-ingress-core/src/test/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressFailureClosedTest.java
A	sanitation-modules/sanitation-ingress-core/src/test/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressInputTest.java
A	sanitation-modules/sanitation-ingress-core/src/test/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressLimitsTest.java
A	sanitation-modules/sanitation-ingress-core/src/test/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressOriginalIntegrityTest.java
A	sanitation-modules/sanitation-ingress-core/src/test/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressSourceScopeTest.java
A	sanitation-modules/sanitation-ingress-core/src/test/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressTestFixtures.java
A	sanitation-modules/sanitation-ingress-core/src/test/java/cn/iocoder/yudao/module/sanitation/ingress/core/IngressVersionPolicyTest.java
```
