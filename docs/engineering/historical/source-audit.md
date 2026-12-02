# 历史任务、授权及决策来源审计

基线为 `920295206cd143cf56f55d1241119410ec606271`。台账补录 35 条历史任务及有独立证据的计划。其中 33 条有可对应 Git/PR 合并记录，关联 23 个不同 PR，阶段可共享 PR。34 条有重建式摘要，ENV-001 仅登记证据缺口及可读原指令。33 个历史任务取得可读原指令，其中 23 项来自可读附件、10 项来自当前可见用户消息。ENG-002D-02 两个下载文件 SHA-256 一致，计一项。1 项已合并任务缺独立原指令，另有 1 项未来计划未见实施授权。未核实到同一版本的冲突资料，计 0 项；跨时间差异见下。任务族、当期 GOV-001 及仅在本任务中规划的 G-03 不计入 35 项。条目、阶段 SHA、依赖与交付见[历史台账](../TASK_REGISTER.md)。

| 等级 | 使用方式 |
| --- | --- |
| ORIGINAL | 完整可读任务授权。当前会话和临时附件的可读性另列。只有实际纳入 Git 的原文具备此分支远程恢复 |
| VERIFIED_RECORD | Git 对象、提交父链、网页 PR 状态及仓库路径实际核实 |
| RECONSTRUCTED | 按上述有来源记录重建的台账摘要；用于定位，审批仍查原文 |
| REPORTED | 原报告的结果，或本轮从报告与历史日志核对到的旧结果。本轮业务复验另记 |
| MISSING | 已检索范围无相应完整材料，或实际无法访问；由负责人补足或明确处置 |
| CONFLICTING | 同版本来源存在实质矛盾时并列记录，不以推测取舍 |

历史正文线索优先查 PR #1～23 的可见正文、时间线和评论（网页 23 个可读取）、公开 Issue 列表（查询无匹配）、Git commit/报告、当前可读任务文本及可访问输出。PR 合并仅证明代码或文档进入目标。旧对话完整记录和非公开评论不在已核验范围。历史 ACR 核对段的占位描述与后续 Proposed 索引来自不同时间。历史 G-02 API Forbidden 与后续实际合并的 PR #23 也对应不同时间。两处保留原记录。

## DOC 级历史授权定位

下表记录可读原始附件内容摘要的 SHA-256（值为完整原文的校验值）。除 G-02 外，附件原文仍在原渠道；此索引可校验后续补交的版本。会话原文可读项在台账标注 ORIGINAL，后续是否可跨环境读取应单独核实。

| Task ID | 附件 SHA-256 |
| --- | --- |
| ENG-001B-02B-02 | `c22fcf7cc10a00de6f05cd789255ab41b5df270979587f9b7ef6f56098ebffcf` |
| ENG-001B-02C-01 | `382060e2e993a4d18a8b5272b80d0e837d1704e9297b409e174d5064b974bb8d` |
| ENG-001B-02C-02 | `0200369a903c6bf3f9b58fcfef5cc6c9dd9bb3dd1a3f071baa0690cc5b338b27` |
| ENG-001B-02C-03 | `56ec606ece5a1d8bcb10a3b56142679891a90330ec05027166bf78c079737a0b` |
| ENG-001B-02C-04 | `8bdecaeba21bc55d1589778a97553678297c10c7cdb67d4b0099e369722de57c` |
| ENG-001B-02C-05 | `203c42b2914a94363c040445c6693b4876fe6674bdb51ed409ad30005538c3b1` |
| ENG-001B-02C-06 | `39066bf0e3bc2a0c422a0d21ad4aedb27591a62d1936d7710ca7c135c5eb8edd` |
| ENG-001B-02D | `b1028e978c0da74503acfc1488d186ad9193a0e13d18d3213fa2531d6fd37e0f` |
| ENG-001B-03 | `5693cefe0de3100c3220c65672685660ca530f13a4704e8c3381be08b6217648` |
| ENG-002A | `b7b7b38d8c2d56a581a0ce20af91662dee62225ab2e6f95a4a44895819a34782` |
| ENG-002B | `0a7eaf464283127e21c3496de853576bddf97426aed2700ce95b7b090007314e` |
| ENG-002C-01 | `4ea81bb305f4dc7bd95c91a936ea240189b8d86dccfa8e61e10388df50d0558f` |
| ENG-002C-02 | `749641778532b223982303859d712bbb91f27b60a1e72582238a5d013405998a` |
| ENG-002D-01 | `17b652637af87009db5a75a4c3380036239df379c1f52176b79a5c7896ee8079` |
| ENG-002D-02 | `5e36c91442551706ced1419eb57c57fa20a63b9b2bc00bf96e2706ceec728441` |
| ENG-002E-01 | `d6146cf0f45e8a6e8d9a01184bd5803577bf139e1be85e44cdd0570ddaed5cf4` |
| ENG-002E-02 | `e75ca88b826852e40af6db8fc83c4dbb62ebc49016e4ff4a826ff743d0a218f7` |
| ENG-002F-01 | `0ea63a0e14b9c95ee88e5704a48c79da5ee5e396f32388a975bf015eea679785` |
| ENG-002F-02A | `a0342c073d0171084e9d1b3828cb470bcbe84b6cc7b3a93c37e5860394389bed` |
| ENG-002F-02B-2A | `c1e3292523393015ed335eeb74a6a3e45f74cb734af44739cba673d26ca1ebdd` |
| ENG-002F-02B-2B | `bd0b547879e4054ba48277664c8488be3fbe3a2405b0d6a0b7ab194d4e575323` |
| ENG-002G-01 | `b40ee76345d557e1d7c2ca70364ff65379669e654da2ab9b2974af8217ff02d9` |
| ENG-002G-02 | `1230d5179ef658042adde393c1a573b0c1461245281efc5a5686c0f8f65732c1` |

