# G03-01 历史证据基线

2026-12-03 Asia/Shanghai，Cloud Linux。任务分支恢复于 `747ce71eb88193947f92bcbc3eadbad7caa47735`。远端目标为 `e51025c9082cfaa0cea57a9f731875342fad4a9b`。两者间为目标侧 0、任务侧 2 个提交，依次为 CP-000 和 CP-00-GOV-CLOSED。恢复时当前分支等于远端任务 ref，工作树及暂存区干净。

| 来源 | 独立静态核查与证据等级 |
| --- | --- |
| [G-01 设计](../../ENG-002G-vwcp-protocol-and-device-security-design.md) | Git 可回读候选设计。设计提交 `271a3169ce9ca9d28c14dd7cc724beeeed144a5b` 属 PR #22 合并链；G-02 起点 `35bd2a0cda5409a4350381ac2327414eb8f98dc9` 的第二父即该提交。 |
| [G-02 原始授权](../../historical/ENG-002G-02-task-original.md)及[原报告](../../ENG-002G-vwcp-validation-report.md) | Git 一级持久记录。授权覆盖独立实验；原报告中的测试、容量和性能属于历史转述结果。 |
| [G-02 独立工程](../../../../script/vwcp/validation/README.md)及[候选向量索引](../../../../script/vwcp/validation/vectors/README.md) | G-02 交付 `b0bf6d29ab254cb209d08209bd47bf3cc20ee185` 与当前恢复点的独立工程树对象均为 `dd6af621be267f0792b02cc5135d79fe1c9df0d3`。Java、PC C、Python oracle 与合成 V01～V03 可回读，仍属候选。 |
| [历史校验索引 EV-G01](../ENG-GOV-001/EVIDENCE.md)及[治理证据清单](../ENG-GOV-001A/evidence/README.md) | Git 一级索引，原始 XML、日志属于三级临时文件。索引中的 SHA-256 可用于今后验真。 |
| [C-01～06](../../../architecture/README.md)、[ADR 索引](../../../architecture/adr/README.md)、[DEC 登记](../../../architecture/reviews/open-decision-register.md) | 工具链、时间、重量、确认、事务和模块约束继续适用。ADR-012/013/027/031/033/037 为相关候选设计来源。DEC-001～004 仍开放，BLOCK-001～007 的适用及关闭证据依[生产门槛](../../../architecture/reviews/production-gate-approval-matrix.md)。 |

## 历史 JUnit 与原件

G-02 报告第 8 节记录以下历史结果。各套件历史 FAIL / ERROR / SKIPPED 均为 0。本轮未执行 JUnit。

| 原始 XML（均在历史 delivery/junit-xml） | 历史运行 / PASS | 结果等级 | 原件状态 |
| --- | ---: | --- | --- |
| TEST-lab.vwcp.WireTest.xml | 32 / 32 | REPORTED | MISSING |
| TEST-lab.vwcp.IdentityAuthTest.xml | 12 / 12 | REPORTED | MISSING |
| TEST-lab.vwcp.SignatureEncodingTest.xml | 2 / 2 | REPORTED | MISSING |
| TEST-lab.vwcp.HandoffTest.xml | 28 / 28 | REPORTED | MISSING |
| TEST-lab.vwcp.NorMeasurementTest.xml | 19 / 19 | REPORTED | MISSING |
| TEST-lab.vwcp.ScenariosTest.xml | 15 / 15 | REPORTED | MISSING |
| 合计 | 108 / 108 | REPORTED | EVIDENCE_PARTIAL |

历史位置 `/workspace/eng002g02/` 不存在。可访问的 `/workspace`、当前 Git 跟踪树与仓库 Actions Artifact 列表未见原件，Artifact 查询返回 0。额外搜索 `/tmp` 未找到匹配文件，受限的 `/tmp/codex-daemon-1000` 未读取。三份索引日志 `delivery/junit.log`、`delivery/vectors.log`、`nor-budget.log` 同为 MISSING。无原件可逐项验算 SHA-256。后续若收到原件，应先比对 EV-G01，再登记匹配或差异。复验产生的数据按新证据单独索引。

## 必须保留的候选风险

- G-02 §4、§8。恢复整套旧存储时，可随旧镜像恢复的水位会造成事件身份复用。独立模拟锚领先时可隔离，但旧镜像缺失的较新原件无法恢复。可信锚在真实硬件上的可用性仍待验证。
- G-02 §5、§8。离线验签确认签发身份及消息完整性。历史反例显示，仅凭有效签名和非零引用无法证明真实 T1 提交。签发入口须依赖权威原件、全量意图及已提交状态的一致确认。
- G-01 §19、G-02 §7。16 MiB 候选的可用池为 3275 × 4096 B。2048 B 原件配 152 B 开销的理论整除值为 6097。模型每扇区另用 16 B 段头且记录不得跨扇区，每扇区只容纳一条 2200 B 记录，历史模型填满为 3275。实际坏区、擦除、升级、掉电、长尾尺寸与寿命待实机验证。

[17 项追踪](approval-traceability-matrix.md) · [最小复验计划](targeted-validation-plan.md)
