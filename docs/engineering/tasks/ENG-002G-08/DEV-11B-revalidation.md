# DEV-11B — LIMITED_REVALIDATION_PASS

ENG-002G-07 的原 DEV-11B 仍为 NOT_RUN。此结论适用于 ENG-002G-08 独立 Jackson 编解码 L1/L2。Microsoft JDK 17.0.21.1、Maven 3.9.12、Surefire 3.5.3；Jackson BOM 管理 core/databind 2.21.4、annotations 2.21。sanitation-common 46 次回归及本模块 14 次测试全部通过。三套新测试涵盖标量、规范原件与摘要和严格 JSON。

正式 HTTP 与真实 Spring 容器、认证、事务、设备和生产即 L3～L7 继续 NOT_RUN。本次限定复验未覆盖完整 DEC-017。

[运行命令](evidence/cp-final/execution.txt) · [套件统计](evidence/cp-final/suite-counts.txt) · [依赖树](evidence/cp-final/dependency-tree.txt) · [SHA-256](SHA256SUMS)
