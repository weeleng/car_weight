# PR #24 合并后核查

## Git 与 PR

| 项目 | 实际值 |
| --- | --- |
| PR | [#24，MERGED](https://github.com/weeleng/car_weight/pull/24)，GitHub 记录合并者 weeleng，2026-12-02 11:32:55 Asia/Shanghai（03:32:55Z） |
| 目标 HEAD 与合并 SHA | `6434fb7ad74bb90331aadeff12e9decece877f2b`。合并提交为当前 HEAD，后续提交 0 |
| 合并方式 | 双亲 merge commit。第一父提交 `920295206cd143cf56f55d1241119410ec606271` 是 PR Base。第二父提交 `1c0a7c1c5f7bea41232f971598ac6ebd81c2f131` 是 PR Head |
| 原阶段提交 | GitHub PR commits 与 Git 的第一父至第二父范围逐 SHA 比对一致，13/13 均通过第二父关系保留 |
| PR 文件 | GitHub PR files 与第一父到 merge 的 Git 路径逐项一致，新增 24、修改 4、删除 0 |

28 个路径包括 AGENTS、架构入口、工作流、项目状态、台账、跨会话恢复、验证矩阵、原任务五份记录、治理审计、历史来源与 G-02 原指令、恢复演练报告、任务目录规则、三个模板，以及 drill 下的八份夹具和脚本。均从目标树恢复。无正式业务代码、数据库、协议、固件或生产装配文件差异。

## 合并后 CI

[Run #10（46803367776）](https://github.com/weeleng/car_weight/actions/runs/46803367776) · Java CI with Maven · push · attempt 1 · completed/success。被测 SHA `6434fb7ad74bb90331aadeff12e9decece877f2b`。唯一 [build Job（143195150799）](https://github.com/weeleng/car_weight/actions/runs/46803367776/job/143195150799) completed/success。Jobs API 中 Setup、Checkout v7、JDK 21、Maven 3.9.12、Verify build toolchain、Build with Maven、两个 Post 步骤和 Complete job 全部 success。

合并 SHA 下 [工作流](https://github.com/weeleng/car_weight/blob/6434fb7ad74bb90331aadeff12e9decece877f2b/.github/workflows/maven.yml) 配置 Temurin 21、Maven 3.9.12，先运行 `bash script/shell/check-build-toolchain.sh`，再运行 `mvn -B -ntp -C package --file pom.xml -Dmaven.test.skip=true`。工作流定义及对应步骤成功已核实。日志正文可读性见下。

- 构建验证通过，覆盖根 POM 默认 Reactor。其顶层入口为 dependencies、framework、server、system、infra、sanitation-modules。IoT Reactor 在根 POM 注释停用。
- 单元测试由该 Maven 参数跳过，包括测试编译。该工作流未执行集成测试、硬件测试、独立 IoT/Gateway 构建或应用启动。
- Artifacts API 返回 0。GitHub Run/Jobs API 可访问。首次 Run API HTTP 503，重试成功。`gh run view 46803367776 -R weeleng/car_weight --log` 退出 0，但输出 0 字节。直接 Job 日志接口跳转到存储后返回 Forbidden，退出 1。日志正文和实际运行时版本细项尚不能与工作流逐行比对。没有归档带签名的下载地址。
