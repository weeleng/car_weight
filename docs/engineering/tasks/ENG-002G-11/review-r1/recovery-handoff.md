# GOV-REC-01 恢复入口

从 PR #41 当前任务分支读回 R1-CP-00 后恢复 R1-CP-01。基线、范围、停机规则见原 R1 指令和授权文件。保持 REVIEW_PENDING 和 Draft。CP-01 固定受测提交，CP-02 验证及交付，CP-FINAL 后等待独立审核。所有历史 OBS、原始 REPORTED、NOT_RUN 和原始证据继续保留。


## R1-CP-01 固定提交后恢复

通过 PR #41 和原任务分支读取本检查点完整 SHA、父提交及 Tree。CP-02 必须从该 SHA 创建干净 detached 工作区，逐项对照受测源码 manifest，记录实际 JDK、Maven、settings、命令、XML 和构件。未经重新固定提交不可修改测试输入。正式证据仅交付私有证据仓库的专用分支，完成后按原检查点流程交接。

### 编译预检

Microsoft JDK 17.0.21.1 / Maven 3.9.12。以下命令退出 0，未运行 JUnit。

```bash
JAVA_HOME=/workspace/work/g07/jdk /workspace/work/g0302/apache-maven-3.9.12/bin/mvn -s /workspace/work/eng-002g-11-evidence.7H5yyG/settings.xml -Dmaven.repo.local=/workspace/work/g07/m2 -B -ntp -Dmaven.test.skip=false -DskipTests=true -pl sanitation-modules/sanitation-ingress-core -am clean test-compile
```

```text
[INFO] Reactor Summary for yudao 2026.10-SNAPSHOT:
[INFO]
[INFO] yudao .............................................. SUCCESS [  0.523 s]
[INFO] sanitation-modules ................................. SUCCESS [  0.171 s]
[INFO] sanitation-common .................................. SUCCESS [  2.702 s]
[INFO] sanitation-http-codec .............................. SUCCESS [  1.879 s]
[INFO] sanitation-auth-core ............................... SUCCESS [  1.487 s]
[INFO] sanitation-ingress-core ............................ SUCCESS [  2.175 s]
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] Total time:  9.953 s
[INFO] Finished at: 2026-12-11T10:10:56+08:00
[INFO] ------------------------------------------------------------------------
```
