# CP-00

固定基线、授权和隔离环境全部复核。后续顺序为 CP-01 统一模型及隔离接入，CP-02 迁移和业务事务，CP-03 Relay 及 RabbitMQ，CP-04 管理查询和交付。

## CP-01

模型与入口定向测试通过。按附件 G，依赖实际数据库及 Server 装配的认证、原件持久化和路由拒绝验收随 CP-02 集成复验。未把待执行项记为通过。

## CP-02

真实 MySQL 8.4.13 空库迁移 V0001～V0003、validate、重复 migrate 全部成功。保留历史迁移字节和 G12 独立目标。两个样本实际通过 G12 终端认证及可靠原件持久化。真实 Spring 及 MyBatis 集成完成 BUSINESS 并发防重、约束失败整体回滚、故障拒绝记录和权限基础核查。

## CP-03

完成独立领取事务、网络发布、确认和不可路由结果、领取恢复与 token 条件更新。真实 RabbitMQ 启动、持久消息、quorum 队列及至少一次死信策略核对通过。真实重投经过 BUSINESS Inbox 后保持两条称重记录。

## CP-04

固定受测提交 `49ff337cf37fd50aaa19a5bd51630df3b5d5ecec`，Tree `9613787be4c0ff4804da7ce1d1c1665e9ce296a0`。在此提交实际执行 MySQL、RabbitMQ、JDK17 及 G12 回归。后续交付提交为该受测提交的直接子提交，变更限定任务记录及两份工程状态入口。证据提交 `bf9ffd30a5bd4d4cbf557f9569c3a494a64f8765`。当前审核入口为指定任务分支的 [Draft PR 查询](https://github.com/weeleng/car_weight/pulls?q=is%3Apr+head%3Aengineering%2Feng-002g-13-weighing)。

## CP-05A 前端导入

本检查点的提交从固定后端合并 Base `f2f9d12a3cf72e294198136a87d1e42aa6bcaf96` 起步。方案 E 条件恢复在临时隔离环境单独通过，正式工作树随后独立完成 pnpm install --frozen-lockfile、通过回环服务生成声明、pnpm ts:check 和 pnpm build:local。全部命令退出 0，生产产物完成凭据扫描。仅读取固定私有证据基线。

## CP-05B 隔离环境与真实认证

从 CP-05A 提交 `fcaeeef45e1f9c9336249af335d0d292fca1c1df` 恢复。DB-RC-01～12 实测通过。保留原失败现场，使用新隔离库、RabbitMQ、Redis 和完整 JDK17 Server。真实 RuoYi HTTP 登录、刷新与退出覆盖七个固定隔离账号。Chromium 通过正式 Vue 登录表单登录 13401，加载真实权限信息并显示环卫管理动态菜单。称重页面路由及权限指令的业务覆盖随 CP-05C～D 执行。

## CP-05C 至 CP-05D

CP-05C 提交为 `a4e4b40350b8ad506d49ad09c35a3b3564455545`。只新增四个批准的称重 Web 文件。完整类型检查及独立 Vite 构建均退出 0。

CP-05D 使用真实隔离 RuoYi、MySQL、Relay、RabbitMQ 和浏览器。最先提交的两份原件进入 INGEST，Outbox 保留在 PENDING。隔离配置随后使用固定 Quartz SQL 和独立 scheduler，通过现有 Infra API 登记唯一 Relay Job。两条 Outbox 均发布成功，两条称重主记录上报净重为 60 kg 和 0 kg。两份原件浏览器下载字节和固定 SHA-256 一致。扩大证据目录之前停在 CP-05E 归档控制点。

固定复跑发现 Element Plus Statistic 的 value 声明不接受字符串计数，类型检查退出 2。保留原诊断，称重页使用文本展示计数，以保留后端返回的大整数。更正仅涉及已批准称重页面，之后以修正提交复跑类型检查、构建及浏览器。数据库恢复阶段的身份快照通过初始摘要复算。Web 启动后版本的身份文件另外包含 Redis、Server 三个字段，分别存放。


## CP-05E 归档与交付检查

固定业务受测提交 `ffcbd6d865d1b54751992b483f0aaae6f49dc727`，Tree `70a4c5101f59becca3e5b25010e8e5988a9069e0`。实际业务父链始于固定 Base `f2f9d12a3cf72e294198136a87d1e42aa6bcaf96`，经 CP-05A `fcaeeef45e1f9c9336249af335d0d292fca1c1df`、CP-05B `444b85f223a22df545379e482d0f2368ae2e77d0`、CP-05C `a4e4b40350b8ad506d49ad09c35a3b3564455545`、CP-05D `6ca768306af6ef7fe149f5efa5cc10c3b8f4ea8f` 及固定受测修正。私有证据提交 `28999cebab3d6224f6ba41ec61981c14eaf7604d` 已在远端核查。FE-AC-24 依据后续 Draft PR 实际读回结果记录。


CP-05E 实际完成。已回读 [Draft PR #45](https://github.com/weeleng/car_weight/pull/45) 为 Draft、open、未合并。最后追加的交付记录均为已批准工程文档。
