# G03-02 V1 定向验证报告

2026-12-03 Asia/Shanghai。实际被测 SHA `316c7ad9c8f2a83a40419e22c5df6578190c1bf9`，用 `git archive HEAD script/vwcp/validation` 提取到隔离目录。源码、测试预期和向量均沿用该 SHA。运行在 Debian 13.7 / Linux x86_64，OpenJDK/Javac 21.0.13、Maven 3.9.12、编译目标 release 17、Surefire 3.5.4、JUnit 5.12.2、GCC 14.2.0、Python 3.12.14、OpenSSL 3.5.7。见[工具日志](evidence/v1/tools.log)。

| 验证 | 退出码 | 实际结果 |
| --- | --- | --- |
| WireTest | 0（Maven） | 32 运行 / 32 PASS / 0 FAIL / 0 ERROR / 0 SKIPPED。长度、版本/字段约束、CRC/认证、半包粘包、有界缓冲、BLE 跨 MTU、乱序、重复、缺片、断链、冲突和超限。 |
| NorMeasurementTest 选定三项 | 0（同次 Maven） | 3 运行 / 3 PASS / 0 FAIL / 0 ERROR / 0 SKIPPED。有符号克、稳定双桶键及原始 UID/RFID 质量和冲突证据。它们验证模型语义，子载荷 ABI 待批。 |
| ASan/UBSan C 编译 | 0 | C 参考构建成功，编译日志为空。 |
| Python oracle 交叉核对 | 0 | 20 组认证长度/序号向量、1 组引导、19 组拒绝、2 项标准 CRC 检查完成。重新计算并核对 Git 中 V01/V02/V03，比较 Java/C 的真实输出字节和互解字段。 |

XML 按套件保留，[JUnit 原始日志](evidence/v1/junit.log)报告合计 35/35 通过。[C/Python 输出](evidence/v1/vectors.log)显示 4096 B 帧在 MTU 23/64/128/185/247/517 对应 512/84/37/25/18/9 片。MTU 23 的测试将绝大多数片安排在虚拟时刻 1 ms、最后一片安排在 2999 ms，用于检查乱序和截止边界。缺片测试在 3000 ms 清除待拼组；3 s 内通过真实 BLE 传完 512 片仍为 NOT_RUN。未执行实板、Android/PDA、正式 Gateway、云契约 ABI、真实 T1、读卡器和升级测试。

本轮新输出独立归档在 [evidence/v1](evidence/v1)，逐文件 SHA-256 见[校验清单](evidence/v1/SHA256SUMS)。历史 108 项仍为 REPORTED，原始六份 XML 和三份日志 MISSING，整体 EVIDENCE_PARTIAL。新执行只选 Wire 32 项和测量/RFID 3 项，不作 108 项历史复跑或原件恢复。对结果有影响的真实设备风险见[候选契约](DEC-001-candidate-contract.md)。

## 实际执行命令

以下运行于 `/workspace/work/g0302`。Maven 发行包的 SHA-512 按目标基线 CI 固定值验证通过。首次尝试默认缓存路径不可写（Maven 退出 1），同批向量因缺少 Java 类退出 1。第二次指定工作区缓存，但 Maven 未配置 Cloud 代理，解析依赖前退出 1。第三次加代理后发现系统仅有 JRE，缺少 `ct.sym`，编译 release 17 失败，退出 1。前三次未运行 JUnit。对照系统 JRE 的 Debian 包版本，在隔离目录用同版本 JDK 包补全；保留其 SHA-256 和三次失败日志。代理设置用 Cloud 提供的代理主机端口临时生成，配置本身未入库。

```bash
# JAVA_HOME 指向隔离的 Debian OpenJDK 21.0.13 完整 JDK
export JAVA_HOME="$PWD/jdk/java-21-openjdk-amd64"
export PATH="$JAVA_HOME/bin:$PATH"
p=script/vwcp/validation
./apache-maven-3.9.12/bin/mvn -B -ntp -C -s maven-settings.xml \
  -Dmaven.repo.local=/workspace/work/g0302/m2 -f "$p/pom.xml" \
  '-Dtest=WireTest,NorMeasurementTest#weighingKeepsSignedGramsExactMagnitudeAndInvalidStates+stableDualItemKeysAndAllSingleModes+rfidWindowFailuresAndLeftRightAmbiguityPreserveAllEvidence' \
  clean test > junit.log 2>&1
cc -std=c11 -Wall -Wextra -Werror -O1 -g -fsanitize=address,undefined \
  -fno-sanitize-recover=all -no-pie "$p/reference-c/vwcp.c" -lcrypto \
  -o vwcp-c-sanitized > c-compile.log 2>&1
python3 "$p/scripts/vectors.py" --java java --c "$PWD/vwcp-c-sanitized" > vectors.log 2>&1
```

C 编译实际在首轮 Maven 尝试后执行，成功的 oracle 重用该二进制。正式测试、跨端部署与 DEC-001 批准仍各自待办。
