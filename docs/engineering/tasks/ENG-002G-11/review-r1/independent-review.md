# R1-CP-02 主控独立审核

COMPLETED / INDEPENDENTLY_REVIEWED_WITH_LIMITATIONS。来源为本轮限定归档执行指令所提供的主控结论。

Codex 在固定 CP-01 执行 Maven。负责人实际下载并提交 PowerShell 校验结果。ChatGPT 先从 GitHub 下载正式包并独立计算摘要，再对负责人上传的原始包复算。ChatGPT 核对 121 条内部摘要、120 条 manifest 记录及 67 份 Surefire XML。T01 105、T02-retry 105、T03 83，共 293 次，失败、错误、跳过各 0。完整 Effective POM 已解析。JAR 15,728 字节，13 个 class 均为 major 61。B01 Reactor 47 个模块成功，跳测。主控审核了 165 条固定输入和归档前后记录，未直接观察历史工作区或重跑 Maven。R1-CP-02 时 30 条路径符合白名单。

MANIFEST_CROSS_CHECK_PASS：两独立环境按 path、bytes、sha256、batch、tested_commit 顺序，按记录顺序、无表头、TAB 分隔、LF 结尾规范化 120 条记录，得到 cbe6c9bfa09c14c48f5bb3884cbc74abe28a4f6ad1b18bd1e880c403da9fc8a2。

SCENARIO_XML_LINKAGE_PASS：58 行行为场景对应 11 个测试类和 20 个方法，双 JDK 的 116 条引用均定位到实际 testcase，匹配异常及相关 failure/error/skipped 均为 0。按 scenario_id、test_class、test_method、raw_xml_path、场景顺序、无表头、TAB 分隔及 LF 结尾，得到 864b6050478791fb7d3eac0fc32e6dfeccfccaa9f16841a0865052e65ce339ff。共享方法和循环由方法级 XML 支持。另有 B06 静态和 J08 构件证据。本轮 Codex 从私有固定点重新下载并复核上述两项规范化摘要及内部清单。

T02 首次退出 1、BUILD FAILURE、零 JUnit，完整日志保留。完整 JDK 重试成功。首次失败根因尚无完整独立判定。历史 117 次和 283 次统计继续 REPORTED，历史 NOT_RUN 保留。OBS-11-06～17 原文未恢复，RR 按方案 C 为新增复核关联。F08 时间边界动态、精确作用域复核静态。J02/J05 未直接测量内部调用次数，J06/J07 仅类型和 API 边界，Android/PDA 仅合成夹具。L3、完整 L4、L5～L7 与真实设备验证仍有缺口。
