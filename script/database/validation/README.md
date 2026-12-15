# ENG-002C 隔离验收

用 JDK 21 和 Maven 3.9.12，准备本地 Docker 的 `mysql:8.4` 镜像，然后运行以下命令，证据目录需为空。

```bash
python3 script/database/validation/run_lab.py --evidence-dir /tmp/eng002c02-results
```

已有 Maven settings 或隔离缓存时，可在 `--` 后传 Maven 参数。脚本创建两套单独的 MySQL 容器，用随机密码及回环动态端口，结束时移除自建容器和匿名卷。输出 `checks.tsv`、迁移历史及 Maven/JUnit 日志。合成表来自本目录的 fixtures，从未进入正式迁移目录。

Spring 测试通过独立上下文验证 Druid、具名事务管理器、MyBatis factory/template、跨库阻断、UTC 映射及模拟 ACK。运行时只装配夹具，不启动正式 Server，不创建正式 Mapper。测试包括移到独立实例后的 TRACK 连接与事实隔离，迁移失败的恢复使用第二实例的合成快照。

## ENG-002G-13 隔离验证

用已编译的迁移 Runner 和运行类路径调用 run_eng002g13_lab.py 的 --new-private-dir 与 --classpath-file。启动的 MySQL 和 RabbitMQ 使用已固定镜像、任务独立编排及临时回环端口。身份和原始日志保留用于报告，secrets.json 仅允许本机所有者读取。使用 --reuse-private-dir、--samples、--maven-cache、--maven 和 --tests 执行明确的 Server 隔离测试。样本目录只能使用固定 Git 对象提取文件。不要归档秘密文件或整个实验目录。
