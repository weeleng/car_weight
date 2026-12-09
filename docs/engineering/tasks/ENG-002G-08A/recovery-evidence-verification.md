# 已归档证据复核

此前 Codex 只读补查会话报告提供固定 Git 对象、仓库搜索与原归档结果。该轮完整命令输出未作为仓库原件引用；本次保留可独立核验的新输出。

本次从以 e1c696327e2f2bd98b98a2c55e5714bd90bc42e3 为父基线的工作区读取未改动的原证据。对原任务目录执行 `sha256sum -c SHA256SUMS`，退出0，38/38 匹配，无不匹配或缺失。使用 Python3 xml.etree.ElementTree 解析 CP-FINAL 的六份 XML，退出0，common 46、codec 14，总计60，失败、错误、跳过均0。Maven/JUnit 重跑为 NOT_RUN。

JSON-AC-01～15 的原记录为 PASS；JSON-AC-16 原矩阵保留 NOT_RUN 快照，后续远端提交及 PR #34 交付事实已核查。08 的 DEV-11B 为 LIMITED_REVALIDATION_PASS，限 L1/L2；07 的原 DEV-11B 保持 NOT_RUN。L3～L7 仍为 NOT_RUN。

[本次哈希输出](evidence/archive-sha256-check.txt) · [本次 XML 核查](evidence/junit-xml-check.txt) · [原固定证据](https://github.com/weeleng/car_weight/tree/e1c696327e2f2bd98b98a2c55e5714bd90bc42e3/docs/engineering/tasks/ENG-002G-08)
