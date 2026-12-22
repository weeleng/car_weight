# ENG-002G-17 检查点

## CP-00

固定业务目标、批准归档、Git 树、批准文件 Blob 及 SHA-256 已复算。远端未发现同名任务分支或 PR。独立检出初始工作区干净。逐条核对 57 条路径属性及四个已有 Blob，V0001～V0005 五个历史 Blob 一致。核查现有菜单父节点，固定基线中的既有环卫脚本未占用候选菜单 ID。

固定 MySQL 8.4 镜像已通过本地 Docker Unix socket 核查，架构 linux/amd64。新测试实例身份、空库、实际迁移及运行验证留待 CP-01。共享开发库未执行候选迁移。

## CP-01 开发中检查点

MySQL 8.4.13 独立空库实际执行 baseline 0、validate、首次 migrate（6 条）、validate 和重复 migrate（0 条），均退出 0。基础 48 表快照一致。第二隔离卷先完成 review V0005，随后保留该卷与 UUID 切换 collection 目标，实际首次应用 1 条，重复 0 条且两次 validate 均退出 0。旧目录、数据快照和六条原迁移历史记录一致。

当前业务源码用于后端与前端联调。Java 21 工具链以 release 17 打包完整 Server 成功，命令跳过测试。首次编译因接口方法名称错误失败，已修正；正式真实联调、测试和前端构建单列。原始运行证据暂存于本机持久目录 `/home/jimmy/workspace/eng002g17-validation`。该检查点尚未完成 CP-01 或 CP-02 验收。
