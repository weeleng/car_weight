# 实施进度

CP-00 已核实业务远端、证据远端、固定 Git Tree、五项附件摘要及精确路径属性。任务分支初始化。所有运行验收随各检查点执行。

CP-01 触发 STOP-05 后暂停。V0005 固定 DDL 由 Flyway 应用且 Flyway validate 成功，Runner 在迁移后的 CHECK 目录比较退出 2。只读复核确认同一实例保存完整历史、原有 17 张业务表的行快照 SHA-256 不变。未继续执行迁移或运行测试。并行准备的后端草稿作为未受测 WIP 保存。

负责人已授权 STOP-05 仅修复三个枚举 CHECK 的目录比较，并在通过后连续推进。等价表达复验、结构负例及三个历史目标均通过，STOP-05 已解决。保留第一次失败和本轮定向诊断。继续隔离菜单与后端测试。

STOP-05 恢复后完成审核实现、隔离菜单、Java 定向测试和前端集成。独立并发验收出现新的 STOP-09，已暂停。实际撤权成功后，已撤权用户的在途审核仍成功追加版本。剩余验收及最终交付由该停止条件阻断。

## CP-02 至 CP-FINAL

本轮完成 STOP-09 持锁鉴权，CP-02 的定向 HTTP 与真实数据库验证通过。保留首轮重建夹具的失败日志，修正夹具后覆盖全部 10 项。完成 CP-03 的冻结安装、前端类型检查、Vite 构建和真实 Chromium 验收。原版本、跨租户、只读权限和原件字节已实际核查。G13/G14 定向 10 项通过，首次缺参数的 3 个 SKIPPED 单独补跑通过。余下旧查询、比较、约束、回滚、保护快照和 MOBA 数据链均实际执行。CP-FINAL 的私有证据已固定；Draft PR 实际状态在远端创建后回记。

## 最终交接

受测代码及证据固定，Draft PR [#47](https://github.com/weeleng/car_weight/pull/47) 已创建，`REVIEW_PENDING`。


## CP-PRE-MERGE 负责人验收及 CI

负责人已明确批准限定工程验收及开发环境调整，ENG-002G-15 当前状态为 `OWNER_ACCEPTED_WITH_LIMITATIONS`。接受 AC-01～26 的 19 项 PASS、7 项 PASS_WITH_LIMITATIONS 及 LIM-01～09；历史 FAIL 和停止条件记录全部保留。

固定交付提交 `511ee87c9adf8b3212eaf589893ff284c21c31de` 的 GitHub Actions [Run #50779088240](https://github.com/weeleng/car_weight/actions/runs/50779088240) 已完成且 success。工作流 Java CI with Maven，事件 workflow_dispatch，JDK 21、Maven 3.9.12，唯一 build Job 全步骤通过。

当前进入合并前独立核查。PR #47 仍为 OPEN、Draft；未授权合并、关闭或执行 V0005 迁移。