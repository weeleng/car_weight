# ENG-002G-02 VWCP 协议及设备可靠性独立验证

## 1. 基线与范围

| 项目 | 证据 |
| --- | --- |
| 实际起始 SHA | `35bd2a0cda5409a4350381ac2327414eb8f98dc9`，本地检出、`origin/master-jdk17` 与任务给定值一致 |
| G-01 设计 SHA | `271a3169ce9ca9d28c14dd7cc724beeeed144a5b`，位于 PR #22 合并提交的第二父链 |
| 前置交付 | PR #20 Gateway 双暂存整改、PR #21 关键事件交接验证、PR #22 G-01 候选设计 |
| GitHub CI | Run 46384818114 页面显示 Success，关联上述合并 SHA。`.github/workflows/maven.yml` 使用 `-Dmaven.test.skip=true` |
| 任务分支 | `engineering/eng-002g-validation`，交付 SHA 以 `git ls-remote origin refs/heads/engineering/eng-002g-validation` 及比较页面为准 |
| 授权 | 新增隔离验证工程与本报告。正式 Gateway、IoT Core、Server、数据库迁移、主 Reactor、G-01 设计和实板固件均保持原版本 |

核查使用 `git status --short --branch`、`git ls-remote origin refs/heads/master-jdk17`、`git fetch origin master-jdk17`、`git switch -c engineering/eng-002g-validation refs/remotes/origin/master-jdk17`、`git rev-parse HEAD`。既有未跟踪文件 `docs/engineering/repository-baseline.md` 留在工作区。验收依据是 C-02～C-05。ADR-012、013、027、031、033、037 从 ADR 索引查阅，状态依各自正文。DEC-001～004 以及适用生产门槛继续开放。实验配置统一标记待批。[AGENTS](../../AGENTS.md) · [架构目录](../architecture/README.md) · [ADR 索引](../architecture/adr/README.md) · [C-02](../architecture/standards/time-conventions.md) · [C-03](../architecture/standards/weight-conventions.md) · [C-04](../architecture/standards/iot-ack-and-durability.md) · [C-05](../architecture/standards/transaction-boundaries.md) · [实施入口](../architecture/reviews/implementation-entry-gates.md) · [开放决策](../architecture/reviews/open-decision-register.md) · [审批包](../architecture/reviews/decision-approval-packets.md) · [生产门槛](../architecture/reviews/production-gate-approval-matrix.md) · [实施差距](../architecture/reviews/implementation-gap-register.md) · [F 交接设计](ENG-002F-key-event-handoff-design.md) · [F 验证](ENG-002F-key-event-handoff-validation-report.md) · [G-01](ENG-002G-vwcp-protocol-and-device-security-design.md) · [CI 运行](https://github.com/weeleng/car_weight/actions/runs/46384818114)

## 2. 文件、环境与证据

新增范围为 `script/vwcp/validation/` 与本报告。目录内包括独立 `pom.xml`、`.gitignore`、`README.md`、`reference-c/vwcp.c`、`scripts/run.sh`、`scripts/vectors.py`、`vectors/README.md`、`vectors/bootstrap-v1.json`。主类为 `Wire`、`Ble`、`Handshake`、`Crypto`、`Grants`、`Ledger`、`Handoff`、`Terminal`、`Nor`、`Measurement`、`Budget`、`Reference`。JUnit 类为 `WireTest`、`IdentityAuthTest`、`SignatureEncodingTest`、`HandoffTest`、`NorMeasurementTest`、`ScenariosTest`。[验证工程](../../script/vwcp/validation/README.md) · [候选向量](../../script/vwcp/validation/vectors/README.md)

Debian 13 x86-64 容器，AMD EPYC 9V74，容器可见 5 CPU。Temurin OpenJDK 21.0.13.1、Maven 3.9.12、release 17、GCC 14.2.0、OpenSSL 3.5.7、Python 3.12.14、JUnit 5.12.2、SQLite JDBC 3.49.1.0。密码运算使用 JCA、OpenSSL 与 Python 标准库，密钥每次运行生成。T1 运行在独立 SQLite 文件中的真实本地事务，既有服务回归使用隔离的 MySQL、Redis、RabbitMQ。

证据根目录 `/workspace/eng002g02/`。交付复验在 `delivery/`，JUnit XML 在 `delivery/junit-xml/TEST-*.xml`。命令输出与退出码分别为 `*.log` 和 `*.exit`，A～O 逐场景对账在 `delivery/junit.log` 和 `TEST-lab.vwcp.ScenariosTest.xml`。首次与复验失败分别见 `lab-first.log`、`lab-second.log` 及同名编号的 `*-surefire/`。容量实测见 `nor-budget.log`。本地证据包含隔离运行材料，Git 交付只包含源码、公开合成向量和报告。

## 3. G-02-A/B 候选线协议、流式解析和 BLE

| Offset | 线格式 | Offset | 线格式 |
| --- | --- | --- | --- |
| 0 / 2 / 3 | AA55 / Major / Minor | 4 / 5 / 6 | Type / Flags / TotalLength u16 |
| 8 / 12 | TransportSeq u32 / BoardID 16 B | 28 / 36 | Epoch u64 / EventSeq u64 |
| 44 / 52 | UTC i64 ms（-1 未知）/ PayloadLength u16 | 54 / 56 | KeyVersion u16 / nonce 16 B |
| 72 | Payload 0～3990 B | 72+N / 74+N | CRC u16 / HMAC-SHA256 32 B |

整数小端，UID 等不透明字节保持线序。固定头 72 B，固定尾 34 B，总长 106～4096 B。CRC-16/MODBUS 覆盖偏移 0 到载荷末尾。认证输入是 ASCII `VWCP-FRAME-V1`、方向 1 或 2、偏移 0 到 CRC 末尾。实验协商仅支持 v1.0，保留 Flags、未分配类型及不合版本拒绝。引导零认证只进入控制处理。Java u64 采用 long 原始位型及显式无符号比较，测试通过 1、2^63−1、2^63、2^64−2，事件序号 0 与 2^64−1 拒绝。

Python 独立 struct、反射 CRC 和标准 HMAC 分别对 Java、C 建立期望。五档总长与四档序号组成 20 个认证互通组，另有 1 个引导组及 19 组拒绝。两端互解字段、对照完整字节一致。C 在 ASan/UBSan 下执行向量，退出 0。标准 CRC MODBUS 0x4B37 和 CCITT-FALSE 0x29B1 通过；V01 为 110 B、0x5FF7、线序 F7 5F，V02 损 CRC、V03 双边界拒绝。C 是 PC 测试程序。

Java 流式测试覆盖逐字节、255 个切分点、粘包、噪声、半个前导、坏长、错误 CRC 后搜索、失败 HMAC、未知版本、内嵌前导及固定种子 10 万字节。有效帧前处理长度和 CRC，最大实际缓冲 4096 B。虚拟时钟验证 100 ms 空闲、1 s 整帧。生产链路的节流、缓冲策略及攻击压力待测。

BLE 片头 12 B，包含 u32 ID、u16 index/count/total/offset。按连接、会话、ID 隔离，每会话限 2 组、全局 4 组。测试实测合成缓冲峰值 16384 B，加 BitSet 等元数据。重复同内容幂等，异内容、重叠、非法 offset/index/count、认证失败拒绝。缺片到 3 s 过期，断线释放，重组后重新验帧。实验按固定片长和位置重组，任意合法短中间片语义待配套协商。

| 总帧 B | MTU 23 | 64 | 128 | 185 | 247 | 517 | 115200 8N1 理论 ms |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 256 | 32 | 6 | 3 | 2 | 2 | 1 | 22.222 |
| 512 | 64 | 11 | 5 | 4 | 3 | 2 | 44.444 |
| 1024 | 128 | 21 | 10 | 7 | 5 | 3 | 88.889 |
| 4096 | 512 | 84 | 37 | 25 | 18 | 9 | 355.556 |

片载荷为 ATT MTU − 15。MTU 23 的 512 片在 3 s 内完成仍需硬件量测，备选为协商较小帧或拒绝该组合。

## 4. G-02-C/D 身份、水位和密码学

原始身份为发行域 16 B、BoardID 16 B、Epoch u64、Seq u64，独立于 TransportSeq、租户和车辆当前绑定、设备 RTC 或转发终端。实验 Event ID 用这 48 B 的十六进制显示。Message ID、业务幂等键及 Attempt ID 需分别由 I/E 明确用途，实验用原始身份作 T1 唯一键及原始身份加意图区分 Outbox。正式 ID 格式与 Outbox 契约留待审批。

两份 18 B 水位副本用 CRC 检查及原子文件替换，独立锚先更新。每事件持久化与 64、256、1024、4096 预留区间均在真实子进程 halt 后重启，未用尾部跳过。4096 次分配理论预留次数为 4096、64、16、4、1，双副本逻辑写入分别为 147456、2304、576、144、36 B，另有独立锚每次 18 B 和文件系统开销。并发分配、高位边界和禁止回绕有断言。单副本损坏可从匹配锚的副本恢复。失去可信水位时停止发行。

完整旧存储回滚反例已保留。仅靠 CRC 和双副本的模型接受旧水位并复用身份。独立锚领先时，回滚或水位无法验证会隔离，扫描仍保留镜像中可恢复的未确认记录。回滚覆盖掉的较新原件无法从旧副本再生。固件回退、Flash 擦除、出厂重置后的可信代际授权、防回滚硬件及运维恢复待实板证明。独立锚同样是候选模拟文件。

握手以双方随机量、角色、版本及能力位固定 transcript，按方向 HKDF 派生不同 HMAC 密钥。旧挑战、错误角色、降级、能力改动、错误方向/密钥/版本均拒绝。HMAC-SHA256 的 lab 密钥和 tag 均为 32 B。P-256 使用 JCA SHA-256，固定格式为 32 B r + 32 B s，测试验证与 DER 双向转换、正整数范围及非最短/尾部等拒绝。Ed25519 公钥原值为 32 B，JCA 公钥对象序列化含 X.509 包装，签名 64 B。事件、终端会话和权威 ACK 分离签名域及密钥。改会话无需改变原始事件或板封印。授予、轮换、撤销、未知发行方、跨租户与受限历史承诺有单独模型测试，授权登记及持久生产策略待设计。

## 5. G-02-E ACK、T1 和释放

实验服务用 SQLite 本地事务提交原始事件与一或两条 Outbox，意图集合由签名原件中的候选模式确定。第二连接在事务内查询无法取到证明。提交后以一次一致查询复核原始字节、封印、完整意图及摘要，才允许签发成功。缺失一条意图的人工损坏夹具仍保留原始记录，但无法签发成功。回滚、提交响应丢失、ACK 丢失、同身份异载荷与重新查证有测试。合成 SQLite 的结果只支持本地事务证据。

G-01 偏移 0～127 的固定数据以 `VWCP-L2-ACK-V1` 域签发。前 128 B 依次承载版本/状态/套件、发行方、KeyVersion、发行域、BoardID、Epoch、Seq、原始摘要、证明引用、UTC 与签名长度。实验 Ed25519 为 192 B 总载荷。板查验发行信任、版本、套件、签名、事件身份、摘要及证明引用。非成功状态、错误字段、运输确认、终端落盘、Gateway 接收/SQLite 或 Broker Confirm 都无法释放。验签后中止不产生收讫。耐久登记和物理回收分开，乱序/重复 ACK 不错误释放其他原件。NOR 夹具以持久标记表示收讫，另一文件夹具保留完整签名收讫。

**权限反例。** 离线板无法独立核实由受信任发行器签署的任意非零证明引用。测试保留了持有发行私钥直接伪造非零引用仍通过离线验真的反例。建议 I 的签发密钥只暴露受约束的提交后签发入口，配合不可抵赖审计及复核；是否需可验证外部证明、撤销时效以及历史回执再验均待 DEC-003 审批。

## 6. G-02-F/H 双终端、称重及 RFID

Android 路径使用逻辑字节流，PDA 路径使用 BLE 分片。两者各自有文件持久缓存和 ACK 转发，不持有板或权威私钥。覆盖主上传切换、配置独占、授权重复上传、旧端迟到转发、PDA 断连、重启恢复、缓存丢失、撤销及历史读约束。两端字节与封印完全一致，缓存丢失后仍可从板恢复。真实 Android/PDA 进程、传输层鉴权、并发积压吞吐及历史授权部署待验证。

称重夹具保留有符号 INT32 克，宽整数计算净重并区分零、负值、缺失、无效、量程及溢出，千克精确十进制换算。覆盖 120L/240L 单桶、双 240L、600L/660L 模式，父身份加确定槽位生成子项键，父与子键不重合。合成作业保留 ADC 引用、标定版本、时间质量和四通道，真实通道接线及机械精度需实板和 H 的向量。RFID 保留原始八字节及前导零，窗口、来源、清缓存状态、重复、多 UID、旧窗口、超时、左右冲突及未归属保留观察并转审核。显示字节序及最终归属规则待批。

## 7. G-02-G NOR 日志、容量与满载

16 MiB 文件镜像，4096 B 扇区、256 B 页、擦除 FF、编程只许 1→0。每扇区 16 B 段头。单条为头 32、原件、摘要 32、封印 64、CRC32 4、提交标记 4、含确认标记的预留 16 B，补齐到 8 B。不跨扇区，允许跨页。空镜像预留两扇区，双副本实验水位保存在独立文件。顺序同步写入头、原件、摘要、封印、CRC、提交标记，然后可在独立时序确认。未提交记录、坏记录及未知版本隔离所在区。全段原件确认才擦除，混合段保留，发生坏扇区或擦除中止不自动覆写。测试保留先前耐久完整前缀，也验证在新记录复用旧地址后旧 ACK 无法写入新原件。

| 原件 B | G-01 理论 | 模拟满载 | 天@200 | 天@900 | 逻辑 B | 程序写入 B | 放大 |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 128 | 47908 | 45850 | 229.250 | 50.944 | 5868800 | 12156800 | 2.0714 |
| 256 | 32878 | 32750 | 163.750 | 36.389 | 8384000 | 12890400 | 1.5375 |
| 512 | 20202 | 19650 | 98.250 | 21.833 | 10060800 | 12785600 | 1.2708 |
| 1024 | 11406 | 9825 | 49.125 | 10.917 | 10060800 | 11449400 | 1.1380 |
| 2048 | 6097 | 3275 | 16.375 | 3.639 | 6707200 | 7205000 | 1.0742 |

五档实际各占用 3275 个数据扇区、13414400 B。2048 B 模式因禁止跨扇区而降幅最大。单轮填满未擦除，恢复扫描 14.9～32.1 ms，写入 5.22～98.64 s，均为宿主文件模型实测。另做 16 次单事件确认后回收，两个数据扇区各擦除 8 次，合计 16 次，擦除字节/原件字节 1.3368，合计回收耗时 4.2 ms。未模拟移段临时拷贝、持久化索引或长期均衡，不能从短周期外推寿命。

压力夹具使用 80/60% 高低水位，仅对显式普通遥测降级，UNKNOWN 按关键处理。满载显式拒绝，保护区不给普通遥测；未确认、坏载荷、永久拒绝没有触发关键原件自动删除。确认后才可逐步回收并继续写。满载发生在物理作业之后时，需告警、记录未成件的作业并按审批流程人工补录，台账对账和是否允许继续作业由业务安全审批。

生产设计缺口包括媒体内双元数据、不可回滚可信锚、签名 ACK 或可审计收讫日志、损坏区内后续记录恢复、长期磨损均衡、保留期和变更格式迁移。当前确认标记依赖模拟写入模型，真实篡改、非前缀位故障与物理 brownout 仍须针对性设计验收。禁止将主机 `halt` 或 fsync 等同于实板掉电验证。

## 8. G-02-I 场景对账与统计

| 场景 | JUnit 实际断言与结果 |
| --- | --- |
| A / B 正常单桶和双桶 | 分别 1 原始和 1/2 条意图，收讫 1，回收 1 |
| C / H 板写入后退出、验签后收讫前退出 | 两个实际子进程各退出 97。原始日志恢复或收讫保持待提交，重试后对账 |
| D / E 主端离线切换、重复上传 | 两端保真副本，主上传改为 PDA 或允许授权历史副本重复上传，T1 原始仍为 1 |
| F / G ACK 丢失、T1 回滚 | 两次发行或两次上传尝试，最终权威原件与收讫各 1 |
| I 满载后恢复 | 3 个身份、2 个原件耐久、1 个明确拒绝，收讫和回收各 1，仍有 1 个未确认原件 |
| J / L 冲突、旧镜像 | 各保留 1 个未确认原件并隔离，拒绝错误清理 |
| K / M / N / O 轮换、非法帧、缓存丢失、禁止降级 | 验证新签发版本、坏帧过滤、板原件恢复或未知版本拦截，再对账合法原件 |

每组输出初始、发行、板提交、未确认、终端缓存、上传、原始、Outbox、ACK、收讫、回收、隔离与摘要。初始事件数为 0，每组独立启动。明细见 `delivery/junit.log`。故障测试还保留任意旧镜像无法补全较新原件及受信任发行器失陷反例。

| 自动化套件 | 运行 | 通过 | 失败 | 错误 | 跳过 |
| --- | ---: | ---: | ---: | ---: | ---: |
| WireTest | 32 | 32 | 0 | 0 | 0 |
| IdentityAuthTest | 12 | 12 | 0 | 0 | 0 |
| SignatureEncodingTest | 2 | 2 | 0 | 0 | 0 |
| HandoffTest | 28 | 28 | 0 | 0 | 0 |
| NorMeasurementTest | 19 | 19 | 0 | 0 | 0 |
| ScenariosTest | 15 | 15 | 0 | 0 | 0 |
| 合计 | 108 | 108 | 0 | 0 | 0 |

首次执行 70 项，1 失败。虚拟时钟只推进到 990 ms，却期待 1000 ms 已过期。补充临界前断言并在 1000 ms 调用 tick。第二次执行 86 项，1 错误。Ed25519 provider 对部分畸形签名抛 `SignatureException: Invalid point`。限制捕获在 JCA 的 verify 调用，将格式错误判定为拒绝，提供方初始化以及其他异常仍显式报告。第三次 101 项全过。之后加入租户历史、签名格式、背压及全镜像反例达 106 项，最后加入签发失败及合成作业证据测试，交付复验 108 项全过。

## 9. 性能与资源预算

性能样本来自交付前一次全套执行的 `final/java-budget.log`、`final/c-budget.log`。4096 B 帧 Java 编码 98.641 μs、解码 46.393 μs，中位折算约 39.6/84.2 MiB/s。编码路径含自校验。C CPU 时间三组中位为 20.636/20.559 μs，约 189/190 MiB/s。Java 4062 B CRC 29.409 μs、HMAC 2.822 μs。约 4 KiB 输入 P-256 签名/验签 222.690/653.577 μs，Ed25519 645.530/620.685 μs。Java 预热后以 3×5000 操作计编解码及 CRC/HMAC，签名类 3×400；C 一轮热身后三轮各 10000 操作。Java 与 C 计时口径不同，PC 测量独立于串口、BLE 和 STM32。

STM32G0B1RET6 候选静态 RAM 预算为估算占位。UART 8 KiB、BLE 16 KiB、发送 4 KiB、原件构造 4 KiB、NOR 页 256 B、认证上下文 2 KiB、签名工作区 8 KiB、任务栈 16 KiB、称重采样/滤波 12 KiB、RFID 2 KiB、GNSS 4 KiB、其他任务 8 KiB，合计 84 KiB + 256 B，另需 DMA 对齐、RTOS/驱动、重组位图和余量。正式 Flash/RAM、编译器 map、栈峰值及安全芯片卸载以板型和工具链核实。无实际交叉编译或板级占用结论。

## 10. 既有工程回归

| 项目 | 本轮结果 | 证据（相对证据根目录） |
| --- | --- | --- |
| 工具链与默认 Reactor | 44 项构建成功，退出 0，跳过测试 | `default-tools.log`、`default-build.log` |
| 隔离 IoT Reactor | 选定 23 项构建成功，退出 0，跳过测试，Gateway 独立 exec JAR | `iot-tools.log`、`iot-build.log` |
| IoT Core/Gateway JUnit | 2 + 105 = 107 全通过，退出 0；另复跑原 30 项定向子集，不重复累计 | `gateway107.log`、`gateway-tests.log` |
| F-02B-1/1R 真实 Gateway | 10 项专项全通过，退出 0，包含 Redis 历史、Rabbit Confirm/returned/NACK、断线重启、丢确认及删除前中止 | `real/remediation/matrix.json`、`runner-result.json` |
| E 可靠消息 | 46 JUnit 全通过，退出 0 | `messaging/各组/TEST-*.xml` |
| F-02A | 29 JUnit 全通过，退出 0；运行入口使用历史对照 JAR | `02a.log`、`02a/各组/TEST-*.xml` |
| F-02B-2B | 27 JUnit 全通过，退出 0 | `handoff.log`、`handoff/各组/TEST-*.xml` |
| B 边界 | 23 独立夹具全通过，17 项实际有效 POM/树复审及静态边界审计成功 | `boundary-tests.log`、`boundaries.log`、`evidence/` |
| C 三库 | 45 项脚本检查、9 项独立 JUnit 通过，退出 0 | `c.log`、`database/spring-jdbc-mybatis-junit.log` |
| D 授权 | 40 JUnit 全通过，退出 0 | `d.log` |
| Server/Gateway 最小启动 | 隔离 MySQL 8.4.13/Redis，两个 Server 对照及 Gateway 取得就绪，脚本退出 0。Bean HTTP 路径返回应用 404，本轮无运行期 Bean 清单对照。容器结束后记录进程 143 | `smoke.log`、`*-ready.exit`、`*-beans.http` |

## 11. DEC-001～004 审批建议与候选修订

| 决策 | 实测及推荐 | 备选、失败反例与待批门槛 |
| --- | --- | --- |
| DEC-001 | 建议保留 AA55、小端、MODBUS、固定上限和有限重组候选，提交协议组人工评审 | CCITT-FALSE 可比较。MTU 23 最坏 512 片、未知版本需拒绝。待真实 MTU/串口、版本能力与错误节流及四端互通；正式编码、最大值与类型仍禁止定版 |
| DEC-002 | 建议 64 位持久预留、分域凭据、方向 HKDF 和独立事件封印；供安全与固件评审 | 每事件持久化、P-256/Ed25519 及硬件能力比较。普通旧镜像可复用身份；独立锚必须可信。待制造注入、硬件防回滚和历史复验，身份及密钥方案不能投产 |
| DEC-003 | 建议保留逐事件权威签名和持久收讫，供 I/安全评审 | 谨慎评估批量/选择确认。签名者失陷可伪造引用，需明确证明、信任与审计。真实 T1、签发隔离、回传和断电验证后方能审批正式回执与回收 |
| DEC-004 | 建议继续验证外 SPI NOR 分段，按实际容量而非理论整除选型 | 内部 Flash、FRAM 元数据或跨扇区设计为备选。扇区浪费、坏区隔离、收讫防损及满载处置需实板。无法审批生产容量、寿命或自动恢复 |

17 项独立审批追踪。所有条目仍待人工决定，涉及物理能力的条目均需实板复核。

| 项目 | 证据与剩余审批输入 |
| --- | --- |
| 1 帧结构 | WireTest、跨语言向量；正式跨端 ABI |
| 2 CRC16 | 双标准向量、G-01 正/反例；确定 MODBUS 或备选 |
| 3 字节序 | 三语言与 u64；审批 RFID 显示映射 |
| 4 最大帧长 | 4096 PC、BLE 片数；实测 MTU/RAM/延迟 |
| 5 消息类型 | v1.0 保留/未知拒绝；类型权限与兼容矩阵 |
| 6 设备身份 | 制造域/BoardID 测试；可信制造及换板登记 |
| 7 Epoch/Seq | 进程中止、预留、旧镜像；真实防回滚 |
| 8 密钥方案 | HMAC/P-256/Ed25519；选型、注入、撤销和工作区 |
| 9 历史补传权限 | 已授权历史承诺与跨租户夹具；耐久历史策略 |
| 10 ACK 认证 | 192 B 候选、错签及轮换；签发权限与引用验证 |
| 11 ACK 释放条件 | T1、验签、收讫、回收各阶段；真机掉电和回执审计 |
| 12 离线存储介质 | 文件 NOR 模型；实际介质、供货与物理时序 |
| 13 容量 | 五档填满；真实业务长度和两终端容量 |
| 14 满载策略 | 阈值与保留夹具；操作员处置和人工补录审批 |
| 15 双终端切换 | 文件缓存、主上传、BLE；真实应用和授权撤销 |
| 16 RFID 冲突 | 原始 UID/窗口保全；真实读卡器缓存及时序 |
| 17 升级兼容 | 未知格式/版本隔离及旧镜像反例；跨版本迁移、回滚与现场对账 |

## 12. 硬件待验证计划

| 工作包 | 验收动作与证据 |
| --- | --- |
| 器件及资源 | 取得 PCB/BOM，核实 STM32 后缀、片上 Flash/RAM、ADC、外部 SPI NOR 及安全芯片；交叉编译记录 map、栈峰值和安全芯片可卸载操作 |
| 启动及身份 | 真随机、可信启动、调试接口保护、密钥注入与轮换；旧固件/旧镜像回放、独立单调计数及授权新 Epoch 实机验证 |
| 供电及 NOR | 按器件数据手册选择电压/时序并逐写入、收讫、擦除点注入掉电和 brownout；比较镜像和服务端原件，跑温度/擦写寿命及长期磨损 |
| 通信及双端 | 实测 RS485 8N1 吞吐、转向和噪声；BLE 实际 ATT MTU、分片尾延迟、重连及两端兼容；真机缓存丢失后重投与持久回执 |
| RFID 及称重 | 清缓存指令、旧 UID、左右互读，采集真实窗口证据；已知配重实测机械精度、标定及双桶轨迹 |
| 满载处置 | 导入设备和应用真实操作员告警，演练作业完整性核对、人工补录授权及事后对账 |

本轮未取得实际 PCB/BOM、真机固件或实板，以上全部待验证。

## 13. 后续边界与复现

G 正式协议、H 黄金向量、I 正式 INGEST 及 F-02B-2C 继续等待审批。I 须落实 T1 原件及全意图、结果未知后的权威查证、签发器隔离与跨环境对账。F 需要正式可靠交接证明、删除与恢复测试。复用本轮结果时应同时带上受信任签发器和旧镜像两个反例。BLOCK 和 DEC 状态继续开放。

```bash
r=/workspace/eng002g02
dev=/workspace/car-weight-dev-jdk17
export JAVA_HOME=/workspace/car-weight-eng002a-validation/jdk
export PATH="$JAVA_HOME/bin:$dev/apache-maven-3.9.12/bin:$PATH"
export MAVEN_OPTS=-Djavax.net.ssl.trustStore=/etc/ssl/certs/java/cacerts
bash script/vwcp/validation/scripts/run.sh "$r/delivery" -s "$dev/maven-settings.xml" \
  "-Dmaven.repo.local=$r/m2-iot"
p=script/vwcp/validation
sqlite_jar="$r/m2-iot/org/xerial/sqlite-jdbc/3.49.1.0/sqlite-jdbc-3.49.1.0.jar"
java -Xmx512m -cp "$p/target/classes:$sqlite_jar" lab.vwcp.Budget "$r/budget" nor

# 既有工程回归命令与参数记录在证据目录，隔离 IoT 副本启用原有模块入口
bash "$r/run-build.sh" default
bash "$r/run-build.sh" iot
bash "$r/extra.sh" independent
bash "$r/extra.sh" reactor
bash "$r/evidence.sh" default
bash "$r/evidence.sh" iot
python3 script/shell/check-sanitation-boundaries.py --root "$r/default" --mode default \
  --iot-root "$r/iot" --evidence-dir "$r/evidence" --default-repo "$r/m2-default" \
  --iot-repo "$r/m2-iot" --jdeps "$JAVA_HOME/bin/jdeps"
git diff --cached --check
git status --short
git ls-remote origin refs/heads/engineering/eng-002g-validation
```

暂存区检查确认 27 个新增文本文件均在授权路径，核对 22 个 Markdown 链接，未检出凭证模式。独立验证工程的 46 个主 class 均为 major 61。`git diff --cached --check` 和脚本语法检查均退出 0。具体结果见 `delivery-checks.log`。

交付内容可在比较页面核实。等待人工审核。[比较页面](https://github.com/weeleng/car_weight/compare/master-jdk17...engineering/eng-002g-validation?expand=1)
