# CP-05 实际执行记录

仓库根目录启动独立 Compose，凭据来自任务临时环境文件。使用 CP-04 已安装依赖，无 Maven。以下将仓库内验证路径记作 v，实际值为 docs/engineering/tasks/ENG-002G-05/validation/cp-05。

```sh
docker --host=unix:///var/run/docker.sock compose --progress plain --env-file /workspace/work/g0505/isolated.env -p eng002g05cp05 -f "$v/compose.yaml" up -d --no-deps mysql
PYTHONDONTWRITEBYTECODE=1 PYTHONPATH=/workspace/work/g0504/tools python3 "$v/mysql_probe.py"
PYTHONDONTWRITEBYTECODE=1 PYTHONPATH=/workspace/work/g0504/tools python3 "$v/mysql_recovery.py"
PYTHONDONTWRITEBYTECODE=1 PYTHONPATH=/workspace/work/g0504/tools python3 "$v/http_probe.py"
docker --host=unix:///var/run/docker.sock compose --progress plain --env-file /workspace/work/g0505/isolated.env -p eng002g05cp05 -f "$v/compose.yaml" down --volumes
docker --host=unix:///var/run/docker.sock compose --progress plain --env-file /workspace/work/g0505/isolated.env -p eng002g05cp05 -f "$v/compose.yaml" up -d --no-deps rabbit
PYTHONDONTWRITEBYTECODE=1 PYTHONPATH=/workspace/work/g0504/tools python3 "$v/broker_probe.py"
docker --host=unix:///var/run/docker.sock compose --progress plain --env-file /workspace/work/g0505/isolated.env -p eng002g05cp05 -f "$v/compose.yaml" down --volumes
```

最终各运行退出 0。初次 MySQL Compose、MySQL 恢复脚本、RabbitMQ 测试均有退出 1，日志另存。容器 SIGKILL、同卷 start、Broker stop 及 AMQP 故障由候选脚本实际调用。Git 核查包含范围及历史追加检查、相对链接检查、凭据模式扫描与 diff --check。
