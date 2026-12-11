# R1-CP-02 正式执行

受测 Commit `0403ba87015c2204640285bdedab2f515dc19931`，Tree `f5def599be9102c553a5e5fe04eb0f14f7499e5e`。各批次均独立 detached 检出，前后 165 条模式、Blob、工作区 SHA-256 一致。原始文件见私有包，命令、settings 文件摘要及缓存路径见各批次环境记录。测试状态为 Codex 执行结果，待主控独立复核。

| 批次 | JDK | Maven 退出码 | XML | 测试 | 失败 / 错误 / 跳过 |
|---|---|---:|---:|---:|---|
| T01 | Microsoft 17.0.21.1 | 0 | 26 | 105 | 0 / 0 / 0 |
| T02 首次 | Debian 21.0.13，仅运行环境 | 1 | 0 | 0 | 编译阶段提前退出 |
| T02 重试 | Debian 21.0.13，完整 JDK | 0 | 26 | 105 | 0 / 0 / 0 |
| T03 | Microsoft 17.0.21.1 | 0 | 15 | 83 | 0 / 0 / 0 |
| B01 | Debian 21.0.13，完整 JDK | 0 | 0 | 0 | 跳测打包 |

共 67 份 XML、293 次执行。其中每轮接入模块 22 次、依赖模块 83 次，T03 再执行三个既有模块 83 次。存在跨批次重复。历史 117 次限定运行和 283 次累计运行继续独立归档为 REPORTED。T02 首次完整保留，系统 Java 21 路径缺少 javac，Maven 编译报 release version 17 not supported。换用已有完整 JDK，在独立干净工作区重试。全过程无源码或 POM 修改。

场景矩阵为 58 条 JUnit 关联判定、1 条 STATIC_PASS、1 条 ARTIFACT_PASS。共享方法在 XML 中仅有一个 testcase，表内的子场景编号用于源码追踪。F08 的时间边界由 JUnit 证明，最终作用域匹配由源码证明。J02 与 J05 保留未直接测量内部编解码和比较调用次数的限制。

[原始证据包](https://github.com/weeleng/car_weight_evidence/blob/18c74d9934e32e58d80b35dc82283473eb4ced90/eng-002g-11-r1-evidence.tar.gz) · [摘要](https://github.com/weeleng/car_weight_evidence/blob/18c74d9934e32e58d80b35dc82283473eb4ced90/eng-002g-11-r1-evidence.tar.gz.sha256)
