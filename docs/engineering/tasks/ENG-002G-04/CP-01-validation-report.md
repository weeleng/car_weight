# CP-01 软件侧独立验证

2026-12-04 Asia/Shanghai。被测基线 `c87ae316771e8627e356034faa29c7ea61a86acb`，由 Git 抽取隔离验证工程后应用 [test.patch](evidence/cp-01/test.patch)。唯一测试代码修改为 WireTest.java，补齐 105/106/4096/4097 B 边界、PayloadLength 不一致与跨会话重包保真，沿用原断言及生产无关参考实现。历史 V1～V5 原件保持原样。

| 检查 | 退出码 | 结果 |
| --- | ---: | --- |
| Maven WireTest | 0 | 34 运行、34 PASS、0 FAIL、0 ERROR、0 SKIPPED。既有逐字节/分割输入、连续帧、内嵌 AA55、未知版本、保留位、非法事件序号、损坏帧恢复均覆盖。 |
| C 参考编译 | 0 | ASan/UBSan 构建。 |
| Java/C/Python oracle | 0 | 20 组认证长度/序号、1 组引导、19 组拒绝及两项 CRC 检查，覆盖截断和 4097 B。 |

Debian 13 Linux x86_64；OpenJDK/Javac 21.0.13、Maven 3.9.12、release 17、Surefire 3.5.4、JUnit 5.12.2；GCC 14.2.0、Python 3.12.14、OpenSSL 3.5.7。见[工具实际输出](evidence/cp-01/tools.txt)、[原始 XML](evidence/cp-01/TEST-lab.vwcp.WireTest.xml)、[向量输出](evidence/cp-01/vectors.txt)和[校验清单](evidence/cp-01/SHA256SUMS)。日志以 .txt 保存，字节内容沿用原输出。固定引导向量原样复制，认证向量在运行时生成，脚本逐组比较结果。CRC/HMAC 参数只在实验中复用。

```bash
# 从仓库执行
mkdir -p /workspace/work/g0401
git archive c87ae316771e8627e356034faa29c7ea61a86acb script/vwcp/validation | tar -x -C /workspace/work/g0401
cd /workspace/work/g0401
git apply test.patch  # 从 evidence/cp-01 取回同名补丁
t=/workspace/work/g0302
p=script/vwcp/validation
export JAVA_HOME="$t/jdk/java-21-openjdk-amd64"
export PATH="$JAVA_HOME/bin:$PATH"
"$t/apache-maven-3.9.12/bin/mvn" -B -ntp -C -o -s "$t/maven-settings.xml" \
  "-Dmaven.repo.local=$t/m2" -f "$p/pom.xml" -Dtest=WireTest clean test > junit.log 2>&1
cc -std=c11 -Wall -Wextra -Werror -O1 -g -fsanitize=address,undefined \
  -fno-sanitize-recover=all -no-pie "$p/reference-c/vwcp.c" -lcrypto -o vwcp-c > c-compile.log 2>&1
python3 "$p/scripts/vectors.py" --java java --c "$PWD/vwcp-c" > vectors.log 2>&1
```

本轮正式系统、真实设备、跨版本部署 NOT_RUN。候选语义与参考解析器间的未覆盖约束见[待审清单](CP-01-review-issues.md)。
