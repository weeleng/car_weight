# 正式目标合并准备与风险

目标为 `5196f594336c70b00c62c6ea40574593acf07f48`。开工分支为 `43eb2e8f41ef9f9ae633b648ac1cc84d8acdf13c`，相对目标 ahead 7 / behind 0。核对了完整 `git diff --name-status <目标> <任务>`、提交链和[逐路径分类](merge-scope-paths.tsv)。本报告为建议审查范围。

| 类别 | 建议 | 核对 |
| --- | --- | --- |
| A 治理 | 纳入关闭前的状态、授权、APR-GOV-003、历史关闭补记和范围纠偏记录 | 单独保留治理时点与当前 PAUSED，新专项仍未授权 |
| B 归档 | 纳入独立目录的索引、校验、冲突和交接 | 明示历史候选与外部缺件，勿作为本期生产规范 |
| C 候选 | 可按历史保留 CP-01/02 契约等研究文档 | 旧流程、设备链路与当前 HTTP 边界分别维护 |
| D 验证 | 可作为独立历史验证保存宿主证据及仅涉及的 WireTest.java、Cp02ConformityTest.java | 两文件均在隔离工程 src/test，未发现生产引入 |
| E 生产 | 拒绝导入硬件固件、设备链路实现、HTTP 生产实现或构建/部署绑定 | 当前全分支未见该类差异 |

生产引用静态核查：根 Maven POM 的模块与 profiles 未纳入 script/vwcp/validation；GitHub Maven CI 调用根 POM 的跳测构建。全树非 docs/非隔离验证工程运行 `git grep -n -E 'script/vwcp|eng-002g-vwcp-validation|lab\.vwcp' HEAD -- . ':!docs' ':!script/vwcp'`，返回 1（无匹配）；根/生产模块、工作流和部署配置路径均无分支差异。生产构建和部署为 NOT_RUN，本结论为版本内静态核查。

主要风险为旧候选被当作当前规范、待导入原件无法通过仓库索引直接找回、独立验证被以后构建流程误纳入、设备身份/回执语义被 HTTP 成功响应误替代。后续人工准备 PR 时应固定目标与实际 head，复核检索和白名单，并保留历史与待决标识。当前不创建 PR 或合并。
