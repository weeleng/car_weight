# G03-05 / V4 定向验证

2026-12-03 Asia/Shanghai，被测 SHA `127228178541d23124a1e4553d2ae97d77837cec`。Debian 13.7 Linux x86_64，3 个可见 CPU，OpenJDK/Javac 21.0.13，Maven 3.9.12，release 17，Surefire 3.5.4，JUnit 5.12.2，SQLite JDBC 3.49.1.0。从固定提交提取独立验证工程，沿用隔离工具链和缓存。

**JUnit** 退出 0，15 运行、15 PASS、0 FAIL、0 ERROR、0 SKIPPED。覆盖页编程边界、写入或提交标记中断、满载拒收、未确认保留、混合扇区、收讫中断、擦除中止及恢复、损坏/异常版本隔离、确认后回收和位置复用防护。完整旧镜像缺失较新原件的反例继续成立。G-02 历史 108 项为 REPORTED，原件 MISSING。

**容量入口**现有代码运行五档并执行短周期回收，以 2048 B 为本阶段主要验收档。第一次调用因系统缺少 `/usr/bin/time` 退出 127，Java 未启动；保留原始失败日志并以 Python 标准库采集子进程资源。

**容量结果** Java 退出 0，五档扫描恢复条数均与容量表及 G-02 历史模型计数一致。2048 B 档位满载后恢复 3275 条，写入耗时 12,682.1 ms、扫描 17.8 ms，初始化 15.6 ms。占用有效池 13,414,400 B，原件总量 6,707,200 B，模型编程 7,205,000 B，程序字节/原件字节比为 1.0742。单次填满未擦除。独立回收夹具完成 16 次确认后擦除，两数据扇区各 8 次。五档及回收全程 270.948 s，用户 CPU 6.706 s、系统 CPU 62.971 s，峰值 RSS 153,664 KiB（JVM 堆上限 512 MiB）。这些时间和资源值仅描述本轮宿主运行。[容量日志](evidence/v4/nor.log)

## 复现入口

```bash
# 从仓库执行
mkdir -p /workspace/work/g0305
git archive 127228178541d23124a1e4553d2ae97d77837cec script/vwcp/validation | tar -x -C /workspace/work/g0305
cd /workspace/work/g0305
t=/workspace/work/g0302
export JAVA_HOME="$t/jdk/java-21-openjdk-amd64"
export PATH="$JAVA_HOME/bin:$PATH"
"$t/apache-maven-3.9.12/bin/mvn" -B -ntp -C -o -s "$t/maven-settings.xml" \
  "-Dmaven.repo.local=$t/m2" -f script/vwcp/validation/pom.xml \
  '-Dtest=NorMeasurementTest#tornPageOrCommitNeverAppearsAsCompleteRecord+respectsErasePolarityAndProgramPage+retainsUnconfirmedOnFullAndIsolatesTornErase+tornReceiptRetainsBothRowsAndNoMixedSegmentReclaim+corruptedSegmentDoesNotTurnIntoAValidRecordOrPermitUnconfirmedErase+seededTornRecordsPreserveEveryEarlierCommittedPrefix+unknownSegmentVersionPreservesBytesAndIsolates+backpressureHysteresisDoesNotDegradeUnknownOrCritical+replayOfACompleteOldImageCannotRestoreARecordMissingFromTheBackup' \
  clean test > junit.log 2>&1
java -Xmx512m -cp "script/vwcp/validation/target/classes:$t/m2/org/xerial/sqlite-jdbc/3.49.1.0/sqlite-jdbc-3.49.1.0.jar" \
  lab.vwcp.Budget budget nor > nor.log 2>&1
```

实际容量执行以 Python `subprocess.run` 调用上述 Java 命令并重定向，`time.monotonic` 计全程，`resource.getrusage(RUSAGE_CHILDREN)` 取得用户/系统 CPU 时间与峰值 RSS。记录退出码及[资源原始输出](evidence/v4/resources.log)。[原始证据校验](evidence/v4/SHA256SUMS)可在证据目录用 `sha256sum -c SHA256SUMS` 复核。

物理 SPI NOR 的断电、坏区、非前缀位故障、寿命、升级、终端配额及运营负载均 NOT_RUN。此次容量数据限于宿主文件及其模拟写入计数，正式容量下界和运营目标待审批。
