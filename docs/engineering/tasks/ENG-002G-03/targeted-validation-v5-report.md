# G03-06 / V5 定向验证

2026-12-03 Asia/Shanghai，被测 SHA `78d4538670ab7da4ec06fb41212fda9c35982ae5`。Debian 13 Linux x86_64，OpenJDK/Javac 21.0.13、Maven 3.9.12、release 17、Surefire 3.5.4、JUnit 5.12.2、SQLite JDBC 3.49.1.0。从固定提交提取独立验证工程，沿用隔离工具链与缓存。

| 套件 | 运行 | PASS | FAIL | ERROR | SKIPPED |
| --- | ---: | ---: | ---: | ---: | ---: |
| ScenariosTest | 15 | 15 | 0 | 0 | 0 |
| NorMeasurementTest 选定两项 | 2 | 2 | 0 | 0 | 0 |
| IdentityAuthTest 选定一项 | 1 | 1 | 0 | 0 | 0 |
| 合计 | 18 | 18 | 0 | 0 | 0 |

Maven 退出 0。[原始 XML 及日志](evidence/v5)按[SHA-256 清单](evidence/v5/SHA256SUMS)核对。

- D/E 对照 Android 文件缓存及 PDA 分片路径获取的精确事件文件。E 两次上传只产生一个权威原件及一条意图。N 丢缓存后按板端原件与封印重取；日志保留每场景摘要。模型未运行真实重连或原生队列。
- F/G/H/I 区分回执丢失、事务回滚、验签后未收讫和满载。J 的冲突重投保留 1 个待确认原件且 0 收讫、0 回收；L 旧水位与独立模拟锚不一致时保留原件并隔离；M/O 损坏或未知版本在宿主被拒绝，随后合法帧仍可处理。
- 增选历史租户授权与轮换夹具，核查撤销后历史承诺和版本/租户边界，登记仍为内存模型。两项 NOR 工程中的测量夹具核查稳定父子槽位、UID 前导零、缓存窗口、多标签与左右不确定性。真实读卡器、现场归属及计量未执行。
- [四端矩阵](cross-end-contract-matrix.md)列出所有正式缺口。历史 108 项保留 REPORTED 与 EVIDENCE_PARTIAL，本次 18 项是新增独立执行记录。

实际执行命令：

```bash
# 从仓库执行
mkdir -p /workspace/work/g0306
git archive 78d4538670ab7da4ec06fb41212fda9c35982ae5 script/vwcp/validation | tar -x -C /workspace/work/g0306
cd /workspace/work/g0306
t=/workspace/work/g0302
export JAVA_HOME="$t/jdk/java-21-openjdk-amd64"
export PATH="$JAVA_HOME/bin:$PATH"
"$t/apache-maven-3.9.12/bin/mvn" -B -ntp -C -o -s "$t/maven-settings.xml" \
  "-Dmaven.repo.local=$t/m2" -f script/vwcp/validation/pom.xml \
  '-Dtest=ScenariosTest,NorMeasurementTest#rfidWindowFailuresAndLeftRightAmbiguityPreserveAllEvidence+stableDualItemKeysAndAllSingleModes,IdentityAuthTest#deviceRotationRevocationAndTrustedHistoryRemainTenantScoped' \
  clean test > junit.log 2>&1
```