## ACR、ADR 与 DEC 审批

当前 40 份 ADR 均为 Proposed，完整历史批准正文 0，核验到的对应批准记录 0。逐项状态、路径及冲突口径见下表与仓库原索引。所有候选映射应由负责人提供原文、版本和批准记录后复核。ACR-001 完整已批准正文和可验证签署缺失，现有的是核对记录。C-01～06 要点具现行工程约束的仓库依据。DEC-001～004 均为开放 P0-DESIGN；BLOCK-001～007 按正式门槛核查。[ADR 索引](../../architecture/adr/README.md) · [原证据矩阵](../../architecture/adr/decision-evidence-matrix.md) · [ACR](../../architecture/acr/README.md) · [ACR 核对](../../architecture/acr/ACR-001-reconciliation.md) · [开放 DEC](../../architecture/reviews/open-decision-register.md) · [生产门槛](../../architecture/reviews/production-gate-approval-matrix.md)

| 决策 | 现有状态/正文 | 历史原文 | 批准依据 | 版本冲突及人工补件 |
| --- | --- | --- | --- | --- |
| ADR-001 | [Proposed](../../architecture/adr/ADR-001-system-architecture.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-002 | [Proposed](../../architecture/adr/ADR-002-technology-selection.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-003 | [Proposed](../../architecture/adr/ADR-003-saas-tenancy.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-004 | [Proposed](../../architecture/adr/ADR-004-organization-and-project.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-005 | [Proposed](../../architecture/adr/ADR-005-user-and-permissions.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-006 | [Proposed](../../architecture/adr/ADR-006-database-architecture.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-007 | [Proposed](../../architecture/adr/ADR-007-dictionary-and-coding.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-008 | [Proposed](../../architecture/adr/ADR-008-api-conventions.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-009 | [Proposed](../../architecture/adr/ADR-009-gis-architecture.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-010 | [Proposed](../../architecture/adr/ADR-010-coordinate-system.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-011 | [Proposed](../../architecture/adr/ADR-011-geofencing.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-012 | [Proposed](../../architecture/adr/ADR-012-iot-ingestion.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-013 | [Proposed](../../architecture/adr/ADR-013-vwcp-protocol.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-014 | [Proposed](../../architecture/adr/ADR-014-gnss-and-tracking.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-015 | [Proposed](../../architecture/adr/ADR-015-weighing-model.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-016 | [Proposed](../../architecture/adr/ADR-016-rfid-identification.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-017 | [Proposed](../../architecture/adr/ADR-017-asset-and-device-management.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-018 | [Proposed](../../architecture/adr/ADR-018-merchant-and-waste-producer.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-019 | [Proposed](../../architecture/adr/ADR-019-collection-route-management.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-020 | [Proposed](../../architecture/adr/ADR-020-operation-planning-and-dispatch.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-021 | [Proposed](../../architecture/adr/ADR-021-collection-operation-execution.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-022 | [Proposed](../../architecture/adr/ADR-022-event-and-alarm-management.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-023 | [Proposed](../../architecture/adr/ADR-023-disposal-facility-and-delivery.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-024 | [Proposed](../../architecture/adr/ADR-024-contract-and-billing.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-025 | [Proposed](../../architecture/adr/ADR-025-statistics-and-reporting.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-026 | [Proposed](../../architecture/adr/ADR-026-kitchen-waste-thematic-map.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-027 | [Proposed](../../architecture/adr/ADR-027-mobile-and-vehicle-terminals.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-028 | [Proposed](../../architecture/adr/ADR-028-third-party-integration.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-029 | [Proposed](../../architecture/adr/ADR-029-mlps-and-security-compliance.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-030 | [Proposed](../../architecture/adr/ADR-030-personal-information-and-data-protection.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-031 | [Proposed](../../architecture/adr/ADR-031-authentication-and-access-security.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-032 | [Proposed](../../architecture/adr/ADR-032-security-audit-and-traceability.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-033 | [Proposed](../../architecture/adr/ADR-033-cryptography-and-iot-security.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-034 | [Proposed](../../architecture/adr/ADR-034-domestic-platform-compatibility.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-035 | [Proposed](../../architecture/adr/ADR-035-capacity-and-performance.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-036 | [Proposed](../../architecture/adr/ADR-036-cache-and-asynchronous-processing.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-037 | [Proposed](../../architecture/adr/ADR-037-high-availability-and-disaster-recovery.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-038 | [Proposed](../../architecture/adr/ADR-038-deployment-and-environment-management.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-039 | [Proposed](../../architecture/adr/ADR-039-observability-and-operations-monitoring.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ADR-040 | [Proposed](../../architecture/adr/ADR-040-ai-assisted-development-and-engineering.md) | MISSING | MISSING | 无已核验批准版本可比较，需补编号映射、批准原文和记录 |
| ACR-001 | [待导入已批准正文；现有核对](../../architecture/acr/ACR-001-reconciliation.md) | MISSING | MISSING | 无核验的互斥批准版本。需负责人提供原文、影响 ADR 及签署 |

## ENG-002G-02 专项

PR #23 合并到 `920295206cd143cf56f55d1241119410ec606271`，合并第二父为交付 `b0bf6d29ab254cb209d08209bd47bf3cc20ee185`，该合并等于本轮目标 HEAD。CI Run 46393240495 成功，跳过测试，工作流没有上传 Artifact 的步骤，运行页未找到可下载 Artifact。本轮从历史工作区核读到 6 份 JUnit 套件合计 108 项，无失败、错误或跳过；这是历史产物而非新测试。正式可复现入口已跟踪。历史报告的 17 项审批追踪、DEC-001～004、真实板/BOM、SPI NOR、掉电、时序与双终端等见原报告。[PR #23](https://github.com/weeleng/car_weight/pull/23) · [CI](https://github.com/weeleng/car_weight/actions/runs/46393240495) · [原始任务](ENG-002G-02-task-original.md) · [设计](../ENG-002G-vwcp-protocol-and-device-security-design.md) · [报告](../ENG-002G-vwcp-validation-report.md) · [独立工程及复现](../../../script/vwcp/validation/README.md) · [脚本](../../../script/vwcp/validation/scripts/run.sh) · [测试及向量](../../../script/vwcp/validation/src/test/java/lab/vwcp/WireTest.java)

旧镜像可复用身份的反例、可信签发器可签任意非零证明引用的反例、2048 B 原件容量 3275 对 6097 的差异及宿主模拟的物理边界均保留。正式协议、H 黄金向量、I 权威 INGEST、F 的正式交接仍有独立准入。历史临时原始结果在 `/workspace/eng002g02/delivery/`，长期可访问性见[本任务证据](../tasks/ENG-GOV-001/EVIDENCE.md)。

## 缺失资料与 G-03 门槛

| 资料 | 尝试来源及替代证据 | 影响、人工动作与等级 |
| --- | --- | --- |
| ENG-002B-01 独立原始授权 | 有 ENG-002B 父任务附件、阶段 SHA 及设计，未取得独立原指令 | 历史补件，需负责人提供，通常不阻断 G-03 |
| ENV-001 仓库级正式交付 | 目标树、PR 与工作区检查；可读原指令，原有文档未跟踪 | 历史补件，需确定正式归档版本 |
| ADR-001～040 批准正文、映射及对应签署 | 草案、源矩阵、合并历史、审批准备 | 涉及正式决策时前置；负责人提供逐项批准证据 |
| ACR-001 批准正文与受影响范围 | 核对记录、候选材料、记录模板 | 正式生效需原文和批准；负责人提供 |
| G-02 原始历史证据远程归档及保留期 | 工作区可读，CI 无可定位下载项；版本控制有源码、报告、复现脚本 | 环境丢失时针对 G-03 复验所用结论，或负责人给出材料处置 |
| 真机、生产形态、G/I/H/F 正式证据 | 设计和实验报告仅给候选结果 | 生产/定版阻断；需独立审批与专项证据 |
| ENG-002F-02B-2C / ENG-002G-03 实施授权 | 工程报告与本任务后续门槛可读，实施授权未取得 | 保持 PLANNED；负责人明确下一阶段及范围 |
