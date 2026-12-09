# 实施范围

新增独立 sanitation-http-codec，父 Reactor 仅增加模块。以 JDK 基础模块为下游依赖，使用 BOM 管理 Jackson databind，JUnit 为 test。C-02 偏移时间保留瞬时与精度，C-03 基础整克保持精确，C-04 原件与摘要不产生权威提交或释放授权，C-05 不接入事务，C-06 隔离 Mapper；C-01 不影响部署和拓扑。已对照 ADR-008/028、DEC-017、ENG-002G-06 候选字典与 ENG-002G-06A 局部批准。全局 Mapper 的数字及 LocalDateTime 定制保持原样。
