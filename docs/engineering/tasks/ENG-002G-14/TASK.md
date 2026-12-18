# ENG-002G-14 环卫业务基础档案与业务归属管理

负责人授权状态 AUTHORIZED。负责人批准原集中实施、CP-00 补充、厂商无关 RFID、136 条业务路径、24 项权限码和集中功能交付。授权允许在固定基线上创建任务分支、限定实施、隔离测试、提交、私有归档和创建 Draft PR。最终等待独立审核。合并、生产迁移部署及关闭须另行批准。

业务固定 Base `fa77e18a882a61ddc8444f6f256fce0513b85255`，Tree `4bb0b8b6ceb65887a8353fe97af9ff281b60042a`，目标 `master-jdk17`。任务分支 `engineering/eng-002g-14-business-base`。设计证据 Commit `5fb3dd6a71eb4fca8b2acd0beeb35aaf8b564fd6`，Tree `99974731d60e87ccc9bc03514349c353b71de398`。

最新负责人实施指令和补件优先。补件修订原 A～G 的对应约束，其余正式技术约束继续有效。授权原文来源为当前负责人集中实施指令及固定证据中的《CP-00 限定补充实施批准及契约》。原始平台消息 ID、精确发送时间未获得。

开发范围涵盖项目及授权、责任主体及来源单元、RFID 及历史绑定、车辆及设备历史、可信称重归属、V0004、Runner 与 RuoYi 前后端联调。不建设实体桶、计费、结算或调度。保留既有原件、可靠 INGEST、称重及 MOBA 行为。实施和测试遵循 40 项验收、19 项停止条件及 R01～R12、T01～T16。

[固定授权补件和最终附件](https://github.com/weeleng/car_weight_evidence/tree/5fb3dd6a71eb4fca8b2acd0beeb35aaf8b564fd6/approvals/ENG-002G-14)


## G14-R01～R04 限定整改批准存档

GitHub 来源为 [PR #46 评论 7827843313](https://github.com/weeleng/car_weight/pull/46#issuecomment-7827843313)，发布账号 weeleng。评论正文按 GitHub API 回读文本追加。原 ChatGPT 平台消息未独立取得。

## ENG-002G-14｜负责人批准的限定整改实施指令（给 Codex）

负责人已在 ChatGPT 工程主控会话明确回复“批准”，批准独立审核报告第 6～7 节所列 G14-R01～R04 集中整改与定向复验，包括 STOP-09 涉及的权限风险处理。该批准不是验收、合并、关闭或生产批准。任务继续 REVIEW_PENDING，审核结论 CHANGES_REQUIRED。

### 固定输入
- 业务仓库：weeleng/car_weight；目标 master-jdk17；原任务分支 engineering/eng-002g-14-business-base；原 Draft PR #46。
- Base fa77e18a882a61ddc8444f6f256fce0513b85255；原受测 5d11a9f489013525afe29c02b320f2b56a44e539；原交付 Head 956b2e7318813c62097d4e0b0e16f633e69b0bb9。
- 私有证据提交 aed3a992ff6e2ff6f58b6a85c1a0f4bb95e4132f；设计与白名单提交 5fb3dd6a71eb4fca8b2acd0beeb35aaf8b564fd6。
- 交付恢复入口：docs/engineering/tasks/ENG-002G-14/chatgpt-recovery-handoff.md。恢复时实际核查固定授权、CP00-SUPPLEMENT、136 条业务路径及 17 条证据路径。主控已回读 PR 当前 Base/Head 一致、open/draft。

### 集中整改
1. **G14-R01（AC-38，确认 FAIL）**：weighing/index.vue search() 漏传 producerId/servicePointId。使分页、汇总和重置使用对应筛选条件，真实浏览器分别及组合验证，核对请求参数、返回及统计。
2. **G14-R02（AC-15/17，STOP-09 风险）**：ProjectUserServiceImpl.changeMembership 默认事务中先进行用户普通查询、后获得项目行锁，再用普通读取校验授权和最后管理员，存在 REPEATABLE READ 旧快照风险。使用明确 READ COMMITTED 或等效当前读，在获得项目锁后验证最新有效权限和管理员数量；检查同类项目权限写事务。两个独立 MySQL 连接定向验证并发撤权及撤权与档案写入竞争，确保不能产生零有效管理员或撤权后越权写入。禁止修改 RuoYi 全局事务配置。主控未独立复现，Codex 必须记录实际结果。
3. **G14-R03（RF-T11、AC-38）**：WeighingQueryService.summary 当前按明细 EXISTS 筛选主记录后 SUM 主记录净重。明确事件级合计与责任主体/来源单元归属重量，双桶独立计量按对应明细真实重量，合并计量不可分摊时不猜测；证明单桶、双桶独立及合并计量的筛选与统计口径正确，不改变旧事实或 MOBA 既有语义。若确需改变原批准业务设计，按停止条件报告。
4. **G14-R04（AC-07 历史兼容补充，STOP-18）**：migration-evidence.zip 内 legacy12-proof.log 为 0 bytes；找回当时真实 lab 两版本迁移运行日志并核查，无法找回则仅补跑该目标隔离迁移。不得以空日志或单纯单元测试代替真实迁移；保留原缺口事实。

### 范围与交付
仅原批准白名单内的最小必要修改及定向验证，不新增任务、PR、模块、表、依赖体系或治理层；保护 V0001～V0003、原始事件、既有重量、历史归属及已归档失败事实。保留原受测与证据固定提交，归档新结果及本批准至既有授权路径内任务文档；如实际需要扩大范围、设计或授权，按原停止条件及时报告。只对受影响项开展必要回归，不重复无关验证。

集中提交新固定受测 Commit/Tree、整改文件清单、实际测试命令/退出码及结果、更新后的私有证据固定提交及摘要、原 Draft PR #46 回读和受测后差异；交回 ChatGPT 工程主控差异复审。不得自行验收、合并、关闭或生产迁移部署。
