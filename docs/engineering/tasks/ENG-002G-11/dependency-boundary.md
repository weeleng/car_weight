# 依赖及产物

直接运行依赖为 common、http-codec、auth-core，JUnit 为测试依赖。JSON 通过既有 TerminalJsonCodec；Jackson 由现有模块传递解析。程序集仅由聚合 POM 新增模块声明，根 POM、BOM 及现有模块零差异。生效 POM 摘录、完整依赖树及 Java17 classfile 检查见证据。模块无服务入口或自动装配。

[依赖树](evidence/dependency-tree.txt) · [生效 POM](evidence/effective-pom.xml) · [构件](evidence/jar-inventory.txt) · [jdeps](evidence/jdeps.txt)
