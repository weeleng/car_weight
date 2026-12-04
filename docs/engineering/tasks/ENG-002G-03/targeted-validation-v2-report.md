# G03-03 V2 定向验证报告

2026-12-03 Asia/Shanghai。被测 `a11dd9116bc7ed43b09eb24a93a04137ffc2ac48`，从 Git 提取独立工程。Debian 13.7 Linux x86_64，OpenJDK/Javac 21.0.13，Maven 3.9.12，release 17，Surefire 3.5.4，JUnit 5.12.2，SQLite JDBC 3.49.1.0。沿用 V1 隔离 JDK 与已缓存依赖。工具输出见[原始日志](evidence/v2/tools.log)。

| 选择 | 运行 | PASS | FAIL | ERROR | SKIPPED | 边界 |
| --- | ---: | ---: | ---: | ---: | ---: | --- |
| IdentityAuthTest | 12 | 12 | 0 | 0 | 0 | 子进程退出和重启、持久预留、高位与耗尽、旧镜像反例、模拟锚隔离、会话角色和密钥域、轮换与受限历史 |
| HandoffTest 两项 | 2 | 2 | 0 | 0 | 0 | SQLite 夹具中同 ID 同原件重投、同 ID 异载荷隔离、同字节不同 ID 区分 |
| 合计 | 14 | 14 | 0 | 0 | 0 | Maven 退出 0 |

- 完整旧存储回退反例仍成立：普通双副本带 CRC 时恢复旧水位会再次分配已使用序号。独立模拟锚保持领先时，模型拒绝打开并停止分配。用例 PASS 表示反例按预期出现。真实防回滚保证 BLOCKED。
- 历史夹具接受已登记且精确匹配的历史承诺，拒绝跨租户、未知发行域、版本不匹配及撤销后未承诺的新事件。夹具登记在内存；未验证历史承诺耐久、操作审计或正式撤销传播。
- 宿主进程中止及 SQLite 测试的覆盖限于实验模型。STM32 物理掉电、可信硬件、新世代重新授权、出厂重置、换板、正式 Gateway/INGEST 及 Android/PDA 均为 NOT_RUN。有关条件见[候选方案](DEC-002-candidate-identity-and-security.md)。

实际命令在 `/workspace/work/g0303` 执行。Cloud 代理设置沿用 V1，本次 Maven 使用离线模式。原始 `junit.log`、退出码及两个 XML 按 [SHA-256 清单](evidence/v2/SHA256SUMS)验真。

```bash
# 从仓库执行
mkdir -p /workspace/work/g0303
git archive a11dd9116bc7ed43b09eb24a93a04137ffc2ac48 script/vwcp/validation | tar -x -C /workspace/work/g0303
cd /workspace/work/g0303
t=/workspace/work/g0302
export JAVA_HOME="$t/jdk/java-21-openjdk-amd64"
export PATH="$JAVA_HOME/bin:$PATH"
"$t/apache-maven-3.9.12/bin/mvn" -B -ntp -C -o -s "$t/maven-settings.xml" \
  "-Dmaven.repo.local=$t/m2" -f script/vwcp/validation/pom.xml \
  '-Dtest=IdentityAuthTest,HandoffTest#conflictingRawBytesQuarantineAndSameBytesDifferentIdentityRemainDistinct+ackLossAndUnknownCommitReconcileFromPersistedEvidence' \
  clean test > junit.log 2>&1
```

14 项为本轮定向执行，V1 的 35 项另有证据。历史 108 项继续为 REPORTED，原 XML/日志 MISSING，EVIDENCE_PARTIAL。
