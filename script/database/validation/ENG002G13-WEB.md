# ENG-002G-13 隔离 Web 验证

使用独立的 MySQL、RabbitMQ、Redis 与 Web 工作目录。服务仅监听回环地址。隔离工作目录存有运行凭据，应保持私有。归档时选择已经检查的证据文件。

## 初始化

从任务工作区运行 `run_eng002g13_web_lab.py`。按脚本的 `--help` 提供新工作目录、Runner 位置与 Server JAR。脚本核查数据库身份及空库，导入固定 RuoYi 基础 SQL，校验对象清单，显式执行 baseline 0，再执行 validate、migrate、validate 和重复 migrate。随后比较 RuoYi 基础结构与数据并初始化隔离账号。首次失败实例用于保留现场。

可用 `--recovery-only` 固定数据库恢复证据，再用 `--configure-recovered` 初始化同一已核验的新实例。日常运行使用隔离 Web Server 账号。OAuth2 的登出逻辑通过列级 UPDATE 写入逻辑删除标志及审计字段。

## 验证

`verify_eng002g13_web.py --work <隔离目录> --output <HTTP记录>` 验证七个固定用户 ID 的登录、功能权限、刷新、退出及退出后的拒绝。用户别名由固定 ID 派生，符合系统登录表单的字母数字校验。凭据从私有运行目录读取。输出保留方法、路径、租户和结果码。

## 真实 Relay 与称重闭环

完整 Server 使用专属 Quartz 调度器。若专用库没有 Quartz 表，按固定摘要导入 `sql/mysql/quartz.sql`；调度器使用与基础 SQL 中演示调度器不同的名称。Web Server 启动后，通过 `run_eng002g13_web_lab.py --work <隔离目录> --register-relay`，使用隔离初始化身份经 Infra API 注册唯一的 `ingestOutboxRelayJob`。初始化身份只用于任务登记，正式验收使用七个隔离用户。

接着运行 `verify_eng002g13_web.py --work <隔离目录> --output <HTTP记录> --originals <固定样本A> <固定样本B>`，检查真实接入、分页、项目及车辆筛选、后端汇总、详情、原件和权限。两份原件以固定 SHA-256 校验。
