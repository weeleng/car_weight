# ENG-002G-11 第一轮独立审核及 R1 限定补充工程批准

作为垃圾车载称重系统项目负责人，我批准：

## 一、第一轮独立审核收口

1. 接受 ENG-002G-11 的 RV-01～08 第一轮独立审核结论 REVIEW_COMPLETED_WITH_GAPS。
2. 接受主控24项独立验收判定，保留 Codex 原始23 PASS / 1 NOT_RUN 记录，不接受60项场景无条件 PASS。
3. 保留 OBS-11-01～26、原始测试 REPORTED、历史证据限制及 ING-AC-24 提交前 NOT_RUN。
4. 接受当前源码静态审核、全过程64路径白名单、六个提交及历史保护核查结果，但不据此批准工程验收。

## 二、批准 R1 限定补充工程

批准在现有 ENG-002G-11 任务内开展 ENG-002G-11-R1 补充测试及证据纠正。

正式目标：master-jdk17。

正式基线：
fcafe5c318fad4b8142e2f815ea7514a06072b2a

补充起点：
e266735b10e51dc8fffad1dd5f50d2f68ce4179c

继续使用 engineering/eng-002g-11-ingress-core 和 Draft PR #41。

不创建新的独立工程任务，不创建新的 PR，不覆盖原始六个提交，不使用强制推送。

## 三、批准限定实施范围

原则批准主控提出的34路径白名单上限，包括：

- 12个既有测试文件；
- 7个既有治理索引文件；
- 15个 review-r1 新增记录文件。

批准补充60项场景测试及精确断言、固定远端测试 Commit、JDK17/21 测试、既有组件回归、Reactor 打包、原始 XML 和日志交付、完整 Effective POM、实际 JAR 及摘要检查。

批准采用 R1-CP-00、R1-CP-01、R1-CP-02、R1-CP-FINAL 四个检查点。

生产源码、所有 POM、三个既有基础模块、历史原始证据及历史审批记录保持不变。

发现生产代码缺陷或需要扩大白名单时，必须暂停并重新申请专项批准。

## 四、批准限定治理纠正

批准在 R1 新增记录中如实说明 ChatGPT 此前历史批准来源核查错误。

允许修正 PROJECT_STATUS、TASK_REGISTER 中与当前任务相关的索引及状态不一致问题。

保留 PR #40 已合并事实和已验证的 Git Tree、文件摘要。

不将历史摘要恢复文本标记为直接原文提取，不追溯提高历史证据等级，不将新增确认冒充历史原始消息。

本次不批准直接修改 APR-GOV-012、GOV-SYNC-001 原始记录或其他历史审批文件。

## 五、后续执行授权

批准 ChatGPT 工程主控在恢复并核对 OBS-11-06～17 原始审核记录后，生成正式 R1 Codex 执行指令。

允许 Codex 在正式指令限定范围内执行补充测试、证据生成、提交、推送及 Draft PR #41 更新。

完成后必须暂停，等待 ChatGPT 第二轮独立审核及负责人后续决定。

## 六、禁止扩大授权

本次批准不构成：

- ENG-002G-11 工程验收通过；
- PR #41 合并批准；
- ENG-002G-11 工程关闭批准；
- DEC、ADR、ACR 正式批准或技术冻结；
- 真实设备接入、生产实施或解除 BLOCK-001～007。

ENG-002G-11 保持 REVIEW_PENDING，PR #41 保持 Draft。

持续执行 GOV-REC-01。

**批准方案 C**

# ENG-002G-11-R1 私有证据渠道及工程恢复覆盖性补充批准

作为垃圾车载称重系统项目负责人，依据已经完成的私有证据仓库建设、渠道探针交付、ChatGPT 工程主控独立复核及本人实际下载校验结果，我作出以下正式补充批准。

## 一、独立私有证据仓库批准

正式批准建立并继续使用独立私有证据仓库：

Repository：weeleng/car_weight_evidence

Owner：weeleng

Visibility：PRIVATE

该仓库仅用于垃圾车载称重系统工程原始证据的非公开存储与交付，不属于业务源码仓库。

批准为建立该证据仓库所必需的最小初始化操作。

接受已完成的 README 初始化及专用交付分支创建结果。

确认上述两项操作实际由 ChatGPT GitHub Integration 执行，并正式接受该执行主体偏差。

不得将实际执行主体改写为 Codex。

## 二、分支文件交付方式批准

正式批准使用独立私有 GitHub 仓库分支文件交付方式。

专用交付分支：

delivery/eng-002g-11-r1-evidence

接受已完成的探针及 SHA-256 摘要交付。

批准 Codex 在上述专用分支交付 ENG-002G-11-R1 原始证据压缩包及其 SHA-256 摘要。

正式证据包交付前必须检查文件大小、压缩包完整性、敏感信息及实际上传能力。

