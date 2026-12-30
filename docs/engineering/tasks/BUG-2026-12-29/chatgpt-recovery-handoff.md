# BUG-2026-12-29 ChatGPT 固定恢复与限定复审入口

## 1. 固定业务入口

- 业务仓库：`weeleng/car_weight`。
- 正式目标分支：`master-jdk17`。
- 任务分支：`engineering/bugfix-2026-12-29`。
- Draft PR：[weeleng/car_weight#60](https://github.com/weeleng/car_weight/pull/60)，保持 OPEN、Draft、未合并。
- 固定 Base：`62f60763594028d00a63acb9fc8cd8ba9ced2d1f` / Tree `b63da8e79a73789471851d0180c84787b91560e3`。
- 原固定受测 S：`f6e278c4870ea7bb75e61e399761b4ea0dd5045d` / Tree `b61eda438814fb8bbfa5ad4d4b4788680bf9e185`。
- 原最终交付 D、本轮起点：`7ab467a72940f9b96350d6346e7a6eb3c743b491` / Tree `7a989b4d9b667bee875e2bb20e054d71730b0632`。
- 固定整改受测 R1-S：`aaf8e78f487f55ac5203c236435bf4af404773dd` / Tree `44080c0ca628450e7cad1e5b57dc62940d7c57c8`。
- 最终整改交付 R1-D：当前 PR Head / 本提交；实际 Commit、Tree 与 PR 回读字段由 ChatGPT 在 PR HEAD 与最终交付报告中核对。

## 2. 固定需求与授权

- 需求仓库与提交：`weeleng/car_weight_evidence@9742f76f4d47f2e45dc18e310a98a11863ff3aa8`。
- 需求原件：`bug_report/车载称重功能修改需求-2026-12-29.xlsx`，SHA-256 `c051cf01140668d82ce475417dbbf54a3e7b752596cacdbb07731bd0b794d224`。
- 负责人批准范围：`BUG-FIND-01A` 车牌唯一性、`BUG-FIND-01B` 设备历史车牌、`BUG-FIND-01C` 称重历史车辆搜索、`BUG-FIND-01D` 远程选择组件、`BUG-FIND-01E` 项目成员搜索授权；补验 `BUG-RV-01～06`。
- 实际可观测模型字段：provider `deepseek`、alias `deepseek-flash`、reasoning effort `max`；上游精确 `1214` 后缀不可独立观测的限制保留。
- 最终 R1-S 验证 9 步可观测墙钟合计 `98.012` 秒；Token 与费用 `UNKNOWN`，未估算。

## 3. 限定独立复审入口

按以下顺序读取 PR 当前 HEAD 中的文件：

1. [REMEDIATION-RECORD.md](REMEDIATION-RECORD.md)：`FIND-01A～01E` 实现事实、精确 29 路径白名单、首次失败与修正、边界与未执行项。
2. [REMEDIATION-EVIDENCE.md](REMEDIATION-EVIDENCE.md)：R1-S 受测输入、命令/退出码、JUnit XML、真实隔离数据库观测、Edge 66 项断言、原始证据路径/大小/SHA-256 及范围核验。
3. [DELIVERY.md](DELIVERY.md)：R1-S/R1-D 锚点、精确 A/M/D 摘要、RV-01～06 结论、环境清理与限制。
4. [CHECKPOINT.md](CHECKPOINT.md)：CP-R1-00～CP-R1-FINAL 状态与恢复信息。
5. 原冻结文档（本轮未修改）：[TASK.md](TASK.md)、[MODIFICATION-RECORD.md](MODIFICATION-RECORD.md)、[EVIDENCE.md](EVIDENCE.md)。

## 4. 证据与恢复路径

- 原始受测证据根目录：`/tmp/bugfix-2026-12-29-r1/`。
- 最终验证汇总：`/tmp/bugfix-2026-12-29-r1/out/final/verification-run.json`。
- 真实集成观测：`/tmp/bugfix-2026-12-29-r1/out/final/integration-observations.json`；JUnit XML 位于 `out/final/junit/`。
- Edge 结果：`/tmp/bugfix-2026-12-29-r1/out/final/browser-rv04.json`（66 PASS）；截图位于 `/tmp/bugfix-2026-12-29-r1/out/browser/`。
- 首次沙箱失败日志：`/tmp/bugfix-2026-12-29-r1/logs/final/attempt-01-sandbox-java-unit.log`。
- Edge 驱动失败记录：`/tmp/bugfix-2026-12-29-r1/logs/browser-rv04-attempt-02.log`、`out/browser/browser-rv04-failure-attempt-02.json` 与 `out/browser/r1-failure-attempt-02.png`。
- 私有证据仓库本轮未获准写入。追加归档候选路径为 `evidence/BUG-2026-12-29/find-01/` 下 `acceptance.md`、`environment.json`、`validation-evidence.zip`、`SHA256SUMS`；归档前需负责人明确授权并由 ChatGPT 独立回读。

## 5. 当前状态

- 状态：`REVIEW_PENDING`。
- 当前阻断：本轮无未解除的 `STOP-R1～R7`；私有证据永久归档尚未授权，属于待后续批准的交付限制，不改变业务验收结论。
- 未授权动作：自动合并 PR、关闭任务、生产迁移、生产部署、共享开发库破坏性测试、真实设备/客户数据接入、真实商业地图或外部统计启用、解除 LIM-01～04 / BLOCK-001～007、冻结未批准 ADR/DEC。
- G12～G27 已关闭成果直接继承；G28 暂缓，不启动新功能。
