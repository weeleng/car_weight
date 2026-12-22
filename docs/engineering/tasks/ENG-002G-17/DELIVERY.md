# ENG-002G-17 交付

业务 Base `752fd469e4fd86f3fb0cbf1844cf19ddb7fe89bf`，Tree `2952c8407a1547effc3393d7ad6e6d6f73480ad1`。目标 master-jdk17，任务分支 engineering/eng-002g-17-collection-task。交付是限期 Web 收运计划、车辆任务、对象结果、称重关联、追加日志及台账。

应用构建及运行验证使用 JDK 21，编译目标 release 17。数据库迁移、权限、并发、故障与业务事实验证均在独立回环隔离环境执行。未涉及生产数据库、共享开发库迁移、生产负载或真实车载接入规模。
