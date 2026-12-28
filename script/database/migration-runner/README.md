# 独立 Flyway 运行器

独立 Maven 工具，使用 Flyway OSS Core/MySQL 11.20.3、Connector/J 9.7.0、Java release 17 和 JDK 21。运行器和验证依赖均不加入默认 Reactor 或 Server。Boot 不会加载独立迁移器。

使用已批准的隔离环境变量（见[初始化](../bootstrap/README.md)），显式传入动作、逻辑库和迁移根目录。示例在仓库根执行，`$runtime_libs` 为验证隔离目录。

```bash
bash script/shell/check-build-toolchain.sh
mvn -f script/database/migration-runner/pom.xml -DskipTests package \
  org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies \
  -DincludeScope=runtime "-DoutputDirectory=$runtime_libs"
java -cp "script/database/migration-runner/target/classes:$runtime_libs/*" \
  cn.iocoder.sanitation.tools.Runner validate ingest db/migration
java -cp "script/database/migration-runner/target/classes:$runtime_libs/*" \
  cn.iocoder.sanitation.tools.Runner migrate ingest db/migration
```

退出 0 表示命令完成，1 为数据库或 Flyway 拒绝，2 为输入/环境格式拒绝。每次物理连接核对回环配置、MySQL 8.4、隔离标识、实例 UUID、预期 Schema、迁移用户及 UTC 会话。迁移目录只读取对应逻辑库的直接版本脚本；每库写独立历史。validate 接受待运行的新版本，但拒绝现有历史漂移或缺失。migrate 前校验，完成后以禁止 pending 的方式复校验。工具只暴露 validate/migrate，禁用 clean、自动 baseline 和 outOfOrder；无 repair。由于 MySQL DDL 隐式提交，迁移失败可能留下已应用 DDL，保留失败现场并根据独立审核执行受控恢复。

生产执行方式和 TLS/运维凭据另行批准。本版运行器只接受隔离标识及本机回环地址。

## ENG-002G-12 单库隔离迁移

使用 `Runner validate|migrate lab <migration-root>`，显式已有库基线使用 `Runner baseline lab <migration-root>`。
迁移目录固定为 migration-root/sanitation，仅接受 V0001、V0002。必需配置为 ENG002G12_ENV、ENG002G12_URL、ENG002G12_UUID、ENG002G12_HISTORY 及从受限凭据来源注入的 ENG002G12_MIGRATOR_PASSWORD。目标限制为本地回环非默认端口、sanitation_lab、MySQL 8.4、TLS、UTC、lab_migrate 和实际 UUID。使用专用 flyway_sanitation_schema_history，baseline 0，禁止自动 baseline、乱序、clean 和自动 repair。

由 script/database/validation/run_eng002g12_lab.py 核查隔离容器后运行空库和固定 RuoYi 结构场景。迁移账号使用必要库权限，并在空历史表准备阶段仅对专用历史表额外授予 CREATE、UPDATE。运行账号仅使用业务表各自需要的 SELECT、INSERT 或支持锁定读取的 UPDATE。新建历史表及其索引由 Flyway 完成。失败时停止，保留历史、表结构和隔离现场。失败诊断记录操作阶段、异常链类型、SQLState 及 vendor code，连接秘密不进入日志。

历史三库脚本、配置和断言继续保留。本次 AC-23 执行原有兼容性验证。负责人批准该验证完成后将三库模式定位为 HISTORICAL_VALIDATION_ONLY。

## ENG-002G-13 隔离称重模式

使用 Runner validate|migrate weighing <migration-root>，需要 ENG002G13_ENV=eng002g13-isolated、ENG002G13_URL、ENG002G13_UUID、ENG002G13_HISTORY 和安全注入的 ENG002G13_MIGRATOR_PASSWORD。原 lab 模式限制目标版本为 2，weighing 模式采用独立 G13 标记并允许 V0003。共享禁止自动 baseline、repair、clean 和未知残留的约束。不得在生产环境运行。

## ENG-002G-14 组合隔离库

`base` 目标使用 `ENG002G14_` 环境键、`eng002g14-isolated` 报告主机和原有回环 TLS、UTC、UUID、账号及历史表校验。导入固定 RuoYi 基础 SQL 后执行 `baseline base`，再依次执行 validate、migrate、validate 和重复 migrate。目标上限为 lab=2、weighing=3、base=4，低版本目标拒绝已执行高版本的历史。V0004 的表、扩展字段、版本生成表达式、CHECK 和组合外键在迁移前后按实际历史核对。

## ENG-002G-15 review 隔离目标

`Runner baseline|validate|migrate review <migration-root>` 仅使用 `ENG002G15_ENV=eng002g15-isolated`、`ENG002G15_URL`、`ENG002G15_UUID`、`ENG002G15_HISTORY=flyway_sanitation_schema_history` 和隔离迁移账号秘密 `ENG002G15_MIGRATOR_PASSWORD`。保持回环非默认端口、TLS、UTC、显式 baseline 0 和 V0001～V0005 定序。旧目标上限继续为 lab 2、weighing 3、base 4。

### Collection target

