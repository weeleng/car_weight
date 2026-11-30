# ENG-002G-02 VWCP 独立验证

候选配置 `G02-WIRE-1.0-LAB` 以 [G-01 设计](../../../docs/engineering/ENG-002G-vwcp-protocol-and-device-security-design.md)第 5、6、17 节为准。构建使用 OpenJDK 21、Maven 3.9.12 和 Java release 17。C11 参考需要 GCC 或兼容编译器及 OpenSSL 开发库。Python 3 用于独立核算和驱动二进制互验。

```bash
bash script/vwcp/validation/scripts/run.sh /tmp/eng-002g-evidence
```

`run.sh` 接受证据目录后的 Maven 参数。可在独立输出目录执行较慢的容量实测，SQLite JDBC 路径取自本次 Maven 仓库。

```bash
p=script/vwcp/validation
sqlite_jar="$HOME/.m2/repository/org/xerial/sqlite-jdbc/3.49.1.0/sqlite-jdbc-3.49.1.0.jar"
java -Xmx512m -cp "$p/target/classes:$sqlite_jar" lab.vwcp.Budget /tmp/eng-002g-capacity nor
```

`Wire` 和 `Ble` 处理外层帧。会话配置可由握手派生。互验工具固定测试会话的版本 7、nonce 首字节 02，其余为 0。合成密钥通过进程标准输入传入。静态候选向量采用引导零认证，所有认证帧的密钥在运行时生成。Java、C 与 Python 分别计算 CRC，生成向量的 Python 输入使用独立的 struct 和 HMAC 实现。

实验握手 transcript 长 107 B，包含 16 B 板和终端标识、各 32 B 随机量、双方角色、版本范围、能力位与 KeyVersion。握手 HMAC 域为 `VWCP-LAB-HANDSHAKE-1`。HKDF 以 transcript 的 SHA-256 为 salt，经 `VWCP-LAB-LINK-1` 与方向派生。事件封印域为 `VWCP-LAB-EVENT-1`，依次覆盖版本 1 B、身份 48 B、类型 1 B、时间 8 B、时间质量 1 B、实验意图模式 1 B、原件长度 4 B、原件。ACK 采用 G-01 布局及域，实验套件 1 为 Ed25519，状态 1～5 依次为成功、冲突、拒绝、未知、重试。具体编号、权限、签名套件、意图和签名输入补充定义均待人工审批。

`Ledger` 维护文件化候选水位。独立锚文件模拟不可回滚前提。`Nor` 按真实字节执行页编程、提交标记、确认标记、整扇区擦除与故障注入。双份水位文件独立于 NOR 镜像，镜像预留两个元数据扇区。`Handoff` 使用本地 SQLite 事务建立隔离 T1，提交后核对完整意图集合并签发回执。`Terminal` 的缓存及 ACK 转发只运行于 PC 文件系统。详细结果与限制见[验证报告](../../../docs/engineering/ENG-002G-vwcp-validation-report.md)。
