# G03-04 / V3 定向验证

2026-12-03 Asia/Shanghai，被测 SHA `6d25f9b643030b75fd7b61152568e172b9e271ad`。Debian 13 x86_64，OpenJDK/Javac 21.0.13、Maven 3.9.12、release 17、Surefire 3.5.4、JUnit 5.12.2、SQLite JDBC 3.49.1.0。沿用隔离 JDK 和本地依赖缓存。

| 套件 | 运行 / PASS / FAIL / ERROR / SKIPPED |
| --- | --- |
| HandoffTest | 28 / 28 / 0 / 0 / 0 |
| ScenariosTest | 15 / 15 / 0 / 0 / 0 |
| 合计 | 43 / 43 / 0 / 0 / 0 |

Maven 退出 0。[原始 XML、日志及退出码](evidence/v3)见 [SHA-256 清单](evidence/v3/SHA256SUMS)。既有权限反例按预期通过测试，暴露签名与真实提交证明的差距。正式 INGEST/T1、真实签发权限、正式 Gateway、实机和物理回收未执行。测试使用隔离 SQLite 与合成事件。历史 108 项继续为 REPORTED，原件 MISSING。

```bash
# 从仓库执行
mkdir -p /workspace/work/g0304
git archive 6d25f9b643030b75fd7b61152568e172b9e271ad script/vwcp/validation | tar -x -C /workspace/work/g0304
cd /workspace/work/g0304
t=/workspace/work/g0302
export JAVA_HOME="$t/jdk/java-21-openjdk-amd64"
export PATH="$JAVA_HOME/bin:$PATH"
"$t/apache-maven-3.9.12/bin/mvn" -B -ntp -C -o -s "$t/maven-settings.xml" \
  "-Dmaven.repo.local=$t/m2" -f script/vwcp/validation/pom.xml \
  '-Dtest=HandoffTest,ScenariosTest' clean test > junit.log 2>&1
```