禁止未经批准引入 Git LFS、分卷或其他交付渠道。

禁止在 main 分支继续添加工程证据。

禁止创建任何 Release、Git Tag，禁止公开分享文件或扩大仓库访问权限。

此前 Draft Release 附件交付方案不再执行。

禁止将原始证据包提交至业务源码仓库 weeleng/car_weight。

## 三、接受渠道验收结果

接受以下固定证据仓库锚点：

main HEAD：
aaa6d4125abab82e13e2f82b1f6011ca9d3500b3

交付分支 HEAD：
75bf658d47741c64d4c49ef7aa0b522415477791

Tree：
c7b1bdc49706bad88152e45664187d4774bfc670

探针大小：53 字节。

探针 SHA-256：
4c574498c250fdac589c226c39a79330a7ea74b61802ed05d379c2fcfc27665a

接受 Codex 实际上传、ChatGPT 独立读取及复算、负责人实际下载及 PowerShell 校验的三方验证结果。

确认渠道状态为 CHANNEL_VERIFIED。

本次渠道验收不等同于正式原始证据包验收。

## 四、授权来源限制及覆盖效力

确认此前《ENG-002G-11-R1 非公开独立证据仓库专项批准》及《ENG-002G-11-R1 非公开证据仓库分支交付渠道补充批准》的完整可验证原文尚未取得。

接受历史记录继续保留以下来源限制：

HISTORICAL_USER_MESSAGE_LOCATED

VERBATIM_TEXT_NOT_YET_VERIFIED

本次批准是负责人新签发的独立、有效授权事实，覆盖当前工程恢复所需的独立私有证据仓库、最小初始化、执行主体偏差接受、分支文件交付及渠道验收事项。

批准以本次独立授权满足上述两份历史批准原文缺失所导致的 R1-CP-00 授权来源停止条件。

不要求 Codex 继续等待上述两份历史批准的完整原文作为本次工程恢复的必要前提。

不得将本次批准冒充历史批准原文，不得追溯提升历史审批来源的证据等级。

不得删除、覆盖或修改历史审批记录。

本次批准及历史来源限制应在原34路径白名单内追加式持久化。

## 五、正式批准恢复 R1-CP-00

批准在 Codex 实际重新核查以下固定业务仓库锚点通过后，恢复 ENG-002G-11-R1-CP-00。

Repository：
weeleng/car_weight

Target：
master-jdk17

Base：
fcafe5c318fad4b8142e2f815ea7514a06072b2a

Base Tree：
270288cafe3349e2837fa46520c25217963c1ca0

Branch：
engineering/eng-002g-11-ingress-core

起始 Head：
e266735b10e51dc8fffad1dd5f50d2f68ce4179c

起始 Tree：
1d458bf0a4fb451d6a2a5e5db68ac4cb605232ca

PR #41：Open / Draft / Unmerged。

原始提交数量：6。

原始变更路径数量：64。

Codex 同时必须重新核查私有证据仓库的固定锚点、PRIVATE 状态、实际访问权限及渠道验收结果。

发现漂移、授权冲突或其他原停止条件时立即暂停。

## 六、原工程授权保持

继续执行原 R1 限定实施批准、方案 C、原34路径白名单及四个检查点：

R1-CP-00

R1-CP-01

R1-CP-02

R1-CP-FINAL

不得扩大实施范围。

保留 OBS-11-01～26、原始 REPORTED、历史 NOT_RUN 及全部历史证据限制。

禁止修改生产源码、POM、CI、三个既有基础模块、历史原始证据及历史审批记录。

除本次明确解决的两份历史渠道批准原文缺失阻断外，原工程全部停止条件保持有效。

## 七、批准边界

本次批准不构成：

- ENG-002G-11 工程验收；
- PR #41 合并；
- 工程任务关闭；
- 正式 DEC、ADR、ACR 或协议冻结；
- 真实生产实施；
- BLOCK-001～007 解除；
- 历史证据等级提升。

ENG-002G-11 保持 REVIEW_PENDING。

PR #41 保持 Draft。

完成 R1-CP-FINAL 后暂停，等待 ChatGPT 工程主控第二轮独立审核及负责人后续批准。

持续执行 GOV-REC-01。

## 转交来源

覆盖批准为 NEW_INDEPENDENT_AUTHORIZATION，经 OWNER_APPROVAL_TEXT_VIA_CHATGPT 转交。主控报告直接读取负责人消息，仅整理多余空行及强制换行。Codex 实际读取转交附件。原消息逐字节核验 NOT_VERIFIED，原始会话 ID、消息 ID、准确时间、永久链接 UNKNOWN。历史两份批准为 HISTORICAL_USER_MESSAGE_LOCATED / VERBATIM_TEXT_NOT_YET_VERIFIED。当前阻断 RESOLVED_BY_NEW_AUTHORIZATION。