Use `collection` for V0006. It requires the isolated marker
`eng002g17-isolated`, `ENG002G17_ENV`, `ENG002G17_URL`, `ENG002G17_UUID`,
`ENG002G17_HISTORY` and `ENG002G17_MIGRATOR_PASSWORD`. Use the existing
loopback, TLS, UUID and exact catalog restrictions. For a fresh test instance,
import the fixed RuoYi base, run `baseline collection`, then validate, migrate,
validate and repeat migrate. For a V0005 upgrade, retain and verify the existing
baseline and migration history. Shared development databases are outside this
target.

### Delivery target

Use `delivery` for V0007. Set the isolated marker `eng002g18-isolated` and
the `ENG002G18_ENV`, `ENG002G18_URL`, `ENG002G18_UUID`,
`ENG002G18_HISTORY` and `ENG002G18_MIGRATOR_PASSWORD` inputs. Use a
private MySQL 8.4 loopback instance with TLS and its verified server UUID.
For the fixed RuoYi baseline use explicit `baseline delivery`, then validate,
migrate, validate and repeat migrate. For a V0006 upgrade retain the existing
history. Shared development databases are outside this target.

## ENG-002G-19 计费隔离迁移

`billing` 目标上限为 V0008，使用 `ENG002G19_*` 与 `eng002g19-isolated`，沿用回环、TLS、UUID、迁移用户及固定历史表保护。空隔离库先导入固定 RuoYi 基础结构，再显式 baseline 0、validate、migrate、validate 及重复 migrate。既有 V0007 隔离库保持原历史，执行 validate、migrate、validate 及重复 migrate。

## ENG-002G-20 定位隔离目标

`tracklab` 使用 `ENG002G20_*`、`eng002g20-isolated` 及现有固定 Flyway 历史表，版本上限为 V0009。使用经过核实的隔离实例执行 validate、migrate、validate 和重复 migrate。空库先导入固定 RuoYi 表和显式 baseline 0。既有目标保持原版本上限。

## ENG-002G-22 异常中心隔离目标

`exceptionlab` 使用 `ENG002G22_*`、`eng002g22-isolated` 及现有固定 Flyway 历史表，版本上限为 V0010（10）。Runner 显式接受 V0010 迁移版本并兼容既有 V0001～V0009 历史格式，拒绝无法识别的版本形式；既有目标仍保持原版本上限。空隔离库先导入固定 RuoYi 结构并显式 baseline 0，再依次执行 validate、migrate、validate 和重复 migrate；已验证 V0009 隔离库保留原迁移历史和数据，仅应用 V0010 并核对新增两表结构。共享开发库和生产库不属于该目标。

## ENG-002G-23 月度账单结算隔离目标

`settlementlab` 使用 `ENG002G23_*`、`eng002g23-isolated` 及现有固定 Flyway 历史表，版本上限为 V0011（11）。Runner 显式接受 V0011 迁移版本，保持 V0001～V0010 定序及既有目标上限，并核对新增三表的列类型、可空性、generated 表达式、索引顺序、组合外键与全部 CHECK。空隔离库先导入固定 RuoYi 结构并显式 baseline 0，再依次执行 validate、migrate、validate 和重复 migrate；V0010 隔离库保留原 10 条历史与非空业务事实，仅应用 V0011。共享开发库和生产库不属于该目标。

## ENG-002G-24 固定线路与周期班次隔离目标

`routelab` 使用 `ENG002G24_*`、`eng002g24-isolated` 及固定 Flyway 历史表，版本上限为 V0012（12）。Runner 显式接受 V0012 迁移版本，保持 V0001～V0011 定序及 lab、weighing、base、review、collection、delivery、billing、tracklab、exceptionlab、settlementlab 原版本上限，并核对六张新表的列、索引、CHECK、组合外键及 `request_id`、`request_sha256`、`point_key` 的 ASCII 二进制排序规则。空隔离库先导入固定 RuoYi 结构并显式 baseline 0，再依次执行 validate、migrate、validate 和重复 migrate；已验证 V0011 隔离库保留原历史和事实，仅应用 V0012。共享开发库和生产库不属于该目标。

## ENG-002G-25 空间档案隔离目标

`spatiallab` 使用 `ENG002G25_*`、`eng002g25-isolated` 及固定 Flyway 历史表，版本上限为 V0013（13）。Runner 显式接受 V0013 迁移版本，保持 V0001～V0012 定序及既有目标版本上限，并核对两张位置版本表的列、索引、CHECK、组合外键及 `source_provider`、`request_id`、`request_sha256` 的 ASCII 二进制排序规则。空隔离库先导入固定 RuoYi 结构并显式 baseline 0，再依次执行 validate、migrate、validate 和重复 migrate；既有 V0012 隔离库保留原 53 张环卫表、0～12 历史和业务事实，仅应用 V0013。共享开发库和生产库不属于该目标。

## ENG-002G-26 电子围栏隔离目标

`geofencelab` 使用 `ENG002G26_*`、`eng002g26-isolated` 及固定 Flyway 历史表，版本上限为 V0014（14）。Runner 显式接受 V0014 迁移版本，保持 V0001～V0013 定序及既有目标版本上限，并核对两张电子围栏表的列、索引、CHECK、组合外键及 `geofence_code`、`polygon_json`、`source_provider`、`request_id`、`request_sha256` 的 ASCII 二进制排序规则。空隔离库先导入固定 RuoYi 结构并显式 baseline 0，再依次执行 validate、migrate、validate 和重复 migrate；既有 V0013 隔离库保留原 55 张环卫表、0～13 历史和业务事实，仅应用 V0014。共享开发库和生产库不属于该目标。
