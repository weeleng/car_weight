# 运行与证据

工作目录为仓库根。Microsoft OpenJDK 17.0.21.1 的安装包已与供应商发布的 SHA-256 核对，Maven 3.9.12 从现有隔离工具目录复用。首先 Maven 基线因 JDK 信任链 PKIX 失败，归档首轮日志（退出 1）；后续使用宿主证书信任库保持 TLS 校验，基线重跑退出 0，三模块通过且原 sanitation-common 无测试。工具路径、时间及可用磁盘见原始记录。

实际 Maven 参数为：

```sh
export JAVA_HOME=/workspace/work/g07/jdk
export PATH="$JAVA_HOME/bin:$PATH"
export MAVEN_OPTS="-Djavax.net.ssl.trustStore=/etc/ssl/certs/java/cacerts"
/workspace/work/g0302/apache-maven-3.9.12/bin/mvn -s /workspace/work/g0302/maven-settings.xml -Dmaven.repo.local=/workspace/work/g07/m2 -B -ntp -pl sanitation-modules/sanitation-common -am clean test -DskipTests=false -Dmaven.test.skip=false
```

基线第 2 次使用 -U test，中间 CP-01～03 使用 test。依赖核查同环境使用 org.apache.maven.plugins:maven-dependency-plugin:3.8.1:tree，退出 0。源码产物以 JDK17 jdeps -summary 检查。执行 Git diff 和暂存范围、相对链接、批准状态与历史哈希校验。JUnit XML 保留实际 Surefire 结果，Git 属性仅豁免日志/XML 工具产生的空白。报告计数采用实际测试执行（参数化逐次算）；不同检查点的重复执行不累计为独立测试。

CP-02 起 Git CLI 凭据返回 HTTP 401，改用 GitHub 连接器创建与本地暂存树完全一致的 Git tree、commit 与非强制分支更新，从固定 SHA 核对 Blob。连接器生成的提交元数据与本地工作提交不同，树内容相同；后续恢复以 GitHub 任务分支为准，禁止推本地不同提交链。正式 Jackson 及 L3～L7 均 NOT_RUN。
