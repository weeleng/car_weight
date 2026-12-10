# PR #36 合并后核查

2026-12-09 Asia/Shanghai。GitHub Pull REST API 返回 CLOSED / MERGED。Git 对象核对 Merge 7cd70dea523303f18acd8b0a19619c7e77974821，第一父 cf720f442177f31d80a74473ea61a5bdec283b52，第二父 4fb0377818c0f4a988c59b22a673420581480d8f。Merge Tree 与任务树同为 1bca4137d363ba04b45257ff1329b153c4693e1b，git diff --exit-code 无内容差异。五个任务提交，含合并提交共六个；Base 至 Merge 的85条路径与 GitHub 分页文件清单逐项一致，含75条文档证据、5条生产源码与5条新增测试源码。08A 的 CLOSED 与 GOV-REC-01 已进入此正式树。

[Git 对象](evidence/merge-objects.txt) · [任务提交](evidence/pr36-commits.txt) · [全部路径](evidence/pr36-paths.txt) · [PR API](evidence/pr36.json)

## CI #22

Run 48243096829，push，attempt 1，head 为 Merge SHA，completed / success；job 148094768957 的9个步骤均成功，Artifact 0。实际 Eclipse Temurin 21.0.13.1、Maven 3.9.12，`mvn -B -ntp -C package --file pom.xml -Dmaven.test.skip=true` 输出 BUILD SUCCESS。日志归档为实际 job 日志的工具链、命令与结果摘录，去除 ANSI 与行尾空格。JDK17 测试重跑为 NOT_RUN。

[Run](evidence/ci22-run.json) · [Job](evidence/ci22-jobs.json) · [Artifact](evidence/ci22-artifacts.json) · [日志摘录](evidence/ci22-log-excerpt.txt) · [GitHub Actions](https://github.com/weeleng/car_weight/actions/runs/48243096829)

## 历史证据

原归档 Microsoft JDK17.0.21.1 / Maven3.9.12，历史60次与新增11次，0失败、0错误、0跳过。负责人接受ID-AC-01～19，原 ID-AC-19 提交前 NOT_RUN 与提交后远端事实均保留。主控未独立重跑测试或完整重算原57+308项摘要。本轮 Codex 对原09清单再次复算 57/57；308 项仍引用原记录。本轮未重跑 JDK17 测试，真实双会话恢复、L3～L7、终端联调、正式幂等事务、回执及释放保持未验收。

[本轮摘要输出](evidence/prior-09-sha256.txt) · [原验收](../ENG-002G-09/acceptance-matrix.md) · [原测试统计](../ENG-002G-09/evidence/cp-final/suite-counts.txt)

## 2026-12-09 补记：PR #37 合并后核查

PR #37 CLOSED / MERGED，正式基线 88b7a0bd07338531b029be3aad65d414d7c799cc，双父依次为 7cd70dea523303f18acd8b0a19619c7e77974821、8a5cd19b34c86a3b9f551d3702d199ca09b8b163，树 a321fa92705b5aa72c56298a1de89699be802888，与第二父同树。3 提交、28 路径。CI #23 completed / success，JDK21 跳测构建。CLI 日志为空，随后以 GitHub 连接器读取实际 Job 日志并摘录，去除 ANSI。前序11项摘要沿用主控核查。

[PR](https://github.com/weeleng/car_weight/pull/37) · [CI](https://github.com/weeleng/car_weight/actions/runs/48247893688) · [Git 对象](../ENG-002G-10/evidence/preflight.txt) · [CI 摘录](../ENG-002G-10/evidence/ci23-excerpt.txt)
