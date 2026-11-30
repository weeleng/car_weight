# ENG-002G-01 VWCP 协议、设备事件身份与安全详细设计

## 1. 基线与范围

仓库 `weeleng/car_weight`，目标 `master-jdk17`，实际起始 SHA `a810834ca4df7fce2ff33d94db947f915f79e6f2`，任务分支 `engineering/eng-002g`。执行 `git status --short -b`、`git ls-remote`、`git fetch --no-tags origin refs/heads/master-jdk17:refs/remotes/origin/master-jdk17`、`git show -s`、`git switch -c` 及与 PR #21 交付树的 `git diff --exit-code 5b538b199d..HEAD`。主分支与指定 SHA 一致，PR #20 已在第一父链内，PR #21 合并树与其交付树一致。已有未跟踪环境报告保留。

GitHub Actions run `46337391073`、job `141580782207`，合并 SHA 匹配，最终 **Success**。该工作流用 `mvn -B -ntp -C package --file pom.xml -Dmaven.test.skip=true`，覆盖默认构建。[Actions](https://github.com/weeleng/car_weight/actions/runs/46337391073) · [工作流](../../.github/workflows/maven.yml)

本轮为候选设计。确认约束来自 C-02～C-05。ADR-012、013、027、031、033、037 均为 Proposed，历史批准正文状态沿索引。DEC-001～004、006、016 均为开放 P0-DESIGN。BLOCK-001/002/003 分别限制 Gateway 生产保全、两端设备认证和 ACK、INGEST/T2 事务闭环，故障域及 HA 同时受 BLOCK-007 约束。没有批准项被推进状态。[AGENTS](../../AGENTS.md) · [架构目录](../architecture/README.md) · [ADR 索引](../architecture/adr/README.md) · [C-02](../architecture/standards/time-conventions.md) · [C-03](../architecture/standards/weight-conventions.md) · [C-04](../architecture/standards/iot-ack-and-durability.md) · [C-05](../architecture/standards/transaction-boundaries.md) · [实施入口](../architecture/reviews/implementation-entry-gates.md) · [开放决策](../architecture/reviews/open-decision-register.md) · [审批包](../architecture/reviews/decision-approval-packets.md) · [生产门槛](../architecture/reviews/production-gate-approval-matrix.md) · [实施差距](../architecture/reviews/implementation-gap-register.md)

输入包括 [ADR-012](../../docs/architecture/adr/ADR-012-iot-ingestion.md)、[ADR-013](../../docs/architecture/adr/ADR-013-vwcp-protocol.md)、[ADR-027](../../docs/architecture/adr/ADR-027-mobile-and-vehicle-terminals.md)、[ADR-031](../../docs/architecture/adr/ADR-031-authentication-and-access-security.md)、[ADR-033](../../docs/architecture/adr/ADR-033-cryptography-and-iot-security.md)、[ADR-037](../../docs/architecture/adr/ADR-037-high-availability-and-disaster-recovery.md)，以及称重和 RFID 的补充 Proposed 来源。E 与 F 隔离验收只支持已有边界及候选试验，不证明设备互通或生产 T1。本文只新增设计，范围为协议、设备和端到云边界。[称重 ADR](../architecture/adr/ADR-015-weighing-model.md) · [RFID ADR](../architecture/adr/ADR-016-rfid-identification.md) · [E 设计](ENG-002E-reliable-messaging-design.md) · [E 验证](ENG-002E-reliable-messaging-validation-report.md) · [F 整改设计](ENG-002F-gateway-spool-remediation-design.md) · [F 整改报告](ENG-002F-gateway-spool-remediation-report.md) · [F 交接设计](ENG-002F-key-event-handoff-design.md) · [F 交接验证](ENG-002F-key-event-handoff-validation-report.md)

## 2. 正式源码审计

| 位置 | 已实现入口与边界 |
| --- | --- |
| 协议装配 | `IotProtocolManager.start` 按 `yudao.iot.gateway.protocols` 装配启用实例。`IotProtocolTypeEnum` 含 TCP、UDP、WebSocket、HTTP、MQTT、EMQX、CoAP、Modbus TCP 客户端/服务端和 OPC UA 客户端/服务端。声明类型与实际启用是两个条件。[IotProtocolManager](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/IotProtocolManager.java) · [IotProtocolTypeEnum](../../yudao-module-iot/yudao-module-iot-core/src/main/java/cn/iocoder/yudao/module/iot/core/enums/IotProtocolTypeEnum.java) · [Gateway 配置](../../yudao-module-iot/yudao-module-iot-gateway/src/main/resources/application.yaml) |
| TCP / UDP / WebSocket | TCP 和 WebSocket 的 `handleAuthenticationRequest/handleRegisterRequest/handleBusinessRequest` 调设备 RPC 后绑定会话，再调用消息服务。UDP 的认证、注册与业务处理依赖其会话映射。认证/注册回复、任务失败回复、无效 raw 的丢弃和业务下行各有边界。[IotTcpUpstreamHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/tcp/handler/upstream/IotTcpUpstreamHandler.java) · [IotUdpUpstreamHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/udp/handler/upstream/IotUdpUpstreamHandler.java) · [IotWebSocketUpstreamHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/websocket/handler/upstream/IotWebSocketUpstreamHandler.java) |
| HTTP / CoAP | `IotHttpAuthHandler` 及注册 handler 调设备 RPC。上行 handler 在异步处理成功后返回 messageId，ServiceException 转错误。CoAP 同类异步响应含 deadline。普通成功可发生在 Gateway 暂存后。[IotHttpAuthHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/http/handler/upstream/IotHttpAuthHandler.java) · [IotHttpRegisterHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/http/handler/upstream/IotHttpRegisterHandler.java) · [IotHttpUpstreamHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/http/handler/upstream/IotHttpUpstreamHandler.java) · [IotCoapUpstreamHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/coap/handler/upstream/IotCoapUpstreamHandler.java) |
| MQTT / EMQX | MQTT auth/register 调设备 RPC。`processMessage` 的处理 Future 成功才按 QoS 发 PUBACK/PUBREC，特定失败断开。EMQX bridge 分认证、上行、下行。QoS 与平台业务回复都无 C-04 T1 条件。[IotMqttProtocol](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/mqtt/IotMqttProtocol.java) · [IotMqttAuthHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/mqtt/handler/upstream/IotMqttAuthHandler.java) · [IotMqttRegisterHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/mqtt/handler/upstream/IotMqttRegisterHandler.java) · [IotMqttUpstreamHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/mqtt/handler/upstream/IotMqttUpstreamHandler.java) · [IotEmqxAuthEventHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/emqx/handler/upstream/IotEmqxAuthEventHandler.java) |
| 其余上行及会话 | Modbus TCP server/client 将轮询或请求结果转属性，OPC UA 具备会话及订阅。TCP/MQTT/WebSocket connection manager 和 UDP session manager 维护连接身份/通道。现有 Modbus TCP 不等同于板到读卡器的 Modbus RTU。[IotModbusTcpServerUpstreamHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/modbus/tcpserver/handler/upstream/IotModbusTcpServerUpstreamHandler.java) · [IotModbusTcpClientUpstreamHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/modbus/tcpclient/handler/upstream/IotModbusTcpClientUpstreamHandler.java) · [IotOpcUaClientSessionManager](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/opcua/client/manager/IotOpcUaClientSessionManager.java) · [IotTcpConnectionManager](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/tcp/manager/IotTcpConnectionManager.java) · [IotMqttConnectionManager](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/mqtt/manager/IotMqttConnectionManager.java) · [IotWebSocketConnectionManager](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/websocket/manager/IotWebSocketConnectionManager.java) · [IotUdpSessionManager](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/udp/manager/IotUdpSessionManager.java) |
| 认证与注册 | `IotDeviceApiImpl` 在 `yudao.iot.gateway.rpc.url` 下调用 auth/get/register 等。平台 `IoTDeviceApiImpl` 委托 `IotDeviceServiceImpl.authDevice/registerDevice`。按 productKey/deviceName 查设备后用 deviceSecret 计算现有认证值，工具使用 HMAC-SHA256。源码没有规定本项目逐事件签名或控制板安全存储。[IotDeviceApiImpl](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/service/device/remote/IotDeviceApiImpl.java) · [IoTDeviceApiImpl](../../yudao-module-iot/yudao-module-iot-biz/src/main/java/cn/iocoder/yudao/module/iot/api/device/IoTDeviceApiImpl.java) · [IoT Biz 设备服务](../../yudao-module-iot/yudao-module-iot-biz/src/main/java/cn/iocoder/yudao/module/iot/service/device/IotDeviceServiceImpl.java) · [IotDeviceAuthUtils](../../yudao-module-iot/yudao-module-iot-core/src/main/java/cn/iocoder/yudao/module/iot/core/util/IotDeviceAuthUtils.java) |
| 原始上行及身份 | Gateway `sendDeviceMessage` 注入可信 device/tenant/server、生成新的 Gateway message ID 和接收时间、缺失时补 requestId。`IotDeviceMessage` 包含 method、params、raw 等，raw 经独立解析路径。当前同一设备重复上传不因此获得稳定的原始事件 ID。确认版普通暂存按既有方法分流，失败回退 SQLite。[Gateway 消息服务](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/service/device/message/IotDeviceMessageServiceImpl.java) · [IotDeviceMessage](../../yudao-module-iot/yudao-module-iot-core/src/main/java/cn/iocoder/yudao/module/iot/core/mq/message/IotDeviceMessage.java) · [IotDeviceMessageUtils](../../yudao-module-iot/yudao-module-iot-core/src/main/java/cn/iocoder/yudao/module/iot/core/util/IotDeviceMessageUtils.java) · [IotDeviceMessageSpoolServiceImpl](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/service/device/spool/IotDeviceMessageSpoolServiceImpl.java) |
| 下行与消费 | `IotDeviceMessageProducer.sendDeviceMessageToGateway` 送对应服务节点 topic，`AbstractIotProtocolDownstreamSubscriber` 及 TCP/MQTT 下行 handler 分发。Biz `IotDeviceMessageSubscriber.onMessage` 进行租户内现有业务处理及普通回复，异步日志和 Broker ACK 无正式 INGEST T1 同事务证据。当前 Server POM 的 IoT Biz 依赖仍注释。[IotDeviceMessageProducer](../../yudao-module-iot/yudao-module-iot-core/src/main/java/cn/iocoder/yudao/module/iot/core/mq/producer/IotDeviceMessageProducer.java) · [AbstractIotProtocolDownstreamSubscriber](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/AbstractIotProtocolDownstreamSubscriber.java) · [IotTcpDownstreamHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/tcp/handler/downstream/IotTcpDownstreamHandler.java) · [IotMqttDownstreamHandler](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/protocol/mqtt/handler/downstream/IotMqttDownstreamHandler.java) · [IotDeviceMessageSubscriber](../../yudao-module-iot/yudao-module-iot-biz/src/main/java/cn/iocoder/yudao/module/iot/mq/consumer/device/IotDeviceMessageSubscriber.java) · [IoT Biz 消息服务](../../yudao-module-iot/yudao-module-iot-biz/src/main/java/cn/iocoder/yudao/module/iot/service/device/message/IotDeviceMessageServiceImpl.java) · [Server POM](../../yudao-server/pom.xml) |
| 二进制格式与可交付资料 | `IotBinarySerializer` 当前通用格式使用 magic 0x7E、版本 1 和 JSON 消息体。仓库可查到 OTA 固件管理接口，但未找到项目 Android/PDA 源码、VWCP 编解码/固件工程、原理图、PCB、BOM、实物量测或读卡器寄存器表。执行了 Git 跟踪文件与项目目录的 `rg --files` 和关键词检索。[IotBinarySerializer](../../yudao-module-iot/yudao-module-iot-gateway/src/main/java/cn/iocoder/yudao/module/iot/gateway/serialize/binary/IotBinarySerializer.java) · [IotOtaFirmwareController](../../yudao-module-iot/yudao-module-iot-biz/src/main/java/cn/iocoder/yudao/module/iot/controller/admin/ota/IotOtaFirmwareController.java) |

## 3. 硬件来源与待核实清单

| 项目 | 项目方输入与证据 |
| --- | --- |
| MCU 与资源 | STM32G0B1RET6 候选。ST NUCLEO-G0B1RE 模板链接脚本示例声明 512K Flash、144K RAM。ST CMSIS 头文件可定位 UID、Flash 容量寄存器及 128K SRAM 宏，须按正式数据表核对 SRAM 区域及实际链接配置。ST 产品页/数据表请求返回 403。本轮未读取实板容量寄存器或量测固件 RAM/Flash。 |
| 四路模拟 | CH1 齿板左、CH2 齿板右、CH3 抱臂左、CH4 抱臂右。500kg、800kg 传感器，五线为激励正负、信号正负和屏蔽。板到传感器的 ADC、采样率/滤波、增益、标定、抗干扰、供电与屏蔽接法待 BOM 和实验确认。Proposed ADR 的 HX711 仅为历史设想，HX711/CS1237 均未定。 |
| 输入 | 两路接近开关识别上桶/下桶，和旧 Proposed ADR 的三路数字输入记录分开。极性、消抖、输入采样、失效状态与额外 IO 以 PCB/固件审批为准。 |
| RFID | 最多三个 ISO15693 读卡器，RS485 Modbus。站号可配置，缓存、清理反馈及多标签能力待设备手册和实测。 |
| 通信与定位 | 控制板对外 RS485，BLE 与经典 SPP 候选，Android 车载主机及 PDA 独立模式。GNSS 归属、实际蓝牙模块、天线、RS485 隔离、串口资源、供电、发射功耗与回传能力尚未确认。 |
| 存储及安全 | 外部存储是否存在、实际 Flash/存储容量与擦除粒度、RTC/掉电保持、板版本、真随机与安全芯片、密钥隔离、升级分区、磨损及回滚保护须核实。不得将 16 MiB 或 ST 示例的可用空间当作已交付规格。 |

芯片厂商示例用于核查候选资源基线。量产料号、可用内存分区、开发板与实际称重板的差异须经硬件组复验。[ST CubeG0 链接脚本](https://github.com/STMicroelectronics/STM32CubeG0/blob/master/Projects/NUCLEO-G0B1RE/Templates/STM32CubeIDE/STM32G0B1RETX_FLASH.ld) · [ST CMSIS 头文件](https://github.com/STMicroelectronics/cmsis-device-g0/blob/master/Include/stm32g0b1xx.h)

## 4. 协议分层

| 层 | 介质与编码 | 身份、完整性及认证 | 确认、超时、重传和保管 |
| --- | --- | --- | --- |
| A 传感器 → 板 | 五线模拟桥及板上 ADC，数字采样格式待确认 | 按 CH 与标定版本管理物理身份，采样窗口作上下文。脉冲/幅值质量、断线/饱和检测，无设备会话认证 | 采样超时和去抖实测，关键采样证据先由板固化，无链路 ACK |
| B RFID → 板 | RS485 Modbus RTU，寄存器表按读卡器厂商版本 | 站号、端口、读卡来源和轮询事务关联，Modbus CRC 校验，无端到端认证 | 轮询、清缓存并见证、有限超时重试，板保留本作业证据与异常 |
| C 板 → Android/PDA | RS485、BLE 或 SPP，以 VWCP 字节帧承载 | 板身份、授权终端、独立会话 nonce、会话认证。帧 CRC 与端到端事件封印分层 | 受限帧重传和传输 ACK，终端可本地耐久缓存。板持续保留至可信成功 L2 ACK 收讫 |
| D 终端 → Gateway | 候选 TLS 云接口，版本化封装原件、摘要和转发元数据 | 终端认证、租户授权、独立会话，Gateway 复核控制板事件封印。可选 TLS 双向配置待审 | 响应仅说明云接入阶段，断线重投同身份，拒绝或未知由终端保管，退避和带宽限额待定 |
| E Gateway → INGEST | F 候选 SQLite 保全后异步经 Broker，I 定版权威事务 | 服务身份、路由及权限，传原始事件和逻辑意图。每次尝试独立，T1 查证权威 | Confirm 属发布层，T1 才权威。失败等待和重放，F 未交接数据保留 |
| F INGEST → 板 | I 产生受保护回执，经 Gateway/终端回传，VWCP 携带原服务器证明 | 回执绑定原身份、原载荷摘要与可信发行方，终端无发行权限 | 掉线重取、重转发及板端验真和持久标记。云生成、端接收、板核验与回收分开 |

各有界超时按物理测试定版。A/B 反馈只作为质量或链路证据。C 的 CRC 无身份效力。D 采用独立云契约，优先保留原始事件字节和封印，再封装终端元数据，不用云端响应直接替代 VWCP 设备回执。

## 5. DEC-001 候选帧

以下所有数值均待审批，字节偏移从 0 起。作为可验证草案，固定头 72 B，固定尾 34 B，`N=PayloadLength`，总长 `106+N`，范围 106～4096 B。多字节整数小端，字节串保持线序。CRC 列 C 表示参加，A 表示已认证帧参加会话认证输入。未认证引导仅适用于许可的会话消息且不能写入事件或释放数据。

| Offset | 长度 | 类型及字节序 | 定义、值域和保留 | CRC | 认证及版本兼容 |
| ---: | ---: | --- | --- | --- | --- |
| 0 | 2 | bytes | `AA 55`，固定前导 | C | A，主版本不复用改变布局 |
| 2 | 1 | u8 | Major，候选 1，0 保留 | C | A，未知主版本拒绝 |
| 3 | 1 | u8 | Minor，候选 0，0～255 | C | A，按已协商共同版本 |
| 4 | 1 | u8 | Type，见第 7 节，0 与未分配号保留 | C | A，未知类型不进业务 |
| 5 | 1 | u8 | Flags，bit0 响应、bit1 重传提示，2～7 暂保留为 0。关键性以服务端契约为准 | C | A，未知必需语义拒绝 |
| 6 | 2 | u16 LE | TotalLength 字节数，106～4096 | C | A，交叉核对 N |
| 8 | 4 | u32 LE | TransportSeq，会话内非零，0 保留，回绕前重建会话 | C | A，仅链路去重和关联 |
| 12 | 16 | bytes | BoardID 候选逻辑标识，不透明线序。全零只用于未识别引导 | C | A，绑定可信发行域，保持长度需同主版本 |
| 28 | 8 | u64 LE | Epoch，事件世代非零，0 非事件 | C | A，事件重传保持 |
| 36 | 8 | u64 LE | EventSeq 非零，0 非事件。最高值预留迁移，不回绕复用 | C | A，禁止用 TransportSeq 补齐 |
| 44 | 8 | i64 LE | UTC Epoch ms，`-1` 未知，非负有效时间另需质量判定，其余负值保留 | C | A，原时刻不可改写 |
| 52 | 2 | u16 LE | PayloadLength，0～3990 B | C | A，`106+N` 必须等于总长 |
| 54 | 2 | u16 LE | 会话 KeyVersion，1～65534；0 引导，65535 保留 | C | A，不能替代事件或服务器发行证据的 KeyVersion |
| 56 | 16 | bytes | 会话随机上下文，已建立时非零；全零仅引导 | C | A，独立于设备 Epoch |
| 72 | N | bytes | 类型指定的载荷，版本化。拒绝错误必需字段 | C | A，稳定事件内封装另行端到端认证 |
| 72+N | 2 | u16 LE | CRC16，从偏移 0 至载荷末尾，实际传输低字节先 | 否 | A，固定计算顺序先 CRC 后 tag |
| 74+N | 32 | bytes | 会话认证字段，候选 HMAC-SHA256 完整输出。引导占位全零 | 否 | 比对值，等长常量时间校验。会话算法与方向协商绑定 |

候选会话认证输入为固定域标识 `VWCP-FRAME-V1` 的 ASCII、方向单字节（板→终端 1，终端→板 2），拼接偏移 0 到 CRC 末尾。挑战应绑定双方随机量、协议版本/能力、方向、会话及角色，未经验证的能力提示不得导致降级。HELLO/CAPABILITY/AUTH_CHALLENGE 可采用受限引导零占位。AUTH_RESPONSE 使用候选会话密钥和固定输入，成功前不得开放业务。候选握手先交换双方随机量和标识，再认证包含所选/最低允许版本、能力、双方角色、密钥版本与随机量的有界规范 transcript。会话上下文可由 transcript 摘要截取 16 B。链路采用独立授权的 bootstrap PSK 及 HKDF-SHA256 方向分离，或在互认后用标准认证密钥协商产生会话材料，两者均须审批。首期不从设备事件键或 ACK 发行键派生终端会话密钥。转发终端持短期受限授权，断线可使用经批准的离线范围，无法核验新授权时保持最低权能。握手失败时清理临时材料，禁止以旧版或裸链路转入关键事件。事件封印和服务器 L2 ACK 签名在载荷内，覆盖批准的稳定原字节、身份、版本及各自域，不依赖可重建的 TransportSeq 和会话密钥。网关转发不能改写封印内容。固定尾并不定稿认证体制。不同 tag 长度必须有获批的版本边界。

| CRC 候选 | 标准参数 | 检查向量和取舍 |
| --- | --- | --- |
| CRC-16/MODBUS | width=16、poly=0x8005、init=0xFFFF、refin=true、refout=true、xorout=0。反射实现常数 0xA001，线序低字节先 | ASCII 123456789 → 0x4B37。建议复用成熟实现，VWCP 第 0 字节与载荷一起覆盖，和读卡器 Modbus RTU 自有覆盖分开 |
| CRC-16/CCITT-FALSE | width=16、poly=0x1021、init=0xFFFF、refin=false、refout=false、xorout=0，若采纳则候选高字节先 | ASCII 123456789 → 0x29B1。互操作向量丰富，需分开实现验证。CRC 选型不决定认证强度 |

## 6. 流式解析与分包

使用有界读缓冲、状态机 SEEK→HEADER→BODY→VALIDATE。SEEK 搜索 AA55，保留半个前导。先读基本头校验总长及计算溢出，再等待完整头和载荷。合法候选帧内 AA55 视为载荷。半包留至帧 deadline，粘包循环处理。长度非法或 CRC 失败时在已缓存范围推进一个字节继续扫描，可从内嵌前导重新定位。CRC 正确但不支持的主版本，只有可确认通用外层长度才按帧丢弃，否则按 SEEK 恢复。认证或语义失败的完整帧不做业务处理。CRC 和前导校验通过不能提前投入昂贵认证。连续错误计数、错误节流及资源上限，禁止错误回包形成放大。

候选 4096 B 最大帧、每条链路 8192 B 收包缓冲、每会话最多 2 个并行重组、全局例限 4 组或 16 KiB 数据，另核算元数据及栈。超限丢弃当前重组并告警，未确认原件继续由板保管。RS485 候选 115200 8N1 时，4096 字节理论约 356 ms，从站转向及总线负载需另测。候选整帧总超时 1 s、空闲间隔 100 ms，BLE 重组 3 s，仅为验收初值。传输 ACK 超时及重试需实测双端，不用于判断 T1。

BLE 按实际 ATT 协商容量切片。片头候选 12 B，u32 fragment ID、u16 index/count/原帧总长/offset 均小端，按连接与会话隔离，数据按实际 MTU 扣除 ATT 和片头。若 ATT MTU 为 23 B、协议开销 3 B，每片仅 8 B，4096 B 需 512 片。该条件下 3 s 不应视为已可达，须提高经验证 MTU、协商更小帧上限或拒用该组合，不能绕开认证。索引范围、覆盖、offset、有效载荷、尾片和健康上限一致才拼接。重复相同片幂等，异内容、跨会话、交叠和超限丢弃，允许有限乱序，缺片超时释放全部资源。拼齐后仍做完整帧 CRC 和认证。SPP/串口用字节流成帧，应用可跨页补传多个独立事件。个别相关事件超过单帧载荷时，后续只批准有界且带完整封印的分段契约，当前首期拒绝超限并保全上游。

## 7. 消息类型与权限候选

| 编号 | 名称与方向 | 语义与权限 |
| --- | --- | --- |
| 0x01 | HELLO 双向 | 未认证发现，候选载荷 u32 能力提示位，无业务副作用 |
| 0x02 | CAPABILITY 双向 | 提议时可无认证，生效版本必须进入经验证的协商结果 |
| 0x03 | AUTH_CHALLENGE 双向 | 新鲜随机挑战、握手上下文及候选套件，不开放业务 |
| 0x04 | AUTH_RESPONSE 双向 | 证明对版本、身份和握手随机量的绑定，不是设备业务事件 |
| 0x05 | HEARTBEAT 双向 | 经授权的连接存活，普通遥测 |
| 0x06 | TIME_SYNC 请求/响应 | 受权校时含来源和质量，只影响此后时刻 |
| 0x07 | DEVICE_STATUS 板→端 | 主动状态，影响作业可信性的故障由批准契约分类 |
| 0x10 | MEASUREMENT_SAMPLE 板→端 | 主动批采样，若属关键原始证据需保全 |
| 0x11 | WEIGHING_OPERATION 板→端 | 原始计量作业，先固化再发布 |
| 0x12 | RFID_RESULT 板→端 | 读取结果及关联窗口证据，权威归属后续审核 |
| 0x13 | CALIBRATION_INFO 请求/响应或主动 | 报告标定版本和结果，修改标定走单独权限 |
| 0x20 | EVENT_QUERY 端→板 | 授权查询待确认摘要及有限游标 |
| 0x21 | EVENT_REPLAY 板→端 | 应 EVENT_QUERY 受控分批返回，复用原身份、载荷和封印 |
| 0x30 | TRANSPORT_ACK 双向 | 关联会话/帧号，只反馈传输或解析进度 |
| 0x31 | L2_ACK 云→板，经端转发 | 服务器权威回执，板核验后才能标记 |
| 0x32 | ACK_RECEIPT 板→端/云 | 反馈板已核验及持久确认状态，回收和收讫分别可审计 |
| 0x3F | ERROR 双向 | 结构化原因、可重试与否，受权限限制，不透露其他设备记录 |
| 0x40 | CONFIG_READ 请求/响应 | 只读授权，敏感配置回包脱敏 |
| 0x41 | CONFIG_WRITE 请求/响应 | 独立、短有效期授权，目标板/版本/幂等命令和审计，普通上传凭据不可写 |

所有编号和子格式待批准。板配置写入串行化并检查预期版本及授权，断电恢复保持配置和标定旧版可审计。禁止用该协议远程操控液压、举升或倾倒。缺字段、未知类型或必需位不支持时走有界错误与隔离策略。

## 8. 称重及原始事件模型

候选设备封印对象由固定域、事件模型版本、可信发行域及 BoardID、Epoch/Seq、事件类型、设备原时间、时间质量、原始载荷长度及精确字节组成。可变字段使用已知字节序和显式长度。换终端重封外层、重传和新 TransportSeq 不改变该对象。候选载荷由父作业头与预期桶槽位的有界数组组装。推荐头表达模式、子项数、作业起止 UTC ms/单调计时、时间质量、标定版本和采样/异常证据引用。单项表达槽位、四通道有效位、上升毛重、下降皮重、净重、质量位及 RFID 观察。所有长度、类型映射和跨字段一致性进入 H。

| 模式 | 采集、关系与保管 |
| --- | --- |
| 120L/240L 单桶 | 由批准的设备能力选择齿板和有效通道，保留上升毛重/下降皮重、相位、时间和原值 |
| 双 240L 同时倾倒 | 父作业键等于原始 Event ID；子项采用同一键加确定槽位（例如左 1、右 2）形成可重放关联。每个桶分别记录观察及质量。无法分离时保留合并证据并标待审。父记录不与两个子项重复计费 |
| 600L/660L 抱臂 | CH3/CH4 左右传感器和相关测量窗口均保留，实际负载合成、机械换算及量程待标定验证 |

重量字段为有符号 INT32 克，零是合法读数，物理工作的负值不以溢出或无效处理。用位图/状态区分缺失、无效、饱和、过量程、不稳定、负净重和质量未知。可选字段缺失按显式 presence 表示，任何占位不作 0 克。净重候选由可信毛重减皮重在更宽类型计算，超 INT32 范围保全原值并标溢出。负净重进入审核规则。C-03 的业务 BIGINT 克、DECIMAL(12,3) 千克及精确换算独立于协议。原始 ADC 样本及时间保留范围待批准，至少记录可对账的窗口及版本、采样计数、质量、与作业/子项的引用。修正不覆盖原始；作业异常不自动生成正式重量、归属或账单。

## 9. RFID 与重量关联

两路接近开关和有效相位触发本次作业的候选读取窗口。对配置的每个站号执行厂商支持的清缓存并确认。清理应答、读出状态和读卡时刻各自留证。缓存仅存最近 UID 的设备需要验证清理确实生效，也要验证左右读卡器同时看到两个桶的情况。默认禁止用最近一次缓存跨窗口关联。开闭窗口与作业相位、来源站号/物理安装位关联。读取超时、空读、CRC、清理失败、设备不支持确认必须各自可辨识。

保存 ISO15693 原始 UID 八字节的线序，保留读卡器型号/寄存器映射版本，另经批准规则产生可读 UID 表示，云端不通过显示次序回推原件。保留站号、端口、读取映射版本、板单调时钟/UTC 及质量、候选槽位、窗口号和重复计数。重复同 UID 不证明多个桶。多 UID、左右都命中、无 UID、冲突、旧缓存与异常值保全整组候选，给人工复核和历史关联提供证据。最先、最强信号不能直接确定归属，规则须硬件验证及额外审批。[RFID 候选及关联](../architecture/adr/ADR-016-rfid-identification.md)

## 10. DEC-002 原始设备身份

| 候选 | 作用及风险 |
| --- | --- |
| 硬件标识 | 板可有暗含厂商/批次的标识，须验唯一性、读取范围、防克隆和可更换关系 |
| 工厂注入逻辑标识 | 推荐自有发行域中的随机或登记唯一稳定 BoardID，生产绑定硬件及逐设备凭据。设备重装不改原身份。补发旧件按历史关系 |
| MCU UID | 检索及制造核验候选。ADR 的 12 B UID 候选交由硬件核验，不能单独作为秘密或权威证明 |
| 安全芯片身份 | 可作非导出板私钥的根，防复制能力、资源、采购和运维待验证。芯片更换按新板身份和受控旧事件处置 |
| 平台注册设备 ID | 用于业务路由与授权映射，不能代替不可变原始身份 |

区分设备/板、车辆、Android/PDA、用户、租户、服务和第三方。板与凭据的制造证明用可信发行域建立并可审计。换车辆、租户重绑或终端切换只改变授权关系和有效时段，保留历史键。换板使用新制造身份，旧板事件沿旧域恢复。重复领取原事件须仍有权限。重量、RFID、设备时钟、Gateway messageId 或载荷摘要不得单独生成 Event ID。

## 11. Epoch 与 Seq

推荐可信发行域 + BoardID + 持久 Epoch + **64 位 EventSeq**。32 位可省字节但倒卷压力高，更宽序号也必须在到上界前停生成并审批切换。每事件持久化简单，写放大与寿命需实测。优先试验按块持久预留高水位，在发行序号前耐久提交区间，重启跳过未用尾部。每事件仍把身份、原件及记录与提交标记一起固化。空洞合法，游标不可把空洞解释为已确认。并发生成走唯一分配器及可恢复事务。

- 初启时在可信制造/审批流程确定世代并写双份元数据。在正常重启、断电、RTC 回拨时恢复有效元数据、旧未确认索引和持久水位。继续分配前确认旧水位可认证及不回滚。
- 序号到阈值、换固件兼容切换、明确的世代迁移，由授权运行域分配新的从未使用世代并持久绑定，保留旧世代原件、密钥/验证上下文和游标。旧世代补发沿原键。已批准格式迁移保留原件和身份，不能就地重签改事实。
- 固件降级、旧备份恢复、Flash 擦除或出厂重置若不能证明高水位及世代仍可信，停新事件发行并隔离，优先恢复旧队列。设备受控重新授权，取得新的世代或板身份后才生成事件。仅凭旧备份或 RTC 不可发新。防回滚必须由实际安全/存储机制支持。
- 传输帧序号是单会话顺序，重建会话可重置，重发已耐久写入的业务事件永远使用原 Epoch/Seq。发送时不得重新分配。

## 12. 四层身份映射

| 层 | 分配、作用及生命周期 |
| --- | --- |
| 原始 Event ID | 板按第 11 节在原件生成时固化，跨 Android/PDA、断网和 Gateway 重启不变 |
| 逻辑 Message ID | I 与 DEC-006 定版，候选绑定原 Event ID 和获准意图槽位，首次事务登记后复用。F 验证身份，G 不规定 Outbox 结构 |
| 业务幂等键 | BUSINESS 根据已批准作业、子项、计费版本或目标操作建立，独立于传输与板级 ID |
| Attempt ID | 每次网络、发布和重试生成临时关联。守住 owner/lease/version，旧尝试不可覆盖新状态 |

同身份同载荷和可信租户下幂等，重用已批准证据。同身份异载荷隔离，保存原事实不覆盖。不同身份同载荷仍是可能独立的事实。信任域冲突、未知旧身份分别保全与核验，不以哈希混同。

## 13. 认证候选及信任边界

| 候选 | MCU、制造成本及延迟 | 离线、泄露、换板和轮换 |
| --- | --- | --- |
| A 独立 PSK + HMAC-SHA256 | 常见实现成本较低，需测试 CPU/RAM、认证时延、受保护密钥注入与存储。AES-CMAC 为需硬件验证的替代候选 | 云与板可按逐设备凭据离线验证，终端不得持事件或 ACK 根钥匙。逐设备泄露仍会威胁该板的事件，换板带新密钥及身份，旧事件按受控流程 |
| B 非对称签名 | 板软件签名费用、真随机/安全启动、存储保护及生产公钥登记待测。可比较标准 P-256/Ed25519 封印及延时 | 云端用注册公钥验原件。服务器独立回执签名，板只持其授权公钥。任一终端被攻破不能直接造板签名/服务器 ACK。设备私钥泄露仍须撤销、防克隆 |
| C 安全芯片私钥 | 推荐优先作为 B 的目标型。非导出私钥、计数能力视芯片及固件，BOM、供应链、驱动、性能及生命周期另验 | 终端和 MCU 一般代码无法导出签名密钥，仍须防越权命令及可调用签名滥用。维修、换芯片和旧数据鉴权需配套审批 |
| D 仅终端认证 | 桌面集成最轻 | 受损终端可伪造来源和回执，不能用于关键计量 |

技术推荐为逐板凭据与端到端事件封印。优先实测 C/B 及服务器独立签名 ACK。若硬件不足，A 只作为另审方案，用设备/方向/用途独立的密钥，事件密钥只在板及授权云端，服务器 ACK 的验证/发行权限需另设计。终端链路可用经授权的独立会话凭据，经挑战验证协商结果，绝不传递设备事件私钥。TLS、BLE 安全配对与 CRC 分别保护不同层。攻击面还包含恶意板注入、已授权终端丢包/重放/篡改、RPC 泄露和配置升级。端到端完整性可限制伪造，终端仍能拒转/阻塞造成可用性下降。受控回退需显式批准及监控。

## 14. 密钥生命周期和防重放

制造注入最小逐板凭据及发行域登记，激活需可信挑战及所有权验证，再绑定设备部署、租户和历史时段。存储用经过审查的安全芯片、受保护 MCU 或批准替代，固件验证与调试接口保护同审。密钥版本、算法权限、用途、有效时段、发行/注销证据独立留审计。正常轮换支持可核验的有限重叠，保留受控旧验签资料。紧急撤销关闭新事件和写配置权，遗失或异常 clone 告警，换板、维修及重置分别核验血统。终端、用户、设备、服务、第三方凭据隔离。禁止共享生产固定钥匙或写入日志、报告、Git。

历史补传采用有限授权绑定旧板、世代/范围、摘要或已见可信清单、租户、批准者及截止/用途。密钥已泄露且没有既存可验证历史承诺的“旧”事件进隔离，不以时间戳或序号声称旧而接受。已确认同载荷按原身份安全重发回执，异载荷保全冲突。两端切换或轮换不为原件重签出新事件。已撤销的旧终端不具备新会话、上传或配置权限。

握手使用足够随机且一次性的挑战、双方新鲜上下文、版本/能力及角色绑定。旧挑战和跨会话帧被拒。会话窗口限制旧 TransportSeq，源事件的合法离线重发依稳定身份、封印、权限和去重判断。长时间离线或 RTC 回拨不应仅按时间过期拒绝真实事件。成功 ACK 的重放只可匹配同一未确认原件，普通传输 ACK 重放不影响持久状态。认证算法、参数、重放窗口和发放规程仍待审批。

## 15. Android 车载主机

RS485 探测板及能力，验证会话和授权，再按已确认分页游标读取未确认事件。建议全量原始字节、稳定身份、证明及游标分事务写入本地持久队列。传输成功可回普通报文确认，板保留原件。4G 离线时按阈值停止新增缓存并提示，恢复时限速及公平重投同身份。接收云端回执后先校验并保存转发任务，再对板转回原证明，直到板核验并持久记录收讫。终端本地缓存清理规则须覆盖 “云已提交、板未收”，仅终端收到不下发回收权限。断电、进程重启、换主机均由认证后的新会话读未确认范围。终端 GNSS、车辆运行记录及用户业务操作采用独立来源与业务幂等身份。

## 16. PDA 独立模式及双端切换

| 形态 | 取舍 |
| --- | --- |
| BLE GATT | 优先验收候选。Android 兼容和低功耗较好，实际权限、ATT MTU、重组、后台、连接参数、配对、恢复及连接抢占需车型/PDA 矩阵。吞吐受设备、连接间隔及重试影响 |
| 经典蓝牙 SPP | 字节流及大包吞吐候选，功耗、适配器支持、后台、配对及同时连接资源待测。使用同一帧状态机且保持独立安全握手 |

PDA 经授权发现、接入并查询板积压，保存原件、摘要与挂起游标。蓝牙断开只重建会话，从已持久的分页游标或原 ID 补传，不跳过未确认范围。PDA 与云之间独立缓存和重试，服务器 ACK 经本地持久转发，断开后恢复到同一板身份和原证明。电量不足、系统回收进程、卸载或换机均依板上保留、受控重链及授权。PDA 接管不改事件原键。

| 并发模型 | 权限、故障及推荐 |
| --- | --- |
| A 单业务终端 | 低竞争，运营与抢占切换有中断。备用端不能上传时积压增长，需有授权转移 |
| B 多端读/单端主上传 | 推荐首期。板可按资源限制只开放一个受控通信活动会话，但已缓存旧副本允许由具备上传权的终端重投同身份。平台核验重复。主上传权限、读取权及板端会话代际分开 |
| C 多端均可上传 | 高可达性，重复较多。要验证平台幂等、吞吐、访问和板连接资源。作为后续候选 |

区分查询读取、上传、配置写和释放权。配置写以单代授权及期望版本串行化。旧终端迟到只可透明转发原有云签名 ACK，经当前板认可的授权通道且绑定原事件才生效，旧会话令牌不可重开配置权。两个端同时上线不得释放另一个事件。接管需核验权限、等或中止旧会话、不修改板分配域，保留双方本地副本的对账。只有板核验并持久记录成功 ACK 后才取得释放资格。

## 17. DEC-003 L2 ACK 候选及安全

| 提交或反馈边界 | 含义 |
| --- | --- |
| 1 串口/BLE 传输 ACK | 偏移、接收及链路关联 |
| 2 终端落盘确认 | 终端本地副本 |
| 3 Gateway 接收 | 接入结果，仍可能失败 |
| 4 Gateway SQLite | 本地保管 |
| 5 Broker Confirm | 发布相关结果，由 F/E 保留证据 |
| 6 INGEST T1 | 原始事件和完整 Outbox 在同一本地事务成功提交。提交结果未知时需权威查证 |
| 7 成功 L2 ACK | I 只能在 6 条件成立后生成权威回执 |
| 8 终端收到 | 没有改变原板记录状态，继续保真转发 |
| 9 板收到并核验 | 凭据、身份、摘要、授权与状态匹配，耐久登记并可回 ACK_RECEIPT |
| 10 原件回收 | 只回收有持久可信成功且满足保留策略的记录 |
| 11 BUSINESS T2 | Inbox、正式业务事实及所需 Outbox 的另一本地事务，提交后消费确认。独立于设备回执 |

候选 0x31 帧载荷如下，服务器签署固定域 `VWCP-L2-ACK-V1` 的 ASCII 加偏移 0～127，签名字段自身排除。下列布局、域和字节宽度待审批。在当前外层仍受 VWCP 会话校验，内层证据可跨会话保真转发。

| Offset | 字节/类型 | 字段与核验 |
| ---: | --- | --- |
| 0 / 1 | 各 u8 | ACK 合约 Major/Minor，板只接受支持版本 |
| 2 / 3 | 各 u8 | 状态及签名套件，套件必须被板配置允许 |
| 4 | 16 bytes | 发行方标识，绑定获准的服务信任范围 |
| 20 | 2 u16 LE | 回执签名 KeyVersion，绑定密钥权限及有效性 |
| 22 / 38 | 各 16 bytes | 可信发行命名域及 BoardID，与本地原件、外层业务字段核对 |
| 54 / 62 | 各 8 u64 LE | Epoch 与 EventSeq，非零且按原件精确匹配 |
| 70 | 32 bytes | 候选固定版本的原始事件摘要，禁止把封装 JSON 摘要当作原件 |
| 102 | 16 bytes | 权威提交证明引用，成功必需，失败类候选使用零值。格式/查证由 I 审批 |
| 118 | 8 i64 LE | 发行时钟 UTC 毫秒，记录来源。不能单独用于释放判断 |
| 126 | 2 u16 LE | 签名长度，按获批套件固定值。非匹配拒绝 |
| 128 | S bytes | 服务器端到端认证字段。验证绑定状态、身份、证明、域与 KeyVersion。候选比较 64 字节的标准签名编码，算法未定 |

状态建议区分 `SUCCESS_COMMITTED`、`CONFLICT`、`REJECTED`、`UNKNOWN`、`RETRY`。只有权威发行且内容匹配的 SUCCESS_COMMITTED 具备释放资格。接入 ACK 与重复已核验 T1 可返回同一证明。失败、冲突、未知和重试保全，旧终端不能生成成功语义。C-04 成功条件无称重审核、归属或账单含义。

推荐逐事件 ACK，逐个比对身份和摘要、最易防误释放。累积 ACK 多数场景省流量但需要明确已提交及合法空洞清单，不能跳过未提交、未知或冲突。选择性可表达离散确认但需验证位图及世代，批量可签署集合但任一条仍独立核验，均待负载及安全审批。候选认证先验证来源、版本、签名、授权及身份，再以持久原件校验。错误设备/世代/序号/摘要拒绝。ACK 丢失或乱序时重取同一权威证据，重复只命中已知原件。板重启后重建未确认集合和已持久收讫。轮换期间只接受经批准安全重叠的服务器版本，过期、撤销或未知重查。旧终端签名当前业务会话不可代用服务器信任根。

## 18. DEC-004 离线存储、回收及满载

| 候选介质 | 实测前取舍 |
| --- | --- |
| MCU 内部 Flash | BOM 最少，可能与固件/升级竞争，擦除、掉电、执行中停顿和磨损明显。依实板分区量测 |
| 外部 SPI NOR | 建议验证。顺序分段写、擦除管理、容量易核查。需实测页/扇区、功耗、保持时间、写放大及供货规格 |
| FRAM | 写延迟及耐久有利于游标和元数据，容量及成本待 BOM。可作双份水位候选 |
| EEPROM | 低量元数据可选，容量、页写时延和磨损不适合未确认大流量假设 |
| eMMC 或其他介质 | 容量高，控制器及突发掉电行为需验证，写缓存、坏块和板硬件成本增加 |

候选外部 NOR 环形分段日志，原子边界为记录头、原件/摘要、校验及单调提交标记。对擦除/编程和 brownout 时序逐点测。双份版本化元数据及 CRC 只保护一致性，安全水位仍须防回滚。扫描重建索引、前后页边界和已确认集合。坏块或损坏区标记隔离，不覆盖无法确认的事实。在旧段全部可回收且新的审计元数据耐久后擦除，混合段需要保留未确认记录。固件升级保证旧记录可解释、旧身份不可重分配。写放大同时核算重组、元数据、GC、回收及磨损。

独立高/低水位与磁盘/Flash 阈值，先告警，然后仅对已批准普通遥测降级，关键新增无法耐久提交时拒绝且明确责任继续在上游。操作员提示当前容量、失败原因及人工流程。已确认按批准期限回收，未确认不因满载、超期、坏载荷或永久拒绝被驱逐。网络恢复按设备及批次限速，不阻断新增关键预算。存储故障隔离维护并对账。独立安全/业务审批决定是否允许继续物理作业及人工补录，协议不直接控制或停用液压机构。

## 19. 容量模型

16 MiB 仅为待验证候选。示例扇区 4096 B，保留两份元数据各一扇区，再留 20% 回收、擦除和磨损余量，向下整扇区对齐后为 **13,414,400 B**。每条额外假设 152 B（头 32、摘要 32、认证/签名 64、校验 4、提交标记 4、摊销索引 16），步长 `align8(原始事件字节+152)`。采样、RFID 原件和双桶子证据须包含在原始事件字节或独立的记录数中。写放大不等于每条有效驻留字节，寿命应另用实测逻辑写入乘写放大估算擦除分布，考虑磨损余量、坏区及回收峰值。

低负载假设 100 作业/天 × 2 条/作业 = 200 条/天，高负载 300 作业/天 × 3 条/作业 = 900 条/天。两种仅用于候选比较，后者代表更多双桶、RFID 与采样，独立故障、轨迹或长离线另计。

| 原始事件 | 含开销步长 | 可容纳 | 假设低负载天数 | 假设高负载天数 |
| ---: | ---: | ---: | ---: | ---: |
| 128 B | 280 B | 47,908 | 239.54 | 53.23 |
| 256 B | 408 B | 32,878 | 164.39 | 36.53 |
| 512 B | 664 B | 20,202 | 101.01 | 22.45 |
| 1024 B | 1176 B | 11,406 | 57.03 | 12.67 |
| 2048 B | 2200 B | 6,097 | 30.48 | 6.77 |

Android 和 PDA 独立预算，不合并为板容量。示意分别 64 MiB 和 16 MiB 分配，各留 20%，按 512 B 原件 + 256 B 终端元数据、索引及待转 ACK，分别约 69,905 和 17,476 条，对应高负载约 77.67、19.42 天。WAL 峰值、OS 磁盘配额、普通轨迹、终端换端重传/副本、最大并发和最低电量实测后折减。有积压时净排空速率为有效 T1 确认率减新增率，不能用峰值串口吞吐直接算。最长离线、作业现场可用性和回收政策由 DEC-004/016 批准。未提供符合生产的真实作业负载。

## 20. 时间、定位与版本兼容

按 C-02，区分板 RTC、板单调计时、Android/PDA 系统时钟、GNSS 时源、Gateway 接收与 INGEST 持久化时点。设备事件保留原始 UTC Epoch 毫秒或显式未知及质量。板无同步、RTC 掉电、校时回拨或历史补发时保留原值和质量上下文，单调时钟只用于本次采集窗和相对顺序。GNSS 不可用时报告缺失，禁止合成位置；GNSS、Android/PDA 定位及其他车辆数据有独立来源、坐标体系、定位质量及采样时刻。可候选 WGS84 原始纬经度，地图坐标转换保留派生标识。时间戳不构成原始事件唯一性。Java 绝对时刻为 Instant，MySQL 按 UTC DATETIME(3)。Gateway 接收时间不覆盖原始设备时间。

主版本改变外层或不兼容语义，次版本扩展必须有能力协商。核心安全与契约选项绑定经认证的协商结果。建议扩展 TLV 显式标出必需/可忽略，保留未知扩展原字节参与封印；未知必需字段、未知消息类型、旧板不支持的新关键事件应明确拒绝或隔离。固件、Android、PDA、Gateway 分阶段升级，兼容窗口验证缓存中的旧原件仍带原版本和身份。停新写、迁移影子副本、对账和切换需审批，失败时保留旧未确认及新已接纳事实，前向修复或经验证回滚。禁止降级绕过认证或把未知关键数据默默落入普通路径。硬件 SKU、编解码器、存储格式和信任根版本独立维护。

## 21. H 黄金向量候选

每条向量记录 ID、协议/模型版本、输入原始十六进制或重组片序列、预解析字段、期望 CRC、认证输入及方向、期望认证结果、错误类、初始会话/板日志/权威 T1 状态、期望状态变化、允许持久化、允许回收。完整向量还需记录分片偏移、原件摘要、总线预期和断电点。认证使用测试期临时密钥，不在仓库或报告存放密钥。缺少审批时，认证和真机期望为候选断言。

V01 为测试用 HELLO v1.0，方向板→端，TransportSeq 1，板标识/事件字段/会话均为引导占位，设备时间未知，payload 四字节全零，帧长 110 B。CRC 0x5FF7，线序 F7 5F。认证输入是空的引导语义，认证字段必须全零，允许进入协商状态，禁止持久化计量或回收。

```text
AA 55 01 00 01 00 6E 00 01 00 00 00 00 00 00 00
00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00
00 00 00 00 00 00 00 00 00 00 00 00 FF FF FF FF
FF FF FF FF 04 00 00 00 00 00 00 00 00 00 00 00
00 00 00 00 00 00 00 00 00 00 00 00 F7 5F 00 00
00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00
00 00 00 00 00 00 00 00 00 00 00 00 00 00
```

| 向量 | 生成输入与预期 |
| --- | --- |
| V02 错 CRC | V01 偏移 76 的 F7 改 F6。预期 CRC 不一致、无认证/状态/持久化变化 |
| V03 非法长度 | V01 偏移 6～7 改为 `69 00` 或 `01 10`。低于最小/高于最大，在等待载荷前拒绝 |
| V04 半包、粘包、噪声 | 截断 V01 后逐步补齐，随后粘接另一帧。插入噪声和载荷内 AA55。仅完整合法帧进入下一步，超时部分释放 |
| V05 未知版本/类型 | 由模板修改版本/类型并重算 CRC。分离未知外层与已知布局未知 type，均不进入计量 |
| V06 BLE 丢、重、乱序 | 构造重复同片、不同内容、交叠 offset、跨会话、乱序和缺片。期望重组一致或有界拒绝，完整 CRC/认证事后复核 |
| V07 事件重复/冲突 | 同身份同原字节幂等，同身份异载荷隔离，均不覆盖原事实 |
| V08 世代切换/序号回绕 | 在预留区间边界及 Seq 上界模拟，含旧原件补传。保持旧键，未授权世代不可生成 |
| V09 掉电恢复/满载 | 擦除前后、主体写入或提交标记/收讫写入两侧分别中止。未确认事实仍在，满载拒绝且无可靠成功 |
| V10 Android/PDA 切换 | 无缝回传同原件，并发上传与迟到旧端回执。原 Event ID 相同，非授权端不可写 |
| V11 ACK 丢失/错误/乱序 | 先成功 T1，遗失 ACK 后查证、重传。错设备、Epoch、Seq、摘要、签名或版本均禁止回收。重复正确 ACK 无副作用 |
| V12 撤销及合法历史补传 | 旧会话重放、撤销后新事件、受控旧范围、旧钥泄露且无历史证据分别核验。只允许经审批的合法存量 |
| V13 双桶/RFID 冲突 | 双槽位父子键稳定，左右互读、多 UID、缓存不清、无 UID 持证，未定责不计费 |
| V14 无效重量/时间 | 0 克、负净重、超量程、减法溢出、RTC 回拨及未知分别处理，原值保留，不能将未知归零 |

V01～03 为本轮可计算小样本。其余条目为 H 的生成计划，暂未执行互操作、真实认证或硬件。正式黄金向量在 G 审批后跨固件、Android、PDA 及 Gateway 比对。

## 22. F/G/H/I 契约与实施计划

| 工作包 | 负责 | 准入 |
| --- | --- | --- |
| G | 两条板到终端链路、VWCP 字段、身份、认证、离线及 ACK 核验和释放 | DEC-001～004 原则与实现参数分议，硬件 BOM 和实际测量 |
| H | 正式向量、模拟器、协议互通、异常/容量/丢 ACK 回放 | G 审批。可并行准备无正式语义的工具及合成计划 |
| I | 正式 INGEST、T1 原始和完整 Outbox、权威证明、成功 ACK 发行及回查 | G/H、DEC-006、C/E，需真实 MySQL 与 RabbitMQ；G 不决定 I 的 RPC 或 Outbox |
| F | Gateway 近端 SQLite、保全、可靠补发、T1 核验、清理迁移与停机 | F-02B-2B 已有候选验证。正式 F-02B-2C 等 G/I 契约和 H 向量批准，不能单方定 Event ID |

顺序为设计人审 → 核对实板、读卡器及双终端 → 批准 G 参数与变更范围 → H 黄金向量、固件/终端与 I 授权实现 → F 正式接入 → 真机及生产故障域验收。测试身份和测试签发方只存在隔离范围。BLOCK-001、002、003、007 仍按适用门槛分别签署。

## 23. 验收矩阵

| 主题 | 设计/隔离门槛 | 真机、正式链路及生产门槛 |
| --- | --- | --- |
| 帧、传输与版本 | 算术及 CRC，H 跨语言解析、非法帧、资源与故障注入 | 实际 RS485 及 BLE/SPP，误码、串口时延、MTU及降级防绕过 |
| 计量及 RFID | 精确整数、负值、坏值、父子唯一、混淆 UID 的向量 | 四通道负载、标定、真实两相位、双桶及旁桶，复核硬件站号及记录完整性 |
| 认证/身份 | 逐设备授权、错误签名及错误会话，世代/高水位与换端 | 安全芯片或 MCU 资源、注入/轮换/撤销、设备丢失、有效历史补传 |
| 容量/断电 | 最坏字节估算、双份元数据及 WAL 参考、模拟写前写后断开 | 量产存储、写放大、阻断写、掉电/擦除/坏区、满载和恢复 |
| T1 与 ACK | C/E/I 事务与权威查证负向用例，H 错 ACK/重复/乱序 | Android/PDA 两种实机，网络/电源/更换故障，板级收讫和释放证据；I/T2 各自事务回归 |
| F 与运维 | 02A/1R/2B 已有实证和候选范围，复用对账 | 生产拓扑、文档化停旧、真实未确认保全、历史迁移与故障域。不能据隔离确认宣称 RPO=0 |

## 24. 未决风险及权限

硬件/固件资料不足是资源、签名延迟、RTC、防回滚、蓝牙功耗、Flash 耐久及外设容量审批的直接前置。需原理图、BOM、板版本、串口与读卡器协议、功耗/存储实际测试、Android/PDA 型号和平台网络配置。没有实板不能确定协议最大帧、ECDSA 等候选成本、外储寿命或重启恢复。终端受损可阻断上传，设备钥匙泄露可能伪造事件，生产须验证吊销、历史授权与密钥隔离。未证实的读卡冲突、异常称重或超限不自动定责。S0/S1、容量、恢复目标及故障域由 DEC-016、相应门槛独立批准。

## 25. DEC-001～004 人工审批

| 决策 | 已确认原则 | 推荐与备选、风险 | 所需硬件和软件、前置 | 角色及验法 | 未批准限制 |
| --- | --- | --- | --- | --- | --- |
| DEC-001 | 分层、原身份保真、UTC ms、INT32 克及 C-04 | 候选 AA55 小端和 MODBUS CRC，备选 CCITT-FALSE 及不同帧长；解析边界和升级互通风险 | 板串口/蓝牙实测，读卡器寄存器手册，四端编解码与 H 用例 | 协议、固件、Android/PDA、Gateway；黄金向量、非法帧、互通及性能 | 禁正式字节布局、帧长及类型分配 |
| DEC-002 | 逐板凭据、身份分域、保全冲突 | 逻辑 BoardID 绑定可信硬件，64 位 Seq + 持久预分配与非导出私钥；备选逐板 HMAC 或每事件序号持久化；防回滚及撤销风险 | 真随机、安全芯片/MCU 资源、制造发行、权限和审计实现，确认板持久化 | 固件、安全、身份平台；掉电、同异载荷、跨端、撤销、历史补传 | 禁定身份、签名套件、世代、历史授权 |
| DEC-003 | T1 后权威成功 ACK，板核验才可释放 | 逐事件服务器签名，备选经审批验证的分段、选择或批量 ACK；乱序和旧会话误释放风险 | H 向量、I 提交与发行、终端持久转发、板端验真和可信根 | I、固件、终端、Gateway、安全；丢失、错签、提交未知、回传和板收讫 | 禁正式回执、自动释放和替代提交条件 |
| DEC-004 | 关键原件无可靠成功不可覆盖 | 外 SPI NOR 分段日志，备选内部 Flash 或事务存储，FRAM 作元数据候选；坏区、空间及寿命风险 | BOM、擦写规格、RTC/掉电验证、存储和升级驱动、终端容量及生产负载评估 | 硬件、固件、QA、SRE、业务安全；物理满载、掉电、回收和恢复对账 | 禁定容量、满载处置、远程液压及生产承诺 |

以下条目独立签署。批准人、日期、决定、证据及范围待人工填写。风险及前置同时引用上表。

| 条目 | 关联与审批角色 | 验证或应给证据 | 待批限制 |
| --- | --- | --- | --- |
| 帧结构 | DEC-001，协议/固件 | 精确偏移与 H 向量 | 无正式编码 |
| CRC16 | DEC-001，固件/QA | 参数和双端样本 | 不定变体 |
| 字节序 | DEC-001，协议/平台 | UID、整数及混端向量 | 不定正式线序 |
| 最大帧长 | DEC-001，板及终端 | 剩余 RAM、真实 MTU/时延 | 不承诺最大负载 |
| 消息类型 | DEC-001，业务/协议 | 类型、版本与权限 | 不启用正式命令 |
| 设备身份 | DEC-002，硬件/安全 | 制造登记、换板和冲突 | 不定原键 |
| Epoch/Seq | DEC-002，固件/I | 掉电、恢复旧备份、回绕 | 不启用新世代 |
| 密钥方案 | DEC-002，安全/硬件 | 算法、BOM、注入和撤销 | 无量产密钥 |
| 历史补传权限 | DEC-002，安全/I | 撤销后历史证据和租户审计 | 未核验历史保全 |
| ACK 认证 | DEC-003，I/安全 | 错签、错域、轮换及回传 | 无权威回执 |
| ACK 释放条件 | DEC-003，固件/I | T1、板持久收讫及断电 | 不回收关键原件 |
| 离线存储介质 | DEC-004，硬件/固件 | 容量、读写时延、掉电及擦写 | 不定媒体 |
| 容量 | DEC-004/016，SRE/硬件 | 真实存储和负载测量 | 无生产承诺 |
| 满载策略 | DEC-004，业务安全/固件 | 拒绝、提示、人工流程及保全 | 不新增物理控制 |
| 双终端切换 | DEC-002/003/004，终端/安全 | 读上传配置释放权与断线 | 不启用正式切换 |
| RFID 冲突 | 关联 DEC-007，硬件/业务 | 清缓存、左右互读、人工复核 | 不自动归属/计费 |
| 升级兼容 | DEC-001/002/004，固件、终端、Gateway | 积压、旧密钥、回滚和状态对账 | 不自动升级接管 |

## 26. 本轮检查与交付

设计侧实际执行 `python3`，按头布局用 `struct.unpack` 解码 V01，并核验长度、时间未知值和保留值。位运算实现 MODBUS CRC，`binascii.crc_hqx` 查 CCITT-FALSE 标准向量，V01/02/03 的字段、正反 CRC 及长度检查通过。另重算 16 MiB 五档、Android 和 PDA 独立预算。进程退出 0。实测为文档一致性检查，无端到端签名、固件、串口、BLE、真实 INGEST 或 ACK 链路运行。本轮未执行项目构建。已检查 71 个 Markdown 链接的目标或用途、26 节、17 个独立审批项和差异范围。结果在 `/workspace/eng002g01/checks.log`。

仅新增本设计，继续等待人工审批。DEC 和 BLOCK 状态保持开放。[GitHub 分支比较](https://github.com/weeleng/car_weight/compare/master-jdk17...engineering/eng-002g?expand=1)
