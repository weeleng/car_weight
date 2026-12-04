# CP-02 定向宿主验证

2026-12-04 Asia/Shanghai。基线 `77486c1fd57babf99a85a89f0b005fc28fd03c81` 加 [单文件测试补丁](evidence/cp-02/test.patch)。唯一代码新增为独立工程 Cp02ConformityTest.java，覆盖 RFC 4231 已知答案、引导拒绝、事件关联和受限调度、独立事件封印及配置授权。未改动公共解析器、原用例或正式代码。保持 CP-01 及历史向量兼容。工具为 Debian 13 Linux x86_64、OpenJDK/Javac 21.0.13、Maven 3.9.12、release 17、GCC 14.2.0、Python 3.12.14、OpenSSL 3.5.7。[实际工具输出](evidence/cp-02/tools.txt)

| 套件 | 实际执行及覆盖 |
| --- | --- |
| Cp02ConformityTest | 4 PASS，已知 HMAC、未认证业务/配置写/回执拒绝、事件测试夹具的空载荷/短原件/身份/角色/非法状态、封印变更和配置写权限。 |
| WireTest | 34 PASS，CRC 标准值、V01、CRC 字节序、头/载荷变化、边界、保留字段、跨会话重包。 |
| IdentityAuthTest 选定 | 2 PASS，握手角色、旧挑战、版本、方向、认证域隔离。 |
| HandoffTest | 28 PASS，隔离 SQLite 事务、重试、错误回执、签发信任反例、冲突与收讫。 |
| ScenariosTest | 15 PASS，交接及故障场景；覆盖链路反馈与回收边界。 |
| 合计 | 83 PASS、0 FAIL、0 ERROR、0 SKIPPED，退出 0。 |

C 编译（ASan/UBSan）及 Java/C/Python oracle 均退出 0，20 组认证、1 组引导、19 组拒绝与 2 个 CRC 检查。覆盖错方向、Tag 修改、截断和长度。运行日志、原始 XML、固定引导向量、退出码和补丁均在 [证据目录](evidence/cp-02)，逐项见 [SHA-256 清单](evidence/cp-02/SHA256SUMS)。认证向量只使用运行时实验随机凭据。原 V1～V5 和 CP-01 证据另行校验。

## 实际命令

```bash
# 从仓库执行；从证据目录取回 test.patch 后应用
mkdir -p /workspace/work/g0402
git archive 77486c1fd57babf99a85a89f0b005fc28fd03c81 script/vwcp/validation | tar -x -C /workspace/work/g0402
cd /workspace/work/g0402
git apply test.patch
t=/workspace/work/g0302
p=script/vwcp/validation
export JAVA_HOME="$t/jdk/java-21-openjdk-amd64"
export PATH="$JAVA_HOME/bin:$PATH"
"$t/apache-maven-3.9.12/bin/mvn" -B -ntp -C -o -s "$t/maven-settings.xml" \
  "-Dmaven.repo.local=$t/m2" -f "$p/pom.xml" \
  '-Dtest=Cp02ConformityTest,WireTest,IdentityAuthTest#handshakeReplayRolesDowngradeCapabilitiesAndDirections+independentEventSealCannotBeReplacedBySessionOrAuthorityKey,HandoffTest,ScenariosTest' \
  clean test > junit.log 2>&1
cc -std=c11 -Wall -Wextra -Werror -O1 -g -fsanitize=address,undefined \
  -fno-sanitize-recover=all -no-pie "$p/reference-c/vwcp.c" -lcrypto -o vwcp-c > c-compile.log 2>&1
python3 "$p/scripts/vectors.py" --java java --c "$PWD/vwcp-c" > vectors.log 2>&1
```

19 类正式逐类业务解码、权限调度、实际能力策略和重放窗口仍 NOT_RUN，宿主仅覆盖代表性夹具；设备、原生终端 ABI、正式 Gateway、真实 T1 与签发隔离未验。[差异及待审](CP-02-review-issues.md)
